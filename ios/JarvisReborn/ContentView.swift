import SwiftUI
import UIKit

private enum HudPalette {
    static let bg = Color(red: 0.03, green: 0.04, blue: 0.07)
    static let surface = Color(red: 0.07, green: 0.10, blue: 0.15)
    static let surfaceHi = Color(red: 0.10, green: 0.14, blue: 0.21)
    static let border = Color.white.opacity(0.10)
    static let textDim = Color.white.opacity(0.62)
}

struct ContentView: View {
    @StateObject private var engine = JarvisEngine()
    @State private var selectedTab = 0
    @State private var showSettings = false

    var body: some View {
        ZStack {
            HudPalette.bg.ignoresSafeArea()

            TabView(selection: $selectedTab) {
                CoreTabView(engine: engine, showSettings: $showSettings)
                    .tabItem {
                        Label("Core", systemImage: "cpu.fill")
                    }
                    .tag(0)

                ArmoryTabView(engine: engine)
                    .tabItem {
                        Label("Armory", systemImage: "shield.lefthalf.filled")
                    }
                    .tag(1)

                CallsTabView(engine: engine, showSettings: $showSettings)
                    .tabItem {
                        Label("Calls", systemImage: "phone.fill")
                    }
                    .tag(2)
            }
            .tint(engine.activePersona.accent)
        }
        .fullScreenCover(isPresented: $engine.isInCall) {
            LiveCallOverlay(engine: engine)
        }
        .sheet(isPresented: $showSettings) {
            SettingsSheet(engine: engine)
        }
    }
}

// MARK: - Core Tab

private struct CoreTabView: View {
    @ObservedObject var engine: JarvisEngine
    @Binding var showSettings: Bool
    @State private var promptText = ""

