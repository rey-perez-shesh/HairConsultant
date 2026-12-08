package com.hairconsultant.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.ui.components.FaceFitTiles
import com.hairconsultant.app.ui.components.OverlayIconButton
import com.hairconsultant.app.ui.components.WellImage
import com.hairconsultant.app.ui.facescan.HairstyleArCatalog
import com.hairconsultant.app.ui.theme.ShopSpacing
import com.hairconsultant.app.ui.theme.ShopIcons

/**
 * A catalog cut opened from its card: the card's picture grows into the top of this page
 * ([sharedKey] pairs the two) and shrinks back on close. Covers Home, not the tab bar, like a page
 * inside the tab; Back closes it.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HaircutDetailPage(
    haircut: Haircut,
    sharedKey: String,
    sharedScope: SharedTransitionScope,
    visibilityScope: AnimatedVisibilityScope,
    userFaceShape: FaceShape?,
    onClose: () -> Unit,
    onTryOn: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)
    val canTryOn = HairstyleArCatalog.canTryOn(haircut)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Taps on the page's empty parts stop here instead of reaching the list underneath.
            .pointerInput(Unit) {}
            .semantics { paneTitle = haircut.name }
            .verticalScroll(rememberScrollState())
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(360.dp)) {
            with(sharedScope) {
                WellImage(
                    model = haircut.imageUrl,
                    contentDescription = haircut.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .sharedElement(rememberSharedContentState(sharedKey), animatedVisibilityScope = visibilityScope),
                    contentScale = ContentScale.Crop
                )
            }
            OverlayIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to haircuts",
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(12.dp)
            )
        }
        Column(
            modifier = Modifier.padding(ShopSpacing.ScreenEdge),
            verticalArrangement = Arrangement.spacedBy(ShopSpacing.Tight)
        ) {
            Text(
                text = haircut.name.uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "${haircut.length.displayName} · ${haircut.texture.displayName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FaceFitTiles(suits = haircut.recommendedFaceShapes, userShape = userFaceShape)
                Text(
                    text = fitNote(haircut, userFaceShape),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (haircut.description.isNotBlank()) {
                Text(haircut.description, style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(modifier = Modifier.height(ShopSpacing.Tight))
            if (canTryOn) {
                Button(
                    onClick = onTryOn,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(ShopIcons.ScanFace, contentDescription = null, modifier = Modifier.size(22.dp))
                    Text("Try this hairstyle", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 10.dp))
                }
            } else {
                Text(
                    text = "Live try-on for this cut is coming soon.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // Clear of the raised Scan button on the tab bar.
            Spacer(modifier = Modifier.height(ShopSpacing.Section))
        }
    }
}

private fun fitNote(haircut: Haircut, userFaceShape: FaceShape?): String = when {
    userFaceShape == null -> "Face shapes it suits"
    userFaceShape in haircut.recommendedFaceShapes -> "Suits your ${userFaceShape.displayName.lowercase()} face"
    else -> "Made for other face shapes"
}
