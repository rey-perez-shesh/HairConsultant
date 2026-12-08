package com.hairconsultant.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hairconsultant.app.ui.theme.LocalShopColors
import com.hairconsultant.app.ui.theme.OnShellMuted
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import com.hairconsultant.app.ui.theme.isLightWell
import com.hairconsultant.app.ui.theme.mirrorWell
import com.hairconsultant.app.ui.theme.ShopIcons

/**
 * A picture in the "mirror" well: a shimmer while it loads, scissors if it can't load. The
 * scissors only ever replace a failed picture, never sit behind one, so they can't show through a
 * hair cutout's transparent background. [modifier] must give the well its size.
 */
@Composable
fun WellImage(model: Any?, contentDescription: String?, modifier: Modifier, contentScale: ContentScale = ContentScale.Crop) {
    var state by remember(model) { mutableStateOf(if (model == null) WellState.FAILED else WellState.LOADING) }
    Box(modifier = modifier.mirrorWell(LocalShopColors.current.imageWell), contentAlignment = Alignment.Center) {
        if (state == WellState.LOADING) {
            SkeletonBox(modifier = Modifier.matchParentSize(), shape = RectangleShape, onWell = true)
        }
        if (state == WellState.FAILED) {
            Icon(ShopIcons.Scissors, contentDescription = null, tint = wellMarkColor(), modifier = Modifier.size(28.dp))
        } else {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
                onSuccess = { state = WellState.LOADED },
                onError = { state = WellState.FAILED }
            )
        }
    }
}

private enum class WellState { LOADING, LOADED, FAILED }

/** A mark drawn on the picture well (the scissors): muted ink on light mode's paper, muted light on the dark well. */
@Composable
fun wellMarkColor(): Color =
    if (LocalShopColors.current.imageWell.isLightWell()) MaterialTheme.colorScheme.onSurfaceVariant else OnShellMuted
