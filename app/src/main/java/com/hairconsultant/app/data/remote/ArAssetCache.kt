package com.hairconsultant.app.data.remote

import android.content.Context
import android.util.Log
import com.hairconsultant.app.domain.model.ArType
import com.hairconsultant.app.domain.model.Haircut
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * On-device copies of AR try-on assets uploaded from the admin dashboard (Firebase Storage
 * download URLs on [Haircut.arAssetUrl]). Each file is keyed by haircut id + [Haircut.arAssetVersion],
 * so a re-upload in the dashboard (which bumps the version) is fetched once and older copies of
 * the same style are dropped. Together the files stay under [MAX_CACHE_BYTES]: past that, the
 * least recently used styles are removed and downloaded again if tried later.
 */
object ArAssetCache {

    private const val TAG = "ArAssetCache"
    private const val DIR_NAME = "ar_assets"

    /**
     * Most the downloaded assets may take up together. The dashboard accepts files up to 150 MB,
     * so this still holds several recent styles, without trying the whole catalog filling the phone.
     */
    internal const val MAX_CACHE_BYTES = 500L * 1024 * 1024

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    /** One lock per style: a large download for one style doesn't hold up another. */
    private val styleLocks = ConcurrentHashMap<String, Mutex>()

    /** Trims run one at a time, so two downloads finishing together don't both count the same files. */
    private val trimLock = Any()

    /** Local file for [haircut]'s remote asset, downloading it first if needed; null on failure. */
    suspend fun localFile(context: Context, haircut: Haircut): File? {
        val url = haircut.arAssetUrl ?: return null
        val resolvedType = resolvedArType(haircut) ?: return null
        val extension = when (resolvedType) {
            ArType.DEEPAR -> "deepar"
            ArType.GLB -> "glb"
            ArType.AUTO, ArType.NONE -> return null
        }
        val safeId = haircut.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val dir = File(context.filesDir, DIR_NAME)
        val target = File(dir, "${safeId}_v${haircut.arAssetVersion}.$extension")
        if (target.isFile && target.length() > 0) return target.also { it.markUsed() }

        return withContext(Dispatchers.IO) {
            styleLocks.getOrPut(safeId) { Mutex() }.withLock {
                if (target.isFile && target.length() > 0) return@withLock target.also { it.markUsed() }
                dir.mkdirs()
                // This style's other versions only: a plain prefix would also match an id like "<id>_v2".
                val ownVersion = Regex("${Regex.escape(safeId)}_v\\d+\\..+")
                dir.listFiles { file -> ownVersion.matches(file.name) }?.forEach { it.delete() }
                val partial = File(dir, "${target.name}.part")
                runCatching {
                    httpClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
                        check(response.isSuccessful) { "HTTP ${response.code}" }
                        val body = checkNotNull(response.body) { "Empty body" }
                        body.byteStream().use { input -> partial.outputStream().use { input.copyTo(it) } }
                    }
                    check(partial.renameTo(target)) { "Couldn't move download into place" }
                    target.markUsed()
                    target
                }.onSuccess {
                    trimToSize(dir, MAX_CACHE_BYTES, keep = it)
                }.onFailure {
                    partial.delete()
                    Log.w(TAG, "Couldn't download AR asset for ${haircut.id}", it)
                }.getOrNull()
            }
        }
    }

    /** Marks this file as just used, so [trimToSize] removes the less recently used ones before it. */
    private fun File.markUsed() {
        setLastModified(System.currentTimeMillis())
    }

    /**
     * Deletes the least recently used assets in [dir] until they fit in [maxBytes]. Never [keep]
     * (the one about to be shown) or a `.part` file (a download still running).
     */
    internal fun trimToSize(dir: File, maxBytes: Long, keep: File) = synchronized(trimLock) {
        val files = dir.listFiles { file -> file.isFile && !file.name.endsWith(".part") }.orEmpty()
        var total = files.sumOf { it.length() }
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= maxBytes) break
            if (file == keep) continue
            val size = file.length()
            if (file.delete()) {
                total -= size
                Log.i(TAG, "Removed ${file.name} to keep AR downloads under ${maxBytes / (1024 * 1024)} MB")
            }
        }
    }

    /**
     * Dashboard [Haircut.arType], or inferred from [Haircut.arAssetUrl] when the admin left
     * [ArType.AUTO] but uploaded a `.deepar` / `.glb`.
     */
    fun resolvedArType(haircut: Haircut): ArType? {
        val url = haircut.arAssetUrl?.takeIf { it.isNotBlank() } ?: return null
        return when (haircut.arType) {
            ArType.DEEPAR, ArType.GLB -> haircut.arType
            ArType.NONE -> null
            ArType.AUTO -> inferTypeFromUrl(url)
        }
    }

    fun inferTypeFromUrl(url: String): ArType? {
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        return when {
            path.endsWith(".deepar") -> ArType.DEEPAR
            path.endsWith(".glb") -> ArType.GLB
            else -> null
        }
    }
}
