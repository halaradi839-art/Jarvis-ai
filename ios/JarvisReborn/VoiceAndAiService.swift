import Foundation
import AVFoundation
import Speech
import Security
import SwiftUI

enum KeychainStore {
    private static let service = "com.aistudio.jarvisreborn.gemini"
    private static let account = "apiKey"

    static func save(_ value: String) {
        let data = Data(value.trimmingCharacters(in: .whitespacesAndNewlines).utf8)
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account
        ]
        SecItemDelete(query as CFDictionary)
        guard !data.isEmpty else { return }
        var addQuery = query
        addQuery[kSecValueData as String] = data
        SecItemAdd(addQuery as CFDictionary, nil)
    }

    static func load() -> String {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var ref: AnyObject?
        guard SecItemCopyMatching(query as CFDictionary, &ref) == errSecSuccess,
              let data = ref as? Data,
              let value = String(data: data, encoding: .utf8) else {
            return ""
        }
        return value
    }
}

@MainActor
final class JarvisEngine: NSObject, ObservableObject, AVSpeechSynthesizerDelegate {
    @Published var messages: [ChatEntry] = []
    @Published var activePersona: JarvisPersona = .jarvis
    @Published var activeSuit: JarvisSuit = .crimsonGold
    @Published var countryCode: String = "+965"
    @Published var userName: String = "Commander"
    @Published var isListening = false
    @Published var isThinking = false
    @Published var isSpeaking = false
    @Published var isInCall = false
    @Published var callDuration = 0
    @Published var transcript = ""
    @Published var statusLine = "STANDBY"
    @Published var latestReply = JarvisPersona.jarvis.greeting

    private let synthesizer = AVSpeechSynthesizer()
    private let audioEngine = AVAudioEngine()
    private var recognitionRequest: SFSpeechAudioBufferRecognitionRequest?
    private var recognitionTask: SFSpeechRecognitionTask?
    private let speechRecognizer = SFSpeechRecognizer(locale: Locale.current)
    private var callTimer: Timer?

    var apiKey: String {
        get { KeychainStore.load() }
        set { KeychainStore.save(newValue) }
    }

    override init() {
        super.init()
        synthesizer.delegate = self
        userName = UserDefaults.standard.string(forKey: "jr_user_name") ?? "Commander"
        countryCode = UserDefaults.standard.string(forKey: "jr_country_code") ?? "+965"
        if let rawSuit = UserDefaults.standard.string(forKey: "jr_suit"),
           let savedSuit = JarvisSuit(rawValue: rawSuit) {
            activeSuit = savedSuit
        }
        if let rawPersona = UserDefaults.standard.string(forKey: "jr_persona"),
           let savedPersona = JarvisPersona(rawValue: rawPersona) {
            activePersona = savedPersona
            latestReply = savedPersona.greeting
        }
    }

    func selectPersona(_ persona: JarvisPersona) {
        activePersona = persona
        UserDefaults.standard.set(persona.rawValue, forKey: "jr_persona")
        latestReply = persona.greeting
        speak(persona.greeting)
    }

    func selectSuit(_ suit: JarvisSuit) {
        activeSuit = suit
        UserDefaults.standard.set(suit.rawValue, forKey: "jr_suit")
    }

    func setCountryCode(_ raw: String) {
        let normalized = normalizeCountryCode(raw)
        countryCode = normalized
        UserDefaults.standard.set(normalized, forKey: "jr_country_code")
    }

    func setUserName(_ name: String) {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        userName = trimmed.isEmpty ? "Commander" : trimmed
        UserDefaults.standard.set(userName, forKey: "jr_user_name")
    }

    func startCall() {
        isInCall = true
        callDuration = 0
        callTimer?.invalidate()
        callTimer = Timer.scheduledTimer(withTimeInterval: 1.0, repeats: true) { [weak self] _ in
            Task { @MainActor in
                self?.callDuration += 1
            }
        }
        let opener = activePersona.greeting
        latestReply = opener
        speak(opener)
    }

    func endCall() {
        isInCall = false
        callTimer?.invalidate()
        callTimer = nil
        stopListening()
        synthesizer.stopSpeaking(at: .immediate)
        statusLine = "STANDBY"
    }

    func toggleListening() {
        if isListening {
            stopListening()
            let prompt = transcript.trimmingCharacters(in: .whitespacesAndNewlines)
            if !prompt.isEmpty {
                Task { await send(prompt) }
            }
        } else {
            startListening()
        }
    }

    func startListening() {
        synthesizer.stopSpeaking(at: .immediate)
        SFSpeechRecognizer.requestAuthorization { [weak self] authStatus in
            Task { @MainActor in
                guard let self, authStatus == .authorized else {
                    self?.statusLine = "MIC DENIED"
                    return
                }
                self.beginRecording()
            }
        }
    }

