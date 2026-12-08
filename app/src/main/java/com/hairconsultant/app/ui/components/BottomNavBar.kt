package com.hairconsultant.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.ui.navigation.Screen
import com.hairconsultant.app.ui.navigation.bottomNavItems
import com.hairconsultant.app.ui.theme.LocalShopColors
import com.hairconsultant.app.ui.theme.ShopIcons

/** How far the round Scan button rises above the bar: screens keep their bottom content this much higher. */
val RaisedScanOverhang = 18.dp

/**
 * Home and Upload on the left, Color and Profile on the right, and Face Scan, the app's main
 * action, as a raised round button in the middle. Color opens the Color Studio, which is a screen
 * of its own rather than a tab, like Face Scan.
 *
 * No fixed height: NavigationBar sizes itself and adds the system navigation-bar inset (gesture
 * handle or 3-button bar) below the items, so they're never squeezed on any device. Label text
 * follows the system font size only up to [MAX_LABEL_FONT_SCALE]; past that, five labels can't fit
 * side by side and would all be cut short.
 */
@Composable
fun HairConsultantBottomBar(
    currentRoute: String?,
    onItemSelected: (String) -> Unit,
    onOpenColorStudio: () -> Unit
) {
    val density = LocalDensity.current
    val labelDensity = Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_FONT_SCALE))
    val shop = LocalShopColors.current
    val tab = { screen: Screen -> bottomNavItems.first { it.screen == screen } }
    Box {
        // Dark mode: the navy shell, like the header. Light mode: a white bar under a hairline,
        // like the white header.
        if (!shop.isDark) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.align(Alignment.TopCenter))
        }
        NavigationBar(
            containerColor = if (shop.isDark) shop.shell else MaterialTheme.colorScheme.surface,
            contentColor = if (shop.isDark) shop.onShell else MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            modifier = Modifier.padding(top = if (shop.isDark) 0.dp else 1.dp)
        ) {
            CompositionLocalProvider(LocalDensity provides labelDensity) {
                listOf(tab(Screen.Home), tab(Screen.ImageUpload)).forEach { item ->
                    BarItem(item.label, item.icon, selected = currentRoute == item.screen.route) { onItemSelected(item.screen.route) }
                }
                // The middle slot carries Face Scan's label and its place for TalkBack; the round
                // button drawn over it is the part people see and tap.
                BarItem(label = "Scan", icon = null, selected = false) { onItemSelected(Screen.FaceScan.route) }
                BarItem(label = "Color", icon = ShopIcons.Dye, selected = false, onClick = onOpenColorStudio)
                tab(Screen.Profile).let { item ->
                    BarItem(item.label, item.icon, selected = currentRoute == item.screen.route) { onItemSelected(item.screen.route) }
                }
            }
        }
        ScanButton(
            onClick = { onItemSelected(Screen.FaceScan.route) },
            modifier = Modifier.align(Alignment.TopCenter).offset(y = -RaisedScanOverhang)
        )
    }
}

@Composable
private fun RowScope.BarItem(label: String, icon: ImageVector?, selected: Boolean, onClick: () -> Unit) {
    val shop = LocalShopColors.current
    // Light mode marks the current tab with a pale gold pill behind a navy icon.
    val colors = if (shop.isDark) {
        NavigationBarItemDefaults.colors(
            selectedIconColor = shop.onShell,
            selectedTextColor = shop.onShell,
            indicatorColor = shop.indicator,
            unselectedIconColor = shop.onShellMuted,
            unselectedTextColor = shop.onShellMuted
        )
    } else {
        NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onSurface,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            indicatorColor = shop.accent.copy(alpha = 0.22f),
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            if (icon != null) Icon(icon, contentDescription = null) else Spacer(modifier = Modifier.size(24.dp))
        },
        label = {
            // One line, so a very narrow screen shortens a label instead of wrapping it.
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        colors = colors
    )
}

/**
 * Light on the dark bar (navy on the white one), ringed in the bar's own colour so it looks set
 * into it. Not the primary colour: that's each screen's own main action, and this is on every screen.
 */
@Composable
private fun ScanButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shop = LocalShopColors.current
    val fill = if (shop.isDark) shop.onShell else shop.selectedFill
    val ring = if (shop.isDark) shop.shell else MaterialTheme.colorScheme.surface
    val mark = if (shop.isDark) shop.shell else shop.onSelectedFill
    Box(
        modifier = modifier
            .size(60.dp)
            .shadow(6.dp, CircleShape)
            .background(fill, CircleShape)
            .border(3.dp, ring, CircleShape)
            .clip(CircleShape)
            // The "Scan" slot under it is what TalkBack reads; this would only repeat it.
            .clearAndSetSemantics { }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(ShopIcons.ScanFace, contentDescription = null, tint = mark, modifier = Modifier.size(30.dp))
    }
}

private const val MAX_LABEL_FONT_SCALE = 1.3f
