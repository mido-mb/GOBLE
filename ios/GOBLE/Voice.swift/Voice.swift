import SwiftUI
import Speech
import AVFoundation

// GOBLE native iOS — live voice loop (listen -> silence 1.6s -> think -> speak -> listen).
// Exact state strings and orb from the Android app. Maker: Mido.

final class VoiceEngine: NSObject, ObservableObject, AVSpeechSynthesizerDelegate {
    @Published var state: VoiceState = .idle
    @Published var transcript: String = ""
    @Published var amplitude: CGFloat = 0
    @Published var errorText: String? = nil
    var onFinal: ((String) -> Void)? = nil
    var onSpoken: (() -> Void)? = nil
    private let recognizer = SFSpeechRecognizer(locale: Locale(identifier: "ar-SA")) ?? SFSpeechRecognizer()
    private var request: SFSpeechAudioBufferRecognitionRequest?
    private var task: SFSpeechRecognitionTask?
    private let audio = AVAudioEngine()
    private let synth = AVSpeechSynthesizer()
    private var silenceTimer: Timer?
    override init() { super.init(); synth.delegate = self }
    func requestAndStart() {
        SFSpeechRecognizer.requestAuthorization { [weak self] status in
            DispatchQueue.main.async {
                guard let self else { return }
                if status != .authorized {
                    self.errorText = "يلزم إذن الميكروفون لاستخدام الصوت"
                    self.state = .idle
                    return
                }
                AVAudioSession.sharedInstance().requestRecordPermission { granted in
                    DispatchQueue.main.async {
                        if granted { self.startListening() }
                        else { self.errorText = "يلزم إذن الميكروفون لاستخدام الصوت"; self.state = .idle }
                    }
                }
            }
        }
    }
    func startListening() {
        stopRecognition()
        errorText = nil
        transcript = ""
        guard let recognizer, recognizer.isAvailable else {
            errorText = "المحادثة الصوتية غير مدعومة على هذا الجهاز"
            state = .idle
            return
        }
        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.playAndRecord, mode: .default, options: [.defaultToSpeaker, .allowBluetooth])
            try session.setActive(true)
            let req = SFSpeechAudioBufferRecognitionRequest()
            req.shouldReportPartialResults = true
            if recognizer.supportsOnDeviceRecognition { req.requiresOnDeviceRecognition = false }
            request = req
            let input = audio.inputNode
            let format = input.outputFormat(forBus: 0)
            input.removeTap(onBus: 0)
            input.installTap(onBus: 0, bufferSize: 1024, format: format) { [weak self] buffer, _ in
                req.append(buffer)
                self?.updateAmplitude(buffer)
            }
            audio.prepare()
            try audio.start()
            state = .listening
            task = recognizer.recognitionTask(with: req) { [weak self] result, error in
                guard let self else { return }
                if let result {
                    DispatchQueue.main.async {
                        self.transcript = result.bestTranscription.formattedString
                        self.armSilenceTimer()
                        if result.isFinal { self.finishListening() }
                    }
                }
                if error != nil {
                    DispatchQueue.main.async {
                        if self.state == .listening, !self.transcript.isEmpty { self.finishListening() }
                    }
                }
            }
        } catch {
            errorText = "يلزم إذن الميكروفون لاستخدام الصوت"
            state = .idle
        }
    }
    private func updateAmplitude(_ buffer: AVAudioPCMBuffer) {
        guard let data = buffer.floatChannelData?[0] else { return }
        let frames = Int(buffer.frameLength)
        if frames == 0 { return }
        var sum: Float = 0
        for i in 0..<frames { sum += data[i] * data[i] }
        let rms = sqrt(sum / Float(frames))
        DispatchQueue.main.async { self.amplitude = min(1, CGFloat(rms) * 6) }
    }
    private func armSilenceTimer() {
        silenceTimer?.invalidate()
        silenceTimer = Timer.scheduledTimer(withTimeInterval: 1.6, repeats: false) { [weak self] _ in
            self?.finishListening()
        }
    }
    func finishListening() {
        let text = transcript.trimmingCharacters(in: .whitespacesAndNewlines)
        stopRecognition()
        if text.isEmpty { state = .idle; return }
        state = .thinking
        onFinal?(text)
    }
    func stopRecognition() {
        silenceTimer?.invalidate(); silenceTimer = nil
        if audio.isRunning { audio.stop(); audio.inputNode.removeTap(onBus: 0) }
        request?.endAudio(); request = nil
        task?.cancel(); task = nil
        amplitude = 0
    }
    func speak(_ text: String) {
        stopRecognition()
        state = .speaking
        let clean = text.replacingOccurrences(of: "```", with: " ")
            .replacingOccurrences(of: "**", with: "")
            .replacingOccurrences(of: "#", with: "")
        let utterance = AVSpeechUtterance(string: clean)
        utterance.voice = AVSpeechSynthesisVoice(language: "ar-SA") ?? AVSpeechSynthesisVoice(language: "ar")
        utterance.rate = 0.5
        synth.speak(utterance)
    }
    func stopAll() {
        stopRecognition()
        if synth.isSpeaking { synth.stopSpeaking(at: .immediate) }
        state = .idle
    }
    func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didFinish utterance: AVSpeechUtterance) {
        DispatchQueue.main.async { self.onSpoken?() }
    }
    func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didCancel utterance: AVSpeechUtterance) {
        DispatchQueue.main.async { if self.state == .speaking { self.state = .idle } }
    }
}

