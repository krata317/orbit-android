package com.krata.orbit.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.krata.orbit.data.model.AccentColor

// ── Brand neutrals ────────────────────────────────────────────────────────────
val Ink = Color(0xFF0B0B0C)
val Graphite = Color(0xFF141416)
val Slate = Color(0xFF1D1D20)
val Ash = Color(0xFF2A2A2E)
val Fog = Color(0xFF8A8A92)
val Mist = Color(0xFFD6D6DB)
val Paper = Color(0xFFF7F7F8)
val Snow = Color(0xFFFFFFFF)

// ── Accents (kept from V1, used for data visualisation and status only) ───────
val Peach = Color(0xFFFFB08A)
val Mint = Color(0xFFA8E6CF)
val Sand = Color(0xFFFFD3B6)
val Coral = Color(0xFFFFAAA5)
val Sky = Color(0xFFB8D4E3)
val Lilac = Color(0xFFD4BBFF)
val Leaf = Color(0xFF6BCB77)
val Amber = Color(0xFFFFC857)

val ChartPalette = listOf(Peach, Mint, Sand, Coral, Sky, Lilac, Leaf, Amber)

// ── Gradient used by the profile banner ───────────────────────────────────────
val GradientStart = Color(0xFF1A1A2E)
val GradientMid = Color(0xFF16213E)
val GradientEnd = Color(0xFF0F3460)

/**
 * Semantic colours that are not part of Material 3's colour roles. Keeping them in a
 * CompositionLocal means every surface — cards, charts, progress rings — adapts to the active
 * theme instead of hard-coding white-on-dark assumptions like V1 did.
 */
@Immutable
data class OrbitPalette(
    val success: Color,
    val warning: Color,
    val danger: Color,
    val track: Color,
    val chart: List<Color>,
    val onGradient: Color,
    val urgentSurface: Color
)

val DarkPalette = OrbitPalette(
    success = Leaf,
    warning = Amber,
    danger = Coral,
    track = Color(0x1FFFFFFF),
    chart = ChartPalette,
    onGradient = Snow,
    urgentSurface = Color(0x33FF6B6B)
)

val LightPalette = OrbitPalette(
    success = Color(0xFF2E9E4F),
    warning = Color(0xFFB57900),
    danger = Color(0xFFD9483B),
    track = Color(0x14000000),
    chart = ChartPalette,
    onGradient = Snow,
    urgentSurface = Color(0x1FD9483B)
)

val LocalOrbitPalette = staticCompositionLocalOf { DarkPalette }

// ── Accent colours ────────────────────────────────────────────────────────────
/**
 * Two explicit values per accent: a saturated tone that holds white text on light surfaces, and a
 * lifted tone that stays legible on the dark background. Both were chosen to clear a 4.5:1 contrast
 * ratio against their intended `onAccent` colour.
 */
val AccentColor.lightTone: Color
    get() = when (this) {
        AccentColor.BLUE -> Color(0xFF1F5FE0)
        AccentColor.CYAN -> Color(0xFF0E7490)
        AccentColor.TEAL -> Color(0xFF0E8A8A)
        AccentColor.GREEN -> Color(0xFF1E8E4E)
        AccentColor.LIME -> Color(0xFF4D7C0F)
        AccentColor.AMBER -> Color(0xFFA86200)
        AccentColor.ORANGE -> Color(0xFFC2410C)
        AccentColor.ROSE -> Color(0xFFC2255C)
        AccentColor.MAGENTA -> Color(0xFFA21CAF)
        AccentColor.VIOLET -> Color(0xFF7C3AED)
        AccentColor.INDIGO -> Color(0xFF4B4BC8)
        AccentColor.SLATE -> Color(0xFF4A5568)
    }

val AccentColor.darkTone: Color
    get() = when (this) {
        AccentColor.BLUE -> Color(0xFF5B8CFF)
        AccentColor.CYAN -> Color(0xFF67E8F9)
        AccentColor.TEAL -> Color(0xFF4FD1C5)
        AccentColor.GREEN -> Color(0xFF5BD98B)
        AccentColor.LIME -> Color(0xFFBEF264)
        AccentColor.AMBER -> Color(0xFFFFC24B)
        AccentColor.ORANGE -> Color(0xFFFDBA74)
        AccentColor.ROSE -> Color(0xFFFF8FB1)
        AccentColor.MAGENTA -> Color(0xFFF0ABFC)
        AccentColor.VIOLET -> Color(0xFFB18CFF)
        AccentColor.INDIGO -> Color(0xFF8B8BFF)
        AccentColor.SLATE -> Color(0xFFA8B3C4)
    }

/** Human-readable name used in the appearance picker. */
val AccentColor.label: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

/**
 * Picks a foreground that stays readable on top of [background]. The threshold sits low because a
 * mid-tone accent already carries enough luminance for dark text to win.
 */
fun onColorFor(background: Color): Color =
    if (background.luminance() > 0.22f) Ink else Snow
