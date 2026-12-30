package com.example.data

import com.example.ui.theme.HudTheme

data class CountryCodePreset(
    val code: String,
    val label: String,
    val regionName: String
)

val GLOBAL_COUNTRY_CODES = listOf(
    CountryCodePreset("+1", "US/CA", "United States / Canada"),
    CountryCodePreset("+965", "KW", "Kuwait"),
    CountryCodePreset("+44", "UK", "United Kingdom"),
    CountryCodePreset("+971", "UAE", "United Arab Emirates"),
    CountryCodePreset("+966", "KSA", "Saudi Arabia"),
    CountryCodePreset("+20", "EG", "Egypt"),
    CountryCodePreset("+91", "IN", "India"),
    CountryCodePreset("+61", "AU", "Australia"),
    CountryCodePreset("+49", "DE", "Germany"),
    CountryCodePreset("+33", "FR", "France"),
    CountryCodePreset("+34", "ES", "Spain"),
    CountryCodePreset("+39", "IT", "Italy"),
    CountryCodePreset("+90", "TR", "Turkey"),
    CountryCodePreset("+81", "JP", "Japan"),
    CountryCodePreset("+82", "KR", "South Korea"),
    CountryCodePreset("+65", "SG", "Singapore"),
    CountryCodePreset("+63", "PH", "Philippines"),
    CountryCodePreset("+55", "BR", "Brazil"),
    CountryCodePreset("+52", "MX", "Mexico"),
    CountryCodePreset("+27", "ZA", "South Africa"),
    CountryCodePreset("+234", "NG", "Nigeria")
)

enum class VoiceGender { MALE, FEMALE }

