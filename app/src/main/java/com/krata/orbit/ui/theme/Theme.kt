package com.krata.orbit.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.krata.orbit.data.model.AccentColor
import com.krata.orbit.data.model.AppTheme

private val DarkColors = darkColorScheme(
    primary = Snow,
    onPrimary = Ink,
    primaryContainer = Ash,
    onPrimaryContainer = Snow,
    secondary = Mist,
    onSecondary = Ink,
    secondaryContainer = Slate,
    onSecondaryContainer = Snow,
    tertiary = Fog,
    onTertiary = Ink,
    background = Ink,
    onBackground = Snow,
    surface = Ink,
    onSurface = Snow,
    surfaceVariant = Ash,
    onSurfaceVariant = Fog,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = Graphite,
    surfaceContainer = Graphite,
    surfaceContainerHigh = Slate,
    surfaceContainerHighest = Ash,
    outline = Fog,
    outlineVariant = Color(0xFF33333A),
    error = Coral,
    onError = Ink,
    errorContainer = Color(0xFF3A1A1A),
    onErrorContainer = Coral,
    inverseSurface = Snow,
    inverseOnSurface = Ink,
    scrim = Color(0xCC000000)
)

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Snow,
    primaryContainer = Color(0xFFE7E7EA),
    onPrimaryContainer = Ink,
    secondary = Ash,
    onSecondary = Snow,
    secondaryContainer = Color(0xFFEDEDF0),
    onSecondaryContainer = Ink,
    tertiary = Fog,
    onTertiary = Snow,
    background = Snow,
    onBackground = Ink,
    surface = Snow,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFEFF2),
    onSurfaceVariant = Color(0xFF6B6B73),
    surfaceContainerLowest = Snow,
    surfaceContainerLow = Paper,
    surfaceContainer = Paper,
    surfaceContainerHigh = Color(0xFFEDEDF0),
    surfaceContainerHighest = Color(0xFFE4E4E8),
    outline = Color(0xFF9A9AA2),
    outlineVariant = Color(0xFFDCDCE1),
    error = Color(0xFFD9483B),
    onError = Snow,
    errorContainer = Color(0xFFFBE9E7),
    onErrorContainer = Color(0xFF8C2318),
    inverseSurface = Ink,
    inverseOnSurface = Snow,
    scrim = Color(0x99000000)
)

val OrbitShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Swaps the neutral primary of the base scheme for the chosen accent. Only the accent-bearing roles
 * change, so surfaces, text and semantic colours stay exactly as designed.
 */
private fun colorSchemeFor(dark: Boolean, accent: AccentColor): ColorScheme {
    val base = if (dark) DarkColors else LightColors
    val primary = if (dark) accent.darkTone else accent.lightTone
    val onPrimary = onColorFor(primary)

    // Soft tint for selected rows, chips and banners.
    val container = primary.copy(alpha = if (dark) 0.22f else 0.12f)
        .compositeOver(base.surfaceContainerHigh)
    val onContainer = if (dark) accent.darkTone else accent.lightTone

    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        inversePrimary = if (dark) accent.lightTone else accent.darkTone
    )
}

@Composable
fun OrbitTheme(
    appTheme: AppTheme = AppTheme.DARK,
    accent: AccentColor = AccentColor.BLUE,
    content: @Composable () -> Unit
) {
    val dark = when (appTheme) {
        AppTheme.DARK -> true
        AppTheme.LIGHT -> false
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }

    val colors = colorSchemeFor(dark, accent)
    val palette = if (dark) DarkPalette else LightPalette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(LocalOrbitPalette provides palette) {
        MaterialTheme(
            colorScheme = colors,
            typography = OrbitTypography,
            shapes = OrbitShapes,
            content = content
        )
    }
}

/** Accessor for the non-Material semantic colours. */
val MaterialTheme.orbitPalette: OrbitPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalOrbitPalette.current
