import SwiftUI
import UniformTypeIdentifiers

// GOBLE native iOS — tools center (GobleToolsScreen.kt exact layout/dialogs).
// Six tools only: live voice, study, deep research, local reminders,
// CSV/Excel analysis, translator. Maker: Mido.

enum ToolKind: String, Identifiable { case voice, study, research, reminders, spreadsheet, translate; var id: String { rawValue } }

struct ToolsView: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    var onPrompt: (String) -> Void
    var onVoice: () -> Void
    @State private var sheet: ToolKind? = nil
    @State private var showSpreadsheetPicker = false
    @State private var spreadsheetResult: SpreadsheetResult? = nil
    var scale: CGFloat { CGFloat(store.prefs.fontScale) }
    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("أدوات متقدمة").font(gFont(24, .bold, scale: scale)).foregroundColor(palette.text)
                    Text("أدوات متقدمة الذكية السريعة").font(gFont(12, scale: scale)).foregroundColor(palette.sec)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .gEnter(0, store.prefs.motionLevel)
                hero
                HStack(spacing: 12) {
                    tile("school", "وضع الدراسة", "شرح متدرج، اختبارات سريعة، وبطاقات مراجعة", badge: nil) { sheet = .study }
                    tile("search", "البحث المعمق", "خطة واضحة بموافقتك وتقرير بمصادره", badge: nil) { sheet = .research }
                }
                .gEnter(2, store.prefs.motionLevel)
                HStack(spacing: 12) {
                    tile("alarm", "التذكيرات المحلية", "تذكيرات تعمل على الجهاز دون استدعاء النموذج",
                         badge: store.reminders.filter { !$0.done }.isEmpty ? nil : "\(store.reminders.filter { !$0.done }.count)") { sheet = .reminders }
                    tile("table_chart", "تحليل CSV / Excel", "حسابات دقيقة ورسوم بيانية محلية بالكامل", badge: nil) { showSpreadsheetPicker = true }
                }
                .gEnter(3, store.prefs.motionLevel)
                wideTile
                if let result = spreadsheetResult {
                    SpreadsheetReport(result: result, palette: palette) { showSpreadsheetPicker = true }
                        .gEnter(5, store.prefs.motionLevel)
                }
            }
            .padding(16)
            .frame(maxWidth: 700)
            .frame(maxWidth: .infinity)
        }
        .sheet(item: $sheet) { kind in
            Group {
                switch kind {
                case .study: StudySheet(palette: palette, onPrompt: onPrompt)
                case .research: ResearchSheet(palette: palette)
                case .reminders: RemindersSheet(palette: palette)
                case .translate: TranslateSheet(palette: palette, onPrompt: onPrompt)
                default: EmptyView()
                }
            }
            .environmentObject(store)
            .environment(\.layoutDirection, .rightToLeft)
            .presentationDetents([.medium, .large])
        }
        .fileImporter(isPresented: $showSpreadsheetPicker,
                      allowedContentTypes: [.commaSeparatedText, .plainText, .spreadsheet],
                      allowsMultipleSelection: false) { result in
            if case .success(let urls) = result, let url = urls.first {
                let scoped = url.startAccessingSecurityScopedResource()
                defer { if scoped { url.stopAccessingSecurityScopedResource() } }
                if url.pathExtension.lowercased() == "xlsx" || url.pathExtension.lowercased() == "xls" {
                    store.showToast("تحليل Excel غير متاح بعد على الآيفون — استخدم CSV")
                    return
                }
                if let data = try? Data(contentsOf: url), let text = String(data: data, encoding: .utf8) {
                    spreadsheetResult = analyzeCSV(name: url.lastPathComponent, text: text)
                } else {
                    store.showToast("تعذر قراءة المرفق")
                }
            }
        }
    }
    var hero: some View {
        Button { onVoice() } label: {
            HStack(spacing: 14) {
                ZStack {
                    Circle().fill(palette.acc).frame(width: 56, height: 56)
                    GIcon(name: "graphic_eq", size: 28, color: palette.onAcc)
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text("محادثة صوتية مباشرة").font(gFont(16, .bold, scale: scale)).foregroundColor(palette.text)
                    Text("تحدث واستمع مع إمكانية المقاطعة الفورية").font(gFont(12, scale: scale)).foregroundColor(palette.sec)
                }
                Spacer()
                ZStack {
                    Circle().fill(palette.surface).frame(width: 36, height: 36)
                    GIcon(name: "arrow_forward", size: 18, color: palette.acc)
                }
            }
            .padding(18)
            .background(palette.accSoft)
            .clipShape(RoundedRectangle(cornerRadius: 24))
            .overlay(RoundedRectangle(cornerRadius: 24).stroke(palette.acc.opacity(0.4), lineWidth: 1))
        }
        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
        .gEnter(1, store.prefs.motionLevel)
    }
    func tile(_ icon: String, _ title: String, _ desc: String, badge: String?, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 0) {
                HStack(alignment: .top) {
                    iconBox(icon)
                    Spacer()
                    if let badge {
                        Text(badge).font(gFont(11, .bold, scale: scale)).foregroundColor(palette.acc)
                            .padding(.horizontal, 8).padding(.vertical, 2)
                            .background(palette.accSoft).clipShape(Capsule())
                    } else {
                        GIcon(name: "arrow_forward", size: 18, color: palette.sec.opacity(0.6))
                    }
                }
                Spacer(minLength: 14)
                Text(title).font(gFont(14, .bold, scale: scale)).foregroundColor(palette.text)
                    .padding(.bottom, 2)
                Text(desc).font(gFont(12, scale: scale)).foregroundColor(palette.sec)
                    .lineLimit(2).lineSpacing(4)
                    .multilineTextAlignment(.leading)
            }
            .padding(16)
            .frame(maxWidth: .infinity, minHeight: 148, alignment: .leading)
            .background(palette.surface)
            .clipShape(RoundedRectangle(cornerRadius: 22))
            .overlay(RoundedRectangle(cornerRadius: 22).stroke(palette.border, lineWidth: 1))
        }
        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
    }
    var wideTile: some View {
        Button { sheet = .translate } label: {
            HStack(spacing: 14) {
                iconBox("translate")
                VStack(alignment: .leading, spacing: 2) {
                    Text("المترجم").font(gFont(14, .bold, scale: scale)).foregroundColor(palette.text)
                    Text("ترجمة النصوص والصور والصوت بوضوح").font(gFont(12, scale: scale)).foregroundColor(palette.sec)
                }
                Spacer()
                GIcon(name: "arrow_forward", size: 18, color: palette.acc)
            }
            .padding(16)
            .background(palette.surface)
            .clipShape(RoundedRectangle(cornerRadius: 22))
            .overlay(RoundedRectangle(cornerRadius: 22).stroke(palette.border, lineWidth: 1))
        }
        .buttonStyle(PressStyle(level: store.prefs.motionLevel))
        .gEnter(4, store.prefs.motionLevel)
    }
    func iconBox(_ icon: String) -> some View {
        ZStack {
            RoundedRectangle(cornerRadius: 14).fill(palette.alt).frame(width: 44, height: 44)
            GIcon(name: icon, size: 22, color: palette.acc)
        }
    }
}

