package com.gymhelper.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.gymhelper.app.R

// Fonts from the design system, bundled in res/font (SIL Open Font License, see docs/fonts).
// Glyphs a font lacks (for example Cyrillic in Red Hat Display) fall back to the system font.

val RedHatDisplay = FontFamily(
    Font(R.font.red_hat_display_500, FontWeight.Medium),
    Font(R.font.red_hat_display_600, FontWeight.SemiBold),
    Font(R.font.red_hat_display_700, FontWeight.Bold),
)

val InstrumentSans = FontFamily(
    Font(R.font.instrument_sans_400, FontWeight.Normal),
    Font(R.font.instrument_sans_500, FontWeight.Medium),
    Font(R.font.instrument_sans_600, FontWeight.SemiBold),
    Font(R.font.instrument_sans_700, FontWeight.Bold),
)

val SourceCodePro = FontFamily(
    Font(R.font.source_code_pro_500, FontWeight.Medium),
    Font(R.font.source_code_pro_600, FontWeight.SemiBold),
    Font(R.font.source_code_pro_700, FontWeight.Bold),
)

private fun display(size: Int, line: Int, weight: FontWeight, spacing: Double = 0.0) = TextStyle(
    fontFamily = RedHatDisplay,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

private fun ui(size: Int, line: Int, weight: FontWeight, spacing: Double = 0.0) = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
    fontFeatureSettings = "tnum",
)

val GymTypography = Typography(
    displayLarge = display(40, 48, FontWeight.Bold, -0.5),
    displayMedium = display(32, 38, FontWeight.Bold, -0.25),
    displaySmall = display(28, 34, FontWeight.Bold, -0.2),
    headlineLarge = display(28, 34, FontWeight.Bold, -0.2),
    headlineMedium = display(22, 28, FontWeight.SemiBold),
    headlineSmall = display(20, 26, FontWeight.SemiBold),
    titleLarge = ui(18, 24, FontWeight.SemiBold),
    titleMedium = ui(16, 22, FontWeight.SemiBold),
    titleSmall = ui(14, 20, FontWeight.SemiBold),
    bodyLarge = ui(16, 24, FontWeight.Normal),
    bodyMedium = ui(14, 20, FontWeight.Normal),
    bodySmall = ui(12, 16, FontWeight.Normal),
    labelLarge = ui(14, 20, FontWeight.SemiBold, 0.1),
    labelMedium = ui(12, 16, FontWeight.Medium, 0.2),
    labelSmall = ui(12, 16, FontWeight.Medium, 0.2),
)

/** Monospaced styles for durations, round counts, weights and other numbers. */
@Immutable
data class MonoTypography(
    val timer: TextStyle,
    val large: TextStyle,
    val title: TextStyle,
    val medium: TextStyle,
    val small: TextStyle,
)

private fun mono(size: Int, line: Int, weight: FontWeight = FontWeight.SemiBold) = TextStyle(
    fontFamily = SourceCodePro,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = 0.em,
    fontFeatureSettings = "tnum",
)

val DefaultMonoTypography = MonoTypography(
    timer = mono(48, 56),
    large = mono(40, 48),
    title = mono(18, 24),
    medium = mono(14, 20),
    small = mono(12, 16, FontWeight.Medium),
)

val LocalMonoTypography = staticCompositionLocalOf { DefaultMonoTypography }
