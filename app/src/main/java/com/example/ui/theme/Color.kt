package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Base Obsidian Quantum HUD neutrals
val VoidBlack = Color(0xFF030810)
val DeepSlate = Color(0xFF07111D)
val HudSurface = Color(0xFF0B1828)
val HudSurfaceHigh = Color(0xFF112338)
val HudGlass = Color(0xCC0A1626)
val HudBorder = Color(0xFF1D4058)
val TextPrimary = Color(0xFFEAF7FF)
val TextSecondary = Color(0xFF8CB0C8)
val TextMuted = Color(0xFF53728A)

// Semantic state colors
val SignalEmerald = Color(0xFF22E5A0)
val SignalAmber = Color(0xFFFFB300)
val SignalCrimson = Color(0xFFFF4D5E)
val SignalIce = Color(0xFFB5F2FF)

enum class HudTheme(
    val displayName: String,
    val primary: Color,
    val primaryGlow: Color,
    val primaryDim: Color,
    val secondary: Color,
    val container: Color
) {
    CYAN(
        displayName = "Arc Cyan",
        primary = Color(0xFF00E5FF),
        primaryGlow = Color(0xFF7CEEFF),
        primaryDim = Color(0xFF0C4157),
        secondary = Color(0xFFFFB300),
        container = Color(0xFF082738)
    ),
    GOLD(
        displayName = "Solar Gold",
        primary = Color(0xFFFFB300),
        primaryGlow = Color(0xFFFFE082),
        primaryDim = Color(0xFF4F3708),
        secondary = Color(0xFF00E5FF),
        container = Color(0xFF2E2108)
    ),
    VIOLET(
        displayName = "Ion Violet",
        primary = Color(0xFF9D7BFF),
        primaryGlow = Color(0xFFD1BFFF),
        primaryDim = Color(0xFF33215E),
        secondary = Color(0xFF00E5FF),
        container = Color(0xFF1D1538)
    ),
    EMERALD(
        displayName = "Stealth Grid",
        primary = Color(0xFF22E5A0),
        primaryGlow = Color(0xFF8FF7D2),
        primaryDim = Color(0xFF0E4734),
        secondary = Color(0xFFFFB300),
        container = Color(0xFF092A20)
    )
}
