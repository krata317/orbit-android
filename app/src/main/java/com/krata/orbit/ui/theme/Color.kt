package com.krata.orbit.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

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