    var body: some View {
        NavigationStack {
            ZStack {
                HudPalette.bg.ignoresSafeArea()
                RadialGradient(
                    colors: [engine.activeSuit.coreGlow.opacity(0.16), Color.clear],
                    center: .top,
                    startRadius: 20,
                    endRadius: 340
                )
                .ignoresSafeArea()

                VStack(spacing: 12) {
                    // Status & Header Bar
                    HStack(spacing: 12) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("JARVIS REBORN")
                                .font(.caption.weight(.bold))
                                .tracking(2.0)
                                .foregroundStyle(engine.activePersona.accent)
                            Text("\(engine.activePersona.displayName) · \(engine.activeSuit.displayName)")
                                .font(.headline.weight(.semibold))
                                .foregroundStyle(.white)
                                .lineLimit(1)
                        }
                        Spacer()
                        HStack(spacing: 6) {
                            Circle()
                                .fill(statusColor)
                                .frame(width: 8, height: 8)
                            Text(engine.statusLine)
                                .font(.caption2.weight(.bold))
                                .foregroundStyle(statusColor)
                        }
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(statusColor.opacity(0.14), in: Capsule())

                        Button {
                            showSettings = true
                        } label: {
                            Image(systemName: "gearshape.fill")
                                .font(.system(size: 18))
                                .foregroundStyle(.white.opacity(0.85))
                                .frame(width: 44, height: 44)
                                .background(HudPalette.surface, in: Circle())
                        }
                        .accessibilityLabel("Open Settings")
                    }
                    .padding(.horizontal)

                    // Realistic Suit Stage
                    ZStack {
                        Circle()
                            .stroke(engine.activeSuit.coreGlow.opacity(0.22), style: StrokeStyle(lineWidth: 1, dash: [6, 6]))
                            .frame(width: 215, height: 215)
                        Circle()
                            .stroke(engine.activePersona.accent.opacity(0.16), lineWidth: 1)
                            .frame(width: 245, height: 245)

                        SuitCanvasView(
                            suit: engine.activeSuit,
                            isSpeaking: engine.isSpeaking,
                            isListening: engine.isListening,
                            animated: true
                        )
                        .frame(width: 205, height: 270)
                    }
                    .frame(maxWidth: .infinity)
                    .frame(height: 275)

                    // Persona Selector
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(JarvisPersona.allCases) { persona in
                                let selected = engine.activePersona == persona
                                Button {
                                    engine.selectPersona(persona)
                                } label: {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(persona.shortName)
                                            .font(.subheadline.weight(.semibold))
                                        Text(persona.tagline)
                                            .font(.caption2)
                                            .opacity(0.75)
                                    }
                                    .foregroundStyle(selected ? Color.black : Color.white)
                                    .padding(.horizontal, 14)
                                    .padding(.vertical, 8)
                                    .background(
                                        selected ? persona.accent : HudPalette.surface,
                                        in: RoundedRectangle(cornerRadius: 12)
                                    )
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 12)
                                            .stroke(selected ? persona.accent : HudPalette.border, lineWidth: 1)
                                    )
                                }
                            }
                        }
                        .padding(.horizontal)
                    }

                    // Active Response & Transcript Card
                    VStack(alignment: .leading, spacing: 8) {
                        if !engine.transcript.isEmpty {
                            Text("“\(engine.transcript)”")
                                .font(.caption.italic())
                                .foregroundStyle(engine.activePersona.accent)
                                .lineLimit(2)
                        }
                        Text(engine.latestReply)
                            .font(.subheadline)
                            .foregroundStyle(.white.opacity(0.92))
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(14)
                    .background(HudPalette.surface, in: RoundedRectangle(cornerRadius: 16))
                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(HudPalette.border, lineWidth: 1))
                    .padding(.horizontal)

                    Spacer(minLength: 4)

                    // Command Input & Voice Trigger
                    HStack(spacing: 10) {
                        TextField("Ask \(engine.activePersona.shortName) or say a suit...", text: $promptText)
                            .textFieldStyle(.plain)
                            .foregroundStyle(.white)
                            .padding(.horizontal, 14)
                            .padding(.vertical, 12)
                            .background(HudPalette.surface, in: RoundedRectangle(cornerRadius: 14))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(HudPalette.border, lineWidth: 1))
                            .submitLabel(.send)
                            .onSubmit(submitPrompt)

                        if !promptText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                            Button(action: submitPrompt) {
                                Image(systemName: "arrow.up")
                                    .font(.headline.weight(.bold))
                                    .foregroundStyle(.black)
                                    .frame(width: 48, height: 48)
                                    .background(engine.activePersona.accent, in: Circle())
                            }
                            .accessibilityLabel("Send Command")
                        } else {
                            Button {
                                engine.toggleListening()
                            } label: {
                                Image(systemName: engine.isListening ? "stop.fill" : "mic.fill")
                                    .font(.headline.weight(.bold))
                                    .foregroundStyle(engine.isListening ? Color.white : Color.black)
                                    .frame(width: 48, height: 48)
                                    .background(
                                        engine.isListening ? Color.red : engine.activePersona.accent,
                                        in: Circle()
                                    )
                            }
                            .accessibilityLabel(engine.isListening ? "Stop Listening" : "Start Voice Command")
                        }

                        Button {
                            engine.startCall()
                        } label: {
                            Image(systemName: "phone.fill")
                                .font(.headline)
                                .foregroundStyle(.white)
                                .frame(width: 48, height: 48)
                                .background(Color.green.opacity(0.85), in: Circle())
                        }
                        .accessibilityLabel("Start Live Voice Call")
                    }
                    .padding(.horizontal)
                    .padding(.bottom, 10)
                }
            }
            .toolbar(.hidden, for: .navigationBar)
        }
    }

    private var statusColor: Color {
        if engine.isListening { return .red }
        if engine.isThinking { return .orange }
        if engine.isSpeaking { return engine.activePersona.accent }
        return .green
    }

    private func submitPrompt() {
        let text = promptText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else { return }
        promptText = ""
        Task { await engine.send(text) }
    }
}

// MARK: - Armory Tab

private struct ArmoryTabView: View {
    @ObservedObject var engine: JarvisEngine
    private let columns = [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)]

    var body: some View {
        NavigationStack {
            ZStack {
                HudPalette.bg.ignoresSafeArea()
                ScrollView {
                    VStack(alignment: .leading, spacing: 14) {
                        Text("18 armored suits — tap to equip on your Core HUD and live calls.")
                            .font(.subheadline)
                            .foregroundStyle(HudPalette.textDim)
                            .padding(.horizontal)

                        LazyVGrid(columns: columns, spacing: 12) {
                            ForEach(JarvisSuit.allCases) { suit in
                                let active = engine.activeSuit == suit
                                Button {
                                    engine.selectSuit(suit)
                                } label: {
                                    VStack(spacing: 8) {
                                        ZStack(alignment: .topTrailing) {
                                            RoundedRectangle(cornerRadius: 12)
                                                .fill(
                                                    RadialGradient(
                                                        colors: [suit.coreGlow.opacity(0.22), Color.black.opacity(0.35)],
                                                        center: .center,
                                                        startRadius: 8,
                                                        endRadius: 85
                                                    )
                                                )
                                                .frame(height: 148)

                                            SuitCanvasView(suit: suit, animated: false)
                                                .frame(height: 142)
                                                .frame(maxWidth: .infinity)

                                            if active {
                                                Image(systemName: "checkmark.circle.fill")
                                                    .foregroundStyle(suit.coreGlow)
                                                    .padding(8)
                                            }
                                        }
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(suit.displayName)
                                                .font(.subheadline.weight(.semibold))
                                                .foregroundStyle(.white)
                                                .lineLimit(1)
                                            Text(suit.tagline)
                                                .font(.caption2)
                                                .foregroundStyle(HudPalette.textDim)
                                                .lineLimit(1)
                                        }
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                    }
                                    .padding(10)
                                    .background(active ? HudPalette.surfaceHi : HudPalette.surface, in: RoundedRectangle(cornerRadius: 16))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 16)
                                            .stroke(active ? suit.coreGlow : HudPalette.border, lineWidth: active ? 1.8 : 1)
                                    )
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(.horizontal)
                        .padding(.bottom, 16)
                    }
                    .padding(.top, 8)
                }
            }
            .navigationTitle("Armory")
            .toolbarColorScheme(.dark, for: .navigationBar)
        }
    }
}

