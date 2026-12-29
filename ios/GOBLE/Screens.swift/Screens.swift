import SwiftUI
import PhotosUI
import LocalAuthentication

// GOBLE native iOS — artifacts, workspace, personalization, settings,
// onboarding, PIN lock, update sheet. Exact strings from strings.xml.
// Maker: Mido. No counter.

struct PageHeader: View {
    var title: String
    var subtitle: String? = nil
    var palette: Palette
    var scale: CGFloat = 1
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).font(gFont(24, .bold, scale: scale)).foregroundColor(palette.text)
            if let subtitle {
                Text(subtitle).font(gFont(12, scale: scale)).foregroundColor(palette.sec)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct ListCard: View {
    var icon: String
    var title: String
    var subtitle: String
    var palette: Palette
    var active: Bool = false
    var scale: CGFloat = 1
    var body: some View {
        HStack(spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 14).fill(palette.alt).frame(width: 44, height: 44)
                GIcon(name: icon, size: 22, color: palette.acc)
            }
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(gFont(14, .semibold, scale: scale)).foregroundColor(palette.text).lineLimit(1)
                if !subtitle.isEmpty {
                    Text(subtitle).font(gFont(12, scale: scale)).foregroundColor(palette.sec).lineLimit(2)
                }
            }
            Spacer()
            if active { GIcon(name: "check_circle", size: 20, color: palette.acc) }
        }
        .padding(14)
        .background(active ? palette.accSoft : palette.surface)
        .clipShape(RoundedRectangle(cornerRadius: 18))
        .overlay(RoundedRectangle(cornerRadius: 18).stroke(active ? palette.acc.opacity(0.45) : palette.border, lineWidth: 1))
    }
}

// MARK: - Artifacts / outputs

struct ArtifactsView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    @State private var query = ""
    @State private var sort = "الكل"
    @State private var selected: Artifact? = nil
    var filtered: [Artifact] {
        var list = store.artifacts.filter { query.isEmpty || $0.title.localizedCaseInsensitiveContains(query) }
        switch sort {
        case "الأحدث": list.sort { $0.date > $1.date }
        case "الأقدم": list.sort { $0.date < $1.date }
        case "أ-ي": list.sort { $0.title < $1.title }
        default: break
        }
        return list
    }
    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                PageHeader(title: "المخرجات والتحرير", palette: palette, scale: CGFloat(store.prefs.fontScale))
                HStack(spacing: 8) {
                    GIcon(name: "search", size: 18, color: palette.sec)
                    TextField("ابحث في المخرجات…", text: $query)
                        .font(gFont(14)).foregroundColor(palette.text).tint(palette.acc)
                }
                .padding(.horizontal, 14).padding(.vertical, 11)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.border, lineWidth: 1))
                HStack(spacing: 8) {
                    ForEach(["الكل", "الأحدث", "الأقدم", "أ-ي"], id: \.self) { option in
                        Button { sort = option } label: {
                            Text(option).font(gFont(13, .medium))
                                .foregroundColor(sort == option ? palette.onAcc : palette.text)
                                .padding(.horizontal, 14).frame(height: 36)
                                .background(sort == option ? palette.acc : palette.alt)
                                .clipShape(Capsule())
                        }
                        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                    }
                    Spacer()
                }
                if filtered.isEmpty {
                    EmptyState(icon: "code", title: "لا توجد مخرجات بعد",
                               subtitle: "اطلب من GOBLE إنشاء صفحة أو لعبة وستظهر هنا",
                               palette: palette, level: store.prefs.motionLevel)
                } else {
                    ForEach(Array(filtered.enumerated()), id: \.element.id) { i, artifact in
                        Button { selected = artifact } label: {
                            ListCard(icon: "code", title: artifact.title,
                                     subtitle: "\(artifact.versions.count) إصدار • \(artifact.date.formatted(date: .abbreviated, time: .shortened))",
                                     palette: palette, scale: CGFloat(store.prefs.fontScale))
                        }
                        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                        .gEnter(i, store.prefs.motionLevel)
                        .contextMenu {
                            Button(role: .destructive) {
                                store.artifacts.removeAll { $0.id == artifact.id }
                            } label: { Label("حذف", systemImage: "trash") }
                        }
                    }
                }
            }
            .padding(16)
            .frame(maxWidth: 720).frame(maxWidth: .infinity)
        }
        .sheet(item: $selected) { artifact in
            ArtifactDetail(artifactId: artifact.id, palette: palette)
                .environmentObject(store)
                .environment(\.layoutDirection, .rightToLeft)
        }
    }
}

