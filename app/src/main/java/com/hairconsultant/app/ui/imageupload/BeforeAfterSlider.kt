package com.hairconsultant.app.ui.imageupload

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalView
import coil.compose.rememberAsyncImagePainter
import com.hairconsultant.app.ui.components.buzzTick
import com.hairconsultant.app.ui.theme.CameraScrim
import com.hairconsultant.app.ui.theme.OnShell
import kotlinx.coroutines.launch

/**
 * The user's photo ([before]) and the generated cut on it ([after]), one over the other with a
 * divider to drag: left of it shows before, right of it after. When a new preview arrives, the cut
 * wipes in from the right and settles halfway, so both are on screen at once.
 */
@Composable
fun BeforeAfterSlider(before: Any, after: Any, styleName: String?, modifier: Modifier = Modifier) {
    val beforePainter = rememberAsyncImagePainter(before)
    val afterPainter = rememberAsyncImagePainter(after)
    val handleIcon = rememberVectorPainter(Icons.Filled.SwapHoriz)
    // The generated picture sets the frame and the photo is cropped into the same frame, so the two
    // line up (Nano Banana 2 keeps the photo's own shape, so the crop is next to nothing).
    val intrinsic = afterPainter.intrinsicSize
    val ratio = if (intrinsic.isSpecified && intrinsic.width > 0f && intrinsic.height > 0f) {
        intrinsic.width / intrinsic.height
    } else {
        DEFAULT_ASPECT_RATIO
    }
    // Where the divider sits: 0 shows all of after, 1 all of before.
    val divider = remember(after) { Animatable(1f) }
    LaunchedEffect(after) { divider.animateTo(0.5f, tween(durationMillis = 1100, easing = FastOutSlowInEasing)) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .aspectRatio(ratio)
                .clipToBounds()
                .pointerInput(after) {
                    // Tracked here, not read back from the Animatable, whose snapTo lands a frame later.
                    var position = divider.value
                    detectHorizontalDragGestures(onDragStart = { position = divider.value }) { change, dragAmount ->
                        change.consume()
                        val next = (position + dragAmount / size.width).coerceIn(0f, 1f)
                        // A tick as the divider passes the middle, where both halves show equally.
                        if ((position < 0.5f) != (next < 0.5f)) view.buzzTick()
                        position = next
                        scope.launch { divider.snapTo(next) }
                    }
                }
                .semantics {
                    contentDescription = "Before and after: your photo and the ${styleName ?: "new"} preview. " +
                        "Swipe sideways to compare."
                    progressBarRangeInfo = ProgressBarRangeInfo(divider.value, 0f..1f)
                    setProgress { value ->
                        scope.launch { divider.snapTo(value.coerceIn(0f, 1f)) }
                        true
                    }
                }
        ) {
            Image(afterPainter, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Image(
                beforePainter,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent { clipRect(right = size.width * divider.value) { this@drawWithContent.drawContent() } },
                contentScale = ContentScale.Crop
            )
            // The divider and its round handle, drawn together so the handle always sits on the line.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = size.width * divider.value
                val center = Offset(x, size.height / 2)
                val radius = 22.dp.toPx()
                drawLine(OnShell, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
                drawCircle(CameraScrim, radius, center)
                drawCircle(OnShell, radius, center, style = Stroke(2.dp.toPx()))
                val icon = 24.dp.toPx()
                translate(center.x - icon / 2, center.y - icon / 2) {
                    with(handleIcon) { draw(Size(icon, icon), colorFilter = ColorFilter.tint(OnShell)) }
                }
            }
            Tag("BEFORE", Modifier.align(Alignment.TopStart))
            Tag("AFTER", Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun Tag(text: String, modifier: Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = OnShell,
        letterSpacing = 1.5.sp,
        modifier = modifier
            .padding(12.dp)
            .background(CameraScrim, MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

/** Uploaded photos are mostly portrait 3:4; used until the preview's own size is known. */
private const val DEFAULT_ASPECT_RATIO = 3f / 4f