struct ToolSheetShell<Content: View>: View {
    var title: String
    var palette: Palette
    @ViewBuilder var content: Content
    @Environment(\.dismiss) var dismiss
    var body: some View {
        ZStack {
            palette.bg.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    HStack {
                        Text(title).font(gFont(20, .semibold)).foregroundColor(palette.text)
                        Spacer()
                        Button { dismiss() } label: { GIcon(name: "close", size: 20, color: palette.sec) }
                    }
                    content
                }
                .padding(20)
            }
        }
    }
}

struct GField: View {
    var label: String
    @Binding var text: String
    var palette: Palette
    var lines: Int = 1
    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label).font(gFont(12, .medium)).foregroundColor(palette.sec)
            TextField(label, text: $text, axis: .vertical)
                .font(gFont(15)).foregroundColor(palette.text).tint(palette.acc)
                .lineLimit(lines...max(lines, 6))
                .padding(.horizontal, 14).padding(.vertical, 12)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.border, lineWidth: 1))
        }
    }
}

struct PrimaryButton: View {
    var title: String
    var palette: Palette
    var level: MotionLevel = .full
    var enabled: Bool = true
    var action: () -> Void
    var body: some View {
        Button(action: action) {
            Text(title).font(gFont(15, .semibold))
                .foregroundColor(palette.onAcc)
                .frame(maxWidth: .infinity).frame(height: 52)
                .background(palette.acc.opacity(enabled ? 1 : 0.45))
                .clipShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(PressStyle(level: level))
        .disabled(!enabled)
    }
}

struct StudySheet: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    var onPrompt: (String) -> Void
    @State private var topic = ""
    @Environment(\.dismiss) var dismiss
    var body: some View {
        ToolSheetShell(title: "وضع الدراسة", palette: palette) {
            GField(label: "ماذا تريد أن تدرس؟", text: $topic, palette: palette)
            PrimaryButton(title: "شرح متدرج", palette: palette, enabled: !topic.isEmpty) {
                dismiss(); onPrompt("اشرح لي موضوع \"\(topic)\" بشكل متدرج من الأساسيات إلى التطبيق مع مثال عملي.")
            }
            PrimaryButton(title: "اختبار سريع", palette: palette, enabled: !topic.isEmpty) {
                dismiss(); onPrompt("أنشئ اختباراً من 5 أسئلة حول \"\(topic)\" مع الإجابات النموذجية في النهاية.")
            }
            PrimaryButton(title: "بطاقات مراجعة", palette: palette, enabled: !topic.isEmpty) {
                dismiss(); onPrompt("أنشئ 6 بطاقات مراجعة (سؤال / جواب) لموضوع \"\(topic)\".")
            }
        }
    }
}