struct ArtifactDetail: View {
    @EnvironmentObject var store: Store
    var artifactId: String
    var palette: Palette
    @State private var tab = "المعاينة"
    @State private var editPrompt = ""
    @State private var busy = false
    @State private var shareItems: [Any]? = nil
    @State private var renameText = ""
    @State private var showRename = false
    @Environment(\.dismiss) var dismiss
    var artifact: Artifact? { store.artifacts.first(where: { $0.id == artifactId }) }
    var body: some View {
        ZStack {
            palette.bg.ignoresSafeArea()
            if let artifact {
                VStack(spacing: 12) {
                    HStack(spacing: 8) {
                        Text(artifact.title).font(gFont(18, .semibold)).foregroundColor(palette.text).lineLimit(1)
                        Spacer()
                        iconButton("edit", "إعادة تسمية") { renameText = artifact.title; showRename = true }
                        iconButton("share", "مشاركة") { shareItems = [artifact.html] }
                        iconButton("delete", "حذف") {
                            store.artifacts.removeAll { $0.id == artifact.id }; dismiss()
                        }
                        iconButton("close", "إغلاق") { dismiss() }
                    }
                    HStack(spacing: 8) {
                        ForEach(["المعاينة", "الكود", "تحرير", "الإصدارات"], id: \.self) { option in
                            Button { tab = option } label: {
                                Text(option).font(gFont(13, .medium))
                                    .foregroundColor(tab == option ? palette.onAcc : palette.text)
                                    .padding(.horizontal, 14).frame(height: 38)
                                    .background(tab == option ? palette.acc : palette.alt)
                                    .clipShape(Capsule())
                            }
                            .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                        }
                        Spacer()
                    }
                    Group {
                        if tab == "المعاينة" {
                            VStack(spacing: 8) {
                                WebPreview(html: artifact.html)
                                    .clipShape(RoundedRectangle(cornerRadius: 18))
                                    .overlay(RoundedRectangle(cornerRadius: 18).stroke(palette.border, lineWidth: 1))
                                Text("معاينة معزولة: بلا إنترنت أو وصول للملفات أو جسور JavaScript.")
                                    .font(gFont(11)).foregroundColor(palette.sec)
                            }
                        } else if tab == "الكود" {
                            ScrollView {
                                Text(artifact.html).font(gMono(12)).foregroundColor(palette.text)
                                    .textSelection(.enabled)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .padding(14)
                                    .environment(\.layoutDirection, .leftToRight)
                            }
                            .background(palette.alt)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                        } else if tab == "تحرير" {
                            VStack(spacing: 12) {
                                Text("تعديل بالذكاء الاصطناعي").font(gFont(16, .semibold)).foregroundColor(palette.text)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                GField(label: "صف التعديل الذي تريده…", text: $editPrompt, palette: palette, lines: 3)
                                if busy { ThinkingView(palette: palette, level: store.prefs.motionLevel) }
                                PrimaryButton(title: "إصدار جديد", palette: palette, enabled: !editPrompt.isEmpty && !busy) {
                                    Task { await aiEdit(artifact) }
                                }
                                Spacer()
                            }
                        } else {
                            ScrollView {
                                VStack(spacing: 10) {
                                    ForEach(Array(artifact.versions.enumerated().reversed()), id: \.offset) { i, version in
                                        Button {
                                            if let idx = store.artifacts.firstIndex(where: { $0.id == artifact.id }) {
                                                store.artifacts[idx].html = version
                                            }
                                            tab = "المعاينة"
                                        } label: {
                                            ListCard(icon: "code", title: "الإصدار \(i + 1)",
                                                     subtitle: version == artifact.html ? "الحالي" : "اضغط للاستعادة",
                                                     palette: palette, active: version == artifact.html)
                                        }
                                        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                                    }
                                }
                            }
                        }
                    }
                    .frame(maxHeight: .infinity)
                }
                .padding(18)
            }
        }
        .sheet(isPresented: Binding(get: { shareItems != nil }, set: { if !$0 { shareItems = nil } })) {
            if let items = shareItems { ShareSheet(items: items) }
        }
        .alert("إعادة تسمية", isPresented: $showRename) {
            TextField("إعادة تسمية", text: $renameText)
            Button("حفظ") {
                if let i = store.artifacts.firstIndex(where: { $0.id == artifactId }) {
                    store.artifacts[i].title = renameText
                }
            }
            Button("إلغاء", role: .cancel) {}
        }
    }
    func iconButton(_ icon: String, _ label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            GIcon(name: icon, size: 19, color: icon == "delete" ? palette.error : palette.sec)
                .frame(width: 40, height: 40).background(palette.alt).clipShape(Circle())
        }
        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
        .accessibilityLabel(label)
    }
    func aiEdit(_ artifact: Artifact) async {
        busy = true
        let prompt = "عدّل صفحة HTML التالية حسب الطلب، وأعد كود HTML كاملاً فقط داخل كتلة ```html:\nالطلب: \(editPrompt)\n\n\(artifact.html)"
        do {
            let answer = try await GobleAPI.chat(messages: [Message(role: "user", text: prompt)],
                                                 system: store.systemPrompt(), webSearch: false,
                                                 model: store.prefs.modelId) { _ in }
            if let html = extractHTML(answer),
               let i = store.artifacts.firstIndex(where: { $0.id == artifact.id }) {
                store.artifacts[i].html = html
                store.artifacts[i].versions.append(html)
                store.artifacts[i].date = Date()
                editPrompt = ""
                tab = "المعاينة"
                store.showToast("تم إنشاء إصدار جديد")
            }
        } catch {
            store.showToast("تعذّر الاتصال بالسيرفر. تحقق من الإنترنت وحاول مجدداً")
        }
        busy = false
    }
}

// MARK: - Workspace

