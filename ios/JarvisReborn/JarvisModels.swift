import SwiftUI

struct CountryCodeOption: Identifiable, Hashable {
    var id: String { code }
    let code: String
    let label: String
    let name: String
}

let globalCountryCodes: [CountryCodeOption] = [
    .init(code: "+1", label: "US/CA", name: "United States / Canada"),
    .init(code: "+965", label: "KW", name: "Kuwait"),
    .init(code: "+44", label: "UK", name: "United Kingdom"),
    .init(code: "+971", label: "UAE", name: "United Arab Emirates"),
    .init(code: "+966", label: "KSA", name: "Saudi Arabia"),
    .init(code: "+20", label: "EG", name: "Egypt"),
    .init(code: "+91", label: "IN", name: "India"),
    .init(code: "+61", label: "AU", name: "Australia"),
    .init(code: "+49", label: "DE", name: "Germany"),
    .init(code: "+33", label: "FR", name: "France"),
    .init(code: "+34", label: "ES", name: "Spain"),
    .init(code: "+39", label: "IT", name: "Italy"),
    .init(code: "+90", label: "TR", name: "Turkey"),
    .init(code: "+81", label: "JP", name: "Japan"),
    .init(code: "+82", label: "KR", name: "South Korea"),
    .init(code: "+65", label: "SG", name: "Singapore"),
    .init(code: "+63", label: "PH", name: "Philippines"),
    .init(code: "+55", label: "BR", name: "Brazil"),
    .init(code: "+52", label: "MX", name: "Mexico"),
    .init(code: "+27", label: "ZA", name: "South Africa"),
    .init(code: "+234", label: "NG", name: "Nigeria")
]

func normalizeCountryCode(_ raw: String) -> String {
    let digits = raw.filter { $0.isNumber }.prefix(4)
    return digits.isEmpty ? "+1" : "+\(digits)"
}

enum JarvisPersona: String, CaseIterable, Identifiable {
    case jarvis, friday, edith, dume, karen, veronica
    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .jarvis: return "J.A.R.V.I.S."
        case .friday: return "F.R.I.D.A.Y."
        case .edith: return "E.D.I.T.H."
        case .dume: return "DUM-E"
        case .karen: return "K.A.R.E.N."
        case .veronica: return "V.E.R.O.N.I.C.A."
        }
    }

    var shortName: String {
        switch self {
        case .jarvis: return "Jarvis"
        case .friday: return "Friday"
        case .edith: return "Edith"
        case .dume: return "Dum-E"
        case .karen: return "Karen"
        case .veronica: return "Veronica"
        }
    }

    var tagline: String {
        switch self {
        case .jarvis: return "Tactical Butler"
        case .friday: return "Field Co-Pilot"
        case .edith: return "Defense Intel"
        case .dume: return "Workshop Bot"
        case .karen: return "Suit Companion"
        case .veronica: return "Crisis Ops"
        }
    }

    var numberSuffix: String {
        switch self {
        case .jarvis: return "555-0101"
        case .friday: return "555-0102"
        case .edith: return "555-0103"
        case .dume: return "555-0104"
        case .karen: return "555-0105"
        case .veronica: return "555-0106"
        }
    }

    func formattedNumber(countryCode: String) -> String {
        let code = normalizeCountryCode(countryCode)
        return code == "+1" ? "+1-212-\(numberSuffix)" : "\(code)-\(numberSuffix)"
    }

    var accent: Color {
        switch self {
        case .jarvis, .karen: return Color(red: 0.21, green: 0.89, blue: 1.0)
        case .friday, .veronica: return Color(red: 1.0, green: 0.80, blue: 0.30)
        case .edith: return Color(red: 0.72, green: 0.45, blue: 1.0)
        case .dume: return Color(red: 0.25, green: 0.90, blue: 0.55)
        }
    }

    var voiceRate: Float {
        switch self {
        case .jarvis: return 0.50
        case .friday: return 0.54
        case .edith: return 0.51
        case .dume: return 0.46
        case .karen: return 0.53
        case .veronica: return 0.49
        }
    }

    var voicePitch: Float {
        switch self {
        case .jarvis: return 0.92
        case .friday: return 1.08
        case .edith: return 0.98
        case .dume: return 0.78
        case .karen: return 1.15
        case .veronica: return 0.90
        }
    }

    var greeting: String {
        switch self {
        case .jarvis: return "All systems nominal. J.A.R.V.I.S. is online and standing by."
        case .friday: return "Hey boss, Friday on the line. What's the play?"
        case .edith: return "Tactical optics active. State your directive."
        case .dume: return "Beep whirr! Dum-E standing by in the workshop!"
        case .karen: return "Hey! Suit systems are warm and ready. How can I help?"
        case .veronica: return "Veronica on orbital standby. Say the word and I deploy."
        }
    }

    var systemPrompt: String {
        let base: String
        switch self {
        case .jarvis: base = "You are J.A.R.V.I.S., a calm, witty, refined British-styled personal AI butler."
        case .friday: base = "You are F.R.I.D.A.Y., an agile, upbeat tactical co-pilot AI."
        case .edith: base = "You are E.D.I.T.H., a crisp, analytical augmented-reality defense AI."
        case .dume: base = "You are DUM-E, a lovable, helpful workshop robotic arm AI."
        case .karen: base = "You are K.A.R.E.N., a warm, friendly AI suit companion."
        case .veronica: base = "You are V.E.R.O.N.I.C.A., a calm, authoritative orbital contingency AI."
        }
        return "\(base) Reply in 1 to 3 concise spoken sentences with no markdown or emojis."
    }
}