struct TranslateSheet: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    var onPrompt: (String) -> Void
    @State private var lang = "الإنجليزية"
    @State private var text = ""
    @Environment(\.dismiss) var dismiss
    var body: some View {
        ToolSheetShell(title: "المترجم", palette: palette) {
            HStack(spacing: 8) {
                ForEach(["الإنجليزية", "العربية", "الفرنسية"], id: \.self) { option in
                    Button { lang = option } label: {
                        Text(option).font(gFont(13, .medium))
                            .foregroundColor(lang == option ? palette.onAcc : palette.text)
                            .padding(.horizontal, 14).frame(height: 38)
                            .background(lang == option ? palette.acc : palette.alt)
                            .clipShape(Capsule())
                            .overlay(Capsule().stroke(palette.border, lineWidth: 1))
                    }
                    .buttonStyle(PressStyle(level: store.prefs.motionLevel))
                }
                Spacer()
            }
            GField(label: "النص المراد ترجمته", text: $text, palette: palette, lines: 4)
            PrimaryButton(title: "ترجم", palette: palette, enabled: !text.isEmpty) {
                dismiss(); onPrompt("ترجم النص التالي إلى اللغة \(lang) بدقة وطبيعية:\n\(text)")
            }
        }
    }
}

struct RemindersSheet: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    @State private var title = ""
    @State private var minutes = "30"
    var body: some View {
        ToolSheetShell(title: "التذكيرات المحلية", palette: palette) {
            GField(label: "عنوان التذكير", text: $title, palette: palette)
            GField(label: "بعد كم دقيقة؟", text: $minutes, palette: palette)
            PrimaryButton(title: "حفظ التذكير محلياً", palette: palette, enabled: !title.isEmpty) {
                let mins = max(1, Int(minutes) ?? 30)
                let reminder = Reminder(title: title, date: Date().addingTimeInterval(Double(mins) * 60))
                store.reminders.insert(reminder, at: 0)
                store.scheduleReminder(reminder)
                store.showToast("تم حفظ التذكير")
                title = ""
            }
            Divider().background(palette.border)
            if store.reminders.isEmpty {
                EmptyState(icon: "alarm", title: "لا توجد تذكيرات", subtitle: "أنشئ تذكيراً محلياً وسيصلك إشعار على الجهاز.",
                           palette: palette, level: store.prefs.motionLevel)
            } else {
                ForEach(store.reminders) { reminder in
                    HStack(spacing: 10) {
                        Button {
                            if let i = store.reminders.firstIndex(where: { $0.id == reminder.id }) {
                                store.reminders[i].done.toggle()
                            }
                        } label: {
                            GIcon(name: reminder.done ? "check_circle" : "schedule", size: 20,
                                  color: reminder.done ? palette.acc : palette.sec)
                        }
                        VStack(alignment: .leading, spacing: 2) {
                            Text(reminder.title).font(gFont(13)).foregroundColor(palette.text)
                                .strikethrough(reminder.done)
                            Text(reminder.date, style: .time).font(gFont(11)).foregroundColor(palette.sec)
                        }
                        Spacer()
                        Button {
                            store.reminders.removeAll { $0.id == reminder.id }
                        } label: { GIcon(name: "delete", size: 18, color: palette.error) }
                    }
                    .padding(.vertical, 6)
                }
            }
        }
    }
}

