package com.example.buddy

import android.graphics.Color

enum class BuddyStyle(val label: String, val subtitle: String) {
    EXO_MECH("Exo-Armor", "Hi-bit pixel hero"),
    INVENTOR("Inventor", "Smart-glasses buddy"),
    DUO("Both Duo", "Side-by-side buddies");

    companion object {
        fun fromName(raw: String?): BuddyStyle =
            entries.firstOrNull { it.name == raw } ?: EXO_MECH
    }
}

enum class BuddySize(val label: String, val widthDp: Int, val heightDp: Int) {
    COMPACT("Small", 126, 168),
    MEDIUM("Medium", 174, 232),
    LARGE("Large", 232, 308);

    companion object {
        fun fromName(raw: String?): BuddySize =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

/**
 * Playable hi-bit pixel-art suit colorways for the Suit Menu / Armory.
 * Includes King in Black, Cosmic God, Mark L (Nanotech), and Emperor Stark.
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
    val isSymbiote: Boolean = false,
    val isCosmic: Boolean = false,
    val isNanotech: Boolean = false,
    val isEmperor: Boolean = false
) {
    CRIMSON_GOLD(
        displayName = "Crimson Gold",
        tagline = "Classic exo-armor",
        primaryHi = Color.rgb(234, 72, 68),
        primaryMid = Color.rgb(176, 28, 38),
        primaryDark = Color.rgb(102, 16, 24),
        trimHi = Color.rgb(255, 228, 120),
        trimMid = Color.rgb(220, 170, 48),
        trimDark = Color.rgb(142, 96, 22),
        underDark = Color.rgb(38, 30, 44),
        underMid = Color.rgb(72, 58, 76),
        coreWhite = Color.rgb(240, 255, 255),
        coreGlow = Color.rgb(54, 224, 255),
        eyeColor = Color.rgb(176, 248, 255),
        outlineColor = Color.rgb(18, 12, 22)
    ),
    MARK_L(
        displayName = "Mark L Nano",
        tagline = "Sleek nano-seam suit",
        primaryHi = Color.rgb(244, 58, 66),
        primaryMid = Color.rgb(190, 22, 36),
        primaryDark = Color.rgb(112, 12, 24),
        trimHi = Color.rgb(255, 232, 128),
        trimMid = Color.rgb(228, 178, 52),
        trimDark = Color.rgb(154, 102, 24),
        underDark = Color.rgb(26, 22, 34),
        underMid = Color.rgb(66, 52, 74),
        coreWhite = Color.rgb(248, 255, 255),
        coreGlow = Color.rgb(84, 238, 255),
        eyeColor = Color.rgb(198, 252, 255),
        outlineColor = Color.rgb(16, 10, 20),
        isNanotech = true
    ),
    KING_IN_BLACK(
        displayName = "King in Black",
        tagline = "Obsidian symbiote",
        primaryHi = Color.rgb(62, 62, 78),
        primaryMid = Color.rgb(24, 24, 34),
        primaryDark = Color.rgb(9, 9, 14),
        trimHi = Color.rgb(250, 250, 255),
        trimMid = Color.rgb(210, 214, 228),
        trimDark = Color.rgb(134, 140, 160),
        underDark = Color.rgb(7, 7, 11),
        underMid = Color.rgb(34, 34, 48),
        coreWhite = Color.rgb(255, 255, 255),
        coreGlow = Color.rgb(220, 228, 255),
        eyeColor = Color.rgb(255, 255, 255),
        outlineColor = Color.rgb(4, 3, 7),
        isSymbiote = true
    ),
    COSMIC_GOD(
        displayName = "Cosmic God",
        tagline = "Starlight & halo armor",
        primaryHi = Color.rgb(122, 92, 228),
        primaryMid = Color.rgb(46, 32, 112),
        primaryDark = Color.rgb(16, 12, 44),
        trimHi = Color.rgb(255, 242, 178),
        trimMid = Color.rgb(232, 190, 74),
        trimDark = Color.rgb(148, 106, 28),
        underDark = Color.rgb(12, 10, 28),
        underMid = Color.rgb(68, 54, 128),
        coreWhite = Color.rgb(255, 255, 255),
        coreGlow = Color.rgb(128, 224, 255),
        eyeColor = Color.rgb(255, 248, 200),
        outlineColor = Color.rgb(10, 8, 24),
        isCosmic = true
    ),
    EMPEROR_STARK(
        displayName = "Emperor Stark",
        tagline = "Royal cape & crown",
        primaryHi = Color.rgb(255, 226, 122),
        primaryMid = Color.rgb(202, 148, 38),
        primaryDark = Color.rgb(118, 76, 16),
        trimHi = Color.rgb(226, 56, 86),
        trimMid = Color.rgb(148, 22, 48),
        trimDark = Color.rgb(82, 10, 28),
        underDark = Color.rgb(24, 18, 30),
        underMid = Color.rgb(64, 42, 66),
        coreWhite = Color.rgb(255, 250, 232),
        coreGlow = Color.rgb(255, 198, 78),
        eyeColor = Color.rgb(255, 232, 152),
        outlineColor = Color.rgb(18, 10, 16),
        isEmperor = true
    ),
    STEALTH_CARBON(
        displayName = "Stealth Carbon",
        tagline = "Night-ops matte slate",
        primaryHi = Color.rgb(92, 100, 120),
        primaryMid = Color.rgb(48, 54, 68),
        primaryDark = Color.rgb(24, 28, 38),
        trimHi = Color.rgb(255, 96, 106),
        trimMid = Color.rgb(202, 42, 54),
        trimDark = Color.rgb(118, 20, 28),
        underDark = Color.rgb(16, 18, 26),
        underMid = Color.rgb(38, 42, 54),
        coreWhite = Color.rgb(255, 238, 240),
        coreGlow = Color.rgb(255, 66, 80),
        eyeColor = Color.rgb(255, 104, 114),
        outlineColor = Color.rgb(10, 10, 16)
    ),
    SILVER_CHROME(
        displayName = "Silver Chrome",
        tagline = "Heavy brushed alloy",
        primaryHi = Color.rgb(240, 246, 255),
        primaryMid = Color.rgb(174, 184, 204),
        primaryDark = Color.rgb(100, 112, 134),
        trimHi = Color.rgb(234, 70, 78),
        trimMid = Color.rgb(170, 26, 36),
        trimDark = Color.rgb(98, 14, 22),
        underDark = Color.rgb(36, 40, 52),
        underMid = Color.rgb(66, 72, 90),
        coreWhite = Color.rgb(246, 255, 255),
        coreGlow = Color.rgb(86, 214, 255),
        eyeColor = Color.rgb(192, 246, 255),
        outlineColor = Color.rgb(18, 16, 26)
    ),
    SUNBURST_GOLD(
        displayName = "Sunburst Gold",
        tagline = "High-altitude titanium",
        primaryHi = Color.rgb(255, 230, 128),
        primaryMid = Color.rgb(220, 172, 46),
        primaryDark = Color.rgb(142, 96, 20),
        trimHi = Color.rgb(116, 206, 255),
        trimMid = Color.rgb(42, 136, 224),
        trimDark = Color.rgb(20, 72, 144),
        underDark = Color.rgb(36, 30, 26),
        underMid = Color.rgb(74, 60, 44),
        coreWhite = Color.rgb(246, 255, 255),
        coreGlow = Color.rgb(96, 232, 255),
        eyeColor = Color.rgb(200, 250, 255),
        outlineColor = Color.rgb(22, 14, 10)
    ),
    ARCTIC_ZERO(
        displayName = "Arctic Zero",
        tagline = "Cryo-shielded pearl",
        primaryHi = Color.rgb(248, 252, 255),
        primaryMid = Color.rgb(194, 212, 234),
        primaryDark = Color.rgb(124, 146, 176),
        trimHi = Color.rgb(140, 238, 255),
        trimMid = Color.rgb(42, 172, 222),
        trimDark = Color.rgb(22, 100, 146),
        underDark = Color.rgb(30, 40, 60),
        underMid = Color.rgb(58, 76, 104),
        coreWhite = Color.rgb(255, 255, 255),
        coreGlow = Color.rgb(94, 242, 255),
        eyeColor = Color.rgb(132, 248, 255),
        outlineColor = Color.rgb(16, 22, 36)
    );

    companion object {
        fun fromName(raw: String?): BuddySuit =
            entries.firstOrNull { it.name == raw } ?: CRIMSON_GOLD
    }
}
