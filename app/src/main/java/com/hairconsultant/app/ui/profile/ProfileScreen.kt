package com.hairconsultant.app.ui.profile

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.sp
import com.hairconsultant.app.ui.components.RaisedScanOverhang
import com.hairconsultant.app.ui.components.SectionHeader
import com.hairconsultant.app.ui.components.ShopCard
import com.hairconsultant.app.ui.components.SkeletonBox
import com.hairconsultant.app.ui.components.wellMarkColor
import com.hairconsultant.app.ui.components.WellImage
import com.hairconsultant.app.ui.components.buzzConfirm
import com.hairconsultant.app.ui.theme.ShopSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.hairconsultant.app.domain.model.Consultation
import com.hairconsultant.app.domain.model.ConsultationSource
import com.hairconsultant.app.domain.model.HairLength
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.domain.model.ScanResult
import com.hairconsultant.app.domain.model.User
import com.hairconsultant.app.domain.model.arFilterFavoriteId
import com.hairconsultant.app.domain.model.colorLookShadeId
import com.hairconsultant.app.domain.model.isArFilter
import com.hairconsultant.app.ui.components.BarberCardDialog
import com.hairconsultant.app.ui.components.FaceFitTiles
import com.hairconsultant.app.ui.components.OverlayIconButton
import com.hairconsultant.app.ui.components.StageProgress
import com.hairconsultant.app.ui.components.StarRatingBar
import com.hairconsultant.app.ui.components.StatusBarScrim
import com.hairconsultant.app.ui.deepar.DeepArCurtainsTestScreen
import com.hairconsultant.app.ui.facescan.HairstyleArCatalog
import com.hairconsultant.app.ui.haircolor.HairShades
import com.hairconsultant.app.ui.theme.LocalShopColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.hairconsultant.app.ui.theme.shellGrain
import com.hairconsultant.app.ui.theme.mirrorWell
import com.hairconsultant.app.ui.theme.ShopIcons

