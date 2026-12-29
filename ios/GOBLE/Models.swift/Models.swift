import SwiftUI
import UserNotifications

// GOBLE native iOS — models, persistence and the same server as Android.
// Server: https://goble.mido11mb.workers.dev  Maker: Mido. No counter.

enum ThemeMode: String, Codable, CaseIterable {
    case system, light, dark, amoled
    var label: String {
        switch self { case .system: return "تلقائي"; case .light: return "فاتح"
        case .dark: return "داكن"; case .amoled: return "أسود AMOLED" }
    }
}
enum ResponseStyle: String, Codable, CaseIterable {
    case concise, balanced, detailed
    var label: String { self == .concise ? "مختصر" : self == .balanced ? "متوازن" : "مفصل" }
    var hint: String {
        self == .concise ? "ردود قصيرة ومباشرة" : self == .balanced ? "توازن بين الإيجاز والتفصيل" : "شرح موسّع مع أمثلة"
    }
    var prompt: String {
        self == .concise ? "أجب بإيجاز شديد ومباشرة." : self == .balanced ? "أجب بتوازن بين الإيجاز والتفصيل." : "أجب بتفصيل موسّع مع أمثلة عند الحاجة."
    }
}
struct ModelOption: Identifiable { var id, name, desc: String }
let MODELS: [ModelOption] = [
    .init(id: "gemini-3.5-flash-lite", name: "GOBLE سريع", desc: "استجابة سريعة ومتوازنة للاستخدام اليومي"),
    .init(id: "gemini-2.5-pro", name: "GOBLE متعمق", desc: "تحليل أعمق للبرمجة والمسائل المعقدة"),
    .init(id: "gemini-3.5-flash-lite-lite", name: "GOBLE خفيف", desc: "أقل استهلاك وأسرع رد للأسئلة القصيرة"),
]
struct Suggestion: Codable, Identifiable, Hashable {
    var id = UUID().uuidString; var title: String; var prompt: String
}
let DEFAULT_SUGGESTIONS: [Suggestion] = [
    .init(title: "اشرح مفهوماً", prompt: "اشرح لي مبدأ عمل الحوسبة السحابية بأسلوب مبسط مع مثال يومي."),
    .init(title: "اكتب كوداً", prompt: "اكتب دالة Kotlin نظيفة للتحقق من صحة البريد الإلكتروني مع مثال استخدام."),
    .init(title: "قارن بخطة", prompt: "أعد جدول مقارنة بين العمل الحر والعمل الوظيفي من حيث المرونة والاستقرار."),
    .init(title: "لخّص نصاً", prompt: "لخّص لي أهم خطوات تنظيم يوم عمل هادئ في 5 نقاط واضحة."),
]
struct Attachment: Codable, Identifiable, Hashable {
    var id = UUID().uuidString; var name: String; var mime: String; var kind: String; var file: String
}
struct Message: Codable, Identifiable, Hashable {
    var id = UUID().uuidString; var role: String; var text: String; var date = Date()
    var attachments: [Attachment] = []; var liked: Int = 0; var saved: Bool = false; var edited: Bool = false
}
struct Conversation: Codable, Identifiable, Hashable {
    var id = UUID().uuidString; var title: String = "محادثة جديدة"; var date = Date()
    var messages: [Message] = []; var pinned: Bool = false
    var projectId: String? = nil; var assistantId: String? = nil
}
struct Artifact: Codable, Identifiable, Hashable {
    var id = UUID().uuidString; var title: String; var html: String; var versions: [String] = []
    var date = Date(); var convId: String = ""
}
struct Project: Codable, Identifiable, Hashable {
    var id = UUID().uuidString; var name: String; var desc: String = ""; var instructions: String = ""; var color: String = "#E8762D"
}
struct Assistant: Codable, Identifiable, Hashable {
    var id = UUID().uuidString; var name: String; var desc: String = ""; var instructions: String = ""; var emoji: String = "🤖"
}
struct MemoryNote: Codable, Identifiable, Hashable { var id = UUID().uuidString; var text: String; var date = Date() }
struct SavedMsg: Codable, Identifiable, Hashable {
    var id = UUID().uuidString; var convId: String; var msgId: String; var preview: String; var date = Date()
}
struct Reminder: Codable, Identifiable, Hashable {
    var id = UUID().uuidString; var title: String; var date: Date; var done: Bool = false
}
struct Prefs: Codable {
    var themeMode: ThemeMode = .amoled
    var accentPresetId: String = "custom"
    var customAccentHex: String = "#E8762D"
    var fontScale: Double = 1
    var responseStyle: ResponseStyle = .balanced
    var demoMode: Bool = false
    var memoryEnabled: Bool = true
    var webSearchEnabled: Bool = true
    var biometricLockEnabled: Bool = false
    var soundEffectsEnabled: Bool = true
    var motionLevel: MotionLevel = .full
    var ambientEffectsEnabled: Bool = true
    var displayName: String = ""
    var chatBackground: String? = nil
    var chatBackgroundKind: String = "image"
    var homeBackground: String? = nil
    var homeBackgroundKind: String = "image"
    var backgroundTasksEnabled: Bool = true
    var hasOnboarded: Bool = false
    var homeSuggestions: [Suggestion] = DEFAULT_SUGGESTIONS
    var customInstructions: String = ""
    var aboutUser: String = ""
    var pin: String = ""
    var modelId: String = "gemini-3.5-flash-lite"
    var activeProjectId: String? = nil
    var activeAssistantId: String? = nil
}