struct ProjectsView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    @State private var showNew = false
    @State private var name = ""; @State private var desc = ""; @State private var instructions = ""
    var body: some View {
        workspaceList(title: "المشاريع", newTitle: "مشروع جديد",
                      emptyTitle: "لا توجد مشاريع بعد",
                      emptySubtitle: "أنشئ مشروعاً لتجميع تعليماته وملفاته في مكان واحد.",
                      icon: "folder", showNew: $showNew) {
            ForEach(Array(store.projects.enumerated()), id: \.element.id) { i, project in
                Button {
                    store.prefs.activeProjectId = store.prefs.activeProjectId == project.id ? nil : project.id
                } label: {
                    ListCard(icon: "folder", title: project.name, subtitle: project.desc, palette: palette,
                             active: store.prefs.activeProjectId == project.id, scale: CGFloat(store.prefs.fontScale))
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                .gEnter(i, store.prefs.motionLevel)
                .contextMenu {
                    Button { store.prefs.activeProjectId = project.id } label: { Label("تفعيل", systemImage: "checkmark.circle") }
                    Button { store.prefs.activeProjectId = nil } label: { Label("إيقاف", systemImage: "xmark.circle") }
                    Button(role: .destructive) { store.projects.removeAll { $0.id == project.id } } label: { Label("حذف", systemImage: "trash") }
                }
            }
        }
        .sheet(isPresented: $showNew) {
            ToolSheetShell(title: "مشروع جديد", palette: palette) {
                GField(label: "اسم المشروع", text: $name, palette: palette)
                GField(label: "وصف المشروع", text: $desc, palette: palette)
                GField(label: "تعليمات المشروع", text: $instructions, palette: palette, lines: 4)
                PrimaryButton(title: "حفظ", palette: palette, enabled: !name.isEmpty) {
                    store.projects.insert(Project(name: name, desc: desc, instructions: instructions), at: 0)
                    name = ""; desc = ""; instructions = ""; showNew = false
                }
            }
            .environmentObject(store).environment(\.layoutDirection, .rightToLeft)
        }
    }
}

struct AssistantsView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    @State private var showNew = false
    @State private var name = ""; @State private var desc = ""; @State private var instructions = ""; @State private var emoji = "🤖"
    var body: some View {
        workspaceList(title: "المساعدون المخصصون", newTitle: "مساعد جديد",
                      emptyTitle: "لا يوجد مساعدون مخصصون",
                      emptySubtitle: "أنشئ مساعداً مخصصاً باسم وأيقونة وتعليمات تناسب عملك.",
                      icon: "smart_toy", showNew: $showNew) {
            ForEach(Array(store.assistants.enumerated()), id: \.element.id) { i, assistant in
                Button {
                    store.prefs.activeAssistantId = store.prefs.activeAssistantId == assistant.id ? nil : assistant.id
                } label: {
                    ListCard(icon: "smart_toy", title: "\(assistant.emoji) \(assistant.name)", subtitle: assistant.desc,
                             palette: palette, active: store.prefs.activeAssistantId == assistant.id,
                             scale: CGFloat(store.prefs.fontScale))
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                .gEnter(i, store.prefs.motionLevel)
                .contextMenu {
                    Button { store.prefs.activeAssistantId = assistant.id } label: { Label("تفعيل", systemImage: "checkmark.circle") }
                    Button { store.prefs.activeAssistantId = nil } label: { Label("إيقاف", systemImage: "xmark.circle") }
                    Button(role: .destructive) { store.assistants.removeAll { $0.id == assistant.id } } label: { Label("حذف", systemImage: "trash") }
                }
            }
        }
        .sheet(isPresented: $showNew) {
            ToolSheetShell(title: "مساعد جديد", palette: palette) {
                GField(label: "اسم المساعد", text: $name, palette: palette)
                GField(label: "أيقونة (رمز تعبيري)", text: $emoji, palette: palette)
                GField(label: "وصف المساعد", text: $desc, palette: palette)
                GField(label: "تعليمات المساعد", text: $instructions, palette: palette, lines: 4)
                PrimaryButton(title: "حفظ", palette: palette, enabled: !name.isEmpty) {
                    store.assistants.insert(Assistant(name: name, desc: desc, instructions: instructions, emoji: emoji), at: 0)
                    name = ""; desc = ""; instructions = ""; emoji = "🤖"; showNew = false
                }
            }
            .environmentObject(store).environment(\.layoutDirection, .rightToLeft)
        }
    }
}

@ViewBuilder
func workspaceList<Content: View>(title: String, newTitle: String, emptyTitle: String, emptySubtitle: String,
                                  icon: String, showNew: Binding<Bool>, @ViewBuilder content: () -> Content) -> some View {
    WorkspaceShell(title: title, newTitle: newTitle, emptyTitle: emptyTitle, emptySubtitle: emptySubtitle,
                   icon: icon, showNew: showNew, content: content)
}

struct WorkspaceShell<Content: View>: View {
    @EnvironmentObject var store: Store
    var title, newTitle, emptyTitle, emptySubtitle, icon: String
    @Binding var showNew: Bool
    @ViewBuilder var content: Content
    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                HStack {
                    PageHeader(title: title, palette: currentPalette(store), scale: CGFloat(store.prefs.fontScale))
                    Button { showNew = true } label: {
                        GIcon(name: "add", size: 22, color: currentPalette(store).onAcc)
                            .frame(width: 48, height: 48)
                            .background(currentPalette(store).acc).clipShape(Circle())
                    }
                    .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                    .accessibilityLabel(newTitle)
                }
                content
            }
            .padding(16).frame(maxWidth: 720).frame(maxWidth: .infinity)
        }
    }
}

