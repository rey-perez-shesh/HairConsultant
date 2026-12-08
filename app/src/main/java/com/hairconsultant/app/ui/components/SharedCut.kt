package com.hairconsultant.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/**
 * Lets a catalog card's picture grow into its haircut's detail page and shrink back into the card.
 * Home provides one around its list ([LocalCutTransition]); where there's none (the chat's cards),
 * pictures are plain and a tap opens the usual dialog.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Stable
class CutTransition(
    val scope: SharedTransitionScope,
    /** The card whose detail is open, so that card's own picture steps aside while it's away. */
    val openKey: String?,
    /** Told which card was tapped, just before the card's own onClick. */
    val onCardOpened: (key: String) -> Unit
)

val LocalCutTransition = compositionLocalOf<CutTransition?> { null }

/**
 * A card's picture, [key]ed so the detail page can take it over. [modifier] gives the slot its size,
 * which stays put while the picture is away, so the row doesn't close up behind the open page.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedCutImage(key: String, modifier: Modifier, content: @Composable (Modifier) -> Unit) {
    val transition = LocalCutTransition.current
    Box(modifier = modifier) {
        if (transition == null) {
            content(Modifier.fillMaxSize())
        } else {
            AnimatedVisibility(visible = transition.openKey != key, enter = fadeIn(), exit = fadeOut()) {
                with(transition.scope) {
                    content(
                        Modifier
                            .fillMaxSize()
                            .sharedElement(rememberSharedContentState(key), animatedVisibilityScope = this@AnimatedVisibility)
                    )
                }
            }
        }
    }
}
