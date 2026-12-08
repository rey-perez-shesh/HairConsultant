package com.hairconsultant.app.ui.home

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hairconsultant.app.ui.chatbot.BarberChat
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.Gender
import com.hairconsultant.app.domain.model.HairLength
import com.hairconsultant.app.domain.model.HairTexture
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.ui.components.ChatFab
import com.hairconsultant.app.ui.components.ClusterRow
import com.hairconsultant.app.ui.components.CutTransition
import com.hairconsultant.app.ui.components.FaceFitTiles
import com.hairconsultant.app.ui.components.FilterDropdown
import com.hairconsultant.app.ui.components.HaircutDetailDialog
import com.hairconsultant.app.ui.components.LocalCutTransition
import com.hairconsultant.app.ui.components.ShopCard
import com.hairconsultant.app.ui.components.SkeletonClusterRow
import com.hairconsultant.app.ui.components.StatusBarScrim
import com.hairconsultant.app.ui.deepar.DeepArCurtainsActivity
import com.hairconsultant.app.ui.facescan.HairstyleArCatalog
import com.hairconsultant.app.ui.haircolor.HairShades
import com.hairconsultant.app.ui.theme.HairConsultantTheme
import com.hairconsultant.app.ui.theme.LocalShopColors
import com.hairconsultant.app.ui.theme.ShopSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import com.hairconsultant.app.ui.theme.shellGrain
import com.hairconsultant.app.ui.theme.ShopIcons
import com.hairconsultant.app.ui.components.BarberPoleStripe
import com.hairconsultant.app.ui.components.POLE_HEIGHT
import androidx.compose.foundation.layout.Spacer