func currentPalette(_ store: Store, systemDark: Bool = true) -> Palette {
    let dark: Bool
    switch store.prefs.themeMode {
    case .system: dark = systemDark
    case .light: dark = false
    case .dark, .amoled: dark = true
    }
    return makePalette(dark: dark, amoled: store.prefs.themeMode == .amoled,
                       presetId: store.prefs.accentPresetId, customHex: store.prefs.customAccentHex)
}

struct MemoryView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    @State private var text = ""
    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                PageHeader(title: "الذاكرة", palette: palette, scale: CGFloat(store.prefs.fontScale))
                GField(label: "أضف معلومة أو تفضيلاً…", text: $text, palette: palette, lines: 2)
                PrimaryButton(title: "إضافة ملاحظة", palette: palette, enabled: !text.isEmpty) {
                    store.memory.insert(MemoryNote(text: text), at: 0); text = ""
                }
                if store.memory.isEmpty {
                    EmptyState(icon: "psychology", title: "لا توجد ملاحظات ذاكرة",
                               subtitle: "لا توجد عناصر في الذاكرة بعد. أضف ما تريد أن يتذكره GOBLE.",
                               palette: palette, level: store.prefs.motionLevel)
                } else {
                    ForEach(Array(store.memory.enumerated()), id: \.element.id) { i, note in
                        ListCard(icon: "psychology", title: note.text,
                                 subtitle: note.date.formatted(date: .abbreviated, time: .shortened),
                                 palette: palette, scale: CGFloat(store.prefs.fontScale))
                            .gEnter(i, store.prefs.motionLevel)
                            .contextMenu {
                                Button(role: .destructive) { store.memory.removeAll { $0.id == note.id } } label: {
                                    Label("حذف", systemImage: "trash")
                                }
                            }
                    }
                }
            }
            .padding(16).frame(maxWidth: 720).frame(maxWidth: .infinity)
        }
    }
}

struct SavedView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    var onOpen: (String) -> Void
    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                PageHeader(title: "الرسائل المحفوظة", palette: palette, scale: CGFloat(store.prefs.fontScale))
                if store.saved.isEmpty {
                    EmptyState(icon: "bookmark", title: "لا توجد رسائل محفوظة",
                               subtitle: "لم تحفظ أي رسالة بعد.", palette: palette, level: store.prefs.motionLevel)
                } else {
                    ForEach(Array(store.saved.enumerated()), id: \.element.id) { i, item in
                        Button { onOpen(item.convId) } label: {
                            ListCard(icon: "bookmark", title: item.preview,
                                     subtitle: item.date.formatted(date: .abbreviated, time: .shortened),
                                     palette: palette, scale: CGFloat(store.prefs.fontScale))
                        }
                        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                        .gEnter(i, store.prefs.motionLevel)
                        .contextMenu {
                            Button(role: .destructive) { store.saved.removeAll { $0.id == item.id } } label: {
                                Label("حذف", systemImage: "trash")
                            }
                        }
                    }
                }
            }
            .padding(16).frame(maxWidth: 720).frame(maxWidth: .infinity)
        }
    }
}

struct PersonalizationView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                PageHeader(title: "التخصيص", subtitle: "الاسم والأسلوب والتعليمات المخصصة",
                           palette: palette, scale: CGFloat(store.prefs.fontScale))
                GField(label: "الاسم المعروض في التحية", text: $store.prefs.displayName, palette: palette)
                VStack(alignment: .leading, spacing: 8) {
                    Text("أسلوب الرد").font(gFont(13, .semibold)).foregroundColor(palette.text)
                    HStack(spacing: 8) {
                        ForEach(ResponseStyle.allCases, id: \.self) { style in
                            Button { store.prefs.responseStyle = style } label: {
                                VStack(spacing: 2) {
                                    Text(style.label).font(gFont(13, .semibold))
                                    Text(style.hint).font(gFont(10)).lineLimit(2)
                                }
                                .foregroundColor(store.prefs.responseStyle == style ? palette.onAcc : palette.text)
                                .frame(maxWidth: .infinity).padding(.vertical, 10)
                                .background(store.prefs.responseStyle == style ? palette.acc : palette.alt)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                            }
                            .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                        }
                    }
                }
                GField(label: "نبذة عنك", text: $store.prefs.aboutUser, palette: palette, lines: 3)
                GField(label: "تعليمات مخصصة", text: $store.prefs.customInstructions, palette: palette, lines: 4)
                PrimaryButton(title: "حفظ", palette: palette) { store.showToast("تم الحفظ") }
            }
            .padding(16).frame(maxWidth: 720).frame(maxWidth: .infinity)
        }
    }
}

// MARK: - Settings