    private func beginRecording() {
        recognitionTask?.cancel()
        recognitionTask = nil

        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord, mode: .spokenAudio, options: [.defaultToSpeaker, .allowBluetooth])
            try session.setActive(true, options: .notifyOthersOnDeactivation)
        } catch {
            statusLine = "AUDIO ERR"
            return
        }

        let request = SFSpeechAudioBufferRecognitionRequest()
        request.shouldReportPartialResults = true
        recognitionRequest = request
        transcript = ""

        let inputNode = audioEngine.inputNode
        inputNode.removeTap(onBus: 0)
        let format = inputNode.outputFormat(forBus: 0)
        inputNode.installTap(onBus: 0, bufferSize: 1024, format: format) { buffer, _ in
            request.append(buffer)
        }

        audioEngine.prepare()
        do {
            try audioEngine.start()
            isListening = true
            statusLine = "LISTENING"
        } catch {
            statusLine = "MIC ERR"
            return
        }

        recognitionTask = speechRecognizer?.recognitionTask(with: request) { [weak self] result, error in
            Task { @MainActor in
                guard let self else { return }
                if let result {
                    self.transcript = result.bestTranscription.formattedString
                    if result.isFinal {
                        let text = self.transcript
                        self.stopListening()
                        if !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                            await self.send(text)
                        }
                    }
                }
                if error != nil && self.isListening {
                    self.stopListening()
                }
            }
        }
    }

    func stopListening() {
        if audioEngine.isRunning {
            audioEngine.stop()
            audioEngine.inputNode.removeTap(onBus: 0)
        }
        recognitionRequest?.endAudio()
        recognitionRequest = nil
        recognitionTask?.cancel()
        recognitionTask = nil
        isListening = false
        if !isThinking && !isSpeaking {
            statusLine = "STANDBY"
        }
    }

    func send(_ rawPrompt: String) async {
        let prompt = rawPrompt.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !prompt.isEmpty else { return }
        messages.append(.init(isUser: true, text: prompt))
        transcript = ""
        isThinking = true
        statusLine = "PROCESSING"

        let lower = prompt.lowercased()
        if let match = JarvisSuit.allCases.first(where: { lower.contains($0.displayName.lowercased()) }) {
            selectSuit(match)
            let reply = "Equipping \(match.displayName), \(userName)."
            finishReply(reply)
            return
        }

        let key = apiKey
        guard !key.isEmpty else {
            finishReply("Add your Gemini API key in Settings to connect live AI replies.")
            return
        }

        do {
            let reply = try await callGemini(apiKey: key, prompt: prompt)
            finishReply(reply)
        } catch {
            finishReply("Signal fault: \(error.localizedDescription)")
        }
    }

    private func finishReply(_ reply: String) {
        isThinking = false
        latestReply = reply
        messages.append(.init(isUser: false, text: reply))
        speak(reply)
    }

    func speak(_ text: String) {
        synthesizer.stopSpeaking(at: .immediate)
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback, mode: .spokenAudio, options: [.defaultToSpeaker])
        try? session.setActive(true)

        let utterance = AVSpeechUtterance(string: text)
        utterance.rate = activePersona.voiceRate
        utterance.pitchMultiplier = activePersona.voicePitch
        utterance.voice = AVSpeechSynthesisVoice(language: activePersona == .jarvis ? "en-GB" : "en-US")
        isSpeaking = true
        statusLine = "TRANSMITTING"
        synthesizer.speak(utterance)
    }

    nonisolated func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didFinish utterance: AVSpeechUtterance) {
        Task { @MainActor in
            self.isSpeaking = false
            self.statusLine = "STANDBY"
            if self.isInCall && !self.isThinking {
                self.startListening()
            }
        }
    }

    private func callGemini(apiKey: String, prompt: String) async throws -> String {
        guard let url = URL(string: "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=\(apiKey)") else {
            throw URLError(.badURL)
        }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.timeoutInterval = 20

        let body: [String: Any] = [
            "systemInstruction": [
                "parts": [["text": "\(activePersona.systemPrompt) Address the user as \(userName) occasionally."]]
            ],
            "contents": [
                ["role": "user", "parts": [["text": prompt]]]
            ]
        ]
        request.httpBody = try JSONSerialization.data(withJSONObject: body)

        let (data, response) = try await URLSession.shared.data(for: request)
        guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
            throw NSError(domain: "Gemini", code: -1, userInfo: [NSLocalizedDescriptionKey: "Check your Gemini API key in Settings."])
        }
        guard let json = try JSONSerialization.jsonObject(with: data) as? [String: Any],
              let candidates = json["candidates"] as? [[String: Any]],
              let content = candidates.first?["content"] as? [String: Any],
              let parts = content["parts"] as? [[String: Any]],
              let text = parts.first?["text"] as? String else {
            return "No response received."
        }
        return text.trimmingCharacters(in: .whitespacesAndNewlines)
    }
}
