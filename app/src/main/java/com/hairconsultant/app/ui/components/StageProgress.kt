package com.hairconsultant.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.ui.theme.LocalShopColors

/**
 * How far a consultation got, as one compact line: three steps (scanned, cut picked, previewed)
 * joined like a progress track, then the furthest step's name. Unlike a row of stamps it never
 * wraps, even with large system text. [viewable] adds "View" when the preview can be opened.
 */
@Composable
fun StageProgress(picked: Boolean, previewed: Boolean, viewable: Boolean, modifier: Modifier = Modifier) {
    val fit = LocalShopColors.current.fit
    val muted = MaterialTheme.colorScheme.outline
    val reached = listOf(true, picked, previewed)
    val label = when {
        previewed -> "Previewed"
        picked -> "Cut picked"
        else -> "Scanned"
    }
    val spoken = buildString {
        append("Scanned")
        append(if (picked) ", cut picked" else ", no cut picked yet")
        append(if (previewed) ", previewed" else ", not previewed yet")
        if (viewable) append(". Tap to view the preview")
    }
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 52.dp, height = 10.dp)) {
            val radius = size.height / 2
            val step = (size.width - 2 * radius) / 2
            val centers = List(3) { Offset(radius + it * step, size.height / 2) }
            for (i in 0 until 2) {
                drawLine(
                    color = if (reached[i + 1]) fit else muted,
                    start = centers[i].copy(x = centers[i].x + radius),
                    end = centers[i + 1].copy(x = centers[i + 1].x - radius),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
            centers.forEachIndexed { i, center ->
                if (reached[i]) {
                    drawCircle(color = fit, radius = radius, center = center)
                } else {
                    drawCircle(color = muted, radius = radius - 0.75.dp.toPx(), center = center, style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (previewed) fit else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (viewable) {
            Icon(
                imageVector = Icons.Filled.OpenInFull,
                contentDescription = null,
                tint = fit,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
