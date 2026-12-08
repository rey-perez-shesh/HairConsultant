package com.hairconsultant.app.ui.theme

import androidx.compose.ui.graphics.Color

// Navy & gold palette, like a classic gentlemen's barber: in dark mode a navy shell for headers and
// bars, in light mode white ones with navy writing; paper grounds, gold for dark mode's primary
// action (navy in light mode), a paler gold ("brass") for what's the user's own (saved hearts,
// their rating, their style passport), and amber only for camera warnings.
/** Navy: light mode's header writing and chosen chips, and the dark panels over photos and the camera. */
val ShellNavy = Color(0xFF0F1B2D)
/** Dark mode's header and bars. */
val ShellNavyDark = Color(0xFF1A2740)
/** Writing on navy (and over photos and the camera), in both modes. */
val OnShell = Color(0xFFF3F1EA)
val OnShellMuted = Color(0xFFA7B0C0)
val OnShellMutedDark = Color(0xFFB4BDCC)
/** Tile outlines drawn on the dark shell, e.g. the face-shape legend in the Home header. */
val ShellLineDark = Color(0xFF3A4C6E)
/** Active nav pill and avatar tile: a step lighter than the dark shell it sits on. */
val ShellIndicatorDark = Color(0xFF2B3B5A)

/**
 * The one primary action per screen in dark mode, with navy text on it; also the barber stripe's
 * bands in both modes, as the stripe always sits on navy.
 */
val GoldDark = Color(0xFFD4AF5A)
val OnGoldDark = ShellNavy
/** Gold text on a light card, e.g. the barber card's "ASK FOR": deep enough to read on white. */
val Gold = Color(0xFF8A651C)
/**
 * The one primary action per screen in light mode: navy, with white text. Gold on paper is either
 * too pale to read as text or too brown as a button, so in light mode gold is only the trim.
 */
val NavyAction = Color(0xFF1F3354)

/** The accent for what belongs to the user: a filled heart, their stars, their passport's frame. */
val Brass = Color(0xFF94701F)
val BrassDark = Color(0xFFE8C887)

/** Filled face-shape fit tiles and reached stage stamps: the strongest ink on the surface. */
val MarkInk = Color(0xFF111A28)
val MarkInkDark = Color(0xFFE9ECF2)

val WarnAmber = Color(0xFFB26A00)
val WarnAmberDark = Color(0xFFF0B54D)

val GroundLight = Color(0xFFF2F0EA)
val GroundDark = Color(0xFF0A101B)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceDark = Color(0xFF121B2B)
val SurfaceVariantLight = Color(0xFFE4E7EE)
val SurfaceVariantDark = Color(0xFF1B2638)
val TileLine = Color(0xFFD5D8DE)
val TileLineDark = Color(0xFF2A3549)

val InkLight = Color(0xFF111A28)
val InkDark = Color(0xFFE9ECF2)
val InkMutedLight = Color(0xFF545E6E)
val InkMutedDark = Color(0xFFA3ACBB)

/**
 * Background behind haircut cutouts: in dark mode a dark "mirror" well lit by [WellSpotlight]; in
 * light mode paper, lit toward white, so the black hair stands out instead of a dark box per card.
 */
val ImageWell = Color(0xFFE8E6DF)
val ImageWellDark = Color(0xFF070C15)

/** The light the mirror well's spotlight blends toward, like a lamp over the barber's chair. */
val WellSpotlight = Color(0xFFF4EEDC)

/** Camera screens stay dark in both themes; overlays sit on this translucent navy-black. */
val CameraScrim = Color(0xE00A101B)

val ErrorRed = Color(0xFFB3261E)
val ErrorRedDark = Color(0xFFF2B8B5)