/**
 * [onScanFace], [onUploadPhoto] and [onBrowseCuts] are the empty tabs' ways out. [scrollToTop]
 * fires when the Profile tab is tapped while already on Profile.
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onLoggedOut: () -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onScanFace: () -> Unit,
    onUploadPhoto: () -> Unit,
    onBrowseCuts: () -> Unit,
    scrollToTop: Flow<Unit> = emptyFlow()
) {
    val uiState by viewModel.uiState.collectAsState()
    var openLook by remember { mutableStateOf<Consultation?>(null) }
    var tryOnFilter by remember { mutableStateOf<Haircut?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(scrollToTop) { scrollToTop.collect { listState.animateScrollToItem(0) } }
    // A filter whose style or AR file the dashboard has since removed can't be tried on, so it isn't shown.
    val filters = uiState.favorites.mapNotNull { favorite ->
        favorite.selectedHaircut?.takeIf { favorite.isArFilter && HairstyleArCatalog.shouldUseDeepAr(it) }?.let { favorite to it }
    }
    val looks = uiState.favorites.filterNot { it.isArFilter }
    // Newest first in both lists; a saved look still carries its session's scan once History is cleared.
    val latestScan = (uiState.history.firstOrNull() ?: looks.firstOrNull())?.scanResult
    val passport = remember(uiState.history) { stylePassport(uiState.history) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            // Shrinks above the keyboard, so the feedback box can scroll into view while typing.
            modifier = Modifier.fillMaxSize().imePadding(),
            // Clear of the raised Scan button on the tab bar.
            contentPadding = PaddingValues(bottom = ShopSpacing.Section + RaisedScanOverhang),
            verticalArrangement = Arrangement.spacedBy(ShopSpacing.Item)
        ) {
            item {
                ProfileHeader(
                    user = uiState.user,
                    scan = latestScan,
                    passport = passport,
                    historyCount = uiState.history.size,
                    favoritesCount = filters.size + looks.size,
                    selectedTab = uiState.selectedTab,
                    onTabSelected = viewModel::onTabSelected,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onClearHistory = viewModel::clearHistory,
                    onClearFavorites = viewModel::clearFavorites,
                    onLogout = {
                        viewModel.logout()
                        onLoggedOut()
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            val isHistory = uiState.selectedTab == ProfileTab.HISTORY
            if (if (isHistory) uiState.history.isEmpty() else filters.isEmpty() && looks.isEmpty()) {
                item {
                    EmptyHistoryCard(
                        selectedTab = uiState.selectedTab,
                        onScanFace = onScanFace,
                        onUploadPhoto = onUploadPhoto,
                        onBrowseCuts = onBrowseCuts
                    )
                }
            } else if (isHistory) {
                val savedFilterIds = uiState.favorites.filter { it.isArFilter }.map { it.id }.toSet()
                items(uiState.history, key = { it.id }) { consultation ->
                    // A try-on session's heart is its style's filter (see toggleHistoryFavorite), so it shows that.
                    val filterSaved = consultation.arTryOnHaircut
                        ?.let { arFilterFavoriteId(consultation.userId, it.id) in savedFilterIds }
                    ConsultationRow(
                        consultation = consultation,
                        isFavorite = filterSaved ?: consultation.isFavorite,
                        onToggleFavorite = { viewModel.toggleHistoryFavorite(consultation, filterSaved == true) },
                        onOpenPreview = consultation.resultImageUrl?.let { { openLook = consultation } }
                    )
                }
            } else {
                if (filters.isNotEmpty()) {
                    item(key = "filters") {
                        SectionHead("Try-on filters", filters.size)
                        LazyRow(
                            modifier = Modifier.padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            // Room above and below for the tiles' soft shadow, which the row would otherwise clip.
                            contentPadding = PaddingValues(horizontal = ShopSpacing.ScreenEdge, vertical = 4.dp)
                        ) {
                            items(filters, key = { it.first.id }) { (favorite, haircut) ->
                                FilterTile(
                                    haircut = haircut,
                                    onTryOn = { tryOnFilter = haircut },
                                    onRemove = { viewModel.toggleFavorite(favorite) }
                                )
                            }
                        }
                    }
                    // The grid only needs naming once it shares the tab with the shelf.
                    if (looks.isNotEmpty()) {
                        item(key = "looks-head") { SectionHead("Saved looks", looks.size, modifier = Modifier.padding(top = 10.dp)) }
                    }
                }
                // Two to a row, so looks sit side by side for comparing.
                items(looks.chunked(2), key = { row -> row.first().id }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { look ->
                            FavoriteLookCard(
                                consultation = look,
                                onOpen = { openLook = look },
                                onRemove = { viewModel.toggleFavorite(look) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                FeedbackCard(
                    rating = uiState.rating,
                    comment = uiState.feedbackComment,
                    submitted = uiState.feedbackSubmitted,
                    onRatingChanged = viewModel::onRatingChanged,
                    onCommentChanged = viewModel::onFeedbackCommentChanged,
                    onSubmit = viewModel::submitFeedback
                )
            }
        }
        StatusBarScrim()
    }

    openLook?.let { look -> LookDialog(consultation = look, onDismiss = { openLook = null }) }
    // Downloads the effect if needed and opens the live try-on, the same way Home does.
    tryOnFilter?.let { haircut -> DeepArCurtainsTestScreen(haircut = haircut, onClose = { tryOnFilter = null }) }
}

/** Names a group inside the Favorites tab, with how many it holds, like the catalog's section heads on Home. */
@Composable
private fun SectionHead(title: String, count: Int, modifier: Modifier = Modifier) {
    SectionHeader(title = title, detail = count.toString(), modifier = modifier)
}

