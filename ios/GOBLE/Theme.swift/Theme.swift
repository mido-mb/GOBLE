import SwiftUI

// GOBLE native iOS — exact design tokens audited from the Android app
// (Color.kt / Type.kt / GobleMotion.kt / Material Icons Rounded).
// Maker: Mido.

extension Color {
    init(hex: String) {
        var s = hex.trimmingCharacters(in: .whitespaces)
        if s.hasPrefix("#") { s.removeFirst() }
        var v: UInt64 = 0
        Scanner(string: s).scanHexInt64(&v)
        let r, g, b, a: Double
        if s.count == 8 {
            a = Double((v >> 24) & 0xFF) / 255; r = Double((v >> 16) & 0xFF) / 255
            g = Double((v >> 8) & 0xFF) / 255; b = Double(v & 0xFF) / 255
        } else {
            a = 1; r = Double((v >> 16) & 0xFF) / 255
            g = Double((v >> 8) & 0xFF) / 255; b = Double(v & 0xFF) / 255
        }
        self.init(.sRGB, red: r, green: g, blue: b, opacity: a)
    }
}

struct Palette {
    var bg, surface, alt, border, text, sec, acc, onAcc: Color
    var success = Color(hex: "#34A853")
    var warning = Color(hex: "#F2B705")
    var error = Color(hex: "#E5484D")
    var accSoft: Color { acc.opacity(0.16) }
}

struct AccentPreset: Identifiable {
    var id, label, dark, light, onDark, onLight: String
}

let ACCENT_PRESETS: [AccentPreset] = [
    .init(id: "violet", label: "بنفسجي", dark: "#9D9DF2", light: "#5B5BD6", onDark: "#17172B", onLight: "#FFFFFF"),
    .init(id: "blue", label: "أزرق", dark: "#7EB0FF", light: "#2563EB", onDark: "#0F1D3A", onLight: "#FFFFFF"),
    .init(id: "teal", label: "فيروزي", dark: "#5EEAD4", light: "#0F766E", onDark: "#072A27", onLight: "#FFFFFF"),
    .init(id: "green", label: "أخضر", dark: "#78D19A", light: "#2B7A4B", onDark: "#0D2918", onLight: "#FFFFFF"),
    .init(id: "pink", label: "وردي", dark: "#F595BA", light: "#BE3B6E", onDark: "#330E1D", onLight: "#FFFFFF"),
    .init(id: "amber", label: "كهرماني", dark: "#F2B86B", light: "#B46515", onDark: "#2D1803", onLight: "#FFFFFF"),
]

func makePalette(dark: Bool, amoled: Bool, presetId: String, customHex: String) -> Palette {
    var p: Palette
    if amoled {
        p = Palette(bg: Color(hex: "#000000"), surface: Color(hex: "#0A0A0A"), alt: Color(hex: "#141414"), border: Color(hex: "#262626"), text: Color(hex: "#F5F5F5"), sec: Color(hex: "#9A9A9A"), acc: Color(hex: "#9D9DF2"), onAcc: Color(hex: "#17172B"))
    } else if dark {
        p = Palette(bg: Color(hex: "#1C1B19"), surface: Color(hex: "#262522"), alt: Color(hex: "#302E2A"), border: Color(hex: "#3A3833"), text: Color(hex: "#ECEAE3"), sec: Color(hex: "#A8A59C"), acc: Color(hex: "#9D9DF2"), onAcc: Color(hex: "#17172B"))
    } else {
        p = Palette(bg: Color(hex: "#FAF9F6"), surface: Color(hex: "#FFFFFF"), alt: Color(hex: "#F1EFE9"), border: Color(hex: "#E4E1D8"), text: Color(hex: "#1F1E1B"), sec: Color(hex: "#6B6860"), acc: Color(hex: "#5B5BD6"), onAcc: Color(hex: "#FFFFFF"))
        p.success = Color(hex: "#2E7D32"); p.warning = Color(hex: "#B26A00"); p.error = Color(hex: "#D92D20")
    }
    if presetId == "custom", !customHex.isEmpty {
        p.acc = Color(hex: customHex)
        p.onAcc = dark || amoled ? Color(hex: "#2D1803") : Color.white
    } else if let preset = ACCENT_PRESETS.first(where: { $0.id == presetId }) {
        p.acc = Color(hex: dark || amoled ? preset.dark : preset.light)
        p.onAcc = Color(hex: dark || amoled ? preset.onDark : preset.onLight)
    }
    return p
}

func gFont(_ size: CGFloat, _ weight: Font.Weight = .regular, scale: CGFloat = 1) -> Font {
    let name: String
    switch weight {
    case .bold, .heavy, .black: name = "IBMPlexSansArabic-Bold"
    case .semibold: name = "IBMPlexSansArabic-SemiBold"
    case .medium: name = "IBMPlexSansArabic-Medium"
    default: name = "IBMPlexSansArabic-Regular"
    }
    return .custom(name, size: size * scale)
}
func gMono(_ size: CGFloat, scale: CGFloat = 1) -> Font { .custom("JetBrainsMono-Regular", size: size * scale) }

enum MotionLevel: String, Codable, CaseIterable {
    case full, reduced, off
    var label: String { self == .full ? "كاملة" : self == .reduced ? "مخفّضة" : "إيقاف" }
    func ms(_ base: Double) -> Double {
        switch self { case .full: return base; case .reduced: return max(60, base * 0.6); case .off: return 0 }
    }
    var staggerMs: Double { self == .full ? 60 : self == .reduced ? 30 : 0 }
}

