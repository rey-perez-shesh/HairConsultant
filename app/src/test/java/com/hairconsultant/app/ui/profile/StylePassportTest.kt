package com.hairconsultant.app.ui.profile

import com.hairconsultant.app.domain.model.Consultation
import com.hairconsultant.app.domain.model.ConsultationSource
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.HairLength
import com.hairconsultant.app.domain.model.HairTexture
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.domain.model.ScanResult
import org.junit.Assert.assertEquals
import org.junit.Test

/** The numbers on Profile's style passport. */
class StylePassportTest {

    private val crop = haircut("crop", "Textured Crop")
    private val fade = haircut("fade", "Low Fade")

    @Test
    fun anEmptyHistoryHasNothingToCount() {
        assertEquals(StylePassport(previews = 0, cutsTried = 0, topCut = null), stylePassport(emptyList()))
    }

    @Test
    fun countsPreviewsAndDifferentCutsAndNamesTheMostPicked() {
        // Newest first, as Profile gets it.
        val history = listOf(
            session("4", fade, preview = true),
            session("3", crop, preview = true),
            session("2", crop, preview = false),
            session("1", null, preview = false)
        )
        assertEquals(StylePassport(previews = 2, cutsTried = 2, topCut = "Textured Crop"), stylePassport(history))
    }

    @Test
    fun aTieGoesToTheCutPickedMostRecently() {
        val history = listOf(session("2", fade, preview = false), session("1", crop, preview = false))
        assertEquals("Low Fade", stylePassport(history).topCut)
    }

    private fun haircut(id: String, name: String) = Haircut(
        id = id,
        name = name,
        imageUrl = "",
        length = HairLength.SHORT,
        texture = HairTexture.STRAIGHT,
        recommendedFaceShapes = listOf(FaceShape.OVAL)
    )

    private fun session(id: String, haircut: Haircut?, preview: Boolean) = Consultation(
        id = id,
        userId = "u1",
        source = ConsultationSource.IMAGE_UPLOAD,
        scanResult = ScanResult(FaceShape.OVAL, HairLength.SHORT, HairTexture.STRAIGHT),
        selectedHaircut = haircut,
        sourceImageUrl = null,
        resultImageUrl = if (preview) "file:///preview_$id.png" else null
    )
}
