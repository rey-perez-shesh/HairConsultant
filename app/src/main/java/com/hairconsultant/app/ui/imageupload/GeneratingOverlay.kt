package com.hairconsultant.app.ui.imageupload

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.ui.theme.CameraScrim
import com.hairconsultant.app.ui.theme.OnShell
import com.hairconsultant.app.ui.theme.OnShellMuted
import com.hairconsultant.app.ui.theme.ShellNavy
import kotlinx.coroutines.delay
import com.hairconsultant.app.ui.components.BarberPoleStripe
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip

/**
 * Over the user's photo while a preview is made (about 10–15 s): the photo dims, a soft light band
 * sweeps down it like a scanner, and what the AI was asked to do shows one step after another. The
 * steps are paced to the usual wait, not reported by the model, so the last one simply holds.
 */
@Composable
fun GeneratingOverlay(styleName: String?, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "generating")
    val sweep by transition.animateFloat(
        initialValue = -0.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2400, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )
    val steps = remember(styleName) {
        listOf(
            "Reading your face and hair",
            "Matching the ${styleName ?: "style"}",
            "Cutting to length",
            "Styling the hair",
            "Finishing touches"
        )
    }
    var step by remember(styleName) { mutableIntStateOf(0) }
    LaunchedEffect(styleName) {
        while (step < steps.lastIndex) {
            delay(STEP_MILLIS)
            step++
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Color.Black.copy(alpha = 0.45f))
            val y = size.height * sweep
            val band = size.height * 0.18f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                    startY = y - band,
                    endY = y + band
                )
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp)
                .background(CameraScrim, MaterialTheme.shapes.large)
                .padding(horizontal = 24.dp, vertical = 20.dp)
                // One announcement for the wait; the changing steps aren't read out one by one.
                .clearAndSetSemantics {
                    contentDescription = "Creating your ${styleName ?: "new"} look"
                    liveRegion = LiveRegionMode.Polite
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("CREATING YOUR LOOK", style = MaterialTheme.typography.titleLarge, color = OnShell)
            if (styleName != null) {
                Text(styleName, style = MaterialTheme.typography.bodyMedium, color = OnShellMuted, textAlign = TextAlign.Center)
            }
            BarberPoleStripe(
                modifier = Modifier.width(180.dp).height(8.dp).clip(MaterialTheme.shapes.extraSmall),
                moving = true,
                // On the dark loading scrim in both modes, so the stripe keeps its navy ground.
                ground = ShellNavy
            )
            AnimatedContent(
                targetState = steps[step],
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 2 }) togetherWith (fadeOut() + slideOutVertically { -it / 2 })
                },
                label = "step"
            ) { text ->
                Text("$text…", style = MaterialTheme.typography.bodyMedium, color = OnShell, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Five steps at this pace cover the usual 10–15 s generation. */
private const val STEP_MILLIS = 2_600L
