package com.gymhelper.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Colors from the Stitch design system "Gym Helper — Material 3 Athletic Dark" (docs/design/DESIGN.md).

private val LightColors = lightColorScheme(
    primary = Color(0xFF006E2F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF22C55E),
    onPrimaryContainer = Color(0xFF004B1E),
    secondary = Color(0xFF2F6A3C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFAFEFB4),
    onSecondaryContainer = Color(0xFF346E40),
    tertiary = Color(0xFF9E4036),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFF8B7C),
    onTertiaryContainer = Color(0xFF76231B),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF3FCEF),
    onBackground = Color(0xFF161D16),
    surface = Color(0xFFF3FCEF),
    onSurface = Color(0xFF161D16),
    surfaceVariant = Color(0xFFD7E7D5),
    onSurfaceVariant = Color(0xFF3D4A3D),
    surfaceDim = Color(0xFFD4DDD0),
    surfaceBright = Color(0xFFF3FCEF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF6EA),
    surfaceContainer = Color(0xFFE8F0E4),
    surfaceContainerHigh = Color(0xFFE2EBDE),
    surfaceContainerHighest = Color(0xFFDCE5D9),
    outline = Color(0xFF6D7B6C),
    outlineVariant = Color(0xFFBCCBB9),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4BE277),
    onPrimary = Color(0xFF003915),
    primaryContainer = Color(0xFF22C55E),
    onPrimaryContainer = Color(0xFF004B1E),
    secondary = Color(0xFF96D59D),
    onSecondary = Color(0xFF003915),
    secondaryContainer = Color(0xFF175428),
    onSecondaryContainer = Color(0xFF89C78F),
    tertiary = Color(0xFFFFB5AB),
    onTertiary = Color(0xFF60130D),
    tertiaryContainer = Color(0xFFFF8B7C),
    onTertiaryContainer = Color(0xFF76231B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E150E),
    onBackground = Color(0xFFDCE5D9),
    surface = Color(0xFF0E150E),
    onSurface = Color(0xFFDCE5D9),
    surfaceVariant = Color(0xFF3D4A3D),
    onSurfaceVariant = Color(0xFFBCCBB9),
    surfaceDim = Color(0xFF0E150E),
    surfaceBright = Color(0xFF333B33),
    surfaceContainerLowest = Color(0xFF091009),
    surfaceContainerLow = Color(0xFF161D16),
    surfaceContainer = Color(0xFF1A221A),
    surfaceContainerHigh = Color(0xFF242C24),
    surfaceContainerHighest = Color(0xFF2F372E),
    outline = Color(0xFF869585),
    outlineVariant = Color(0xFF3D4A3D),
)

/** Colors the design system adds on top of Material 3. */
@Immutable
data class ExtendedColors(
    val success: Color,
    val warning: Color,
    val isDark: Boolean,
)

private val LightExtended = ExtendedColors(success = Color(0xFF006E2F), warning = Color(0xFFB08800), isDark = false)
private val DarkExtended = ExtendedColors(success = Color(0xFF4BE277), warning = Color(0xFFFACC15), isDark = true)

val LocalExtendedColors = staticCompositionLocalOf { DarkExtended }

/** Access to the design system's extra colors and text styles. */
object GymTheme {
    val colors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
    val mono: MonoTypography
        @Composable get() = LocalMonoTypography.current
}

/**
 * The app theme. [darkTheme] follows the app's night mode, which the Settings screen
 * sets through AppCompat, so it matches the user's Light/Dark choice or the phone's.
 */
@Composable
fun GymHelperTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtended else LightExtended,
        LocalMonoTypography provides DefaultMonoTypography,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = GymTypography,
            shapes = GymShapes,
            content = content,
        )
    }
}
