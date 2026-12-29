import SwiftUI
import PhotosUI
import AVFoundation
import UniformTypeIdentifiers

// GOBLE native iOS — chat engine, message actions, composer (GobleChatScreen.kt /
// GobleComposerBar.kt equivalent). Same server, maker Mido, no counter.

@MainActor
final class ChatEngine: ObservableObject {
    @Published var conv = Conversation()
    @Published var isTemp = false
    @Published var generating = false
    @Published var errorText: String? = nil
    private var task: Task<Void, Never>? = nil
    func newChat(temp: Bool = false) {
        stop()
        conv = Conversation()
        isTemp = temp
        errorText = nil
    }
    func open(_ c: Conversation) { stop(); conv = c; isTemp = false; errorText = nil }
    func persist(_ store: Store) {
        if isTemp || conv.messages.isEmpty { return }
        if let i = store.convs.firstIndex(where: { $0.id == conv.id }) { store.convs[i] = conv }
        else { store.convs.insert(conv, at: 0) }
    }
    func send(text: String, attachments: [Attachment] = [], store: Store) {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty && attachments.isEmpty { return }
        if conv.messages.isEmpty {
            conv.title = String(trimmed.prefix(42)).isEmpty ? "محادثة جديدة" : String(trimmed.prefix(42))
            conv.projectId = store.prefs.activeProjectId
            conv.assistantId = store.prefs.activeAssistantId
        }
        conv.messages.append(Message(role: "user", text: trimmed, attachments: attachments))
        conv.date = Date()
        persist(store)
        generate(store: store)
    }
    func generate(store: Store) {
        stop()
        errorText = nil
        let lastUser = conv.messages.last(where: { $0.role == "user" })?.text ?? ""
        var assistant = Message(role: "model", text: "")
        conv.messages.append(assistant)
        let assistantId = assistant.id
        generating = true
        task = Task { @MainActor in
            defer { generating = false; persist(store) }
            if isMakerQuestion(lastUser) {
                await typeOut("صنعني وطوّرني Mido", id: assistantId, store: store)
                return
            }
            if store.prefs.demoMode {
                await typeOut("الوضع التجريبي: ردود محلية بدون سيرفر. سؤالك: \(lastUser)", id: assistantId, store: store)
                return
            }
            let history = conv.messages.filter { $0.id != assistantId && !$0.text.isEmpty || !$0.attachments.isEmpty }
            do {
                let full = try await GobleAPI.chat(messages: history, system: store.systemPrompt(),
                                                   webSearch: store.prefs.webSearchEnabled,
                                                   model: store.prefs.modelId) { [weak self] snapshot in
                    guard let self else { return }
                    if let i = self.conv.messages.firstIndex(where: { $0.id == assistantId }) {
                        self.conv.messages[i].text = snapshot
                    }
                }
                if let i = conv.messages.firstIndex(where: { $0.id == assistantId }) {
                    conv.messages[i].text = full
                }
                if let html = extractHTML(full) {
                    let title = conv.title.isEmpty ? "مخرجات GOBLE" : conv.title
                    if !store.artifacts.contains(where: { $0.html == html }) {
                        store.artifacts.insert(Artifact(title: title, html: html, versions: [html], convId: conv.id), at: 0)
                        store.showToast("تم حفظ المخرجات")
                    }
                }
            } catch is CancellationError {
                if let i = conv.messages.firstIndex(where: { $0.id == assistantId }), conv.messages[i].text.isEmpty {
                    conv.messages.remove(at: i)
                }
                store.showToast("تم إيقاف التوليد")
            } catch {
                if let i = conv.messages.firstIndex(where: { $0.id == assistantId }), conv.messages[i].text.isEmpty {
                    conv.messages.remove(at: i)
                }
                errorText = "تعذّر الاتصال بالسيرفر. تحقق من الإنترنت وحاول مجدداً"
            }
        }
    }
    private func typeOut(_ text: String, id: String, store: Store) async {
        var shown = ""
        for ch in text {
            if Task.isCancelled { return }
            shown.append(ch)
            if let i = conv.messages.firstIndex(where: { $0.id == id }) { conv.messages[i].text = shown }
            try? await Task.sleep(nanoseconds: 12_000_000)
        }
    }
    func stop() { task?.cancel(); task = nil; generating = false }
    func regenerate(store: Store) {
        if let last = conv.messages.last, last.role == "model" { conv.messages.removeLast() }
        generate(store: store)
    }
    func continueGenerating(store: Store) {
        conv.messages.append(Message(role: "user", text: "أكمل"))
        generate(store: store)
    }
    func editMessage(id: String, newText: String, store: Store) {
        guard let i = conv.messages.firstIndex(where: { $0.id == id }) else { return }
        conv.messages[i].text = newText
        conv.messages[i].edited = true
        conv.messages = Array(conv.messages.prefix(i + 1))
        persist(store)
        generate(store: store)
    }
    func askVoice(_ text: String, store: Store) async -> String {
        send(text: text, store: store)
        while generating { try? await Task.sleep(nanoseconds: 200_000_000) }
        return conv.messages.last(where: { $0.role == "model" })?.text ?? errorText ?? "تعذّر الاتصال بالسيرفر. تحقق من الإنترنت وحاول مجدداً"
    }
    func markdownExport() -> String {
        var out = "# \(conv.title)\n\n"
        for m in conv.messages {
            out += (m.role == "user" ? "**أنت:**\n" : "**GOBLE:**\n") + m.text + "\n\n"
        }
        out += "\n— GOBLE، صنع بواسطة Mido\n"
        return out
    }
}

