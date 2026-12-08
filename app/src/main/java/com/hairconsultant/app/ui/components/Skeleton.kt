package com.hairconsultant.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.ui.theme.LocalShopColors
import com.hairconsultant.app.ui.theme.ShopSpacing
import com.hairconsultant.app.ui.theme.isLightWell

/**
 * A grey stand-in for something still loading, with a soft light sweeping across it, so the page
 * already has its shape instead of a spinner. [onWell] is for the picture well (dark in dark mode).
 */
@Composable
fun SkeletonBox(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.small, onWell: Boolean = false) {
    val base = if (onWell) LocalShopColors.current.imageWell else MaterialTheme.colorScheme.surfaceVariant
    // On the dark well a bright sweep glares, so it's faint there.
    val band = if (onWell && !base.isLightWell()) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.45f)
    val sweep by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1300, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(base)
            .drawWithContent {
                val x = size.width * sweep
                drawRect(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, band, Color.Transparent),
                        startX = x - size.width * 0.5f,
                        endX = x + size.width * 0.5f
                    )
                )
            }
    )
}

/** A catalog row while the catalog loads: a heading bar and three card shapes, like [ClusterRow]. */
@Composable
fun SkeletonClusterRow(modifier: Modifier = Modifier) {
    Column(modifier = modifier.clearAndSetSemantics { contentDescription = "Loading haircuts" }) {
        SkeletonBox(
            modifier = Modifier.padding(horizontal = ShopSpacing.ScreenEdge).width(170.dp).height(22.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = ShopSpacing.ScreenEdge, top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(ShopSpacing.Item)
        ) {
            repeat(3) {
                Column(modifier = Modifier.width(152.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(128.dp), shape = MaterialTheme.shapes.medium)
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.85f).height(14.dp))
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.55f).height(12.dp))
                }
            }
        }
    }
}
