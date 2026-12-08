package com.hairconsultant.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.ui.theme.Brass
import com.hairconsultant.app.ui.theme.BrassDark
import com.hairconsultant.app.ui.theme.GoldDark
import com.hairconsultant.app.ui.theme.LocalShopColors
import com.hairconsultant.app.ui.theme.OnShell
import com.hairconsultant.app.ui.theme.ShellNavy

/**
 * The app's signature: a barber pole's diagonal bands on the shell, edged in gold. On navy (dark
 * mode's header, the loading scrim) the bands are gold and white; on light mode's white header they
 * are gold and navy. Under the shell headers it stands still; as a loading bar ([moving]) the bands
 * roll sideways like a turning pole. Decorative, so TalkBack skips it. [modifier] gives it its size.
 */
@Composable
fun BarberPoleStripe(modifier: Modifier = Modifier, moving: Boolean = false, ground: Color = LocalShopColors.current.shell) {
    val onLight = ground.luminance() > 0.5f
    val gold = GoldDark
    val second = if (onLight) ShellNavy else OnShell
    val edgeColor = if (onLight) Brass else BrassDark
    val roll: State<Float> = if (moving) {
        rememberInfiniteTransition(label = "pole").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing), RepeatMode.Restart),
            label = "roll"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    Canvas(modifier = modifier.clearAndSetSemantics { }) {
        drawRect(ground)
        val period = 18.dp.toPx()
        val band = period / 3
        clipRect {
            var x = -size.height - period + roll.value * period
            while (x < size.width + size.height) {
                slantedBand(x, band, gold)
                slantedBand(x + band, band, second)
                x += period
            }
        }
        // Gold edges, like the caps on a pole: pale on navy, deeper on white so they still show.
        val edge = 1.dp.toPx()
        drawRect(edgeColor, size = size.copy(height = edge))
        drawRect(edgeColor, topLeft = Offset(0f, size.height - edge), size = size.copy(height = edge))
    }
}

/** How tall the stripe is under a header. */
val POLE_HEIGHT = 6.dp

/** One band leaning right at 45°, [width] wide along the bottom edge starting at [x]. */
private fun DrawScope.slantedBand(x: Float, width: Float, color: Color) {
    val h = size.height
    val path = Path().apply {
        moveTo(x, h)
        lineTo(x + width, h)
        lineTo(x + width + h, 0f)
        lineTo(x + h, 0f)
        close()
    }
    drawPath(path, color)
}