// MARK: - Calls Tab

private struct CallsTabView: View {
    @ObservedObject var engine: JarvisEngine
    @Binding var showSettings: Bool
    @State private var customCode = ""
    @State private var copiedPersona: JarvisPersona?

    var body: some View {
        NavigationStack {
            ZStack {
                HudPalette.bg.ignoresSafeArea()
                ScrollView {
                    VStack(spacing: 16) {
                        // Primary Live Call Banner
                        VStack(alignment: .leading, spacing: 12) {
                            HStack(spacing: 12) {
                                SuitCanvasView(suit: engine.activeSuit, animated: false)
                                    .frame(width: 64, height: 86)
                                VStack(alignment: .leading, spacing: 4) {
                                    Text("Direct AI Voice Line")
                                        .font(.caption.weight(.bold))
                                        .foregroundStyle(engine.activePersona.accent)
                                    Text(engine.activePersona.displayName)
                                        .font(.title3.weight(.bold))
                                        .foregroundStyle(.white)
                                    Text(engine.activePersona.formattedNumber(countryCode: engine.countryCode))
                                        .font(.subheadline.monospaced())
                                        .foregroundStyle(HudPalette.textDim)
                                }
                                Spacer()
                            }

                            Button {
                                engine.startCall()
                            } label: {
                                Label("Talk Live with \(engine.activePersona.shortName)", systemImage: "phone.fill")
                                    .font(.headline.weight(.semibold))
                                    .foregroundStyle(.black)
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 13)
                                    .background(engine.activePersona.accent, in: RoundedRectangle(cornerRadius: 14))
                            }
                        }
                        .padding(16)
                        .background(HudPalette.surface, in: RoundedRectangle(cornerRadius: 18))
                        .overlay(RoundedRectangle(cornerRadius: 18).stroke(HudPalette.border, lineWidth: 1))

                        // Global Country Code Picker
                        VStack(alignment: .leading, spacing: 12) {
                            HStack {
                                Label("Global Country Code", systemImage: "globe")
                                    .font(.headline)
                                    .foregroundStyle(.white)
                                Spacer()
                                Menu {
                                    ForEach(globalCountryCodes) { option in
                                        Button {
                                            engine.setCountryCode(option.code)
                                            customCode = option.code
                                        } label: {
                                            Text("\(option.code)  \(option.label) — \(option.name)")
                                        }
                                    }
                                } label: {
                                    HStack(spacing: 6) {
                                        Text(engine.countryCode)
                                            .font(.subheadline.weight(.bold).monospaced())
                                        Image(systemName: "chevron.down")
                                            .font(.caption)
                                    }
                                    .foregroundStyle(.black)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 8)
                                    .background(engine.activePersona.accent, in: Capsule())
                                }
                            }

                            HStack(spacing: 10) {
                                TextField("+965", text: $customCode)
                                    .keyboardType(.phonePad)
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 10)
                                    .background(HudPalette.surfaceHi, in: RoundedRectangle(cornerRadius: 10))
                                    .onAppear { customCode = engine.countryCode }

                                Button("Apply Code") {
                                    engine.setCountryCode(customCode)
                                    customCode = engine.countryCode
                                }
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(.white)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 10)
                                .background(HudPalette.surfaceHi, in: RoundedRectangle(cornerRadius: 10))
                                .overlay(RoundedRectangle(cornerRadius: 10).stroke(HudPalette.border, lineWidth: 1))
                            }

                            ScrollView(.horizontal, showsIndicators: false) {
                                HStack(spacing: 8) {
                                    ForEach(["+965", "+44", "+1", "+971", "+966", "+20", "+91"], id: \.self) { code in
                                        let active = engine.countryCode == code
                                        Button {
                                            engine.setCountryCode(code)
                                            customCode = code
                                        } label: {
                                            Text(code)
                                                .font(.caption.weight(.bold).monospaced())
                                                .foregroundStyle(active ? Color.black : Color.white)
                                                .padding(.horizontal, 12)
                                                .padding(.vertical, 7)
                                                .background(active ? engine.activePersona.accent : HudPalette.surfaceHi, in: Capsule())
                                        }
                                    }
                                }
                            }
                        }
                        .padding(16)
                        .background(HudPalette.surface, in: RoundedRectangle(cornerRadius: 18))
                        .overlay(RoundedRectangle(cornerRadius: 18).stroke(HudPalette.border, lineWidth: 1))

                        // All 6 Global AI Directory Lines
                        VStack(alignment: .leading, spacing: 10) {
                            Text("All 6 AI Lines")
                                .font(.headline)
                                .foregroundStyle(.white)

                            ForEach(JarvisPersona.allCases) { persona in
                                let number = persona.formattedNumber(countryCode: engine.countryCode)
                                HStack(spacing: 10) {
                                    Circle()
                                        .fill(persona.accent)
                                        .frame(width: 10, height: 10)
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(persona.displayName)
                                            .font(.subheadline.weight(.semibold))
                                            .foregroundStyle(.white)
                                        Text(number)
                                            .font(.caption.monospaced())
                                            .foregroundStyle(HudPalette.textDim)
                                    }
                                    Spacer()

                                    Button {
                                        UIPasteboard.general.string = number
                                        copiedPersona = persona
                                        DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) {
                                            if copiedPersona == persona { copiedPersona = nil }
                                        }
                                    } label: {
                                        Image(systemName: copiedPersona == persona ? "checkmark" : "doc.on.doc")
                                            .foregroundStyle(.white)
                                            .frame(width: 40, height: 40)
                                            .background(HudPalette.surfaceHi, in: Circle())
                                    }
                                    .accessibilityLabel("Copy \(persona.shortName) number")

                                    Button {
                                        engine.activePersona = persona
                                        engine.startCall()
                                    } label: {
                                        Image(systemName: "phone.fill")
                                            .foregroundStyle(.black)
                                            .frame(width: 40, height: 40)
                                            .background(persona.accent, in: Circle())
                                    }
                                    .accessibilityLabel("Call \(persona.shortName) live")
                                }
                                .padding(12)
                                .background(HudPalette.surfaceHi.opacity(0.65), in: RoundedRectangle(cornerRadius: 12))
                            }
                        }
                        .padding(16)
                        .background(HudPalette.surface, in: RoundedRectangle(cornerRadius: 18))
                        .overlay(RoundedRectangle(cornerRadius: 18).stroke(HudPalette.border, lineWidth: 1))

                        if engine.apiKey.isEmpty {
                            Button {
                                showSettings = true
                            } label: {
                                Label("Add Gemini API Key in Settings for Live Replies", systemImage: "key.fill")
                                    .font(.footnote.weight(.semibold))
                                    .foregroundStyle(.orange)
                                    .frame(maxWidth: .infinity)
                                    .padding(12)
                                    .background(Color.orange.opacity(0.12), in: RoundedRectangle(cornerRadius: 12))
                            }
                        }

                        Text("Note: The 555-01XX numbers are fictional demo contact IDs and cannot be dialed over your SIM carrier. Tap Talk Live or the phone button above for real two-way AI voice calls.")
                            .font(.caption)
                            .foregroundStyle(HudPalette.textDim)
                            .multilineTextAlignment(.center)
                            .padding(.horizontal, 8)
                    }
                    .padding()
                }
            }
            .navigationTitle("Calls")
            .toolbarColorScheme(.dark, for: .navigationBar)
        }
    }
}

