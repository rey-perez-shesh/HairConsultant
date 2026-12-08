package com.hairconsultant.app.ui.intro

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hairconsultant.app.ui.theme.LocalShopColors
import kotlinx.coroutines.launch
import com.hairconsultant.app.ui.theme.shellGrain
import com.hairconsultant.app.ui.theme.ShopIcons

private data class IntroPage(val icon: ImageVector, val title: String, val body: String)

private val pages = listOf(
    IntroPage(
        ShopIcons.ScanFace,
        "Scan your face",
        "A quick scan reads your face shape and your hair, so every cut we pick fits you."
    ),
    IntroPage(
        ShopIcons.Comb,
        "See it on you",
        "Upload a photo and preview a new cut on your own face before you commit."
    ),
    IntroPage(
        ShopIcons.Clipper,
        "Show your barber",
        "Save the look you like and share a barber card with the cut's name and length."
    )
)

/**
 * Three swipeable pages after the first sign-in: what the app does, in the order people use it.
 * Skip is always there. It asks for nothing: the camera permission is asked for on the camera
 * screens, when it's needed.
 */
@Composable
fun IntroScreen(onDone: () -> Unit) {
    val shop = LocalShopColors.current
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val onLastPage = pagerState.currentPage == pages.lastIndex
    // Back steps through the pages first; on the first page it leaves the app as usual.
    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    Column(modifier = Modifier.fillMaxSize().background(shop.shell).shellGrain(shop.shell).padding(bottom = 24.dp)) {
        Box(modifier = Modifier.fillMaxWidth().height(56.dp).padding(end = 8.dp), contentAlignment = Alignment.CenterEnd) {
            if (!onLastPage) {
                TextButton(onClick = onDone, colors = ButtonDefaults.textButtonColors(contentColor = shop.onShellMuted)) {
                    Text("Skip")
                }
            }
        }
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
            PageContent(page = pages[index], number = index + 1)
        }
        PageDots(current = pagerState.currentPage, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 20.dp))
        Button(
            onClick = {
                if (onLastPage) onDone() else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(52.dp),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(containerColor = shop.onShell, contentColor = shop.shell)
        ) {
            Text(if (onLastPage) "Get started" else "Next", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun PageContent(page: IntroPage, number: Int) {
    val shop = LocalShopColors.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // The page's mark: its icon inside rings, like a stamp.
        Box(modifier = Modifier.size(200.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ring = Stroke(width = 1.5.dp.toPx())
                drawCircle(shop.shellLine, radius = size.minDimension / 2 - ring.width, style = ring)
                drawCircle(shop.shellLine, radius = size.minDimension / 2 * 0.78f, style = ring)
                drawCircle(shop.indicator, radius = size.minDimension / 2 * 0.58f)
            }
            Icon(page.icon, contentDescription = null, tint = shop.onShell, modifier = Modifier.size(72.dp))
        }
        Spacer(modifier = Modifier.height(36.dp))
        Text(
            text = "STEP $number OF ${pages.size}",
            style = MaterialTheme.typography.labelMedium,
            color = shop.accent,
            letterSpacing = 1.5.sp
        )
        Text(
            text = page.title.uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            color = shop.onShell,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp).semantics { heading() }
        )
        Text(
            text = page.body,
            style = MaterialTheme.typography.bodyLarge,
            color = shop.onShellMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

/** Which page this is; the current one stretches into a bar. Decorative: each page says "Step n of 3". */
@Composable
private fun PageDots(current: Int, modifier: Modifier = Modifier) {
    val shop = LocalShopColors.current
    Row(modifier = modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        pages.indices.forEach { index ->
            val width by animateDpAsState(if (index == current) 24.dp else 8.dp, label = "dot width")
            val color by animateColorAsState(if (index == current) shop.onShell else shop.shellLine, label = "dot color")
            Box(modifier = Modifier.width(width).height(8.dp).background(color, MaterialTheme.shapes.extraLarge))
        }
    }
}
