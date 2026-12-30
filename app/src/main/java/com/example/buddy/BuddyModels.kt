package com.example.buddy

enum class BuddyStyle(val label: String, val subtitle: String) {
    EXO_MECH("Exo-Mech", "Crimson & gold armor"),
    INVENTOR("Inventor", "Smart-glasses buddy"),
    DUO("Both Duo", "Side-by-side buddies");

    companion object {
        fun fromName(raw: String?): BuddyStyle =
            entries.firstOrNull { it.name == raw } ?: DUO
    }
}

enum class BuddySize(val label: String, val widthDp: Int, val heightDp: Int) {
    COMPACT("Small", 112, 168),
    MEDIUM("Medium", 150, 224),
    LARGE("Large", 196, 290);

    companion object {
        fun fromName(raw: String?): BuddySize =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}