func docsURL() -> URL { FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0] }
func saveFile(_ data: Data, _ name: String) -> String {
    let url = docsURL().appendingPathComponent(name)
    try? data.write(to: url)
    return name
}
func fileURL(_ name: String?) -> URL? {
    guard let name, !name.isEmpty else { return nil }
    let url = docsURL().appendingPathComponent(name)
    return FileManager.default.fileExists(atPath: url.path) ? url : nil
}

final class Store: ObservableObject {
    @Published var prefs = Prefs() { didSet { persist("prefs", prefs) } }
    @Published var convs: [Conversation] = [] { didSet { persist("convs", convs) } }
    @Published var artifacts: [Artifact] = [] { didSet { persist("artifacts", artifacts) } }
    @Published var projects: [Project] = [] { didSet { persist("projects", projects) } }
    @Published var assistants: [Assistant] = [] { didSet { persist("assistants", assistants) } }
    @Published var memory: [MemoryNote] = [] { didSet { persist("memory", memory) } }
    @Published var saved: [SavedMsg] = [] { didSet { persist("saved", saved) } }
    @Published var reminders: [Reminder] = [] { didSet { persist("reminders", reminders) } }
    @Published var toast: String? = nil
    @Published var serverOnline: Bool? = nil
    @Published var latestVersion: String? = nil
    @Published var updateURL: String? = nil
    private var loading = true
    init() {
        prefs = load("prefs", Prefs())
        convs = load("convs", [])
        artifacts = load("artifacts", [])
        projects = load("projects", [])
        assistants = load("assistants", [])
        memory = load("memory", [])
        saved = load("saved", [])
        reminders = load("reminders", [])
        loading = false
    }
    private func load<T: Decodable>(_ key: String, _ fallback: T) -> T {
        guard let data = UserDefaults.standard.data(forKey: "goble." + key),
              let value = try? JSONDecoder().decode(T.self, from: data) else { return fallback }
        return value
    }
    private func persist<T: Encodable>(_ key: String, _ value: T) {
        if loading { return }
        if let data = try? JSONEncoder().encode(value) {
            UserDefaults.standard.set(data, forKey: "goble." + key)
        }
    }
    func showToast(_ text: String) {
        toast = text
        DispatchQueue.main.asyncAfter(deadline: .now() + 2.2) { [weak self] in
            if self?.toast == text { self?.toast = nil }
        }
    }
    var model: ModelOption { MODELS.first(where: { $0.id == prefs.modelId }) ?? MODELS[0] }
    var activeProject: Project? { projects.first(where: { $0.id == prefs.activeProjectId }) }
    var activeAssistant: Assistant? { assistants.first(where: { $0.id == prefs.activeAssistantId }) }
    func systemPrompt() -> String {
        var parts = ["أنت GOBLE، مساعد ذكي بالعربية. صانعك ومطوّرك هو Mido. إذا سُئلت عن صانعك فأجب: صنعني وطوّرني Mido.", prefs.responseStyle.prompt]
        if !prefs.displayName.isEmpty { parts.append("اسم المستخدم: \(prefs.displayName)") }
        if !prefs.aboutUser.isEmpty { parts.append("عن المستخدم: \(prefs.aboutUser)") }
        if !prefs.customInstructions.isEmpty { parts.append(prefs.customInstructions) }
        if prefs.memoryEnabled, !memory.isEmpty {
            parts.append("ذاكرة المستخدم:\n" + memory.map { "- \($0.text)" }.joined(separator: "\n"))
        }
        if let p = activeProject {
            parts.append("المشروع الحالي: \(p.name). \(p.desc) \(p.instructions)")
        }
        if let a = activeAssistant {
            parts.append("أنت الآن المساعد \(a.name). \(a.desc) \(a.instructions)")
        }
        return parts.joined(separator: "\n")
    }
    func exportData() -> Data {
        let obj: [String: Any] = [
            "maker": "Mido", "version": "1.3",
            "conversations": convs.map { ["id": $0.id, "title": $0.title, "messages": $0.messages.map { ["role": $0.role, "text": $0.text] }] },
            "projects": projects.map { ["name": $0.name, "description": $0.desc, "instructions": $0.instructions] },
            "assistants": assistants.map { ["name": $0.name, "description": $0.desc, "instructions": $0.instructions] },
            "memory": memory.map { $0.text },
            "artifacts": artifacts.map { ["title": $0.title, "html": $0.html] },
        ]
        return (try? JSONSerialization.data(withJSONObject: obj, options: [.prettyPrinted])) ?? Data()
    }
    func clearAll() {
        convs = []; artifacts = []; projects = []; assistants = []; memory = []; saved = []; reminders = []
        let keepOnboarded = prefs.hasOnboarded
        prefs = Prefs(); prefs.hasOnboarded = keepOnboarded
    }
    func scheduleReminder(_ r: Reminder) {
        let center = UNUserNotificationCenter.current()
        center.requestAuthorization(options: [.alert, .sound, .badge]) { granted, _ in
            guard granted else { return }
            let content = UNMutableNotificationContent()
            content.title = "GOBLE"; content.body = r.title; content.sound = .default
            let comps = Calendar.current.dateComponents([.year, .month, .day, .hour, .minute], from: r.date)
            let trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: false)
            center.add(UNNotificationRequest(identifier: r.id, content: content, trigger: trigger))
        }
    }
    func checkServer() {
        Task { @MainActor in
            serverOnline = await GobleAPI.health()
            if let v = await GobleAPI.version() { latestVersion = v.0; updateURL = v.1 }
        }
    }
    var updateAvailable: Bool {
        guard let latest = latestVersion else { return false }
        return compareVersion(latest, "1.3") > 0
    }
}