struct VoiceSheet: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    var ask: (String) async -> String
    @StateObject private var engine = VoiceEngine()
    @Environment(\.dismiss) var dismiss
    @State private var reply: String = ""
    var stateText: String {
        if let err = engine.errorText { return err }
        switch engine.state {
        case .listening: return "أستمع إليك…"
        case .thinking: return "يفكر…"
        case .speaking: return "GOBLE يتحدث… اضغط للمقاطعة والتحدث"
        case .idle: return "اضغط على الكرة الصوتية للتحدث مباشرة مع GOBLE"
        }
    }
    var body: some View {
        ZStack {
            palette.bg.ignoresSafeArea()
            AmbientView(palette: palette, dark: true, enabled: store.prefs.ambientEffectsEnabled, level: store.prefs.motionLevel)
            VStack(spacing: 18) {
                Text("محادثة صوتية")
                    .font(gFont(20, .semibold, scale: CGFloat(store.prefs.fontScale)))
                    .foregroundColor(palette.text)
                    .padding(.top, 28)
                Spacer()
                Button {
                    if engine.state == .speaking || engine.state == .thinking {
                        engine.stopAll(); engine.requestAndStart()
                    } else if engine.state == .listening {
                        engine.finishListening()
                    } else {
                        engine.requestAndStart()
                    }
                } label: {
                    VoiceOrb(state: engine.state, amplitude: engine.amplitude, palette: palette,
                             size: 136, level: store.prefs.motionLevel)
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                Text(stateText)
                    .font(gFont(14, scale: CGFloat(store.prefs.fontScale)))
                    .foregroundColor(engine.errorText == nil ? palette.sec : palette.error)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 32)
                if !engine.transcript.isEmpty {
                    Text(engine.transcript)
                        .font(gFont(16, .medium, scale: CGFloat(store.prefs.fontScale)))
                        .foregroundColor(palette.text)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 28)
                }
                if !reply.isEmpty {
                    ScrollView {
                        Text(reply)
                            .font(gFont(14, scale: CGFloat(store.prefs.fontScale)))
                            .foregroundColor(palette.sec)
                            .multilineTextAlignment(.center)
                            .padding(.horizontal, 28)
                    }
                    .frame(maxHeight: 150)
                }
                Spacer()
                Button {
                    engine.stopAll(); dismiss()
                } label: {
                    Text("إنهاء")
                        .font(gFont(15, .semibold))
                        .foregroundColor(palette.onAcc)
                        .frame(maxWidth: .infinity).frame(height: 52)
                        .background(palette.acc)
                        .clipShape(RoundedRectangle(cornerRadius: 16))
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                .padding(.horizontal, 24).padding(.bottom, 28)
            }
        }
        .environment(\.layoutDirection, .rightToLeft)
        .onAppear {
            engine.onFinal = { text in
                Task { @MainActor in
                    let answer = await ask(text)
                    reply = answer
                    engine.speak(answer)
                }
            }
            engine.onSpoken = { engine.requestAndStart() }
            engine.requestAndStart()
        }
        .onDisappear { engine.stopAll() }
    }
}
