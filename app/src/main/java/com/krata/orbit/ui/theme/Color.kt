package com.krata.orbit.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// ── Base tones ────────────────────────────────────────────────────────────────
val Ink = Color(0xFF0B0B0C)
val Snow = Color(0xFFFFFFFF)

// ── Accents used for data visualisation and status ────────────────────────────
val Peach = Color(0xFFFFB08A)
val Mint = Color(0xFFA8E6CF)
val Sand = Color(0xFFFFD3B6)
val Coral = Color(0xFFFFAAA5)
val Sky = Color(0xFFB8D4E3)
val Lilac = Color(0xFFD4BBFF)
val Leaf = Color(0xFF6BCB77)
val Amber = Color(0xFFFFC857)

val ChartPalette = listOf(Peach, Mint, Sand, Coral, Sky, Lilac, Leaf, Amber)

/**
 * Semantic colours that are not part of Material 3's colour roles. Keeping them in a
 * CompositionLocal means every surface — cards, charts, progress rings — adapts to the active
 * theme instead of hard-coding white-on-dark assumptions.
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

/**
 * Picks a foreground that stays readable on top of [background]. The threshold sits low because a
 * mid-tone accent already carries enough luminance for dark text to win.
 */
fun onColorFor(background: Color): Color =
    if (background.luminance() > 0.22f) Ink else Snow