struct MessageRow: View {
    @EnvironmentObject var store: Store
    var message: Message
    var palette: Palette
    var isLast: Bool
    var onRegenerate: () -> Void
    var onContinue: () -> Void
    var onEdit: (String) -> Void
    @State private var copied = false
    @State private var burstTrigger = 0
    @State private var regenSpin = false
    @State private var shareItems: [Any]? = nil
    @State private var showEdit = false
    @State private var editText = ""
    @State private var speaking = false
    private let synth = AVSpeechSynthesizer()
    var scale: CGFloat { CGFloat(store.prefs.fontScale) }
    var body: some View {
        Group {
            if message.role == "user" { userBubble } else { assistantBody }
        }
        .gEnter(0, store.prefs.motionLevel)
        .sheet(isPresented: Binding(get: { shareItems != nil }, set: { if !$0 { shareItems = nil } })) {
            if let items = shareItems { ShareSheet(items: items) }
        }
        .alert("تعديل الرسالة", isPresented: $showEdit) {
            TextField("تعديل الرسالة", text: $editText)
            Button("حفظ") { onEdit(editText) }
            Button("إلغاء", role: .cancel) {}
        }
    }
    var userBubble: some View {
        HStack {
            Spacer(minLength: 48)
            VStack(alignment: .leading, spacing: 6) {
                ForEach(message.attachments) { att in
                    HStack(spacing: 6) {
                        GIcon(name: att.kind == "image" ? "image" : att.kind == "video" ? "movie" : att.kind == "pdf" ? "picture_as_pdf" : "description",
                              size: 15, color: palette.acc)
                        Text(att.name).font(gFont(12, scale: scale)).foregroundColor(palette.sec).lineLimit(1)
                    }
                }
                if !message.text.isEmpty {
                    Text(message.text).font(gFont(15, scale: scale)).foregroundColor(palette.text)
                        .textSelection(.enabled)
                }
                if message.edited {
                    Text("معدّلة").font(gFont(10, scale: scale)).foregroundColor(palette.sec)
                }
            }
            .padding(.horizontal, 14).padding(.vertical, 10)
            .background(palette.alt)
            .clipShape(RoundedRectangle(cornerRadius: 20))
            .contextMenu {
                Button { editText = message.text; showEdit = true } label: { Label("تعديل", systemImage: "pencil") }
                Button { UIPasteboard.general.string = message.text; store.showToast("تم النسخ") } label: { Label("نسخ", systemImage: "doc.on.doc") }
            }
        }
    }
    var assistantBody: some View {
        VStack(alignment: .leading, spacing: 6) {
            if message.text.isEmpty {
                ThinkingView(palette: palette, level: store.prefs.motionLevel)
            } else {
                MarkdownView(text: message.text, palette: palette, scale: scale)
                    .textSelection(.enabled)
                actions
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
    var actions: some View {
        HStack(spacing: 2) {
            actionButton(copied ? nil : "content_copy", "نسخ") {
                UIPasteboard.general.string = message.text
                copied = true
                store.showToast("تم النسخ")
                DispatchQueue.main.asyncAfter(deadline: .now() + 1.8) { copied = false }
            }
            .overlay { if copied { CheckmarkView(color: palette.acc) } }
            actionButton("share", "مشاركة") { shareItems = [message.text] }
            actionButton(speaking ? "stop" : "volume_up", speaking ? "إيقاف الاستماع" : "استمع") {
                if speaking { synth.stopSpeaking(at: .immediate); speaking = false }
                else {
                    let u = AVSpeechUtterance(string: message.text)
                    u.voice = AVSpeechSynthesisVoice(language: "ar-SA")
                    synth.speak(u); speaking = true
                    DispatchQueue.main.asyncAfter(deadline: .now() + 30) { speaking = false }
                }
            }
            ZStack {
                actionButton("thumb_up", "إعجاب", active: message.liked == 1) {
                    burstTrigger += 1
                    updateLiked(message.liked == 1 ? 0 : 1)
                }
                LikeBurst(color: palette.acc, trigger: burstTrigger)
            }
            actionButton("thumb_down", "غير مفيد", active: message.liked == -1) {
                updateLiked(message.liked == -1 ? 0 : -1)
            }
            actionButton(message.saved ? "bookmark" : "bookmark_border", message.saved ? "إلغاء الحفظ" : "حفظ", active: message.saved) {
                toggleSaved()
            }
            if isLast {
                actionButton("refresh", "إعادة التوليد") {
                    withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: 0.46)) { regenSpin.toggle() }
                    onRegenerate()
                }
                .rotationEffect(.degrees(regenSpin ? 360 : 0))
                Button { onContinue() } label: {
                    Text("أكمل").font(gFont(13, .semibold, scale: scale)).foregroundColor(palette.acc)
                        .padding(.horizontal, 12).frame(height: 36)
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
            }
            Spacer()
        }
    }
    func actionButton(_ icon: String?, _ label: String, active: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Group {
                if let icon { GIcon(name: icon, size: 18, color: active ? palette.acc : palette.sec) }
                else { Color.clear.frame(width: 22, height: 22) }
            }
            .frame(width: 36, height: 36)
        }
        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
        .accessibilityLabel(label)
    }
    func updateLiked(_ value: Int) {
        NotificationCenter.default.post(name: .gobleUpdateMessage, object: nil,
                                        userInfo: ["id": message.id, "liked": value])
    }
    func toggleSaved() {
        NotificationCenter.default.post(name: .gobleToggleSaved, object: nil, userInfo: ["id": message.id])
    }
}

extension Notification.Name {
    static let gobleUpdateMessage = Notification.Name("gobleUpdateMessage")
    static let gobleToggleSaved = Notification.Name("gobleToggleSaved")
}

// MARK: - Composer (GobleComposerBar.kt equivalent)

let SLASH_COMMANDS: [(String, String, String)] = [
    ("/لخص", "تلخيص", "لخّص ما يلي في نقاط واضحة:\n"),
    ("/اشرح", "شرح", "اشرح ما يلي بأسلوب مبسط مع مثال:\n"),
    ("/كود", "برمجة", "اكتب كوداً نظيفاً مع شرح لما يلي:\n"),
    ("/ترجم", "ترجمة", "ترجم النص التالي بدقة وطبيعية:\n"),
    ("/نقاط", "نقاط", "حوّل ما يلي إلى نقاط مرتبة:\n"),
    ("/اختبار", "اختبار", "أنشئ اختباراً من 5 أسئلة حول:\n"),
    ("/مراجعة", "مراجعة", "راجع النص التالي وحسّنه مع الحفاظ على معناه:\n"),
    ("/جدول", "جدول", "أعد جدول مقارنة حول:\n"),
]

struct CameraPicker: UIViewControllerRepresentable {
    var onImage: (UIImage) -> Void
    @Environment(\.dismiss) var dismiss
    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        picker.delegate = context.coordinator
        return picker
    }
    func updateUIViewController(_ vc: UIImagePickerController, context: Context) {}
    func makeCoordinator() -> Coordinator { Coordinator(self) }
    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        var parent: CameraPicker
        init(_ parent: CameraPicker) { self.parent = parent }
        func imagePickerController(_ picker: UIImagePickerController,
                                   didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            if let img = info[.originalImage] as? UIImage { parent.onImage(img) }
            parent.dismiss()
        }
        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) { parent.dismiss() }
    }
}

