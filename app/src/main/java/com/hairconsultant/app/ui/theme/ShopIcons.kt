package com.hairconsultant.app.ui.theme

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

/**
 * The shop's own line icons, drawn for this app instead of the stock Material set: barber's tools
 * (scissors, comb, clipper, tint brush) and the app's places (scan, upload, profile). One stroke
 * weight, round ends, on the same 24 grid as Material icons, so they sit in [androidx.compose.material3.Icon]
 * and take its tint.
 */
object ShopIcons {

    /** Home: the catalog of cuts. Also the stand-in when a cut's picture can't load. */
    val Scissors: ImageVector by lazy {
        lineIcon("Scissors") {
            circle(6f, 6.5f, 3f)
            circle(6f, 17.5f, 3f)
            moveTo(8.5f, 8.3f); lineTo(20.5f, 18f)
            moveTo(8.5f, 15.7f); lineTo(20.5f, 6f)
        }
    }

    /** Browsing cuts. */
    val Comb: ImageVector by lazy {
        lineIcon("Comb") {
            moveTo(3f, 6f); lineTo(21f, 6f); lineTo(21f, 10f); lineTo(3f, 10f); close()
            var x = 4.5f
            while (x <= 19.6f) {
                moveTo(x, 10f); lineTo(x, if (x < 12f) 18f else 15.5f)
                x += 2.5f
            }
        }
    }

    /** The barber card: what to tell the barber. */
    val Clipper: ImageVector by lazy {
        lineIcon("Clipper") {
            moveTo(7f, 4.5f); lineTo(17f, 4.5f); lineTo(17f, 7.5f); lineTo(7f, 7.5f); close()
            var x = 8f
            while (x <= 16.1f) {
                moveTo(x, 4.5f); lineTo(x, 2.5f)
                x += 2f
            }
            moveTo(8f, 7.5f); lineTo(8f, 18f)
            arcToRelative(3f, 3f, 0f, false, false, 3f, 3f)
            lineTo(13f, 21f)
            arcToRelative(3f, 3f, 0f, false, false, 3f, -3f)
            lineTo(16f, 7.5f)
            moveTo(12f, 11f); lineTo(12f, 14f)
        }
    }

    /** Face Scan: a face inside a camera's focus corners. */
    val ScanFace: ImageVector by lazy {
        lineIcon("ScanFace") {
            moveTo(3f, 8f); lineTo(3f, 5f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); lineTo(8f, 3f)
            moveTo(16f, 3f); lineTo(19f, 3f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); lineTo(21f, 8f)
            moveTo(21f, 16f); lineTo(21f, 19f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); lineTo(16f, 21f)
            moveTo(8f, 21f); lineTo(5f, 21f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); lineTo(3f, 16f)
            // The face, and a sweep of hair across its brow.
            moveTo(8f, 12f)
            arcTo(4f, 5f, 0f, true, true, 16f, 12f)
            arcTo(4f, 5f, 0f, true, true, 8f, 12f)
            moveTo(8.2f, 10.6f)
            curveTo(9.5f, 8f, 12.5f, 7.4f, 15.7f, 9.8f)
        }
    }

    /** Upload: a photo with an arrow going up out of its corner. */
    val UploadPhoto: ImageVector by lazy {
        lineIcon("UploadPhoto") {
            moveTo(14f, 5f); lineTo(5f, 5f)
            arcToRelative(2f, 2f, 0f, false, false, -2f, 2f); lineTo(3f, 18f)
            arcToRelative(2f, 2f, 0f, false, false, 2f, 2f); lineTo(18f, 20f)
            arcToRelative(2f, 2f, 0f, false, false, 2f, -2f); lineTo(20f, 12f)
            moveTo(4f, 17.5f); lineTo(9f, 12.5f); lineTo(13f, 16.5f); lineTo(15f, 14.5f); lineTo(19.5f, 19f)
            moveTo(19f, 9.5f); lineTo(19f, 2.5f)
            moveTo(16f, 5.5f); lineTo(19f, 2.5f); lineTo(22f, 5.5f)
        }
    }

    /** Color: a drop of hair dye, with the shine on its side. */
    val Dye: ImageVector by lazy {
        lineIcon("Dye") {
            moveTo(12f, 2.8f)
            curveTo(12f, 2.8f, 5.5f, 9.8f, 5.5f, 14.5f)
            arcToRelative(6.5f, 6.5f, 0f, false, false, 13f, 0f)
            curveTo(18.5f, 9.8f, 12f, 2.8f, 12f, 2.8f)
            close()
            moveTo(9f, 14.5f)
            arcToRelative(3f, 3f, 0f, false, false, 2.5f, 3f)
        }
    }

    /** Profile. */
    val Person: ImageVector by lazy {
        lineIcon("Person") {
            circle(12f, 8f, 4f)
            moveTo(4f, 21f)
            curveTo(4f, 16.5f, 7.6f, 14f, 12f, 14f)
            curveTo(16.4f, 14f, 20f, 16.5f, 20f, 21f)
        }
    }
}

private fun lineIcon(name: String, pathBuilder: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name = "Shop.$name", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathBuilder
        )
        .build()

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcTo(r, r, 0f, true, true, cx + r, cy)
    arcTo(r, r, 0f, true, true, cx - r, cy)
    close()
}