struct ResearchSheet: View {
    @EnvironmentObject var store: Store
    var palette: Palette
    @State private var topic = ""
    @State private var maxSteps = 3.0
    @State private var plan: [String] = []
    @State private var doneSteps: Set<Int> = []
    @State private var report = ""
    @State private var busy = false
    var body: some View {
        ToolSheetShell(title: "البحث المعمق", palette: palette) {
            GField(label: "موضوع البحث", text: $topic, palette: palette)
            VStack(alignment: .leading, spacing: 6) {
                Text("الحد الأقصى للطلبات: \(Int(maxSteps))")
                    .font(gFont(13, .medium)).foregroundColor(palette.text)
                Slider(value: $maxSteps, in: 2...5, step: 1).tint(palette.acc)
            }
            Button {
                Task { await makePlan() }
            } label: {
                Text("اعرض الخطة أولاً").font(gFont(14, .semibold)).foregroundColor(palette.acc)
                    .frame(maxWidth: .infinity).frame(height: 48)
                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.acc, lineWidth: 1))
            }
            .buttonStyle(PressStyle(level: store.prefs.motionLevel))
            .disabled(topic.isEmpty || busy)
            ForEach(Array(plan.enumerated()), id: \.offset) { i, step in
                HStack(alignment: .top, spacing: 8) {
                    if doneSteps.contains(i) { GIcon(name: "check_circle", size: 16, color: palette.acc) }
                    Text("\(i + 1). \(step)").font(gFont(12)).foregroundColor(palette.text)
                    Spacer()
                }
            }
            if !plan.isEmpty {
                PrimaryButton(title: busy ? "جارٍ التنفيذ…" : "موافق — نفّذ البحث (\(plan.count) طلبات)",
                              palette: palette, enabled: !busy) {
                    Task { await execute() }
                }
            }
            if busy && report.isEmpty { ThinkingView(palette: palette, level: store.prefs.motionLevel) }
            if !report.isEmpty {
                ScrollView {
                    MarkdownView(text: report, palette: palette)
                        .padding(10)
                }
                .frame(height: 220)
                .background(palette.alt)
                .clipShape(RoundedRectangle(cornerRadius: 12))
            }
        }
    }
    func makePlan() async {
        busy = true; plan = []; doneSteps = []; report = ""
        let prompt = "ضع خطة بحث من \(Int(maxSteps)) أسئلة فرعية مرقمة فقط حول: \(topic). كل سؤال في سطر مستقل دون شرح."
        let answer = await ask(prompt)
        plan = answer.components(separatedBy: "\n")
            .map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { !$0.isEmpty }
            .map { line in
                var s = line
                while let first = s.first, first.isNumber || first == "." || first == "-" || first == " " { s.removeFirst() }
                return s
            }
            .prefix(Int(maxSteps)).map { $0 }
        if plan.isEmpty { plan = [topic] }
        busy = false
    }
    func execute() async {
        busy = true; report = ""; doneSteps = []
        var sections: [String] = []
        for (i, step) in plan.enumerated() {
            let answer = await ask("ابحث وأجب بدقة مع ذكر المصادر إن أمكن: \(step)")
            sections.append("## \(step)\n\n\(answer)")
            doneSteps.insert(i)
            report = sections.joined(separator: "\n\n")
        }
        busy = false
    }
    func ask(_ prompt: String) async -> String {
        if store.prefs.demoMode { return "الوضع التجريبي: ردود محلية بدون سيرفر." }
        do {
            return try await GobleAPI.chat(messages: [Message(role: "user", text: prompt)],
                                           system: store.systemPrompt(), webSearch: true,
                                           model: store.prefs.modelId) { _ in }
        } catch {
            return "تعذّر الاتصال بالسيرفر. تحقق من الإنترنت وحاول مجدداً"
        }
    }
}

// MARK: - Spreadsheet local analysis

