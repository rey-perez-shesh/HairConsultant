package com.hairconsultant.app.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import java.util.Random

/*
 * The two textures of the shop: grain on the shell, like a painted sign, and a spotlight in the
 * picture well, like a lamp over the chair. Both draw behind content, over whatever background
 * comes before them in the modifier chain.
 */

/** A small tile of grey noise, made once and repeated across every shell surface. */
private val grainTile: ImageBitmap by lazy {
    val random = Random(GRAIN_SEED)
    val pixels = IntArray(GRAIN_SIZE * GRAIN_SIZE) {
        val v = random.nextInt(256)
        android.graphics.Color.rgb(v, v, v)
    }
    Bitmap.createBitmap(pixels, GRAIN_SIZE, GRAIN_SIZE, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * Very light grain over a shell surface: put it after the shell's background, and pass that
 * background as [ground]. Only a dark (navy) ground gets it; on light mode's white header the grain
 * would read as a grey cast next to the plain white tabs and bar.
 */
fun Modifier.shellGrain(ground: Color): Modifier = if (ground.luminance() > 0.5f) this else drawWithCache {
    val grain = ShaderBrush(ImageShader(grainTile, TileMode.Repeated, TileMode.Repeated))
    onDrawBehind { drawRect(grain, alpha = GRAIN_ALPHA) }
}

/**
 * The mirror well behind a haircut picture: [well] lit from just above the middle by a soft, warm
 * spotlight, so every cut in the catalog sits in the same light, like one photoshoot.
 */
fun Modifier.mirrorWell(well: Color): Modifier = drawWithCache {
    // A dark well gets a faint warm lamp; a light (paper) one a soft white glow.
    val lit = if (well.isLightWell()) lerp(well, Color.White, 0.6f) else lerp(well, WellSpotlight, 0.14f)
    val spot = Brush.radialGradient(
        colors = listOf(lit, well),
        center = Offset(size.width / 2, size.height * 0.4f),
        radius = maxOf(size.width, size.height) * 0.7f
    )
    onDrawBehind { drawRect(spot) }
}

/** True for light mode's paper well, so what's drawn on it (shimmer, the scissors) can be dark instead of light. */
fun Color.isLightWell(): Boolean = luminance() > 0.5f

private const val GRAIN_SIZE = 96
private const val GRAIN_SEED = 7L
private const val GRAIN_ALPHA = 0.045f
