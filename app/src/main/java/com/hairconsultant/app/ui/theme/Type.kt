package com.hairconsultant.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hairconsultant.app.R

/** Shop-sign face, used only for signage roles (brand, screen titles, section heads, stat numerals); callers uppercase the text. */
val SignageFamily = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold)
)

/**
 * Everything that isn't signage: Barlow, the regular-width sister of the sign face, so body text
 * and signs read as one family. Both are under the SIL Open Font License (assets/licenses).
 */
val BodyFamily = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_bold, FontWeight.Bold)
)

private val Base = Typography()

private fun TextStyle.inBody(weight: FontWeight? = null) = copy(fontFamily = BodyFamily, fontWeight = weight ?: fontWeight)

val HairConsultantTypography = Typography(
    // Signage, three fixed steps: 40 (stat numerals), 32 (brand, screen titles), 24 (section heads).
    displaySmall = TextStyle(fontFamily = SignageFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = 0.2.sp),
    headlineMedium = TextStyle(fontFamily = SignageFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = 0.5.sp),
    titleLarge = TextStyle(fontFamily = SignageFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = 0.5.sp),
    // Everything else on the body face.
    displayLarge = Base.displayLarge.inBody(),
    displayMedium = Base.displayMedium.inBody(),
    headlineLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineSmall = Base.headlineSmall.inBody(),
    titleMedium = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = Base.titleSmall.inBody(FontWeight.SemiBold),
    bodyLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    // Barlow is open by itself; Material's default tracking spreads it too wide at small sizes.
    bodySmall = Base.bodySmall.inBody().copy(letterSpacing = 0.15.sp),
    labelLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    labelMedium = Base.labelMedium.inBody(FontWeight.SemiBold).copy(letterSpacing = 0.3.sp),
    labelSmall = Base.labelSmall.inBody(FontWeight.SemiBold).copy(letterSpacing = 0.3.sp)
)
