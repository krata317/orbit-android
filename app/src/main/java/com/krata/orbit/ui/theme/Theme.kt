package com.krata.orbit.ui.theme

import android.app.Activity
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
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.krata.orbit.data.model.AppTheme

/** The background shade and accent colour that together make up one theme. */
data class ThemePair(val background: Color, val accent: Color)

/**
 * Background and accent for each of Orbit's ten themes. Light themes step through five shades of
 * white and light gray; dark themes step through five shades of black and dark gray. Each accent
 * was picked to complement its background and to stay readable on it.
 */
val AppTheme.pair: ThemePair
    get() = when (this) {
        // ── Light themes ──────────────────────────────────────────────────────
        AppTheme.SNOW_COBALT -> ThemePair(Color(0xFFFFFFFF), Color(0xFF1F5FE0))
        AppTheme.IVORY_TERRACOTTA -> ThemePair(Color(0xFFF8F2E9), Color(0xFFAE4620))
        AppTheme.MIST_EUCALYPTUS -> ThemePair(Color(0xFFF0F4F1), Color(0xFF256B4F))
        AppTheme.LINEN_PLUM -> ThemePair(Color(0xFFF6F0F3), Color(0xFF8A3B6B))
        AppTheme.STONE_SAFFRON -> ThemePair(Color(0xFFECEBE7), Color(0xFF8A5300))

        // ── Dark themes ───────────────────────────────────────────────────────
        AppTheme.MIDNIGHT_AZURE -> ThemePair(Color(0xFF0E1116), Color(0xFF5B8CFF))
        AppTheme.CHARCOAL_AMBER -> ThemePair(Color(0xFF171614), Color(0xFFFFB454))
        AppTheme.GRAPHITE_MINT -> ThemePair(Color(0xFF1B1D1C), Color(0xFF5FD3B2))
        AppTheme.ONYX_CORAL -> ThemePair(Color(0xFF0A0A0B), Color(0xFFFF8A7A))
        AppTheme.SLATE_ORCHID -> ThemePair(Color(0xFF1C1F28), Color(0xFFC3A6FF))
    }

/** Mixes [overlay] into [base]; a fraction of 0 keeps [base] and 1 returns [overlay]. */
private fun blend(base: Color, overlay: Color, fraction: Float): Color = Color(
    red = base.red + (overlay.red - base.red) * fraction,
    green = base.green + (overlay.green - base.green) * fraction,
    blue = base.blue + (overlay.blue - base.blue) * fraction,
    alpha = 1f
)

val OrbitShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Builds a complete Material colour scheme from one theme's background/accent pair. Surfaces are
 * gentle steps of the background shade; text is a near-black or near-white tinted slightly with
 * the accent, and secondary text is blended towards the background so contrast stays comfortable.
 */
private fun colorSchemeFor(theme: AppTheme): ColorScheme {
    val dark = theme.isDark
    val pair = theme.pair
    val bg = pair.background
    val accent = pair.accent

    val text = if (dark) blend(Color.White, accent, 0.06f) else blend(Color(0xFF15161A), accent, 0.05f)
    val secondaryText = blend(bg, text, if (dark) 0.64f else 0.68f)
    val lowest = if (dark) blend(bg, Color.Black, 0.25f) else blend(bg, Color.White, 0.60f)
    val low = if (dark) blend(bg, Color.White, 0.035f) else blend(bg, Color.Black, 0.02f)
    val container = if (dark) blend(bg, Color.White, 0.05f) else blend(bg, Color.Black, 0.035f)
    val high = if (dark) blend(bg, Color.White, 0.085f) else blend(bg, Color.Black, 0.065f)
    val highest = if (dark) blend(bg, Color.White, 0.13f) else blend(bg, Color.Black, 0.10f)
    val outlineVariant = if (dark) blend(bg, Color.White, 0.16f) else blend(bg, Color.Black, 0.14f)
    val outline = if (dark) blend(bg, Color.White, 0.45f) else blend(bg, Color.Black, 0.42f)

    val primaryContainer = blend(high, accent, if (dark) 0.16f else 0.10f)
    val onPrimaryContainer = blend(accent, text, 0.25f)
    val error = if (dark) Color(0xFFFF8F87) else Color(0xFFC0392B)
    val onError = if (dark) Ink else Snow
    val errorContainer = blend(high, error, if (dark) 0.16f else 0.10f)
    val onErrorContainer = if (dark) Color(0xFFFFB4AD) else Color(0xFF8C2318)
    val secondary = blend(bg, text, 0.20f)

    val scheme = if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onColorFor(accent),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = bg,
            secondaryContainer = high,
            onSecondaryContainer = text,
            tertiary = secondaryText,
            onTertiary = bg,
            background = bg,
            onBackground = text,
            surface = bg,
            onSurface = text,
            surfaceVariant = high,
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = lowest,
            surfaceContainerLow = low,
            surfaceContainer = container,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            inverseSurface = text,
            inverseOnSurface = bg,
            scrim = Color(0xCC000000)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onColorFor(accent),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = bg,
            secondaryContainer = high,
            onSecondaryContainer = text,
            tertiary = secondaryText,
            onTertiary = bg,
            background = bg,
            onBackground = text,
            surface = bg,
            onSurface = text,
            surfaceVariant = high,
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = lowest,
            surfaceContainerLow = low,
            surfaceContainer = container,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            inverseSurface = text,
            inverseOnSurface = bg,
            scrim = Color(0x99000000)
        )
    }
    return scheme.copy(
        inversePrimary = if (dark) blend(accent, Color.Black, 0.25f) else blend(accent, Color.White, 0.25f)
    )
}

@Composable
fun OrbitTheme(
    theme: AppTheme = AppTheme.DEFAULT,
    content: @Composable () -> Unit
) {
    val dark = theme.isDark
    val colors = remember(theme) { colorSchemeFor(theme) }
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