/**
 * [scrollToTop] fires when the Home tab is tapped while already on Home: back to the top, or out
 * of an open haircut page first.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenColorStudio: () -> Unit,
    scrollToTop: Flow<Unit> = emptyFlow()
) {
    val uiState by viewModel.uiState.collectAsState()
    val chatState by viewModel.chatState.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    // Which card opened the selected cut, so its picture can grow into the page. Null when the
    // cut came from the chat, which has no card here: that one opens as a dialog over the chat.
    var openedFrom by rememberSaveable { mutableStateOf<String?>(null) }
    val openCut = uiState.selectedHaircut?.let { haircut -> openedFrom?.let { OpenCut(haircut, it) } }

    LaunchedEffect(scrollToTop) {
        scrollToTop.collect {
            if (viewModel.uiState.value.selectedHaircut != null) viewModel.dismissHaircutDetail()
            else listState.animateScrollToItem(0)
        }
    }

    // While the chat covers Home, Home is out of reach for TalkBack too.
    SharedTransitionLayout(modifier = Modifier.fillMaxSize().then(if (chatState.isOpen) Modifier.clearAndSetSemantics { } else Modifier)) {
        val cutTransition = remember(openCut?.key) {
            CutTransition(scope = this, openKey = openCut?.key, onCardOpened = { openedFrom = it })
        }
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalCutTransition provides cutTransition) {
                LazyColumn(
                    state = listState,
                    // While a cut's page covers the list, the list is out of reach for TalkBack too.
                    modifier = Modifier.fillMaxSize().then(if (openCut != null) Modifier.clearAndSetSemantics { } else Modifier),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(ShopSpacing.Section)
                ) {
                    item {
                        HomeHeader(userFaceShape = uiState.userFaceShape)
                    }
                    item { HairColorTile(onClick = onOpenColorStudio) }
                    item {
                        CatalogFilterRow(
                            uiState = uiState,
                            onGenderSelected = viewModel::setGenderFilter,
                            onFaceShapeSelected = viewModel::setFaceShapeFilter,
                            onHairLengthSelected = viewModel::setHairLengthFilter,
                            onHairTextureSelected = viewModel::setHairTextureFilter
                        )
                    }
                    if (uiState.isLoading && uiState.allClusters.isEmpty()) {
                        items(3) { SkeletonClusterRow() }
                    } else if (uiState.clusters.isEmpty()) {
                        item { NoMatchCard(onShowAll = viewModel::clearFilters) }
                    }
                    items(uiState.clusters, key = { it.length.name + it.texture.name }) { cluster ->
                        ClusterRow(
                            cluster = cluster,
                            onHaircutClick = viewModel::onHaircutSelected,
                            userFaceShape = uiState.userFaceShape
                        )
                    }
                }
            }

            StatusBarScrim()
            ChatFab(
                onClick = { viewModel.chatBot.setOpen(true) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )

            AnimatedContent(
                targetState = openCut,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
                label = "cut page"
            ) { target ->
                if (target != null) {
                    HaircutDetailPage(
                        haircut = target.haircut,
                        sharedKey = target.key,
                        sharedScope = this@SharedTransitionLayout,
                        visibilityScope = this@AnimatedContent,
                        userFaceShape = uiState.userFaceShape,
                        onClose = viewModel::dismissHaircutDetail,
                        onTryOn = { viewModel.onTryOnClicked(target.haircut) }
                    )
                }
            }
        }
    }

    BarberChat(
        state = chatState,
        onDismiss = { viewModel.chatBot.setOpen(false) },
        onInputChange = viewModel.chatBot::updateInput,
        onSend = { scope.launch { viewModel.chatBot.sendCurrentInput() } },
        onQuickReplySelected = { reply -> scope.launch { viewModel.chatBot.selectQuickReply(reply) } },
        onOpenHaircut = { haircut ->
            openedFrom = null
            viewModel.onHaircutSelected(haircut)
        },
        // Home's try-on is the live camera filter, which not every cut has.
        onTryOn = viewModel::onTryOnClicked,
        faceShape = uiState.userFaceShape,
        canTryOn = HairstyleArCatalog::canTryOn
    )

    if (openCut == null) {
        uiState.selectedHaircut?.let { haircut ->
            HaircutDetailDialog(
                haircut = haircut,
                onDismiss = viewModel::dismissHaircutDetail,
                onTryOn = { viewModel.onTryOnClicked(haircut) }
            )
        }
    }

    uiState.cameraTryOnHaircut?.let { haircut ->
        if (HairstyleArCatalog.shouldUseDeepAr(haircut)) {
            // DeepAR needs a real Activity + SurfaceView — Compose Dialog breaks init.
            LaunchedEffect(haircut.id) {
                val effect = HairstyleArCatalog.resolveDeepArEffect(context, haircut)
                if (effect != null) {
                    context.startActivity(
                        DeepArCurtainsActivity.intent(context, effect, haircut.name, haircut.id)
                    )
                } else {
                    Toast.makeText(context, "Couldn't download this try-on — check your connection", Toast.LENGTH_SHORT).show()
                }
                viewModel.closeCameraTryOn()
            }
        } else {
            Dialog(
                onDismissRequest = viewModel::closeCameraTryOn,
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                // Camera screens stay dark in both modes, so their gold controls show over the feed.
                HairConsultantTheme(darkTheme = true) {
                    CameraTryOnScreen(haircut = haircut, onClose = viewModel::closeCameraTryOn)
                }
            }
        }
    }
}

/** A cut whose page is open, and the card ([key]) it grew out of. */
private data class OpenCut(val haircut: Haircut, val key: String)

/**
 * The shop-front header (navy): signage and the tagline, then the legend for the cards' fit tiles,
 * or after a scan the user's face shape and the tile to look for on the cards.
 */
@Composable
private fun HomeHeader(userFaceShape: FaceShape?) {
    val shop = LocalShopColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(shop.shell)
            .shellGrain(shop.shell)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = ShopSpacing.ScreenEdge)) {
            Text(
                text = "HAIRCONSULTANT",
                style = MaterialTheme.typography.headlineMedium,
                color = shop.onShell,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Find your next haircut",
                style = MaterialTheme.typography.bodyMedium,
                color = shop.onShellMuted
            )
        }
        Row(
            modifier = Modifier.padding(start = ShopSpacing.ScreenEdge, end = ShopSpacing.ScreenEdge, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = userFaceShape?.let { "Your face shape: ${it.displayName}" } ?: "Tiles show the face shapes each cut suits",
                style = MaterialTheme.typography.bodySmall,
                color = shop.onShell,
                modifier = Modifier.weight(1f, fill = false)
            )
            FaceFitTiles(suits = listOfNotNull(userFaceShape), userShape = userFaceShape, onShell = true)
        }
        Spacer(modifier = Modifier.height(18.dp))
        BarberPoleStripe(modifier = Modifier.fillMaxWidth().height(POLE_HEIGHT))
    }
}