struct ColumnStats: Identifiable {
    var id = UUID().uuidString
    var name: String; var sum, avg, median, minV, maxV: Double; var values: [Double]
}
struct SpreadsheetResult {
    var name: String; var rowCount: Int; var headers: [String]; var stats: [ColumnStats]
}
func analyzeCSV(name: String, text: String) -> SpreadsheetResult {
    let separator: Character = text.contains("\t") ? "\t" : text.contains(";") && !text.contains(",") ? ";" : ","
    let lines = text.components(separatedBy: .newlines).filter { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
    guard let first = lines.first else { return SpreadsheetResult(name: name, rowCount: 0, headers: [], stats: []) }
    let headers = first.split(separator: separator, omittingEmptySubsequences: false).map { $0.trimmingCharacters(in: .whitespaces) }
    let rows = lines.dropFirst().map { line in
        line.split(separator: separator, omittingEmptySubsequences: false).map { $0.trimmingCharacters(in: .whitespaces) }
    }
    var stats: [ColumnStats] = []
    for col in headers.indices {
        let values = rows.compactMap { row -> Double? in
            guard col < row.count else { return nil }
            return Double(row[col].replacingOccurrences(of: ",", with: "."))
        }
        if values.count >= 2 {
            let sorted = values.sorted()
            let mid = sorted.count / 2
            let median = sorted.count % 2 == 0 ? (sorted[mid - 1] + sorted[mid]) / 2 : sorted[mid]
            let sum = values.reduce(0, +)
            stats.append(ColumnStats(name: headers[col], sum: sum, avg: sum / Double(values.count),
                                     median: median, minV: sorted.first ?? 0, maxV: sorted.last ?? 0, values: values))
        }
    }
    return SpreadsheetResult(name: name, rowCount: rows.count, headers: headers, stats: stats)
}

struct SpreadsheetReport: View {
    var result: SpreadsheetResult
    var palette: Palette
    var onAnother: () -> Void
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(result.name).font(gFont(16, .semibold)).foregroundColor(palette.text).lineLimit(1)
                    Text("\(result.rowCount) صف • \(result.headers.count) أعمدة")
                        .font(gFont(12)).foregroundColor(palette.sec)
                }
                Spacer()
                Button { onAnother() } label: {
                    Text("ملف آخر").font(gFont(13, .semibold)).foregroundColor(palette.acc)
                        .padding(.horizontal, 14).frame(height: 38)
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(palette.acc, lineWidth: 1))
                }
            }
            ForEach(result.stats) { stat in
                VStack(alignment: .leading, spacing: 8) {
                    Text(stat.name).font(gFont(14, .bold)).foregroundColor(palette.text)
                    Text(String(format: "المجموع: %.2f • المتوسط: %.2f • الوسيط: %.2f", stat.sum, stat.avg, stat.median))
                        .font(gFont(12)).foregroundColor(palette.sec)
                    Text(String(format: "الأدنى: %.2f • الأعلى: %.2f", stat.minV, stat.maxV))
                        .font(gFont(12)).foregroundColor(palette.sec)
                    barChart(stat)
                }
                .padding(12)
                .background(palette.alt)
                .clipShape(RoundedRectangle(cornerRadius: 12))
            }
            if result.stats.isEmpty {
                Text("لا توجد أعمدة رقمية كافية للتحليل.").font(gFont(13)).foregroundColor(palette.sec)
            }
        }
        .padding(16)
        .frame(maxWidth: 680, alignment: .leading)
        .background(palette.surface)
        .clipShape(RoundedRectangle(cornerRadius: 20))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(palette.border, lineWidth: 1))
    }
    func barChart(_ stat: ColumnStats) -> some View {
        let values = Array(stat.values.prefix(12))
        let maxV = max(values.max() ?? 1, 0.0001)
        return HStack(alignment: .bottom, spacing: 6) {
            ForEach(Array(values.enumerated()), id: \.offset) { i, value in
                VStack(spacing: 6) {
                    ZStack(alignment: .bottom) {
                        RoundedRectangle(cornerRadius: 6).fill(palette.acc.opacity(0.12))
                        RoundedRectangle(cornerRadius: 6).fill(palette.acc)
                            .frame(height: max(4, CGFloat(value / maxV) * 120))
                    }
                    .frame(height: 120)
                    Text("\(i + 1)").font(gFont(10)).foregroundColor(palette.sec)
                }
                .frame(maxWidth: .infinity)
            }
        }
        .frame(height: 140)
    }
}