// MARK: - Live Call Overlay

private struct LiveCallOverlay: View {
    @ObservedObject var engine: JarvisEngine

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [HudPalette.bg, engine.activeSuit.primaryDark.opacity(0.65), HudPalette.bg],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            VStack(spacing: 20) {
                VStack(spacing: 6) {
                    Text(engine.activePersona.displayName)
                        .font(.title.weight(.bold))
                        .foregroundStyle(.white)
                    Text(engine.activePersona.formattedNumber(countryCode: engine.countryCode))
                        .font(.subheadline.monospaced())
                        .foregroundStyle(HudPalette.textDim)
                    Text(formattedDuration)
                        .font(.headline.monospacedDigit())
                        .foregroundStyle(engine.activePersona.accent)
                        .padding(.top, 2)
                }
                .padding(.top, 36)

                SuitCanvasView(
                    suit: engine.activeSuit,
                    isSpeaking: engine.isSpeaking,
                    isListening: engine.isListening,
                    animated: true
                )
                .frame(width: 240, height: 320)

                VStack(spacing: 8) {
                    Text(engine.statusLine)
                        .font(.caption.weight(.bold))
                        .tracking(2)
                        .foregroundStyle(engine.activePersona.accent)

                    Text(engine.isListening && !engine.transcript.isEmpty ? engine.transcript : engine.latestReply)
                        .font(.body)
                        .foregroundStyle(.white.opacity(0.92))
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 24)
                        .lineLimit(4)
                }

