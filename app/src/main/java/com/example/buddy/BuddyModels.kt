package com.example.buddy

import android.graphics.Color

enum class BuddyStyle(val label: String, val subtitle: String) {
    EXO_MECH("Exo-Armor", "Pixel hero suit"),
    INVENTOR("Inventor", "Smart-glasses buddy"),
    DUO("Both Duo", "Side-by-side buddies");

    companion object {
        fun fromName(raw: String?): BuddyStyle =
            entries.firstOrNull { it.name == raw } ?: EXO_MECH
    }
}

enum class BuddySize(val label: String, val widthDp: Int, val heightDp: Int) {
    COMPACT("Small", 120, 160),
    MEDIUM("Medium", 168, 224),
    LARGE("Large", 222, 296);

    companion object {
        fun fromName(raw: String?): BuddySize =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

/**
 * Playable pixel-art suit colorways for the Suit Menu / Armory.
 * Includes the requested dark symbiote "King in Black" variant with organic
 * bone-white chest emblem, crown ridge, and drifting shadow tendrils.
 */
enum class BuddySuit(
    val displayName: String,
    val tagline: String,
    val primaryHi: Int,
    val primaryMid: Int,
    val primaryDark: Int,
    val trimHi: Int,
    val trimMid: Int,
    val trimDark: Int,
    val underDark: Int,
    val underMid: Int,
    val coreWhite: Int,
    val coreGlow: Int,
    val eyeColor: Int,
    val outlineColor: Int,
    val isSymbiote: Boolean = false
) {
    CRIMSON_GOLD(
        displayName = "Crimson Gold",
        tagline = "Classic Mk exo-armor",
        primaryHi = Color.rgb(228, 66, 66),
        primaryMid = Color.rgb(176, 30, 38),
        primaryDark = Color.rgb(104, 18, 26),
        trimHi = Color.rgb(252, 222, 108),
        trimMid = Color.rgb(222, 174, 52),
        trimDark = Color.rgb(148, 102, 24),
        underDark = Color.rgb(44, 34, 48),
        underMid = Color.rgb(74, 62, 78),
        coreWhite = Color.rgb(236, 255, 255),
        coreGlow = Color.rgb(52, 222, 255),
        eyeColor = Color.rgb(168, 248, 255),
        outlineColor = Color.rgb(20, 14, 24)
    ),
    KING_IN_BLACK(
        displayName = "King in Black",
        tagline = "Obsidian symbiote suit",
        primaryHi = Color.rgb(56, 56, 70),
        primaryMid = Color.rgb(24, 24, 32),
        primaryDark = Color.rgb(10, 10, 15),
        trimHi = Color.rgb(248, 248, 255),
        trimMid = Color.rgb(212, 214, 228),
        trimDark = Color.rgb(138, 142, 162),
        underDark = Color.rgb(8, 8, 12),
        underMid = Color.rgb(34, 34, 46),
        coreWhite = Color.rgb(255, 255, 255),
        coreGlow = Color.rgb(224, 230, 255),
        eyeColor = Color.rgb(255, 255, 255),
        outlineColor = Color.rgb(5, 4, 8),
        isSymbiote = true
    ),
    STEALTH_CARBON(
        displayName = "Stealth Carbon",
        tagline = "Night-ops matte slate",
        primaryHi = Color.rgb(86, 94, 112),
        primaryMid = Color.rgb(48, 54, 68),
        primaryDark = Color.rgb(26, 30, 40),
        trimHi = Color.rgb(255, 92, 102),
        trimMid = Color.rgb(202, 42, 54),
        trimDark = Color.rgb(118, 22, 30),
        underDark = Color.rgb(18, 20, 28),
        underMid = Color.rgb(38, 42, 54),
        coreWhite = Color.rgb(255, 235, 238),
        coreGlow = Color.rgb(255, 62, 76),
        eyeColor = Color.rgb(255, 96, 108),
        outlineColor = Color.rgb(12, 12, 18)
    ),
    SILVER_CHROME(
        displayName = "Silver Chrome",
        tagline = "Heavy brushed alloy",
        primaryHi = Color.rgb(236, 242, 250),
        primaryMid = Color.rgb(174, 184, 202),
        primaryDark = Color.rgb(104, 116, 136),
        trimHi = Color.rgb(232, 68, 76),
        trimMid = Color.rgb(172, 28, 38),
        trimDark = Color.rgb(102, 16, 24),
        underDark = Color.rgb(38, 42, 54),
        underMid = Color.rgb(66, 72, 88),
        coreWhite = Color.rgb(245, 255, 255),
        coreGlow = Color.rgb(84, 212, 255),
        eyeColor = Color.rgb(188, 244, 255),
        outlineColor = Color.rgb(20, 18, 28)
    ),
    SUNBURST_GOLD(
        displayName = "Sunburst Gold",
        tagline = "High-altitude titanium",
        primaryHi = Color.rgb(255, 228, 124),
        primaryMid = Color.rgb(222, 174, 48),
        primaryDark = Color.rgb(144, 98, 22),
        trimHi = Color.rgb(112, 204, 255),
        trimMid = Color.rgb(42, 136, 224),
        trimDark = Color.rgb(22, 74, 146),
        underDark = Color.rgb(38, 32, 28),
        underMid = Color.rgb(74, 60, 44),
        coreWhite = Color.rgb(245, 255, 255),
        coreGlow = Color.rgb(92, 232, 255),
        eyeColor = Color.rgb(196, 248, 255),
        outlineColor = Color.rgb(24, 16, 12)
    ),
    ARCTIC_ZERO(
        displayName = "Arctic Zero",
        tagline = "Cryo-shielded pearl",
        primaryHi = Color.rgb(246, 250, 255),
        primaryMid = Color.rgb(196, 212, 232),
        primaryDark = Color.rgb(128, 148, 178),
        trimHi = Color.rgb(138, 236, 255),
        trimMid = Color.rgb(44, 174, 222),
        trimDark = Color.rgb(24, 102, 148),
        underDark = Color.rgb(32, 42, 62),
        underMid = Color.rgb(58, 76, 104),
        coreWhite = Color.rgb(255, 255, 255),
        coreGlow = Color.rgb(92, 242, 255),
        eyeColor = Color.rgb(128, 248, 255),
        outlineColor = Color.rgb(18, 24, 38)
    );

    companion object {
        fun fromName(raw: String?): BuddySuit =
            entries.firstOrNull { it.name == raw } ?: CRIMSON_GOLD
    }
}