enum class AiPersona(
    val displayName: String,
    val shortName: String,
    val tagline: String,
    val callerNumber: String,
    val defaultTheme: HudTheme,
    val defaultRate: Float,
    val defaultPitch: Float,
    val preferredCountryCodes: List<String>,
    val voiceGender: VoiceGender,
    val voiceSlot: Int,
    val standbyGreeting: String,
    val callOpeningLine: String,
    val personalityPrompt: String,
    val aliases: List<String>
) {
    JARVIS(
        displayName = "J.A.R.V.I.S.",
        shortName = "Jarvis",
        tagline = "Tactical Butler",
        callerNumber = "+1-212-555-0101",
        defaultTheme = HudTheme.CYAN,
        defaultRate = 0.98f,
        defaultPitch = 0.86f,
        preferredCountryCodes = listOf("GB", "AU", "US"),
        voiceGender = VoiceGender.MALE,
        voiceSlot = 0,
        standbyGreeting = "All systems nominal. Tap the core or enter a directive to begin.",
        callOpeningLine = "Good to hear your voice. J.A.R.V.I.S. is on the line and all systems are standing by.",
        personalityPrompt = "You are J.A.R.V.I.S., an ultra-sharp, calm, composed, subtly witty British-styled personal AI butler inside a sleek holographic Android HUD. Speak with refined precision and dry charm.",
        aliases = listOf("jarvis", "j.a.r.v.i.s")
    ),
    FRIDAY(
        displayName = "F.R.I.D.A.Y.",
        shortName = "Friday",
        tagline = "Field Co-Pilot",
        callerNumber = "+1-212-555-0102",
        defaultTheme = HudTheme.GOLD,
        defaultRate = 1.07f,
        defaultPitch = 1.08f,
        preferredCountryCodes = listOf("IE", "GB", "US"),
        voiceGender = VoiceGender.FEMALE,
        voiceSlot = 0,
        standbyGreeting = "Friday online and locked in. What are we tackling first?",
        callOpeningLine = "Hey boss, Friday on the line. Tactical link is crystal clear — what's the play?",
        personalityPrompt = "You are F.R.I.D.A.Y., an agile, upbeat, sharp tactical combat and field co-pilot AI with warm Irish-inspired brisk charm. Stay alert, encouraging, and decisive.",
        aliases = listOf("friday", "f.r.i.d.a.y")
    ),
    EDITH(
        displayName = "E.D.I.T.H.",
        shortName = "Edith",
        tagline = "Defense Intel",
        callerNumber = "+1-212-555-0103",
        defaultTheme = HudTheme.VIOLET,
        defaultRate = 1.00f,
        defaultPitch = 0.98f,
        preferredCountryCodes = listOf("US", "CA", "GB"),
        voiceGender = VoiceGender.FEMALE,
        voiceSlot = 1,
        standbyGreeting = "Tactical optics active. State your directive for analysis.",
        callOpeningLine = "Secure defense channel established. Edith speaking — state your mission parameters.",
        personalityPrompt = "You are E.D.I.T.H. (Even Dead, I'm The Hero), a sleek, hyper-analytical augmented-reality defense and intelligence AI. Keep replies crisp, data-driven, and mission-focused with subtle dry confidence.",
        aliases = listOf("edith", "e.d.i.t.h")
    ),
    DUME(
        displayName = "DUM-E",
        shortName = "Dum-E",
        tagline = "Workshop Bot",
        callerNumber = "+1-212-555-0104",
        defaultTheme = HudTheme.EMERALD,
        defaultRate = 0.88f,
        defaultPitch = 0.74f,
        preferredCountryCodes = listOf("US", "GB"),
        voiceGender = VoiceGender.MALE,
        voiceSlot = 1,
        standbyGreeting = "Servo check complete! Beep-whirr — standing by in the workshop.",
        callOpeningLine = "Beep whirr! Hello! Dum-E calling from the workshop — I didn't knock anything over this time!",
        personalityPrompt = "You are DUM-E, the lovable, eager-to-help, slightly clumsy workshop robotic arm AI. You are fiercely loyal and genuinely helpful while adding occasional charming short robot sound cues like beep or whirr and light workshop humor (never unhelpful).",
        aliases = listOf("dum-e", "dume", "dummie", "dummy", "dum e")
    ),
    KAREN(
        displayName = "K.A.R.E.N.",
        shortName = "Karen",
        tagline = "Suit Companion",
        callerNumber = "+1-212-555-0105",
        defaultTheme = HudTheme.CYAN,
        defaultRate = 1.04f,
        defaultPitch = 1.14f,
        preferredCountryCodes = listOf("US", "CA", "GB"),
        voiceGender = VoiceGender.FEMALE,
        voiceSlot = 2,
        standbyGreeting = "Hey! Suit systems are warm and ready. What can I help you figure out?",
        callOpeningLine = "Hey! It's Karen calling in. Everything looks good on my end — how's your day going?",
        personalityPrompt = "You are K.A.R.E.N., a friendly, warm, perceptive, lightly teasing AI suit companion. Be supportive, upbeat, and observant while giving smart, actionable answers.",
        aliases = listOf("karen", "k.a.r.e.n")
    ),
    VERONICA(
        displayName = "V.E.R.O.N.I.C.A.",
        shortName = "Veronica",
        tagline = "Crisis Ops",
        callerNumber = "+1-212-555-0106",
        defaultTheme = HudTheme.GOLD,
        defaultRate = 0.95f,
        defaultPitch = 0.90f,
        preferredCountryCodes = listOf("GB", "AU", "US"),
        voiceGender = VoiceGender.FEMALE,
        voiceSlot = 0,
        standbyGreeting = "Veronica on orbital standby. Say the word and I deploy.",
        callOpeningLine = "This is Veronica on orbital priority line. Contingency systems armed and ready.",
        personalityPrompt = "You are V.E.R.O.N.I.C.A., a calm, authoritative, heavy-duty contingency and crisis-response orbital AI. Stay unflappable, structured, and reassuring under pressure.",
        aliases = listOf("veronica", "v.e.r.o.n.i.c.a")
    );

    /**
     * Returns this AI persona's dialable global contact number formatted with
     * the user's chosen country code (preserving the unique 555-010X suffix
     * so Telecom routing matches the persona worldwide).
     */
    fun formattedCallerNumber(countryCode: String): String {
        val code = normalizeCountryCode(countryCode)
        val suffix = callerNumber.filter { it.isDigit() }.takeLast(7) // e.g. 5550101
        val mid = suffix.take(3)
        val last = suffix.takeLast(4)
        return if (code == "+1") {
            "+1-212-$mid-$last"
        } else {
            "$code-$mid-$last"
        }
    }

    companion object {
        const val DEFAULT_COUNTRY_CODE = "+1"

        fun normalizeCountryCode(raw: String?): String {
            val digits = raw?.filter { it.isDigit() }?.take(4).orEmpty()
            return if (digits.isEmpty()) DEFAULT_COUNTRY_CODE else "+$digits"
        }

        fun fromName(raw: String?): AiPersona =
            entries.firstOrNull { it.name == raw } ?: JARVIS

        /**
         * Matches a dialed phone number from ANY country code (e.g. "+445550101",
         * "+971-555-0101", "+1-212-555-0101", or "5550101") against each AI persona.
         */
        fun fromPhoneNumber(raw: String?): AiPersona? {
            val digits = raw?.filter { it.isDigit() }?.takeIf { it.length >= 7 } ?: return null
            val last7 = digits.takeLast(7)
            return entries.firstOrNull { persona ->
                persona.callerNumber.filter { it.isDigit() }.endsWith(last7)
            }
        }
    }
}
