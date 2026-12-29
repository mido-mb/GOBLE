import SwiftUI

// GOBLE native iOS — standalone SwiftUI app replicating the Android app
// literally: same interface, animations, icons, strings and features.
// Same server https://goble.mido11mb.workers.dev. Maker: Mido. No counter.

enum Page: String, CaseIterable {
    case home, chat, artifacts, projects, assistants, memory, saved, tools, personalization, settings
}

struct ContentView: View {
    @StateObject private var store = Store()
    @StateObject private var engine = ChatEngine()
    @Environment(\.colorScheme) var systemScheme
    @State private var page: Page = .home
    @State private var drawerOpen = false
    @State private var splashProgress: CGFloat = 0
    @State private var splashVisible = true
    @State private var locked = false
    @State private var showVoice = false
    @State private var showUpdate = false
    @State private var searchQuery = ""
    @State private var renameTarget: Conversation? = nil
    @State private var renameText = ""
    @State private var deleteTarget: Conversation? = nil
    @State private var shareItems: [Any]? = nil
    @State private var revealScale: CGFloat = 0
    @State private var revealColor: Color = .clear
    var dark: Bool {
        switch store.prefs.themeMode {
        case .system: return systemScheme == .amoled
        case .light: return false
        case .dark, .amoled: return true
        }
    }
    var palette: Palette {
        makePalette(dark: dark, amoled: store.prefs.themeMode == .amoled,
                    presetId: store.prefs.accentPresetId, customHex: store.prefs.customAccentHex)
    }
    var scale: CGFloat { CGFloat(store.prefs.fontScale) }
    var body: some View {
        ZStack {
            palette.bg.ignoresSafeArea()
            if page == .home {
                BackgroundView(file: store.prefs.homeBackground, kind: store.prefs.homeBackgroundKind)
            } else if page == .chat {
                BackgroundView(file: store.prefs.chatBackground, kind: store.prefs.chatBackgroundKind)
            }
            AmbientView(palette: palette, dark: dark, enabled: store.prefs.ambientEffectsEnabled,
                        level: store.prefs.motionLevel)
            mainContent
                .scaleEffect(drawerOpen ? Motion.drawerBgScale : 1)
                .clipShape(RoundedRectangle(cornerRadius: drawerOpen ? Motion.drawerBgCorner : 0))
                .animation(Motion.anim(Motion.screen, store.prefs.motionLevel), value: drawerOpen)
            if drawerOpen {
                Color.black.opacity(0.45).ignoresSafeArea()
                    .onTapGesture { closeDrawer() }
                    .transition(.opacity)
                HStack(spacing: 0) {
                    drawer
                    Spacer()
                }
                .transition(.move(edge: .trailing))
                .zIndex(20)
            }
            if revealScale > 0 {
                Circle().fill(revealColor)
                    .frame(width: 1200, height: 1200)
                    .scaleEffect(revealScale)
                    .opacity(0.92 * (1 - revealScale))
                    .allowsHitTesting(false)
                    .zIndex(30)
            }
            if let toast = store.toast {
                VStack {
                    Spacer()
                    Text(toast).font(gFont(13, .medium, scale: scale)).foregroundColor(palette.text)
                        .padding(.horizontal, 18).padding(.vertical, 12)
                        .background(palette.alt).clipShape(Capsule())
                        .overlay(Capsule().stroke(palette.border, lineWidth: 1))
                        .shadow(color: .black.opacity(0.3), radius: 12, y: 4)
                        .padding(.bottom, 96)
                }
                .transition(.move(edge: .bottom).combined(with: .opacity))
                .zIndex(40)
            }
            if !store.prefs.hasOnboarded && !splashVisible {
                OnboardingView(palette: palette).environmentObject(store).zIndex(50)
            }
            if locked && !splashVisible {
                PINLockView(palette: palette) { locked = false }
                    .environmentObject(store).zIndex(60)
            }
            if splashVisible {
                ZStack {
                    palette.bg.ignoresSafeArea()
                    VStack(spacing: 18) {
                        BrandMark(size: 96, textColor: palette.text, accent: palette.acc, progress: splashProgress)
                        Text("GOBLE").font(gFont(28, .bold)).foregroundColor(palette.text).tracking(3)
                        Text("مساعدك العربي الهادئ والذكي").font(gFont(14)).foregroundColor(palette.sec)
                    }
                }
                .zIndex(70)
                .transition(.opacity)
            }
        }
        .environmentObject(store)
        .environment(\.layoutDirection, .rightToLeft)
        .preferredColorScheme(store.prefs.themeMode == .system ? nil : dark ? .dark : .light)
        .sheet(isPresented: $showVoice) {
            VoiceSheet(palette: palette) { text in
                page = .chat
                return await engine.askVoice(text, store: store)
            }
            .environmentObject(store)
        }
        .sheet(isPresented: $showUpdate) {
            UpdateSheet(palette: palette).environmentObject(store).environment(\.layoutDirection, .rightToLeft)
        }
        .sheet(isPresented: Binding(get: { shareItems != nil }, set: { if !$0 { shareItems = nil } })) {
            if let items = shareItems { ShareSheet(items: items) }
        }
        .alert("إعادة تسمية المحادثة", isPresented: Binding(get: { renameTarget != nil }, set: { if !$0 { renameTarget = nil } })) {
            TextField("العنوان الجديد", text: $renameText)
            Button("حفظ") {
                if let target = renameTarget,
                   let i = store.convs.firstIndex(where: { $0.id == target.id }) {
                    store.convs[i].title = renameText
                    if engine.conv.id == target.id { engine.conv.title = renameText }
                }
                renameTarget = nil
            }
            Button("إلغاء", role: .cancel) { renameTarget = nil }
        }
        .alert("حذف المحادثة؟", isPresented: Binding(get: { deleteTarget != nil }, set: { if !$0 { deleteTarget = nil } })) {
            Button("حذف", role: .destructive) {
                if let target = deleteTarget {
                    store.convs.removeAll { $0.id == target.id }
                    if engine.conv.id == target.id { engine.newChat(); page = .home }
                }
                deleteTarget = nil
            }
            Button("إلغاء", role: .cancel) { deleteTarget = nil }
        } message: {
            Text("سيتم حذف هذه المحادثة نهائياً من الجهاز.")
        }
        .onReceive(NotificationCenter.default.publisher(for: .gobleUpdateMessage)) { note in
            guard let id = note.userInfo?["id"] as? String,
                  let liked = note.userInfo?["liked"] as? Int,
                  let i = engine.conv.messages.firstIndex(where: { $0.id == id }) else { return }
            engine.conv.messages[i].liked = liked
            engine.persist(store)
        }
        .onReceive(NotificationCenter.default.publisher(for: .gobleToggleSaved)) { note in
            guard let id = note.userInfo?["id"] as? String,
                  let i = engine.conv.messages.firstIndex(where: { $0.id == id }) else { return }
            engine.conv.messages[i].saved.toggle()
            if engine.conv.messages[i].saved {
                store.saved.insert(SavedMsg(convId: engine.conv.id, msgId: id,
                                            preview: String(engine.conv.messages[i].text.prefix(90))), at: 0)
                store.showToast("تم الحفظ")
            } else {
                store.saved.removeAll { $0.msgId == id }
            }
            engine.persist(store)
        }
        .onAppear {
            locked = !store.prefs.pin.isEmpty || store.prefs.biometricLockEnabled
            store.checkServer()
            if store.prefs.motionLevel == .off {
                splashProgress = 1
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { splashVisible = false }
            } else {
                withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: Motion.splashDraw / 1000)) {
                    splashProgress = 1
                }
                DispatchQueue.main.asyncAfter(deadline: .now() + (Motion.splashDraw + Motion.splashHold) / 1000) {
                    withAnimation(Motion.anim(Motion.screen, store.prefs.motionLevel)) { splashVisible = false }
                    DispatchQueue.main.asyncAfter(deadline: .now() + 1.0) {
                        if store.updateAvailable { showUpdate = true }
                    }
                }
            }
        }
    }
    var mainContent: some View {
        VStack(spacing: 0) {
            topBar
            Group {
                switch page {
                case .home: homeView
                case .chat: chatView
                case .artifacts: ArtifactsView(palette: palette)
                case .projects: ProjectsView(palette: palette)
                case .assistants: AssistantsView(palette: palette)
                case .memory: MemoryView(palette: palette)
                case .saved: SavedView(palette: palette) { convId in openConversation(id: convId) }
                case .tools:
                    ToolsView(palette: palette, onPrompt: { prompt in
                        page = .chat
                        engine.send(text: prompt, store: store)
                    }, onVoice: { showVoice = true })
                case .personalization: PersonalizationView(palette: palette)
                case .settings: SettingsView(palette: palette, dark: dark)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .animation(Motion.anim(Motion.screen, store.prefs.motionLevel), value: page)
            if page == .home || page == .chat {
                ComposerView(palette: palette, generating: engine.generating, onSend: { text, atts in
                    page = .chat
                    engine.send(text: text, attachments: atts, store: store)
                }, onStop: { engine.stop() }, onMic: { showVoice = true })
            }
        }
    }
    var topBar: some View {
        HStack(spacing: 8) {
            Button { openDrawer() } label: {
                GIcon(name: "menu", size: 24, color: palette.text).frame(width: 48, height: 48)
            }
            .buttonStyle(PressStyle(level: store.prefs.motionLevel))
            .accessibilityLabel("القائمة")
            Spacer()
            Menu {
                ForEach(MODELS) { model in
                    Button {
                        store.prefs.modelId = model.id
                    } label: {
                        if store.prefs.modelId == model.id {
                            Label("\(model.name) — \(model.desc)", systemImage: "checkmark")
                        } else {
                            Text("\(model.name) — \(model.desc)")
                        }
                    }
                }
            } label: {
                HStack(spacing: 4) {
                    Text(store.model.name).font(gFont(16, .semibold, scale: scale)).foregroundColor(palette.text)
                    GIcon(name: "keyboard_arrow_down", size: 20, color: palette.sec)
                }
                .frame(height: 48)
            }
            Spacer()
            Button { toggleTheme() } label: {
                GIcon(name: dark ? "light_mode" : "dark_mode", size: 24, color: palette.text)
                    .frame(width: 48, height: 48)
            }
            .buttonStyle(PressStyle(level: store.prefs.motionLevel))
            .accessibilityLabel("السمة")
        }
        .padding(.horizontal, 8)
        .frame(height: 56)
    }
    func toggleTheme() {
        let nextDark = !dark
        revealColor = nextDark ? Color(hex: "#1C1B19") : Color(hex: "#FAF9F6")
        revealScale = 0.01
        withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: Motion.themeReveal / 1000)) {
            revealScale = 1
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.08) {
            store.prefs.themeMode = nextDark ? .dark : .light
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + Motion.themeReveal / 1000) {
            revealScale = 0
        }
    }
    func openDrawer() {
        withAnimation(Motion.anim(Motion.screen, store.prefs.motionLevel)) { drawerOpen = true }
    }
    func closeDrawer() {
        withAnimation(Motion.anim(Motion.screen, store.prefs.motionLevel)) { drawerOpen = false }
    }
    func go(_ target: Page) {
        page = target
        closeDrawer()
    }
    func openConversation(id: String) {
        if let conv = store.convs.first(where: { $0.id == id }) {
            engine.open(conv)
            page = .chat
            closeDrawer()
        }
    }
    var homeView: some View {
        ScrollView {
            VStack(spacing: 24) {
                Spacer(minLength: 36)
                BrandMark(size: 44, textColor: palette.text, accent: palette.acc)
                    .gEnter(0, store.prefs.motionLevel)
                VStack(spacing: 8) {
                    Text(greetingText(name: store.prefs.displayName))
                        .font(gFont(28, .bold, scale: scale)).foregroundColor(palette.text)
                        .multilineTextAlignment(.center)
                    Text("بماذا يمكنني مساعدتك الآن؟")
                        .font(gFont(16, scale: scale)).foregroundColor(palette.sec)
                        .multilineTextAlignment(.center)
                    if store.prefs.demoMode {
                        Text("وضع تجريبي").font(gFont(11, .semibold, scale: scale)).foregroundColor(palette.acc)
                            .padding(.horizontal, 12).frame(height: 28)
                            .background(palette.accSoft).clipShape(Capsule())
                    }
                    if let assistant = store.activeAssistant {
                        contextChip("\(assistant.emoji) \(assistant.name)") { store.prefs.activeAssistantId = nil }
                    }
                    if let project = store.activeProject {
                        contextChip(project.name) { store.prefs.activeProjectId = nil }
                    }
                }
                .gEnter(1, store.prefs.motionLevel)
                LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 12) {
                    ForEach(Array(store.prefs.homeSuggestions.enumerated()), id: \.element.id) { i, suggestion in
                        Button {
                            page = .chat
                            engine.send(text: suggestion.prompt, store: store)
                        } label: {
                            VStack(alignment: .leading, spacing: 6) {
                                HStack {
                                    Text(suggestion.title).font(gFont(14, .semibold, scale: scale))
                                        .foregroundColor(palette.text).lineLimit(1)
                                    Spacer()
                                    GIcon(name: "arrow_forward", size: 18, color: palette.acc)
                                }
                                Text(suggestion.prompt).font(gFont(12, scale: scale))
                                    .foregroundColor(palette.sec).lineLimit(2).lineSpacing(4)
                                    .multilineTextAlignment(.leading)
                            }
                            .padding(16)
                            .frame(maxWidth: .infinity, minHeight: 96, alignment: .leading)
                            .background(palette.surface.opacity(0.94))
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                            .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
                        }
                        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                        .gEnter(i + 2, store.prefs.motionLevel)
                    }
                }
                Spacer(minLength: 24)
            }
            .padding(20)
            .frame(maxWidth: 720).frame(maxWidth: .infinity)
        }
    }
    func contextChip(_ title: String, clear: @escaping () -> Void) -> some View {
        HStack(spacing: 6) {
            Text(title).font(gFont(12, .medium, scale: scale)).foregroundColor(palette.acc)
            Button { clear() } label: { GIcon(name: "close", size: 13, color: palette.acc) }
        }
        .padding(.horizontal, 12).frame(height: 32)
        .background(palette.accSoft).clipShape(Capsule())
    }

    var chatView: some View {
        VStack(spacing: 0) {
            if engine.isTemp || !engine.conv.messages.isEmpty {
                HStack(spacing: 10) {
                    if engine.isTemp {
                        HStack(spacing: 6) {
                            GIcon(name: "visibility_off", size: 14, color: palette.acc)
                            Text("مؤقتة — لا تُحفظ").font(gFont(12, .semibold, scale: scale)).foregroundColor(palette.acc)
                        }
                        .padding(.horizontal, 12).frame(height: 32)
                        .background(palette.accSoft).clipShape(Capsule())
                    }
                    Spacer()
                    Menu {
                        Button {
                            let url = docsURL().appendingPathComponent("goble-chat.md")
                            try? engine.markdownExport().write(to: url, atomically: true, encoding: .utf8)
                            shareItems = [url]
                        } label: { Label("تصدير Markdown", systemImage: "doc.text") }
                        Button {
                            if let data = makePDF(engine.markdownExport()) {
                                let url = docsURL().appendingPathComponent("goble-chat.pdf")
                                try? data.write(to: url)
                                shareItems = [url]
                            }
                        } label: { Label("تصدير PDF", systemImage: "doc.richtext") }
                        Button {
                            shareItems = [engine.markdownExport()]
                        } label: { Label("مشاركة", systemImage: "square.and.arrow.up") }
                    } label: {
                        HStack(spacing: 6) {
                            GIcon(name: "download", size: 16, color: palette.sec)
                            Text("تصدير المحادثة").font(gFont(12, .medium, scale: scale)).foregroundColor(palette.sec)
                        }
                        .padding(.horizontal, 12).frame(height: 36)
                        .background(palette.alt).clipShape(Capsule())
                    }
                    if !engine.isTemp && !engine.conv.messages.isEmpty {
                        Button { deleteTarget = engine.conv } label: {
                            GIcon(name: "delete", size: 17, color: palette.error)
                                .frame(width: 36, height: 36).background(palette.alt).clipShape(Circle())
                        }
                        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                        .accessibilityLabel("حذف المحادثة")
                    }
                }
                .padding(.horizontal, 16).padding(.vertical, 6)
            }
            ScrollViewReader { proxy in
                ScrollView {
                    VStack(spacing: 18) {
                        if engine.conv.messages.isEmpty {
                            EmptyState(icon: "chat_bubble", title: "ابدأ المحادثة",
                                       subtitle: "بماذا يمكنني مساعدتك الآن؟",
                                       palette: palette, level: store.prefs.motionLevel)
                                .padding(.top, 80)
                        }
                        ForEach(Array(engine.conv.messages.enumerated()), id: \.element.id) { i, message in
                            MessageRow(message: message, palette: palette,
                                       isLast: i == engine.conv.messages.count - 1,
                                       onRegenerate: { engine.regenerate(store: store) },
                                       onContinue: { engine.continueGenerating(store: store) },
                                       onEdit: { engine.editMessage(id: message.id, newText: $0, store: store) })
                                .id(message.id)
                        }
                        if let error = engine.errorText {
                            HStack(spacing: 10) {
                                GIcon(name: "warning", size: 18, color: palette.error)
                                Text(error).font(gFont(13, scale: scale)).foregroundColor(palette.error)
                                Spacer()
                                Button("حاول مجدداً") { engine.generate(store: store) }
                                    .font(gFont(13, .semibold)).foregroundColor(palette.acc)
                            }
                            .padding(14)
                            .background(palette.error.opacity(0.10))
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                        }
                        Color.clear.frame(height: 8).id("bottom")
                    }
                    .padding(.horizontal, 18).padding(.vertical, 14)
                    .frame(maxWidth: 720).frame(maxWidth: .infinity)
                }
                .onChange(of: engine.conv.messages.count) { _ in
                    withAnimation(Motion.anim(Motion.screen, store.prefs.motionLevel)) {
                        proxy.scrollTo("bottom", anchor: .bottom)
                    }
                }
                .onChange(of: engine.conv.messages.last?.text) { _ in
                    proxy.scrollTo("bottom", anchor: .bottom)
                }
            }
        }
    }
    func makePDF(_ text: String) -> Data? {
        let renderer = UIGraphicsPDFRenderer(bounds: CGRect(x: 0, y: 0, width: 595, height: 842))
        return renderer.pdfData { context in
            context.beginPage()
            let attrs: [NSAttributedString.Key: Any] = [
                .font: UIFont.systemFont(ofSize: 13),
                .foregroundColor: UIColor.black,
            ]
            text.draw(in: CGRect(x: 40, y: 40, width: 515, height: 760), withAttributes: attrs)
        }
    }
    // MARK: - Drawer (GobleDrawer.kt exact)
    var drawer: some View {
        VStack(spacing: 0) {
            HStack(spacing: 10) {
                BrandMark(size: 28, textColor: palette.text, accent: palette.acc)
                Text("GOBLE").font(gFont(20, .bold)).foregroundColor(palette.text).tracking(1.4)
                Spacer()
            }
            .padding(.horizontal, 18).padding(.vertical, 14)
            HStack(spacing: 8) {
                Button {
                    engine.newChat(); page = .home; closeDrawer()
                } label: {
                    HStack(spacing: 8) {
                        GIcon(name: "add", size: 18, color: palette.acc)
                        Text("محادثة جديدة").font(gFont(14, .semibold, scale: scale)).foregroundColor(palette.text)
                    }
                    .frame(maxWidth: .infinity).frame(height: 48)
                    .background(palette.accSoft).clipShape(RoundedRectangle(cornerRadius: 14))
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                Button {
                    engine.newChat(temp: true); page = .chat; closeDrawer()
                } label: {
                    GIcon(name: "visibility_off", size: 20, color: palette.sec)
                        .frame(width: 48, height: 48)
                        .background(palette.surface).clipShape(RoundedRectangle(cornerRadius: 14))
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.border, lineWidth: 1))
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                .accessibilityLabel("محادثة مؤقتة")
            }
            .padding(.horizontal, 14).padding(.vertical, 4)
            HStack(spacing: 8) {
                GIcon(name: "search", size: 18, color: palette.sec)
                TextField("ابحث في المحادثات…", text: $searchQuery)
                    .font(gFont(12, scale: scale)).foregroundColor(palette.text).tint(palette.acc)
            }
            .padding(.horizontal, 14).padding(.vertical, 10)
            .background(palette.surface)
            .clipShape(RoundedRectangle(cornerRadius: 14))
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.border, lineWidth: 1))
            .padding(.horizontal, 14).padding(.vertical, 10)
            ScrollView {
                VStack(spacing: 2) {
                    navItem(.home, "home", "الرئيسية")
                    navItem(.artifacts, "code", "المخرجات")
                    navItem(.projects, "folder", "المشاريع")
                    navItem(.assistants, "smart_toy", "المساعدون")
                    navItem(.memory, "psychology", "الذاكرة")
                    navItem(.saved, "bookmark", "المحفوظات")
                    navItem(.tools, "auto_awesome", "الأدوات")
                    navItem(.personalization, "edit_note", "التخصيص")
                    Divider().background(palette.border).padding(.horizontal, 8).padding(.vertical, 8)
                    Text("المحادثات").font(gFont(11, .medium, scale: scale)).foregroundColor(palette.sec)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.horizontal, 12).padding(.vertical, 4)
                    sessionSections
                }
                .padding(.horizontal, 10)
            }
            Divider().background(palette.border)
            Button { go(.settings) } label: {
                HStack(spacing: 12) {
                    ZStack {
                        Circle().fill(palette.alt).frame(width: 32, height: 32)
                        GIcon(name: "settings", size: 18, color: palette.sec)
                    }
                    VStack(alignment: .leading, spacing: 1) {
                        Text(store.prefs.displayName.isEmpty ? "الملف الشخصي" : store.prefs.displayName)
                            .font(gFont(14, .semibold, scale: scale)).foregroundColor(palette.text)
                        Text("الإعدادات").font(gFont(12, scale: scale)).foregroundColor(palette.sec)
                    }
                    Spacer()
                }
                .padding(.horizontal, 18).padding(.vertical, 12)
                .frame(minHeight: 52)
            }
            .buttonStyle(PressStyle(level: store.prefs.motionLevel))
            Link(destination: URL(string: GobleAPI.ipaURL)!) {
                HStack(spacing: 10) {
                    GIcon(name: "download", size: 20, color: palette.acc)
                    Text("تحميل التطبيق").font(gFont(13, scale: scale)).foregroundColor(palette.sec)
                    Spacer()
                }
                .padding(.horizontal, 18).padding(.vertical, 10)
            }
            Text("صُنع بواسطة Mido").font(gFont(11, scale: scale)).foregroundColor(palette.sec)
                .padding(.bottom, 14)
        }
        .frame(width: 300)
        .frame(maxHeight: .infinity)
        .background(palette.bg)
        .ignoresSafeArea(edges: .vertical)
    }
    func navItem(_ target: Page, _ icon: String, _ title: String) -> some View {
        Button { go(target) } label: {
            HStack(spacing: 12) {
                GIcon(name: icon, size: 20, color: page == target ? palette.acc : palette.sec)
                Text(title).font(gFont(14, page == target ? .semibold : .regular, scale: scale))
                    .foregroundColor(palette.text)
                Spacer()
            }
            .padding(.horizontal, 12).padding(.vertical, 10)
            .frame(minHeight: 48)
            .background(page == target ? palette.acc.opacity(0.22) : Color.clear)
            .clipShape(RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
    }
    var filteredConvs: [Conversation] {
        store.convs.filter {
            searchQuery.isEmpty || $0.title.localizedCaseInsensitiveContains(searchQuery)
                || $0.messages.contains { $0.text.localizedCaseInsensitiveContains(searchQuery) }
        }
    }
    @ViewBuilder var sessionSections: some View {
        let pinned = filteredConvs.filter { $0.pinned }
        let rest = filteredConvs.filter { !$0.pinned }
        let today = rest.filter { Calendar.current.isDateInToday($0.date) }
        let yesterday = rest.filter { Calendar.current.isDateInYesterday($0.date) }
        let earlier = rest.filter { !Calendar.current.isDateInToday($0.date) && !Calendar.current.isDateInYesterday($0.date) }
        if filteredConvs.isEmpty {
            Text(searchQuery.isEmpty ? "لا توجد محادثات محفوظة بعد" : "لا توجد نتائج مطابقة")
                .font(gFont(12, scale: scale)).foregroundColor(palette.sec)
                .padding(.horizontal, 12).padding(.vertical, 10)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        sessionSection("مثبّتة", pinned)
        sessionSection("اليوم", today)
        sessionSection("أمس", yesterday)
        sessionSection("سابقة", earlier)
    }
    @ViewBuilder func sessionSection(_ title: String, _ convs: [Conversation]) -> some View {
        if !convs.isEmpty {
            Text(title).font(gFont(11, .semibold, scale: scale)).foregroundColor(palette.acc)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 12).padding(.vertical, 6)
            ForEach(convs) { conv in
                Button { openConversation(id: conv.id) } label: {
                    HStack(spacing: 6) {
                        if conv.pinned { GIcon(name: "push_pin", size: 14, color: palette.acc) }
                        Text(conv.title).font(gFont(14, scale: scale)).foregroundColor(palette.text)
                            .lineLimit(1)
                        Spacer()
                        Menu {
                            Button {
                                if let i = store.convs.firstIndex(where: { $0.id == conv.id }) {
                                    store.convs[i].pinned.toggle()
                                }
                            } label: {
                                Label(conv.pinned ? "إلغاء التثبيت" : "تثبيت المحادثة", systemImage: "pin")
                            }
                            Button {
                                renameTarget = conv; renameText = conv.title
                            } label: { Label("إعادة تسمية", systemImage: "pencil") }
                            Button(role: .destructive) {
                                deleteTarget = conv
                            } label: { Label("حذف المحادثة", systemImage: "trash") }
                        } label: {
                            GIcon(name: "more_vert", size: 18, color: palette.sec)
                                .rotationEffect(.degrees(90))
                                .frame(width: 36, height: 36)
                        }
                    }
                    .padding(.leading, 12).padding(.trailing, 2).padding(.vertical, 6)
                    .frame(minHeight: 48)
                    .background(engine.conv.id == conv.id && page == .chat ? palette.alt : Color.clear)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                }
                .buttonStyle(PressStyle(level: store.prefs.motionLevel))
            }
        }
    }
}
