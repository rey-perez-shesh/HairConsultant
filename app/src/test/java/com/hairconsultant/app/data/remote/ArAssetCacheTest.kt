package com.hairconsultant.app.data.remote

import com.hairconsultant.app.domain.model.ArType
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.HairLength
import com.hairconsultant.app.domain.model.HairTexture
import com.hairconsultant.app.domain.model.Haircut
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArAssetCacheTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun trimToSize_removesLeastRecentlyUsedFirst_andLeavesUnfinishedDownloads() {
        val dir = tmp.newFolder("ar_assets")
        val oldest = asset(dir, "a_v1.deepar", bytes = 40, usedAt = T0)
        val middle = asset(dir, "b_v1.deepar", bytes = 40, usedAt = T0 + 10_000)
        val newest = asset(dir, "c_v1.glb", bytes = 40, usedAt = T0 + 20_000)
        val partial = asset(dir, "d_v1.deepar.part", bytes = 40, usedAt = T0 - 10_000)

        ArAssetCache.trimToSize(dir, maxBytes = 80, keep = newest)

        assertFalse(oldest.exists())
        assertTrue(middle.exists())
        assertTrue(newest.exists())
        assertTrue(partial.exists())
    }

    @Test
    fun trimToSize_neverRemovesTheFileInUse_evenWhenItIsTheOldest() {
        val dir = tmp.newFolder("ar_assets")
        val inUse = asset(dir, "a_v1.deepar", bytes = 100, usedAt = T0)
        val other = asset(dir, "b_v1.deepar", bytes = 10, usedAt = T0 + 10_000)

        ArAssetCache.trimToSize(dir, maxBytes = 50, keep = inUse)

        assertTrue(inUse.exists())
        assertFalse(other.exists())
    }

    @Test
    fun trimToSize_leavesEverythingWhenUnderTheLimit() {
        val dir = tmp.newFolder("ar_assets")
        val a = asset(dir, "a_v1.deepar", bytes = 40, usedAt = T0)
        val b = asset(dir, "b_v1.deepar", bytes = 40, usedAt = T0 + 10_000)

        ArAssetCache.trimToSize(dir, maxBytes = 80, keep = b)

        assertTrue(a.exists())
        assertTrue(b.exists())
    }

    private fun asset(dir: File, name: String, bytes: Int, usedAt: Long) =
        File(dir, name).apply {
            writeBytes(ByteArray(bytes))
            setLastModified(usedAt)
        }

    private companion object {
        /** A fixed recent time; files are 10 s apart so coarse file-system timestamps still order them. */
        const val T0 = 1_760_000_000_000L
    }

    @Test
    fun inferTypeFromUrl_readsDeeparAndGlb() {
        assertEquals(ArType.DEEPAR, ArAssetCache.inferTypeFromUrl("https://x/y/effect.deepar"))
        assertEquals(ArType.DEEPAR, ArAssetCache.inferTypeFromUrl("https://x/y/effect.deepar?token=1"))
        assertEquals(ArType.GLB, ArAssetCache.inferTypeFromUrl("https://x/y/wig.glb"))
        assertNull(ArAssetCache.inferTypeFromUrl("https://x/y/thumb.png"))
    }

    @Test
    fun resolvedArType_prefersExplicitType_andInfersAutoFromUrl() {
        assertEquals(
            ArType.DEEPAR,
            ArAssetCache.resolvedArType(
                style(arType = ArType.DEEPAR, url = "https://x/a.deepar")
            )
        )
        assertEquals(
            ArType.DEEPAR,
            ArAssetCache.resolvedArType(
                style(arType = ArType.AUTO, url = "https://x/a.deepar")
            )
        )
        assertEquals(
            ArType.GLB,
            ArAssetCache.resolvedArType(
                style(arType = ArType.AUTO, url = "https://x/a.glb")
            )
        )
        assertNull(ArAssetCache.resolvedArType(style(arType = ArType.AUTO, url = null)))
        assertNull(ArAssetCache.resolvedArType(style(arType = ArType.NONE, url = "https://x/a.deepar")))
    }

    private fun style(arType: ArType, url: String?) = Haircut(
        id = "ID",
        name = "Test",
        imageUrl = "",
        length = HairLength.SHORT,
        texture = HairTexture.STRAIGHT,
        recommendedFaceShapes = listOf(FaceShape.OVAL),
        arType = arType,
        arAssetUrl = url
    )
}