                Spacer()

                HStack(spacing: 28) {
                    Button {
                        engine.toggleListening()
                    } label: {
                        Image(systemName: engine.isListening ? "mic.fill" : "mic.slash.fill")
                            .font(.title2)
                            .foregroundStyle(.white)
                            .frame(width: 64, height: 64)
                            .background(engine.isListening ? engine.activePersona.accent.opacity(0.35) : HudPalette.surfaceHi, in: Circle())
                    }
                    .accessibilityLabel("Toggle Microphone")

                    Button {
                        engine.endCall()
                    } label: {
                        Image(systemName: "phone.down.fill")
                            .font(.title2)
                            .foregroundStyle(.white)
                            .frame(width: 72, height: 72)
                            .background(Color.red, in: Circle())
                    }
                    .accessibilityLabel("End Call")

                    Button {
                        engine.speak(engine.latestReply)
                    } label: {
                        Image(systemName: "speaker.wave.2.fill")
                            .font(.title2)
                            .foregroundStyle(.white)
                            .frame(width: 64, height: 64)
                            .background(HudPalette.surfaceHi, in: Circle())
                    }
                    .accessibilityLabel("Replay Last Reply")
                }
                .padding(.bottom, 44)
            }
        }
    }

    private var formattedDuration: String {
        String(format: "%02d:%02d", engine.callDuration / 60, engine.callDuration % 60)
    }
}

// MARK: - Settings Sheet

private struct SettingsSheet: View {
    @ObservedObject var engine: JarvisEngine
    @Environment(\.dismiss) private var dismiss

    @State private var nameDraft = ""
    @State private var keyDraft = ""
    @State private var savedBanner = false

    var body: some View {
        NavigationStack {
            Form {
                Section("Profile") {
                    TextField("Your Name", text: $nameDraft)
                }

                Section {
                    SecureField("Gemini API Key", text: $keyDraft)
                        .autocorrectionDisabled()
                        .textInputAutocapitalization(.never)
                    Button("Save API Key to Keychain") {
                        engine.apiKey = keyDraft
                        engine.setUserName(nameDraft)
                        savedBanner = true
                    }
                    if savedBanner {
                        Text("Saved securely in iOS Keychain.")
                            .font(.caption)
                            .foregroundStyle(.green)
                    }
                } header: {
                    Text("Live Gemini AI")
                } footer: {
                    Text("Create a free Gemini API key at aistudio.google.com and paste it here. It is stored only in your iPhone Keychain.")
                }

                Section("Default Country Code") {
                    Picker("Region", selection: Binding(
                        get: { engine.countryCode },
                        set: { engine.setCountryCode($0) }
                    )) {
                        ForEach(globalCountryCodes) { option in
                            Text("\(option.code) \(option.label) — \(option.name)")
                                .tag(option.code)
                        }
                    }
                }

                Section("Audio") {
                    Button("Test \(engine.activePersona.shortName) Voice") {
                        engine.speak(engine.activePersona.greeting)
                    }
                }

                Section("iPhone Sideload Info") {
                    Text("Because Apple restricts floating overlays over other apps and requires signed installs, this iOS edition runs full-screen with all 18 suits, 6 voices, and live AI calls. Unsigned .ipa builds can be installed with Sideloadly or AltStore (free Apple IDs refresh every 7 days).")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Settings")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") {
                        engine.setUserName(nameDraft)
                        if !keyDraft.isEmpty {
                            engine.apiKey = keyDraft
                        }
                        dismiss()
                    }
                }
            }
            .onAppear {
                nameDraft = engine.userName
                keyDraft = engine.apiKey
            }
        }
        .preferredColorScheme(.dark)
    }
}