func compareVersion(_ a: String, _ b: String) -> Int {
    let pa = a.split(separator: ".").map { Int($0) ?? 0 }
    let pb = b.split(separator: ".").map { Int($0) ?? 0 }
    for i in 0..<max(pa.count, pb.count) {
        let x = i < pa.count ? pa[i] : 0, y = i < pb.count ? pb[i] : 0
        if x != y { return x > y ? 1 : -1 }
    }
    return 0
}

enum GobleAPI {
    static let base = "https://goble.mido11mb.workers.dev"
    static let ipaURL = "https://github.com/mido-mb/goble-downloads/releases/download/ios/GOBLE.ipa"
    static let apkFallback = "https://github.com/mido-mb/goble-downloads/releases/latest/download/GOBLE.apk"
    static func health() async -> Bool {
        guard let url = URL(string: base + "/health"),
              let (_, resp) = try? await URLSession.shared.data(from: url),
              let http = resp as? HTTPURLResponse else { return false }
        return http.statusCode == 200
    }
    static func version() async -> (String, String?)? {
        guard let url = URL(string: base + "/version"),
              let (data, _) = try? await URLSession.shared.data(from: url),
              let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
        let latest = (obj["latestVersionName"] as? String) ?? (obj["version"] as? String) ?? ""
        if latest.isEmpty { return nil }
        return (latest, obj["updateUrl"] as? String)
    }
    static func contentsJSON(_ messages: [Message]) -> [[String: Any]] {
        messages.map { m in
            var parts: [[String: Any]] = []
            if !m.text.isEmpty { parts.append(["text": m.text]) }
            for att in m.attachments where att.kind != "text" {
                if let url = fileURL(att.file), let data = try? Data(contentsOf: url) {
                    parts.append(["inlineData": ["mimeType": att.mime, "data": data.base64EncodedString()]])
                }
            }
            if parts.isEmpty { parts.append(["text": " "]) }
            return ["role": m.role == "user" ? "user" : "model", "parts": parts]
        }
    }
    static func chat(messages: [Message], system: String, webSearch: Bool, model: String,
                     onDelta: @escaping (String) -> Void) async throws -> String {
        let body: [String: Any] = [
            "contents": contentsJSON(messages),
            "systemInstruction": ["parts": [["text": system]]],
            "webSearch": webSearch, "modelName": model,
        ]
        let data = try JSONSerialization.data(withJSONObject: body)
        do {
            return try await stream(data: data, onDelta: onDelta)
        } catch is CancellationError {
            throw CancellationError()
        } catch {
            return try await taskFallback(data: data, onDelta: onDelta)
        }
    }
    private static func stream(data: Data, onDelta: @escaping (String) -> Void) async throws -> String {
        var req = URLRequest(url: URL(string: base + "/v1/chat/stream")!)
        req.httpMethod = "POST"; req.httpBody = data
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.timeoutInterval = 120
        let (bytes, resp) = try await URLSession.shared.bytes(for: req)
        guard let http = resp as? HTTPURLResponse, http.statusCode == 200 else {
            throw URLError(.badServerResponse)
        }
        var full = ""
        for try await line in bytes.lines {
            try Task.checkCancellation()
            guard line.hasPrefix("data:") else { continue }
            let payload = String(line.dropFirst(5)).trimmingCharacters(in: .whitespaces)
            if payload == "[DONE]" || payload.isEmpty { continue }
            guard let d = payload.data(using: .utf8),
                  let obj = try? JSONSerialization.jsonObject(with: d) as? [String: Any],
                  let candidates = obj["candidates"] as? [[String: Any]],
                  let content = candidates.first?["content"] as? [String: Any],
                  let parts = content["parts"] as? [[String: Any]] else { continue }
            for part in parts {
                if let t = part["text"] as? String, !t.isEmpty {
                    full += t
                    let snapshot = full
                    await MainActor.run { onDelta(snapshot) }
                }
            }
        }
        if full.isEmpty { throw URLError(.cannotParseResponse) }
        return full
    }
    private static func taskFallback(data: Data, onDelta: @escaping (String) -> Void) async throws -> String {
        var req = URLRequest(url: URL(string: base + "/tasks")!)
        req.httpMethod = "POST"; req.httpBody = data
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.timeoutInterval = 60
        let (d, _) = try await URLSession.shared.data(for: req)
        guard let obj = try? JSONSerialization.jsonObject(with: d) as? [String: Any],
              let id = obj["id"] as? String else { throw URLError(.badServerResponse) }
        for _ in 0..<90 {
            try Task.checkCancellation()
            try await Task.sleep(nanoseconds: 2_000_000_000)
            guard let url = URL(string: base + "/tasks/" + id),
                  let (pd, _) = try? await URLSession.shared.data(from: url),
                  let p = try? JSONSerialization.jsonObject(with: pd) as? [String: Any] else { continue }
            if (p["status"] as? String) == "done", let result = p["result"] as? String {
                await MainActor.run { onDelta(result) }
                return result
            }
            if (p["status"] as? String) == "error" { break }
        }
        throw URLError(.timedOut)
    }
}

func isMakerQuestion(_ text: String) -> Bool {
    let t = text.lowercased()
    return t.contains("من صنعك") || t.contains("من صانعك") || t.contains("من طورك")
        || t.contains("من طوّرك") || t.contains("who made you") || t.contains("who created you")
}
func greetingText(name: String) -> String {
    let h = Calendar.current.component(.hour, from: Date())
    let g: String
    switch h {
    case 5...11: g = "صباح الخير"
    case 12...16: g = "طاب يومك"
    case 17...20: g = "مساء الخير"
    default: g = "أهلاً بك"
    }
    return name.isEmpty ? g : "\(g)، \(name)"
}
func extractHTML(_ text: String) -> String? {
    if let start = text.range(of: "```html"), let end = text.range(of: "```", range: start.upperBound..<text.endIndex) {
        let html = String(text[start.upperBound..<end.lowerBound]).trimmingCharacters(in: .whitespacesAndNewlines)
        return html.isEmpty ? nil : html
    }
    let lower = text.lowercased()
    if lower.contains("<!doctype html") || lower.contains("<html") { return text }
    return nil
}