/** When the filters leave nothing: say so, and one tap back to every cut. */
@Composable
private fun NoMatchCard(onShowAll: () -> Unit) {
    ShopCard(modifier = Modifier.fillMaxWidth().padding(horizontal = ShopSpacing.ScreenEdge)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ShopSpacing.Tight)
        ) {
            Icon(ShopIcons.Comb, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
            Text("No cuts match these filters", style = MaterialTheme.typography.titleMedium)
            Text(
                "Try fewer filters, or see the whole catalog.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onShowAll,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
            ) {
                Text("Show all cuts")
            }
        }
    }
}

/**
 * The way into the Color Studio, which has no tab of its own: a plate in the shell's color with a
 * few of the shades on it. Never gold; that stays on the chat button.
 */
@Composable
private fun HairColorTile(onClick: () -> Unit) {
    val shop = LocalShopColors.current
    // Dark mode: a lighter navy panel on the dark page. Light mode: a white card with a thin
    // border, as a navy block would sit heavily in the middle of the light page.
    val dark = shop.isDark
    val title = if (dark) shop.onShell else MaterialTheme.colorScheme.onSurface
    val muted = if (dark) shop.onShellMuted else MaterialTheme.colorScheme.onSurfaceVariant
    val swatchLine = if (dark) shop.shellLine else MaterialTheme.colorScheme.outline
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (dark) shop.shell else MaterialTheme.colorScheme.surface,
        border = if (dark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = if (dark) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("TRY A HAIR COLOR", style = MaterialTheme.typography.titleLarge, color = title)
                Text(
                    "See a new shade on your own hair",
                    style = MaterialTheme.typography.bodySmall,
                    color = muted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TILE_SHADE_IDS.mapNotNull(HairShades::byId).forEach { shade ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(Color(shade.argb), MaterialTheme.shapes.extraSmall)
                            .border(1.dp, swatchLine, MaterialTheme.shapes.extraSmall)
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = muted
            )
        }
    }
}

private val TILE_SHADE_IDS = listOf("copper", "golden_blonde", "rose", "blue")

/**
 * Home defaults to the signed-in user's gender (masculine/unisex or feminine/unisex styles); these
 * four filter chips let them look past that default at any other gender, face shape, hair type, or
 * hair length in the catalog.
 */
@Composable
private fun CatalogFilterRow(
    uiState: HomeUiState,
    onGenderSelected: (Gender?) -> Unit,
    onFaceShapeSelected: (FaceShape?) -> Unit,
    onHairLengthSelected: (HairLength?) -> Unit,
    onHairTextureSelected: (HairTexture?) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterDropdown(
            label = "Gender",
            selected = uiState.genderFilter,
            options = listOf(Gender.MALE, Gender.FEMALE),
            optionLabel = { genderFilterLabel(it) },
            onSelected = onGenderSelected
        )
        FilterDropdown(
            label = "Face shape",
            selected = uiState.faceShapeFilter,
            options = FaceShape.entries,
            optionLabel = { it.displayName },
            onSelected = onFaceShapeSelected
        )
        FilterDropdown(
            label = "Hair type",
            selected = uiState.hairTextureFilter,
            options = HairTexture.entries,
            optionLabel = { it.displayName },
            onSelected = onHairTextureSelected
        )
        FilterDropdown(
            label = "Length",
            selected = uiState.hairLengthFilter,
            options = HairLength.entries - HairLength.BALD,
            optionLabel = { it.displayName },
            onSelected = onHairLengthSelected
        )
    }
}

/** A signed-in "Non-binary"/"Prefer not to say" user has no dedicated dropdown entry, so their default shows as "All". */
private fun genderFilterLabel(gender: Gender): String = when (gender) {
    Gender.NON_BINARY, Gender.PREFER_NOT_TO_SAY -> "All"
    else -> gender.displayName
}