enum Motion {
    static let press = 120.0, pressScale = 0.96, enter = 220.0, enterOffset = 12.0
    static let screen = 300.0, sheet = 350.0, transition = 250.0, stagger = 60.0
    static let themeReveal = 450.0, splashDraw = 700.0, splashHold = 320.0
    static let ambientCycle = 14000.0, shimmerCycle = 1300.0
    static let thinkSpin = 1400.0, thinkPulse = 950.0, floatCycle = 2600.0
    static let caretBlink = 520.0, shake = 380.0, copyCheck = 320.0, copyReset = 1800.0
    static let regenSpin = 460.0, likeBurst = 550.0, attachRotate = 45.0
    static let drawerBgScale = 0.955, drawerBgCorner = 24.0
    static func anim(_ ms: Double, _ level: MotionLevel) -> Animation? {
        let d = level.ms(ms)
        return d <= 0 ? nil : .timingCurve(0.4, 0, 0.2, 1, duration: d / 1000)
    }
    static func spring(_ level: MotionLevel) -> Animation? {
        level == .off ? nil : .spring(response: 0.42, dampingFraction: 0.8)
    }
}

struct PressStyle: ButtonStyle {
    var level: MotionLevel = .full
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? Motion.pressScale : 1)
            .animation(Motion.anim(Motion.press, level), value: configuration.isPressed)
    }
}

struct EnterModifier: ViewModifier {
    var index: Int = 0
    var level: MotionLevel = .full
    @State private var shown = false
    func body(content: Content) -> some View {
        content.opacity(shown ? 1 : 0).offset(y: shown ? 0 : Motion.enterOffset)
            .onAppear {
                if level == .off { shown = true; return }
                withAnimation(Motion.anim(Motion.enter, level)?.delay(Double(index) * level.staggerMs / 1000)) { shown = true }
            }
    }
}
extension View {
    func gEnter(_ index: Int = 0, _ level: MotionLevel = .full) -> some View { modifier(EnterModifier(index: index, level: level)) }
}

struct ShakeModifier: ViewModifier {
    var trigger: Int
    func body(content: Content) -> some View {
        content.keyframeAnimator(initialValue: 0.0, trigger: trigger) { view, x in view.offset(x: x) } keyframes: { _ in
            KeyframeTrack {
                CubicKeyframe(0.0, duration: 0.001)
                CubicKeyframe(-8.0, duration: 0.068)
                CubicKeyframe(6.8, duration: 0.076)
                CubicKeyframe(-4.8, duration: 0.076)
                CubicKeyframe(2.8, duration: 0.076)
                CubicKeyframe(-1.2, duration: 0.046)
                CubicKeyframe(0.0, duration: 0.038)
            }
        }
    }
}

let ICON_MAP: [String: String] = [
    "menu": "line.3.horizontal", "light_mode": "sun.max.fill", "dark_mode": "moon.fill",
    "keyboard_arrow_down": "chevron.down", "add": "plus", "mic": "mic.fill",
    "send": "paperplane.fill", "stop": "stop.fill", "arrow_forward": "arrow.left",
    "arrow_back": "arrow.right", "home": "house.fill", "code": "chevron.left.forwardslash.chevron.right",
    "folder": "folder.fill", "smart_toy": "cpu.fill", "psychology": "brain.head.profile",
    "bookmark": "bookmark.fill", "bookmark_border": "bookmark", "auto_awesome": "sparkles",
    "settings": "gearshape.fill", "search": "magnifyingglass", "visibility_off": "eye.slash.fill",
    "edit": "pencil", "push_pin": "pin.fill", "delete": "trash.fill",
    "download": "arrow.down.circle.fill", "graphic_eq": "waveform", "school": "graduationcap.fill",
    "alarm": "alarm.fill", "table_chart": "tablecells.fill", "translate": "globe",
    "content_copy": "doc.on.doc.fill", "share": "square.and.arrow.up", "volume_up": "speaker.wave.2.fill",
    "thumb_up": "hand.thumbsup.fill", "thumb_down": "hand.thumbsdown.fill", "refresh": "arrow.clockwise",
    "play_arrow": "play.fill", "photo_camera": "camera.fill", "image": "photo.fill",
    "movie": "film.fill", "picture_as_pdf": "doc.richtext.fill", "description": "doc.text.fill",
    "check": "checkmark", "close": "xmark", "more_vert": "ellipsis", "more_horiz": "ellipsis",
    "check_circle": "checkmark.circle.fill", "lock": "lock.fill", "palette": "paintpalette.fill",
    "notifications": "bell.fill", "star": "star.fill", "person": "person.fill",
    "info": "info.circle.fill", "warning": "exclamationmark.triangle.fill",
    "backspace": "delete.left.fill", "phone_iphone": "iphone", "language": "globe",
    "edit_note": "square.and.pencil", "attach_file": "paperclip", "schedule": "clock.fill",
    "calendar_month": "calendar", "key": "key.fill", "shield": "shield.fill",
    "contrast": "circle.lefthalf.filled", "smartphone": "iphone", "lightbulb": "lightbulb.fill",
    "menu_book": "book.fill", "mail": "envelope.fill", "save": "square.and.arrow.down.fill",
    "print": "printer.fill", "link": "link", "visibility": "eye.fill",
    "favorite": "heart.fill", "chat_bubble": "bubble.left.fill", "science": "flask.fill",
    "target": "scope", "delete_sweep": "trash.slash.fill", "undo": "arrow.uturn.backward",
    "arrow_downward": "arrow.down", "expand_more": "chevron.down", "expand_less": "chevron.up",
]

struct GIcon: View {
    var name: String
    var size: CGFloat = 20
    var color: Color? = nil
    var body: some View {
        Image(systemName: ICON_MAP[name] ?? "questionmark.circle")
            .font(.system(size: size, weight: .semibold))
            .foregroundColor(color)
            .frame(width: size + 4, height: size + 4)
    }
}
