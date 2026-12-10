package com.hairconsultant.app.data.remote.gemini

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.hairconsultant.app.data.analysis.HairChangeDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.URLConnection
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Calls the Gemini image generation endpoint with the user's photo + the selected style's catalog
 * reference photo + a styling [prompt] built from the chatbot conversation, so it can render the
 * discussed look onto the uploaded photo with an actual visual anchor for what that style looks
 * like, not just its name. Every call is a no-op failure until [GeminiEndpoint] is configured
 * in local.properties.
 */
class GeminiImageRepositoryImpl(
    private val appContext: Context,
    /** Tells a result that kept the person's hair, however it was recropped; null falls back to the pixel check alone. */
    private val hairChange: HairChangeDetector? = null,
    // Image generation routinely takes 20-60s (far past OkHttp's 10s defaults), so this client
    // needs its own generous timeouts rather than sharing NetworkModule's backend-API client.
    // The read timeout covers the geminiProxy retrying a busy free image model (it answers
    // within 110 s), so a slow but finished picture isn't dropped.
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()
) : GeminiImageRepository {

    override suspend fun generateHaircutPreview(
        sourceImageUri: Uri,
        referenceImageUri: Uri?,
        prompt: String
    ): Result<HaircutPreview> {
        if (!GeminiEndpoint.isConfigured) {
            return Result.failure(IllegalStateException(GeminiEndpoint.NOT_CONFIGURED_MESSAGE))
        }
        return runCatching {
            val source = readImageBytes(sourceImageUri) ?: error("Could not read the selected photo.")
            // Best-effort: catalog thumbnails are almost always local drawables and this rarely
            // fails, but if it does, generation still proceeds on the text description alone
            // rather than failing outright over a missing/unreachable reference image.
            val reference = referenceImageUri?.let { readImageBytes(it) }?.let(::flattenOntoWhite)

            var image = requestPreview(prompt, reference, source)
            // The model now and then hands the photo back with the hair untouched (often recropped
            // or zoomed), mostly for styles close to the person's current cut. One firmer retry;
            // if that keeps the hair too, the picture is still returned, flagged, so the screen can
            // say so over the person's own photo (failing here showed the style's bare cutout).
            var unchanged = keptHair(sourceImageUri, source.first, image)
            if (unchanged) {
                Log.d(TAG, "result kept the hair as it was; retrying once")
                image = runCatching { requestPreview(prompt + UNCHANGED_RETRY_NOTE, reference, source) }
                    .getOrElse { if (it is CancellationException) throw it else image }
                unchanged = keptHair(sourceImageUri, source.first, image)
                if (unchanged) Log.d(TAG, "retry kept the hair too; showing it with a note")
            }

            val file = File(appContext.cacheDir, "gemini_preview_${System.currentTimeMillis()}.jpg")
            file.writeBytes(image)
            HaircutPreview(Uri.fromFile(file), keptHair = unchanged)
        }
    }

    /** One generateContent call; returns the generated image's bytes. */
    private suspend fun requestPreview(
        prompt: String,
        reference: Pair<ByteArray, String>?,
        source: Pair<ByteArray, String>
    ): ByteArray {
        val requestJson = buildJsonObject {
            putJsonArray("contents") {
                add(
                    buildJsonObject {
                        putJsonArray("parts") {
                            add(buildJsonObject { put("text", prompt) })
                            // Reference first, the user's photo last: the prompt numbers them in
                            // this order, and with the photo last the result keeps its portrait
                            // shape (it came back square when the square reference went last).
                            reference?.let { add(buildJsonObject { put("inlineData", it.toInlineDataJson()) }) }
                            add(buildJsonObject { put("inlineData", source.toInlineDataJson()) })
                        }
                    }
                )
            }
        }
        val request = GeminiEndpoint.post("$IMAGE_MODEL:generateContent", requestJson.toString())
        return extractGeneratedImage(httpClient.await(request))
    }

    /**
     * True when [generated] left the person's hair as it was: either it's the same picture
     * ([looksUnchanged]), or, recropped or not, the hair lined up on the face has the same shape
     * ([HairChangeDetector]).
     */
    private suspend fun keptHair(sourceUri: Uri, source: ByteArray, generated: ByteArray): Boolean {
        if (looksUnchanged(source, generated)) return true
        val overlap = withContext(Dispatchers.Default) { hairChange?.hairOverlap(sourceUri, generated) } ?: return false
        Log.d(TAG, "hair overlap with the uploaded photo: $overlap")
        return overlap >= SAME_HAIR_OVERLAP
    }

    /**
     * True when [generated] is, to the eye, the same picture as [source]. A photo the two decode
     * differently (e.g. one rotated by its EXIF tag) reads as changed, which errs towards not
     * spending a second request.
     */
    private fun looksUnchanged(source: ByteArray, generated: ByteArray): Boolean {
        val before = comparisonPixels(source) ?: return false
        val after = comparisonPixels(generated) ?: return false
        return changedFraction(before, after) < UNCHANGED_MAX_CHANGED_FRACTION
    }

    /** [bytes] squashed to a small square, so two sizes of the same picture line up pixel for pixel. */
    private fun comparisonPixels(bytes: ByteArray): IntArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        // Decode at roughly twice the comparison size first: a straight bilinear shrink from full
        // size skips most pixels and would add noise that looks like change.
        val options = BitmapFactory.Options().apply {
            inSampleSize = Integer.highestOneBit(maxOf(1, minOf(bounds.outWidth, bounds.outHeight) / (COMPARE_SIZE * 2)))
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        val small = Bitmap.createScaledBitmap(bitmap, COMPARE_SIZE, COMPARE_SIZE, true)
        val pixels = IntArray(COMPARE_SIZE * COMPARE_SIZE)
        small.getPixels(pixels, 0, COMPARE_SIZE, 0, 0, COMPARE_SIZE, COMPARE_SIZE)
        if (small !== bitmap) small.recycle()
        bitmap.recycle()
        return pixels
    }

    /** Reads [uri]'s bytes + MIME type, whether it's a local drawable/content/file URI or a remote http(s) one. */
    private suspend fun readImageBytes(uri: Uri): Pair<ByteArray, String>? = runCatching {
        when (uri.scheme?.lowercase()) {
            "http", "https" -> httpClient.awaitBytesWithType(Request.Builder().url(uri.toString()).build())
            else -> {
                val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not open a stream for $uri")
                val mimeType = appContext.contentResolver.getType(uri)
                    ?: URLConnection.guessContentTypeFromName(uri.toString())
                    ?: "image/jpeg"
                bytes to mimeType
            }
        }
    }.getOrNull()

    /**
     * Catalog thumbnails are dark hair cutouts on a transparent background. Sent as-is, the
     * transparency can read as black, so the hair vanishes into it and the model has no style to
     * copy. Flattening onto white and re-encoding as JPEG also makes the MIME type correct: local
     * drawable URIs have no extension, so a PNG was being labelled image/jpeg.
     */
    private fun flattenOntoWhite(image: Pair<ByteArray, String>): Pair<ByteArray, String> {
        val bitmap = BitmapFactory.decodeByteArray(image.first, 0, image.first.size) ?: return image
        val flat = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        Canvas(flat).apply {
            drawColor(Color.WHITE)
            drawBitmap(bitmap, 0f, 0f, null)
        }
        val out = ByteArrayOutputStream()
        flat.compress(Bitmap.CompressFormat.JPEG, 90, out)
        bitmap.recycle()
        flat.recycle()
        return out.toByteArray() to "image/jpeg"
    }

    private fun Pair<ByteArray, String>.toInlineDataJson() = buildJsonObject {
        put("mimeType", second)
        put("data", Base64.encodeToString(first, Base64.NO_WRAP))
    }

    /**
     * Pulls the finished image out of a Gemini generateContent response: the last inline image
     * that isn't part of the model's thinking (Gemini 3 image models can include draft images
     * marked `thought`).
     */
    private fun extractGeneratedImage(responseBody: String): ByteArray {
        val root = Json.parseToJsonElement(responseBody).jsonObject
        val candidates = root["candidates"]?.jsonArray
            ?: error("Gemini response had no candidates: $responseBody")
        val parts = candidates.firstOrNull()?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray
            ?: error("Gemini response had no content parts: $responseBody")
        val base64Data = parts.map { it.jsonObject }
            .filter { it["thought"]?.jsonPrimitive?.booleanOrNull != true }
            .mapNotNull { it["inlineData"]?.jsonObject?.get("data")?.jsonPrimitive?.contentOrNull }
            .lastOrNull()
            ?: error("Gemini response had no image data: $responseBody")

        return Base64.decode(base64Data, Base64.NO_WRAP)
    }

    private companion object {
        const val TAG = "GeminiImage"

        /**
         * Nano Banana 2. Tested side by side on the same photos and styles: gemini-2.5-flash-image
         * mostly handed the photo back with the hair unchanged and left out details such as curtain
         * bangs; this one restyled the hair every time, kept the face, clothes and portrait framing,
         * and took about 10-13 s. gemini-3-pro-image also restyled but cropped to a square and
         * changed the shirt colour. The admin repo's geminiProxy must allow this model too.
         */
        const val IMAGE_MODEL = "gemini-3.1-flash-image"

        /** Side of the square both pictures are shrunk to for [looksUnchanged]. */
        const val COMPARE_SIZE = 48

        /**
         * Below this share of changed pixels the result counts as the untouched photo.
         * shortcut: set from four previews of one photo (untouched 0.7%; restyled 3.3%, 4.0%,
         * 18.7%), so a subtle real restyle can cost one needless retry; re-measure if that shows.
         */
        const val UNCHANGED_MAX_CHANGED_FRACTION = 0.02f

        const val UNCHANGED_RETRY_NOTE = " The previous attempt returned the photo with the hair unchanged, which " +
            "is wrong. The hair must be visibly restyled to match the first image."

        /**
         * At or above this overlap of the hair lined up on the face, the result kept the person's
         * own cut. A real restyle moves the outline (shorter sides, a taller top, a new fringe).
         * shortcut: a judgement, not yet measured; each check logs its overlap, so tune it from those.
         */
        const val SAME_HAIR_OVERLAP = 0.75f
    }

    private suspend fun OkHttpClient.await(request: Request): String = suspendCancellableCoroutine { cont ->
        val call = newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                cont.resumeWithException(e)
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.use {
                    val body = it.body?.string().orEmpty()
                    if (it.isSuccessful) {
                        cont.resume(body)
                    } else {
                        cont.resumeWithException(GeminiHttpException(it.code, body))
                    }
                }
            }
        })
    }

    /** Same as [await], but for a plain binary GET (a remote catalog thumbnail) — bytes + Content-Type. */
    private suspend fun OkHttpClient.awaitBytesWithType(request: Request): Pair<ByteArray, String> =
        suspendCancellableCoroutine { cont ->
            val call = newCall(request)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: IOException) {
                    cont.resumeWithException(e)
                }

                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    response.use {
                        if (!it.isSuccessful) {
                            cont.resumeWithException(IOException("Fetch failed (${it.code})"))
                            return
                        }
                        val bytes = it.body?.bytes() ?: ByteArray(0)
                        val mimeType = it.header("Content-Type")?.substringBefore(";")?.trim() ?: "image/jpeg"
                        cont.resume(bytes to mimeType)
                    }
                }
            })
        }
}

/**
 * The share of pixels whose brightness differs noticeably between two same-sized ARGB pixel
 * arrays. A restyled haircut moves dark hair over light skin or background (or the reverse), so
 * it shows up here, while re-encoding noise on an untouched photo doesn't.
 */
internal fun changedFraction(before: IntArray, after: IntArray): Float {
    if (before.isEmpty() || before.size != after.size) return 1f
    return before.indices.count { abs(brightness(before[it]) - brightness(after[it])) > NOTICEABLE_BRIGHTNESS_CHANGE }
        .toFloat() / before.size
}

private fun brightness(argb: Int) = ((argb shr 16 and 0xFF) + (argb shr 8 and 0xFF) + (argb and 0xFF)) / 3

private const val NOTICEABLE_BRIGHTNESS_CHANGE = 40