struct SettingsView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    var dark: Bool
    @State private var customHex = ""
    @State private var shareItems: [Any]? = nil
    @State private var showClear = false
    @State private var showUpdate = false
    @State private var bgTarget = "home"
    @State private var photoItem: PhotosPickerItem? = nil
    @State private var videoItem: PhotosPickerItem? = nil
    @State private var showPhotoPicker = false
    @State private var showVideoPicker = false
    @State private var pinEntry = ""
    var scale: CGFloat { CGFloat(store.prefs.fontScale) }
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                PageHeader(title: "الإعدادات", subtitle: "المظهر والخصوصية والأمان", palette: palette, scale: scale)
                previewCard
                section("المظهر والقراءة") {
                    GField(label: "الاسم المعروض في التحية", text: $store.prefs.displayName, palette: palette)
                    Text("مثال: محمد").font(gFont(11)).foregroundColor(palette.sec)
                    label("السمة")
                    chipRow(ThemeMode.allCases.map { ($0.rawValue, $0.label) }, selected: store.prefs.themeMode.rawValue) { value in
                        if let mode = ThemeMode(rawValue: value) { store.prefs.themeMode = mode }
                    }
                    label("لون التمييز")
                    HStack(spacing: 12) {
                        ForEach(ACCENT_PRESETS) { preset in
                            Button {
                                store.prefs.accentPresetId = preset.id
                            } label: {
                                ZStack {
                                    Circle().fill(Color(hex: dark ? preset.dark : preset.light)).frame(width: 42, height: 42)
                                    if store.prefs.accentPresetId == preset.id {
                                        GIcon(name: "check", size: 18, color: Color(hex: dark ? preset.onDark : preset.onLight))
                                    }
                                }
                            }
                            .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                            .accessibilityLabel(preset.label)
                        }
                        Spacer()
                    }
                    HStack(spacing: 10) {
                        GField(label: "لون مخصص", text: $customHex, palette: palette)
                        Button {
                            let hex = customHex.hasPrefix("#") ? customHex : "#" + customHex
                            if hex.count == 7 {
                                store.prefs.customAccentHex = hex
                                store.prefs.accentPresetId = "custom"
                                store.showToast("تم تطبيق اللون")
                            } else {
                                store.showToast("أدخل لوناً سداسياً مثل #FF8800")
                            }
                        } label: {
                            Text("تطبيق").font(gFont(13, .semibold)).foregroundColor(palette.acc)
                                .padding(.horizontal, 16).frame(height: 48)
                                .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.acc, lineWidth: 1))
                        }
                        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                    }
                    Text("أدخل لوناً سداسياً مثل #FF8800").font(gFont(11)).foregroundColor(palette.sec)
                    label("أسلوب الرد")
                    chipRow(ResponseStyle.allCases.map { ($0.rawValue, $0.label) }, selected: store.prefs.responseStyle.rawValue) { value in
                        if let style = ResponseStyle(rawValue: value) { store.prefs.responseStyle = style }
                    }
                    HStack {
                        label("حجم الخط")
                        Spacer()
                        Text(String(format: "%.0f%%", store.prefs.fontScale * 100))
                            .font(gFont(12, .medium)).foregroundColor(palette.sec)
                    }
                    Slider(value: $store.prefs.fontScale, in: 0.85...1.3, step: 0.05).tint(palette.acc)
                    label("مستوى الحركة")
                    chipRow(MotionLevel.allCases.map { ($0.rawValue, $0.label) }, selected: store.prefs.motionLevel.rawValue) { value in
                        if let level = MotionLevel(rawValue: value) { store.prefs.motionLevel = level }
                    }
                    toggleRow("التأثيرات المحيطة", $store.prefs.ambientEffectsEnabled)
                    toggleRow("المؤثرات الصوتية", $store.prefs.soundEffectsEnabled)
                    toggleRow("الوضع التجريبي", $store.prefs.demoMode)
                }
                section("الخلفيات") {
                    backgroundRow(title: "خلفية الرئيسية", target: "home",
                                  file: store.prefs.homeBackground, kind: store.prefs.homeBackgroundKind)
                    backgroundRow(title: "خلفية المحادثة", target: "chat",
                                  file: store.prefs.chatBackground, kind: store.prefs.chatBackgroundKind)
                }
                section("السيرفر والمهام") {
                    HStack(spacing: 10) {
                        Circle().fill(store.serverOnline == true ? palette.success : store.serverOnline == false ? palette.error : palette.warning)
                            .frame(width: 10, height: 10)
                        Text("حالة السيرفر").font(gFont(14, .medium)).foregroundColor(palette.text)
                        Spacer()
                        Text(store.serverOnline == true ? "متصل" : store.serverOnline == false ? "غير متصل" : "جارٍ التحقق…")
                            .font(gFont(13)).foregroundColor(palette.sec)
                    }
                    toggleRow("مهام الخلفية", $store.prefs.backgroundTasksEnabled)
                    Button {
                        store.checkServer()
                        DispatchQueue.main.asyncAfter(deadline: .now() + 1.2) {
                            if store.updateAvailable { showUpdate = true }
                            else { store.showToast("أنت على أحدث إصدار") }
                        }
                    } label: {
                        HStack(spacing: 10) {
                            GIcon(name: "refresh", size: 19, color: palette.acc)
                            Text("التحقق من التحديثات").font(gFont(14, .medium)).foregroundColor(palette.text)
                            Spacer()
                            if store.updateAvailable {
                                Text("يوجد تحديث جديد").font(gFont(12, .semibold)).foregroundColor(palette.acc)
                            }
                        }
                        .padding(.vertical, 6)
                    }
                    .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                }
                section("الخصوصية والأمان") {
                    toggleRow("تفعيل الذاكرة الشخصية", $store.prefs.memoryEnabled)
                    toggleRow("بحث الويب", $store.prefs.webSearchEnabled)
                    toggleRow("قفل التطبيق بالبصمة", $store.prefs.biometricLockEnabled)
                    GField(label: "رمز PIN للقفل (4 أرقام، اتركه فارغاً للإلغاء)", text: $pinEntry, palette: palette)
                    Button {
                        if pinEntry.count == 4, pinEntry.allSatisfy({ $0.isNumber }) {
                            store.prefs.pin = pinEntry; pinEntry = ""; store.showToast("تم تعيين رمز PIN")
                        } else if pinEntry.isEmpty {
                            store.prefs.pin = ""; store.showToast("تم إلغاء رمز PIN")
                        } else {
                            store.showToast("أدخل 4 أرقام")
                        }
                    } label: {
                        HStack(spacing: 10) {
                            GIcon(name: "lock", size: 19, color: palette.acc)
                            Text(store.prefs.pin.isEmpty ? "تعيين رمز PIN" : "تغيير رمز PIN")
                                .font(gFont(14, .medium)).foregroundColor(palette.text)
                            Spacer()
                        }
                        .padding(.vertical, 6)
                    }
                    .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                }
                section("إدارة البيانات") {
                    Button {
                        let url = docsURL().appendingPathComponent("goble-export.json")
                        try? store.exportData().write(to: url)
                        shareItems = [url]
                    } label: {
                        HStack(spacing: 10) {
                            GIcon(name: "download", size: 19, color: palette.acc)
                            Text("تصدير جميع البيانات (JSON)").font(gFont(14, .medium)).foregroundColor(palette.text)
                            Spacer()
                        }
                        .padding(.vertical, 6)
                    }
                    .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                    Button { showClear = true } label: {
                        HStack(spacing: 10) {
                            GIcon(name: "delete", size: 19, color: palette.error)
                            Text("مسح جميع البيانات").font(gFont(14, .medium)).foregroundColor(palette.error)
                            Spacer()
                        }
                        .padding(.vertical, 6)
                    }
                    .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                }
                section("حول GOBLE") {
                    infoRow("الإصدار", "1.3")
                    infoRow("صنع بواسطة", "Mido")
                    Link(destination: URL(string: GobleAPI.ipaURL)!) {
                        HStack(spacing: 10) {
                            GIcon(name: "phone_iphone", size: 19, color: palette.acc)
                            Text("تحميل نسخة الآيفون (IPA)").font(gFont(14, .medium)).foregroundColor(palette.text)
                            Spacer()
                            GIcon(name: "arrow_forward", size: 16, color: palette.sec)
                        }
                        .padding(.vertical, 6)
                    }
                    Link(destination: URL(string: store.updateURL ?? GobleAPI.apkFallback)!) {
                        HStack(spacing: 10) {
                            GIcon(name: "download", size: 19, color: palette.acc)
                            Text("تحميل التطبيق").font(gFont(14, .medium)).foregroundColor(palette.text)
                            Spacer()
                            GIcon(name: "arrow_forward", size: 16, color: palette.sec)
                        }
                        .padding(.vertical, 6)
                    }
                }
            }
            .padding(16).frame(maxWidth: 720).frame(maxWidth: .infinity)
        }
        .onAppear { store.checkServer(); customHex = store.prefs.customAccentHex }
        .sheet(isPresented: Binding(get: { shareItems != nil }, set: { if !$0 { shareItems = nil } })) {
            if let items = shareItems { ShareSheet(items: items) }
        }
        .sheet(isPresented: $showUpdate) {
            UpdateSheet(palette: palette).environmentObject(store).environment(\.layoutDirection, .rightToLeft)
        }
        .alert("مسح جميع البيانات", isPresented: $showClear) {
            Button("مسح جميع البيانات", role: .destructive) { store.clearAll(); store.showToast("تم مسح البيانات") }
            Button("إلغاء", role: .cancel) {}
        } message: {
            Text("سيتم حذف المحادثات والمخرجات والإعدادات من هذا الجهاز نهائياً.")
        }
        .photosPicker(isPresented: $showPhotoPicker, selection: $photoItem, matching: .images)
        .photosPicker(isPresented: $showVideoPicker, selection: $videoItem, matching: .videos)
        .onChange(of: photoItem) { item in loadBackground(item, kind: "image", ext: "jpg") }
        .onChange(of: videoItem) { item in loadBackground(item, kind: "video", ext: "mp4") }
    }
    var previewCard: some View {
        VStack(spacing: 8) {
            BrandMark(size: 40, textColor: palette.text, accent: palette.acc)
            Text(greetingText(name: store.prefs.displayName))
                .font(gFont(20, .bold, scale: scale)).foregroundColor(palette.text)
            Text("بماذا يمكنني مساعدتك الآن؟").font(gFont(13, scale: scale)).foregroundColor(palette.sec)
            HStack(spacing: 8) {
                Text(store.model.name).font(gFont(12, .semibold)).foregroundColor(palette.onAcc)
                    .padding(.horizontal, 12).frame(height: 32).background(palette.acc).clipShape(Capsule())
                if store.prefs.demoMode {
                    Text("وضع تجريبي").font(gFont(12, .semibold)).foregroundColor(palette.acc)
                        .padding(.horizontal, 12).frame(height: 32).background(palette.accSoft).clipShape(Capsule())
                }
            }
        }
        .frame(maxWidth: .infinity).padding(18)
        .background(palette.surface)
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .overlay(RoundedRectangle(cornerRadius: 22).stroke(palette.border, lineWidth: 1))
        .gEnter(0, store.prefs.motionLevel)
    }
    func section<Content: View>(_ title: String, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            Text(title).font(gFont(16, .semibold, scale: scale)).foregroundColor(palette.text)
            content()
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(palette.surface)
        .clipShape(RoundedRectangle(cornerRadius: 20))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(palette.border, lineWidth: 1))
    }
    func label(_ text: String) -> some View {
        Text(text).font(gFont(13, .semibold, scale: scale)).foregroundColor(palette.text)
    }
    func chipRow(_ options: [(String, String)], selected: String, onPick: @escaping (String) -> Void) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(options, id: \.0) { option in
                    Button { onPick(option.0) } label: {
                        Text(option.1).font(gFont(13, .medium, scale: scale))
                            .foregroundColor(selected == option.0 ? palette.onAcc : palette.text)
                            .padding(.horizontal, 14).frame(height: 38)
                            .background(selected == option.0 ? palette.acc : palette.alt)
                            .clipShape(Capsule())
                            .overlay(Capsule().stroke(palette.border, lineWidth: 1))
                    }
                    .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                }
            }
        }
    }
    func toggleRow(_ title: String, _ binding: Binding<Bool>) -> some View {
        HStack {
            Text(title).font(gFont(14, .medium, scale: scale)).foregroundColor(palette.text)
            Spacer()
            Toggle("", isOn: binding).labelsHidden().tint(palette.acc)
        }
        .padding(.vertical, 2)
    }
    func infoRow(_ title: String, _ value: String) -> some View {
        HStack {
            Text(title).font(gFont(14, .medium, scale: scale)).foregroundColor(palette.text)
            Spacer()
            Text(value).font(gFont(13, scale: scale)).foregroundColor(palette.sec)
        }
        .padding(.vertical, 4)
    }
    func backgroundRow(title: String, target: String, file: String?, kind: String) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(title).font(gFont(14, .medium, scale: scale)).foregroundColor(palette.text)
                Spacer()
                Text(file == nil ? "لا توجد خلفية" : kind == "video" ? "فيديو" : "صورة")
                    .font(gFont(12, scale: scale)).foregroundColor(palette.sec)
            }
            HStack(spacing: 8) {
                bgButton("اختر صورة", "image") { bgTarget = target; showPhotoPicker = true }
                bgButton("اختر فيديو", "movie") { bgTarget = target; showVideoPicker = true }
                if file != nil {
                    bgButton("إزالة الخلفية", "delete") {
                        if target == "home" { store.prefs.homeBackground = nil }
                        else { store.prefs.chatBackground = nil }
                    }
                }
            }
        }
    }
    func bgButton(_ title: String, _ icon: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 6) {
                GIcon(name: icon, size: 16, color: palette.acc)
                Text(title).font(gFont(12, .medium, scale: scale)).foregroundColor(palette.text)
            }
            .padding(.horizontal, 12).frame(height: 38)
            .background(palette.alt).clipShape(Capsule())
            .overlay(Capsule().stroke(palette.border, lineWidth: 1))
        }
        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
    }
    func loadBackground(_ item: PhotosPickerItem?, kind: String, ext: String) {
        guard let item else { return }
        Task { @MainActor in
            if let data = try? await item.loadTransferable(type: Data.self) {
                let file = saveFile(data, "bg-\(bgTarget)-\(UUID().uuidString).\(ext)")
                if bgTarget == "home" {
                    store.prefs.homeBackground = file; store.prefs.homeBackgroundKind = kind
                } else {
                    store.prefs.chatBackground = file; store.prefs.chatBackgroundKind = kind
                }
                store.showToast("تم تعيين الخلفية")
            }
        }
    }
}