enum JarvisSuit: String, CaseIterable, Identifiable {
    case crimsonGold, ironMan2099, superiorIronMan, doctorDoom, infamousIronMan,
         inquisitor, ironThor, punisherWM, ironWarrior, nightThrasher,
         markL, kingInBlack, cosmicGod, emperorStark, stealthCarbon,
         silverChrome, sunburstGold, arcticZero

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .crimsonGold: return "Crimson Gold"
        case .ironMan2099: return "Iron Man 2099"
        case .superiorIronMan: return "Superior Iron Man"
        case .doctorDoom: return "Doctor Doom"
        case .infamousIronMan: return "Infamous Iron Man"
        case .inquisitor: return "Inquisitor"
        case .ironThor: return "Iron Thor"
        case .punisherWM: return "Punisher WM"
        case .ironWarrior: return "Iron Warrior"
        case .nightThrasher: return "Night Thrasher"
        case .markL: return "Mark L Nano"
        case .kingInBlack: return "King in Black"
        case .cosmicGod: return "Cosmic God"
        case .emperorStark: return "Emperor Stark"
        case .stealthCarbon: return "Stealth Carbon"
        case .silverChrome: return "Silver Chrome"
        case .sunburstGold: return "Sunburst Gold"
        case .arcticZero: return "Arctic Zero"
        }
    }

    var tagline: String {
        switch self {
        case .crimsonGold: return "Classic exo-armor"
        case .ironMan2099: return "Hyper-cyber future suit"
        case .superiorIronMan: return "Liquid chrome endo-suit"
        case .doctorDoom: return "Steel mask & emerald cloak"
        case .infamousIronMan: return "Silver armor & green hood"
        case .inquisitor: return "Dark crimson enforcer"
        case .ironThor: return "Storm uru armor & cape"
        case .punisherWM: return "Skull chest & minigun"
        case .ironWarrior: return "Heavy industrial bronze"
        case .nightThrasher: return "Tactical street armor"
        case .markL: return "Sleek nano-seam suit"
        case .kingInBlack: return "Obsidian symbiote"
        case .cosmicGod: return "Starlight & halo armor"
        case .emperorStark: return "Royal cape & crown"
        case .stealthCarbon: return "Night-ops matte slate"
        case .silverChrome: return "Heavy brushed alloy"
        case .sunburstGold: return "High-altitude titanium"
        case .arcticZero: return "Cryo-shielded pearl"
        }
    }

    var primaryHi: Color {
        switch self {
        case .crimsonGold: return Color(red: 0.93, green: 0.29, blue: 0.27)
        case .ironMan2099: return Color(red: 0.29, green: 0.34, blue: 0.47)
        case .superiorIronMan: return Color(red: 0.96, green: 0.98, blue: 1.0)
        case .doctorDoom: return Color(red: 0.84, green: 0.87, blue: 0.91)
        case .infamousIronMan: return Color(red: 0.92, green: 0.95, blue: 0.98)
        case .inquisitor: return Color(red: 0.28, green: 0.27, blue: 0.32)
        case .ironThor: return Color(red: 0.54, green: 0.60, blue: 0.73)
        case .punisherWM: return Color(red: 0.35, green: 0.36, blue: 0.40)
        case .ironWarrior: return Color(red: 0.78, green: 0.57, blue: 0.36)
        case .nightThrasher: return Color(red: 0.28, green: 0.30, blue: 0.35)
        case .markL: return Color(red: 0.96, green: 0.23, blue: 0.26)
        case .kingInBlack: return Color(red: 0.24, green: 0.24, blue: 0.31)
        case .cosmicGod: return Color(red: 0.48, green: 0.36, blue: 0.89)
        case .emperorStark: return Color(red: 1.0, green: 0.89, blue: 0.48)
        case .stealthCarbon: return Color(red: 0.36, green: 0.39, blue: 0.47)
        case .silverChrome: return Color(red: 0.94, green: 0.96, blue: 1.0)
        case .sunburstGold: return Color(red: 1.0, green: 0.90, blue: 0.50)
        case .arcticZero: return Color(red: 0.97, green: 0.99, blue: 1.0)
        }
    }

    var primaryDark: Color {
        switch self {
        case .crimsonGold: return Color(red: 0.38, green: 0.06, blue: 0.11)
        case .ironMan2099: return Color(red: 0.05, green: 0.06, blue: 0.12)
        case .superiorIronMan: return Color(red: 0.44, green: 0.49, blue: 0.60)
        case .doctorDoom: return Color(red: 0.31, green: 0.34, blue: 0.40)
        case .infamousIronMan: return Color(red: 0.38, green: 0.42, blue: 0.49)
        case .inquisitor: return Color(red: 0.06, green: 0.05, blue: 0.08)
        case .ironThor: return Color(red: 0.14, green: 0.17, blue: 0.25)
        case .punisherWM: return Color(red: 0.07, green: 0.08, blue: 0.10)
        case .ironWarrior: return Color(red: 0.29, green: 0.16, blue: 0.09)
        case .nightThrasher: return Color(red: 0.05, green: 0.05, blue: 0.07)
        case .markL: return Color(red: 0.44, green: 0.05, blue: 0.09)
        case .kingInBlack: return Color(red: 0.04, green: 0.04, blue: 0.06)
        case .cosmicGod: return Color(red: 0.06, green: 0.05, blue: 0.17)
        case .emperorStark: return Color(red: 0.46, green: 0.30, blue: 0.06)
        case .stealthCarbon: return Color(red: 0.09, green: 0.11, blue: 0.15)
        case .silverChrome: return Color(red: 0.39, green: 0.44, blue: 0.53)
        case .sunburstGold: return Color(red: 0.56, green: 0.38, blue: 0.08)
        case .arcticZero: return Color(red: 0.49, green: 0.57, blue: 0.69)
        }
    }

    var trim: Color {
        switch self {
        case .crimsonGold, .ironThor, .markL, .doctorDoom: return Color(red: 0.96, green: 0.80, blue: 0.36)
        case .ironMan2099, .inquisitor, .nightThrasher, .stealthCarbon, .silverChrome: return Color(red: 0.92, green: 0.24, blue: 0.30)
        case .superiorIronMan, .arcticZero, .sunburstGold: return Color(red: 0.42, green: 0.84, blue: 1.0)
        case .infamousIronMan: return Color(red: 0.36, green: 0.90, blue: 0.64)
        case .punisherWM, .kingInBlack: return Color(red: 0.94, green: 0.95, blue: 0.98)
        case .ironWarrior: return Color(red: 0.96, green: 0.72, blue: 0.24)
        case .cosmicGod: return Color(red: 1.0, green: 0.92, blue: 0.62)
        case .emperorStark: return Color(red: 0.86, green: 0.18, blue: 0.32)
        }
    }

    var coreGlow: Color {
        switch self {
        case .doctorDoom: return Color(red: 0.26, green: 0.90, blue: 0.46)
        case .infamousIronMan: return Color(red: 0.30, green: 0.94, blue: 0.86)
        case .inquisitor, .nightThrasher, .stealthCarbon: return Color(red: 1.0, green: 0.24, blue: 0.30)
        case .ironWarrior: return Color(red: 1.0, green: 0.64, blue: 0.16)
        case .emperorStark: return Color(red: 1.0, green: 0.78, blue: 0.30)
        case .punisherWM, .kingInBlack: return Color(red: 0.90, green: 0.94, blue: 1.0)
        default: return Color(red: 0.28, green: 0.90, blue: 1.0)
        }
    }

    var cloakColor: Color? {
        switch self {
        case .doctorDoom, .infamousIronMan: return Color(red: 0.10, green: 0.44, blue: 0.22)
        case .emperorStark: return Color(red: 0.58, green: 0.08, blue: 0.18)
        case .ironThor: return Color(red: 0.62, green: 0.10, blue: 0.14)
        case .inquisitor: return Color(red: 0.36, green: 0.06, blue: 0.10)
        default: return nil
        }
    }

    var hasHood: Bool { self == .doctorDoom || self == .infamousIronMan }
    var hasCrown: Bool { self == .emperorStark }
    var hasHalo: Bool { self == .cosmicGod }
    var isSymbiote: Bool { self == .kingInBlack }
    var hasSkull: Bool { self == .punisherWM }
    var hasCannon: Bool { self == .punisherWM || self == .ironWarrior }
    var hasWings: Bool { self == .markL || self == .superiorIronMan || self == .ironMan2099 }
    var hasLightning: Bool { self == .ironThor }
}

struct ChatEntry: Identifiable {
    let id = UUID()
    let isUser: Bool
    let text: String
}