struct ComposerView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    var generating: Bool
    var onSend: (String, [Attachment]) -> Void
    var onStop: () -> Void
    var onMic: () -> Void
    @State private var text: String = ""
    @State private var attachments: [Attachment] = []
    @State private var showAttach = false
    @State private var attachOpen = false
    @State private var photoItem: PhotosPickerItem? = nil
    @State private var videoItem: PhotosPickerItem? = nil
    @State private var showPhotoPicker = false
    @State private var showVideoPicker = false
    @State private var showCamera = false
    @State private var showFilePicker = false
    @State private var fileKind = "pdf"
    @FocusState private var focused: Bool
    var scale: CGFloat { CGFloat(store.prefs.fontScale) }
    var canSend: Bool { !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || !attachments.isEmpty }
    var body: some View {
        VStack(spacing: 8) {
            if text.hasPrefix("/") && !text.contains(" ") {
                slashMenu
            }
            if !attachments.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(attachments) { att in
                            HStack(spacing: 6) {
                                GIcon(name: att.kind == "image" ? "image" : att.kind == "video" ? "movie" : att.kind == "pdf" ? "picture_as_pdf" : "description",
                                      size: 15, color: palette.acc)
                                Text(att.name).font(gFont(12, scale: scale)).foregroundColor(palette.text).lineLimit(1)
                                Button {
                                    attachments.removeAll { $0.id == att.id }
                                } label: { GIcon(name: "close", size: 14, color: palette.sec) }
                                .accessibilityLabel("إزالة المرفق")
                            }
                            .padding(.horizontal, 10).padding(.vertical, 7)
                            .background(palette.alt)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                            .overlay(RoundedRectangle(cornerRadius: 12).stroke(palette.border, lineWidth: 1))
                        }
                    }
                    .padding(.horizontal, 16)
                }
            }
            HStack(alignment: .bottom, spacing: 6) {
                Button { onMic() } label: {
                    GIcon(name: "mic", size: 24, color: palette.sec).frame(width: 44, height: 44)
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                .accessibilityLabel("محادثة صوتية")
                ZStack(alignment: .leading) {
                    if text.isEmpty {
                        Text("اسأل GOBLE…").font(gFont(16, scale: scale)).foregroundColor(palette.sec)
                            .padding(.horizontal, 4)
                    }
                    TextField("", text: $text, axis: .vertical)
                        .font(gFont(16, scale: scale))
                        .foregroundColor(palette.text)
                        .tint(palette.acc)
                        .lineLimit(1...6)
                        .focused($focused)
                }
                .padding(.vertical, 11)
                Button {
                    withAnimation(Motion.anim(Motion.transition, store.prefs.motionLevel)) { attachOpen = true }
                    showAttach = true
                } label: {
                    GIcon(name: "add", size: 24, color: palette.sec)
                        .rotationEffect(.degrees(attachOpen ? Motion.attachRotate : 0))
                        .frame(width: 44, height: 44)
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                .accessibilityLabel("أرفق ملفاً")
                if generating {
                    Button { onStop() } label: {
                        GIcon(name: "stop", size: 20, color: palette.onAcc)
                            .frame(width: 44, height: 44)
                            .background(palette.acc).clipShape(Circle())
                    }
                    .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                    .accessibilityLabel("إيقاف")
                } else if canSend {
                    Button { send() } label: {
                        GIcon(name: "send", size: 20, color: palette.onAcc)
                            .scaleEffect(x: -1, y: 1)
                            .frame(width: 44, height: 44)
                            .background(palette.acc).clipShape(Circle())
                    }
                    .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                    .accessibilityLabel("إرسال")
                    .transition(.scale.combined(with: .opacity))
                }
            }
            .padding(.horizontal, 8).padding(.vertical, 6)
            .background(palette.surface.opacity(0.92))
            .clipShape(RoundedRectangle(cornerRadius: 28))
            .overlay(RoundedRectangle(cornerRadius: 28).stroke(palette.border, lineWidth: 1))
            .padding(.horizontal, 16)
            .animation(Motion.anim(Motion.transition, store.prefs.motionLevel), value: canSend)
            .animation(Motion.anim(Motion.transition, store.prefs.motionLevel), value: generating)
        }
        .padding(.bottom, 10).padding(.top, 6)
        .confirmationDialog("أرفق ملفاً", isPresented: $showAttach, titleVisibility: .visible) {
            Button("التقط صورة") { showCamera = true }
            Button("اختر صورة") { showPhotoPicker = true }
            Button("اختر فيديو") { showVideoPicker = true }
            Button("اختر ملف PDF") { fileKind = "pdf"; showFilePicker = true }
            Button("اختر ملفاً نصياً") { fileKind = "text"; showFilePicker = true }
            Button("إلغاء", role: .cancel) {}
        }
        .onChange(of: showAttach) { open in
            if !open { withAnimation(Motion.anim(Motion.transition, store.prefs.motionLevel)) { attachOpen = false } }
        }
        .photosPicker(isPresented: $showPhotoPicker, selection: $photoItem, matching: .images)
        .photosPicker(isPresented: $showVideoPicker, selection: $videoItem, matching: .videos)
        .onChange(of: photoItem) { item in loadPhoto(item, kind: "image", mime: "image/jpeg", ext: "jpg") }
        .onChange(of: videoItem) { item in loadPhoto(item, kind: "video", mime: "video/mp4", ext: "mp4") }
        .sheet(isPresented: $showCamera) {
            CameraPicker { img in
                if let data = img.jpegData(compressionQuality: 0.85) {
                    addAttachment(data: data, name: "صورة.jpg", mime: "image/jpeg", kind: "image", ext: "jpg")
                }
            }
        }
        .fileImporter(isPresented: $showFilePicker,
                      allowedContentTypes: fileKind == "pdf" ? [.pdf] : [.plainText, .text, .commaSeparatedText],
                      allowsMultipleSelection: false) { result in
            if case .success(let urls) = result, let url = urls.first {
                let scoped = url.startAccessingSecurityScopedResource()
                defer { if scoped { url.stopAccessingSecurityScopedResource() } }
                if let data = try? Data(contentsOf: url) {
                    if fileKind == "text", let content = String(data: data, encoding: .utf8) {
                        text += (text.isEmpty ? "" : "\n") + content
                        store.showToast("تمت إضافة النص")
                    } else {
                        addAttachment(data: data, name: url.lastPathComponent, mime: "application/pdf", kind: "pdf", ext: "pdf")
                    }
                } else {
                    store.showToast("تعذر قراءة المرفق")
                }
            }
        }
    }
    var slashMenu: some View {
        VStack(spacing: 0) {
            ForEach(SLASH_COMMANDS.filter { $0.0.hasPrefix(text) }, id: \.0) { cmd in
                Button {
                    text = cmd.2
                    focused = true
                } label: {
                    HStack(spacing: 10) {
                        Text(cmd.0).font(gMono(13, scale: scale)).foregroundColor(palette.acc)
                        Text(cmd.1).font(gFont(13, scale: scale)).foregroundColor(palette.text)
                        Spacer()
                    }
                    .padding(.horizontal, 14).frame(height: 44)
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
            }
        }
        .background(palette.surface)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
        .padding(.horizontal, 16)
        .transition(.opacity.combined(with: .move(edge: .bottom)))
    }
    func send() {
        let value = text
        let atts = attachments
        text = ""; attachments = []
        onSend(value, atts)
    }
    func loadPhoto(_ item: PhotosPickerItem?, kind: String, mime: String, ext: String) {
        guard let item else { return }
        Task { @MainActor in
            if let data = try? await item.loadTransferable(type: Data.self) {
                addAttachment(data: data, name: kind == "image" ? "صورة.jpg" : "فيديو.mp4", mime: mime, kind: kind, ext: ext)
            } else {
                store.showToast("تعذر قراءة المرفق")
            }
        }
    }
    func addAttachment(data: Data, name: String, mime: String, kind: String, ext: String) {
        if data.count > 4 * 1024 * 1024 {
            store.showToast("حجم الملف يتجاوز الحد المسموح (4 ميغابايت)")
            return
        }
        let file = saveFile(data, "att-\(UUID().uuidString).\(ext)")
        attachments.append(Attachment(name: name, mime: mime, kind: kind, file: file))
    }
}