/** A favorited AR filter: tap the tile to put it back on your face, the heart to drop it. */
@Composable
private fun FilterTile(haircut: Haircut, onTryOn: () -> Unit, onRemove: () -> Unit) {
    ShopCard(onClick = onTryOn, modifier = Modifier.width(124.dp)) {
        Box {
            WellImage(
                model = haircut.imageUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                contentScale = ContentScale.Crop
            )
            // On the dark well in both themes, so the camera screens' overlay button, not the ink heart.
            OverlayIconButton(
                icon = Icons.Filled.Favorite,
                contentDescription = "Remove ${haircut.name} from favorites",
                onClick = onRemove,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
        Text(
            text = haircut.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

/**
 * The shop-front header (black, grey in dark mode) as the shop's card on this client: who they are,
 * the face shape and hair their latest scan measured, the overflow menu, and the History /
 * Favorites tabs carrying their counts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileHeader(
    user: User?,
    scan: ScanResult?,
    passport: StylePassport,
    historyCount: Int,
    favoritesCount: Int,
    selectedTab: ProfileTab,
    onTabSelected: (ProfileTab) -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onClearHistory: () -> Unit,
    onClearFavorites: () -> Unit,
    onLogout: () -> Unit
) {
    val shop = LocalShopColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(shop.shell)
            .shellGrain(shop.shell)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(56.dp).background(shop.indicator, MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials(user),
                    style = MaterialTheme.typography.headlineMedium,
                    color = shop.onShell
                )
            }
            Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    text = (user?.username?.ifBlank { null } ?: "Your account").uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = shop.onShell,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = headerSubtitle(user),
                    style = MaterialTheme.typography.bodySmall,
                    color = shop.onShellMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Shows the mode a tap switches to, like the moon/sun toggles in popular apps.
            IconButton(onClick = onToggleTheme) {
                Crossfade(targetState = isDarkTheme, label = "theme icon") { dark ->
                    Icon(
                        imageVector = if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = if (dark) "Switch to light mode" else "Switch to dark mode",
                        tint = shop.onShell
                    )
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Settings", tint = shop.onShell)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Clear history") },
                        leadingIcon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                        onClick = { onClearHistory(); menuExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete saved favorites") },
                        leadingIcon = { Icon(Icons.Filled.FavoriteBorder, contentDescription = null) },
                        onClick = { onClearFavorites(); menuExpanded = false }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                        text = { Text("Log out", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = {
                            menuExpanded = false
                            onLogout()
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scan?.let { "${it.faceShape.displayName} face".uppercase() } ?: "NO SCAN YET",
                    style = MaterialTheme.typography.headlineMedium,
                    color = shop.onShell
                )
                Text(
                    text = scan?.let { if (it.hairLength == HairLength.BALD) hairSummary(it) else "${hairSummary(it)} hair" }
                        ?: "Scan your face to see which cuts suit you",
                    style = MaterialTheme.typography.bodySmall,
                    color = shop.onShellMuted
                )
            }
            // The same tiles as every haircut card, so the user learns which one to look for. The line beside them already says the shape.
            FaceFitTiles(
                suits = listOfNotNull(scan?.faceShape),
                userShape = scan?.faceShape,
                modifier = Modifier.clearAndSetSemantics { },
                onShell = true,
                large = true
            )
        }

        PassportStats(
            passport = passport,
            modifier = Modifier.padding(start = ShopSpacing.ScreenEdge, end = ShopSpacing.ScreenEdge, bottom = 14.dp)
        )

        val tabs = listOf(
            Triple(ProfileTab.HISTORY, "History", historyCount),
            Triple(ProfileTab.FAVORITES, "Favorites", favoritesCount)
        )
        val selectedIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
        // Dark mode: part of the navy header. Light mode: white like the header, with a gold
        // underline and a hairline under them, so the tabs lead into the list below.
        val dark = shop.isDark
        val selectedColor = if (dark) shop.onShell else MaterialTheme.colorScheme.onSurface
        val unselectedColor = if (dark) shop.onShellMuted else MaterialTheme.colorScheme.onSurfaceVariant
        PrimaryTabRow(
            selectedTabIndex = selectedIndex,
            containerColor = if (dark) shop.shell else MaterialTheme.colorScheme.surface,
            contentColor = selectedColor,
            indicator = {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(selectedIndex, matchContentSize = false),
                    height = 3.dp,
                    color = if (dark) shop.onShell else shop.accent
                )
            },
            divider = { if (!dark) HorizontalDivider(color = MaterialTheme.colorScheme.outline) }
        ) {
            tabs.forEachIndexed { index, (tab, label, count) ->
                Tab(
                    selected = index == selectedIndex,
                    onClick = { onTabSelected(tab) },
                    text = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(label, style = MaterialTheme.typography.labelLarge)
                            Text(count.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    },
                    selectedContentColor = selectedColor,
                    unselectedContentColor = unselectedColor
                )
            }
        }
    }
}

/**
 * The style passport's stamp row, under the face shape: previews made, different cuts tried, and
 * the cut picked most. Framed and labelled in brass, the colour of what's the user's own.
 */
@Composable
private fun PassportStats(passport: StylePassport, modifier: Modifier = Modifier) {
    val shop = LocalShopColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .border(1.dp, shop.accent.copy(alpha = 0.6f), MaterialTheme.shapes.medium)
    ) {
        PassportCell(value = passport.previews.toString(), label = "Previews", modifier = Modifier.weight(1f))
        VerticalDivider(color = shop.accent.copy(alpha = 0.35f))
        PassportCell(value = passport.cutsTried.toString(), label = "Cuts tried", modifier = Modifier.weight(1f))
        VerticalDivider(color = shop.accent.copy(alpha = 0.35f))
        PassportCell(
            value = passport.topCut ?: "None yet",
            label = "Most tried",
            isName = true,
            modifier = Modifier.weight(1.7f)
        )
    }
}

@Composable
private fun PassportCell(value: String, label: String, modifier: Modifier = Modifier, isName: Boolean = false) {
    val shop = LocalShopColors.current
    Column(
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clearAndSetSemantics { contentDescription = "$label: $value" },
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = value,
            style = if (isName) MaterialTheme.typography.titleMedium else MaterialTheme.typography.displaySmall,
            color = shop.onShell,
            maxLines = if (isName) 2 else 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = shop.accent,
            letterSpacing = 1.sp,
            maxLines = 1
        )
    }
}

private fun initials(user: User?): String {
    val name = user?.username?.trim().orEmpty()
    val parts = name.split(" ").filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}"
        parts.size == 1 -> parts[0].first().toString()
        else -> user?.email?.firstOrNull()?.toString() ?: "?"
    }.uppercase()
}

private fun headerSubtitle(user: User?): String =
    user?.createdAtEpochMillis?.takeIf { it > 0 }?.let { "Since ${formatJoinDate(it)}" } ?: user?.email.orEmpty()

/** "Short, straight", or just "Bald": hair as a scan measured it. */
private fun hairSummary(scan: ScanResult): String =
    if (scan.hairLength == HairLength.BALD) scan.hairLength.displayName
    else "${scan.hairLength.displayName}, ${scan.hairTexture.displayName.lowercase()}"

private fun formatJoinDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM yyyy"))

private fun formatConsultationDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM d"))

/** An empty tab says what goes there and offers the way to get some, instead of a dead end. */
@Composable
private fun EmptyHistoryCard(
    selectedTab: ProfileTab,
    onScanFace: () -> Unit,
    onUploadPhoto: () -> Unit,
    onBrowseCuts: () -> Unit
) {
    val isHistory = selectedTab == ProfileTab.HISTORY
    ShopCard(modifier = Modifier.fillMaxWidth().padding(horizontal = ShopSpacing.ScreenEdge)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ShopSpacing.Tight)
        ) {
            Icon(
                imageVector = if (isHistory) ShopIcons.ScanFace else Icons.Filled.FavoriteBorder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (isHistory) "No consultations yet" else "No favorites yet",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (isHistory) {
                    "Scan your face or upload a photo to get cuts picked for you."
                } else {
                    "Tap the heart in an AR try-on, Save look on a preview in Upload, or the heart on a consultation."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            // Ink, not gold: Profile's gold is Submit feedback.
            OutlinedButton(
                onClick = if (isHistory) onScanFace else onBrowseCuts,
                modifier = Modifier.padding(top = 4.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
            ) {
                Text(if (isHistory) "Scan your face" else "Browse cuts")
            }
            if (isHistory) {
                TextButton(
                    onClick = onUploadPhoto,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Text("or upload a photo")
                }
            }
        }
    }
}

/**
 * A past consultation, marked with how far it got: scanned, a cut picked, a preview generated.
 * With a preview, tapping the row opens it large ([onOpenPreview]; null when there's none).
 */
@Composable
private fun ConsultationRow(
    consultation: Consultation,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenPreview: (() -> Unit)?
) {
    val shop = LocalShopColors.current
    val view = LocalView.current
    ShopCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = ShopSpacing.ScreenEdge),
        onClick = onOpenPreview,
        onClickLabel = "View preview"
    ) {
        Row(modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            // The user's own face first: their generated preview, else the style's picture, else their photo.
            FirstLoadingImage(
                images = consultation.lookImages(),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.small)
            )
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        consultation.selectedHaircut?.name ?: "${consultation.scanResult.faceShape.displayName} scan",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (consultation.createdAtEpochMillis > 0) {
                        Text(
                            formatConsultationDate(consultation.createdAtEpochMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
                Text(
                    text = consultationDetail(consultation),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StageProgress(
                    picked = consultation.selectedHaircut != null,
                    previewed = consultation.resultImageUrl != null,
                    viewable = onOpenPreview != null,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            IconButton(
                onClick = {
                    if (!isFavorite) view.buzzConfirm()
                    onToggleFavorite()
                }
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    // The fit mark, not gold: gold stays on the screen's one primary action.
                    tint = if (isFavorite) shop.accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** What a favorite shows: the user's own generated preview when there is one, else the style, else their photo. */
private fun Consultation.lookImage(): String? = resultImageUrl ?: selectedHaircut?.imageUrl ?: sourceImageUrl

/** [lookImage] and the pictures to fall back on, in order, for [FirstLoadingImage]. */
private fun Consultation.lookImages(): List<String> =
    listOfNotNull(resultImageUrl, selectedHaircut?.imageUrl, sourceImageUrl).filter { it.isNotBlank() }.distinct()

/**
 * The first of [images] that loads, tried in order: a preview whose cache file Android has cleared,
 * or a picture Storage won't serve, falls through to the next. Scissors only when none loads, so
 * they never show through a hair cutout's transparent background.
 */
@Composable
private fun FirstLoadingImage(
    images: List<String>,
    contentScale: ContentScale,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    var index by remember(images) { mutableIntStateOf(0) }
    var loaded by remember(images) { mutableStateOf(false) }
    Box(modifier = modifier.mirrorWell(LocalShopColors.current.imageWell), contentAlignment = Alignment.Center) {
        val image = images.getOrNull(index)
        if (image == null) {
            Icon(ShopIcons.Scissors, contentDescription = null, tint = wellMarkColor(), modifier = Modifier.size(28.dp))
        } else {
            if (!loaded) SkeletonBox(modifier = Modifier.matchParentSize(), shape = RectangleShape, onWell = true)
            AsyncImage(
                model = image,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
                onSuccess = { loaded = true },
                onError = { index++ }
            )
        }
    }
}

private fun Consultation.lookTitle(): String = selectedHaircut?.name
    ?: HairShades.byId(colorLookShadeId)?.let { "${it.name} hair color" }
    ?: "${scanResult.faceShape.displayName} scan"

/** One favorite in the comparison grid: the whole picture, never cropped, since the hair is the point. */
@Composable
private fun FavoriteLookCard(
    consultation: Consultation,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shop = LocalShopColors.current
    ShopCard(onClick = onOpen, modifier = modifier) {
        FirstLoadingImage(
            images = consultation.lookImages(),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().aspectRatio(LOOK_ASPECT_RATIO)
        )
        Row(modifier = Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    consultation.lookTitle(),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (consultation.createdAtEpochMillis > 0) {
                    Text(
                        formatConsultationDate(consultation.createdAtEpochMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = "Remove ${consultation.lookTitle()} from favorites",
                    tint = shop.accent
                )
            }
        }
    }
}

/** A favorite, or a History row's preview, opened large for a closer look than the list gives. */
@Composable
private fun LookDialog(consultation: Consultation, onDismiss: () -> Unit) {
    var barberCardOpen by remember { mutableStateOf(false) }
    val haircut = consultation.selectedHaircut
    if (barberCardOpen && haircut != null) {
        BarberCardDialog(
            haircut = haircut,
            faceShape = consultation.scanResult.faceShape,
            image = consultation.lookImage(),
            onDismiss = { barberCardOpen = false }
        )
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            FirstLoadingImage(
                images = consultation.lookImages(),
                contentScale = ContentScale.Fit,
                contentDescription = "${consultation.lookTitle()} preview",
                modifier = Modifier.fillMaxWidth().aspectRatio(LOOK_ASPECT_RATIO)
            )
            Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 4.dp)) {
                Text(
                    consultation.lookTitle(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    consultationDetail(consultation),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Below the title rather than beside it, so both buttons fit with large system text.
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (haircut != null) {
                        TextButton(onClick = { barberCardOpen = true }) {
                            Icon(ShopIcons.Clipper, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Barber card", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}

/** Portrait, close to the shape of the photos people upload; generated previews can also be square. */
private const val LOOK_ASPECT_RATIO = 4f / 5f

private fun consultationDetail(consultation: Consultation): String {
    val source = when (consultation.source) {
        ConsultationSource.FACE_SCAN -> "Face Scan"
        ConsultationSource.IMAGE_UPLOAD -> "Upload"
    }
    val scan = consultation.scanResult
    return "$source · ${scan.faceShape.displayName} face · ${hairSummary(scan)}"
}

@Composable
private fun FeedbackCard(
    rating: Int,
    comment: String,
    submitted: Boolean,
    onRatingChanged: (Int) -> Unit,
    onCommentChanged: (String) -> Unit,
    onSubmit: () -> Unit
) {
    ShopCard(modifier = Modifier.fillMaxWidth().padding(horizontal = ShopSpacing.ScreenEdge, vertical = 6.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text("How satisfied are you?", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            StarRatingBar(rating = rating, onRatingChanged = onRatingChanged)
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = comment,
                onValueChange = onCommentChanged,
                modifier = Modifier.fillMaxWidth().height(110.dp),
                placeholder = { Text("What worked well? What could be better?") },
                shape = MaterialTheme.shapes.medium
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onSubmit,
                enabled = rating > 0,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Submit feedback")
            }
            if (submitted) {
                Text(
                    "Thanks for your feedback!",
                    color = LocalShopColors.current.fit,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
