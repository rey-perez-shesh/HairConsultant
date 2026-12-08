package com.hairconsultant.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// primary is reserved for each screen's one primary action (navy here, gold in dark mode);
// everything else is neutral.
private val LightColors = lightColorScheme(
    primary = NavyAction,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE3F0),
    onPrimaryContainer = ShellNavy,
    secondary = Color(0xFF3A3A3A),
    onSecondary = Color.White,
    secondaryContainer = SurfaceVariantLight,
    onSecondaryContainer = InkLight,
    tertiary = WarnAmber,
    onTertiary = Color.White,
    background = GroundLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = Color(0xFFF8F7F3),
    surfaceContainer = GroundLight,
    surfaceContainerHigh = Color(0xFFE9EAEE),
    surfaceContainerHighest = SurfaceVariantLight,
    outline = TileLine,
    outlineVariant = TileLine,
    error = ErrorRed
)

private val DarkColors = darkColorScheme(
    primary = GoldDark,
    onPrimary = OnGoldDark,
    primaryContainer = Color(0xFF3D3214),
    onPrimaryContainer = Color(0xFFF3E3B5),
    secondary = Color(0xFFC7C7C7),
    onSecondary = InkLight,
    secondaryContainer = ShellIndicatorDark,
    onSecondaryContainer = Color.White,
    tertiary = WarnAmberDark,
    onTertiary = Color(0xFF2A1A00),
    background = GroundDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = GroundDark,
    surfaceContainerLow = Color(0xFF0E1624),
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceVariantDark,
    surfaceContainerHighest = Color(0xFF233049),
    outline = TileLineDark,
    outlineVariant = TileLineDark,
    error = ErrorRedDark
)

/**
 * The shop colours Material's roles have no slot for: the shell (the screens' headers, navy in dark
 * mode and white in light mode), its indicator, the fit/warn marks, the brass accent, the image well.
 */
@Immutable
data class ShopColors(
    val shell: Color,
    val onShell: Color,
    val onShellMuted: Color,
    val shellLine: Color,
    val indicator: Color,
    val fit: Color,
    val warn: Color,
    /** Brass: what belongs to the user (a filled heart, their stars, their passport). */
    val accent: Color,
    val imageWell: Color,
    /** A chosen chip (Home's filters, sign-up's gender): navy in both modes, even where the header is white. */
    val selectedFill: Color,
    val onSelectedFill: Color,
    /** For the few places that are drawn differently in dark mode, e.g. Home's hair colour tile. */
    val isDark: Boolean
)

// Light mode's header is white with navy writing, so the whole screen is light, not a navy top on a light page.
private val LightShopColors = ShopColors(
    shell = SurfaceLight,
    onShell = ShellNavy,
    onShellMuted = InkMutedLight,
    shellLine = TileLine,
    indicator = SurfaceVariantLight,
    fit = MarkInk,
    warn = WarnAmber,
    accent = Brass,
    imageWell = ImageWell,
    selectedFill = ShellNavy,
    onSelectedFill = OnShell,
    isDark = false
)
private val DarkShopColors = ShopColors(
    shell = ShellNavyDark,
    onShell = OnShell,
    onShellMuted = OnShellMutedDark,
    shellLine = ShellLineDark,
    indicator = ShellIndicatorDark,
    fit = MarkInkDark,
    warn = WarnAmberDark,
    accent = BrassDark,
    imageWell = ImageWellDark,
    selectedFill = ShellNavyDark,
    onSelectedFill = OnShell,
    isDark = true
)

val LocalShopColors = staticCompositionLocalOf { LightShopColors }

/** Tile-like corners: small and square-ish, never pill-round. */
private val ShopShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun HairConsultantTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalShopColors provides if (darkTheme) DarkShopColors else LightShopColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = HairConsultantTypography,
            shapes = ShopShapes,
            content = content
        )
    }
}