// MARK: - Onboarding / update / PIN

struct OnboardingView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    @State private var page = 0
    let pages: [(String, String, String)] = [
        ("chat_bubble", "مرحباً بك في GOBLE", "مساعدك العربي الهادئ والذكي"),
        ("graphic_eq", "محادثة صوتية مباشرة", "تحدث واستمع مع إمكانية المقاطعة الفورية"),
        ("auto_awesome", "أدوات متقدمة", "دراسة والبحث المعمق وتذكيرات وتحليل وترجمة"),
    ]
    var body: some View {
        ZStack {
            palette.bg.ignoresSafeArea()
            AmbientView(palette: palette, dark: true, enabled: store.prefs.ambientEffectsEnabled, level: store.prefs.motionLevel)
            VStack(spacing: 20) {
                HStack {
                    Spacer()
                    Button("تخطي") { finish() }
                        .font(gFont(14, .medium)).foregroundColor(palette.sec)
                }
                Spacer()
                BrandMark(size: 96, textColor: palette.text, accent: palette.acc)
                GIcon(name: pages[page].0, size: 34, color: palette.acc)
                Text(pages[page].1).font(gFont(28, .bold)).foregroundColor(palette.text)
                    .multilineTextAlignment(.center)
                Text(pages[page].2).font(gFont(16)).foregroundColor(palette.sec)
                    .multilineTextAlignment(.center)
                HStack(spacing: 8) {
                    ForEach(0..<pages.count, id: \.self) { i in
                        Capsule().fill(i == page ? palette.acc : palette.border)
                            .frame(width: i == page ? 24 : 8, height: 8)
                            .animation(Motion.anim(Motion.transition, store.prefs.motionLevel), value: page)
                    }
                }
                Spacer()
                PrimaryButton(title: page == pages.count - 1 ? "ابدأ الآن" : "التالي", palette: palette) {
                    if page == pages.count - 1 { finish() }
                    else { withAnimation(Motion.anim(Motion.screen, store.prefs.motionLevel)) { page += 1 } }
                }
                Text("صُنع بواسطة Mido").font(gFont(12)).foregroundColor(palette.sec)
            }
            .padding(24)
        }
        .environment(\.layoutDirection, .rightToLeft)
    }
    func finish() { store.prefs.hasOnboarded = true }
}

struct UpdateSheet: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    @Environment(\.dismiss) var dismiss
    var body: some View {
        ZStack {
            palette.bg.ignoresSafeArea()
            VStack(spacing: 16) {
                BrandMark(size: 72, textColor: palette.text, accent: palette.acc)
                Text("تحديث متاح").font(gFont(24, .bold)).foregroundColor(palette.text)
                Text("يوجد تحديث جديد: الإصدار \(store.latestVersion ?? "")")
                    .font(gFont(15)).foregroundColor(palette.sec).multilineTextAlignment(.center)
                Text("حمّل ملف IPA الجديد ووقّعه بـ AltStore أو SideStore بنفس الطريقة، وستبقى بياناتك محفوظة.")
                    .font(gFont(13)).foregroundColor(palette.sec).multilineTextAlignment(.center)
                PrimaryButton(title: "تحديث الآن", palette: palette) {
                    if let url = URL(string: GobleAPI.ipaURL) { UIApplication.shared.open(url) }
                }
                Button("لاحقاً") { dismiss() }
                    .font(gFont(15, .medium)).foregroundColor(palette.sec)
            }
            .padding(28)
        }
        .presentationDetents([.medium])
    }
}

struct PINLockView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    var onUnlock: () -> Void
    @State private var entry = ""
    @State private var shakeTrigger = 0
    var body: some View {
        ZStack {
            palette.bg.ignoresSafeArea()
            AmbientView(palette: palette, dark: true, enabled: store.prefs.ambientEffectsEnabled, level: store.prefs.motionLevel)
            VStack(spacing: 22) {
                Spacer()
                BrandMark(size: 72, textColor: palette.text, accent: palette.acc)
                GIcon(name: "lock", size: 30, color: palette.acc)
                Text("GOBLE مقفل").font(gFont(22, .bold)).foregroundColor(palette.text)
                Text("تحقق من هويتك للمتابعة").font(gFont(14)).foregroundColor(palette.sec)
                HStack(spacing: 14) {
                    ForEach(0..<4, id: \.self) { i in
                        Circle().fill(i < entry.count ? palette.acc : palette.border)
                            .frame(width: 14, height: 14)
                            .scaleEffect(i < entry.count ? 1.15 : 1)
                            .animation(Motion.anim(Motion.transition, store.prefs.motionLevel), value: entry.count)
                    }
                }
                .modifier(ShakeModifier(trigger: shakeTrigger))
                VStack(spacing: 14) {
                    ForEach([["1", "2", "3"], ["4", "5", "6"], ["7", "8", "9"], ["bio", "0", "del"]], id: \.self) { row in
                        HStack(spacing: 22) {
                            ForEach(row, id: \.self) { key in
                                Button { tap(key) } label: {
                                    Group {
                                        if key == "del" { GIcon(name: "backspace", size: 26, color: palette.text) }
                                        else if key == "bio" {
                                            Image(systemName: "faceid").font(.system(size: 28)).foregroundColor(palette.acc)
                                        } else {
                                            Text(key).font(gFont(26, .medium)).foregroundColor(palette.text)
                                        }
                                    }
                                    .frame(width: 72, height: 72)
                                    .background(palette.surface).clipShape(Circle())
                                    .overlay(Circle().stroke(palette.border, lineWidth: 1))
                                }
                                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                            }
                        }
                    }
                }
                Spacer()
            }
            .padding(24)
        }
        .environment(\.layoutDirection, .leftToRight)
        .onAppear { if store.prefs.biometricLockEnabled { biometric() } }
    }
    func tap(_ key: String) {
        if key == "del" {
            if !entry.isEmpty { entry.removeLast() }
            return
        }
        if key == "bio" { biometric(); return }
        if entry.count >= 4 { return }
        entry += key
        if entry.count == 4 {
            if entry == store.prefs.pin || store.prefs.pin.isEmpty {
                onUnlock()
            } else {
                shakeTrigger += 1
                entry = ""
            }
        }
    }
    func biometric() {
        let context = LAContext()
        var error: NSError?
        guard context.canEvaluatePolicy(.deviceOwnerAuthenticationWithBiometrics, error: &error) else { return }
        context.evaluatePolicy(.deviceOwnerAuthenticationWithBiometrics,
                               localizedReason: "تحقق من هويتك للمتابعة") { success, _ in
            DispatchQueue.main.async { if success { onUnlock() } }
        }
    }
}
