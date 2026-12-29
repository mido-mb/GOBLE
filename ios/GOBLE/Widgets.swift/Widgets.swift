import SwiftUI
import AVKit
import WebKit

// GOBLE native iOS — brand mark, motion widgets, markdown, backgrounds.
// Exact geometry/timing audited from GobleBrandMark.kt / GobleMotionWidgets.kt.

struct BrandMark: View {
    var size: CGFloat = 44
    var textColor: Color
    var accent: Color
    var progress: CGFloat = 1
    var body: some View {
        ZStack {
            Circle()
                .trim(from: 0, to: (285.0 / 360.0) * progress)
                .stroke(textColor, style: StrokeStyle(lineWidth: size * 0.16, lineCap: .butt))
                .frame(width: size * 0.776, height: size * 0.776)
                .rotationEffect(.degrees(42))
            Rectangle()
                .fill(accent)
                .frame(width: size * 0.388 * progress, height: size * 0.16)
                .offset(x: size * 0.194 * progress)
                .opacity(progress > 0.55 ? 1 : 0)
        }
        .frame(width: size, height: size)
    }
}

struct AmbientView: View {
    var palette: Palette
    var dark: Bool
    var enabled: Bool
    var level: MotionLevel
    var body: some View {
        GeometryReader { geo in
            if enabled && level == .full {
                TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { tl in
                    let t = tl.date.timeIntervalSinceReferenceDate
                    let phase = t.truncatingRemainder(dividingBy: 14) / 14 * 2 * Double.pi
                    let w = geo.size.width, h = geo.size.height
                    let m = max(w, h)
                    ZStack {
                        RadialGradient(colors: [palette.acc.opacity(dark ? 0.11 : 0.08), .clear],
                                       center: UnitPoint(x: 0.78 + 0.10 * sin(phase), y: 0.12 + 0.08 * cos(phase)),
                                       startRadius: 0, endRadius: m * 0.58)
                        RadialGradient(colors: [palette.acc.opacity(dark ? 0.06 : 0.045), .clear],
                                       center: UnitPoint(x: 0.15 + 0.08 * cos(phase), y: 0.88 + 0.06 * sin(phase)),
                                       startRadius: 0, endRadius: m * 0.50)
                    }
                }
            }
        }
        .allowsHitTesting(false)
    }
}

struct ShimmerText: View {
    var text: String
    var palette: Palette
    var size: CGFloat = 14
    var level: MotionLevel = .full
    var body: some View {
        if level == .full {
            TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { tl in
                let t = tl.date.timeIntervalSinceReferenceDate
                let frac = CGFloat(t.truncatingRemainder(dividingBy: 1.3) / 1.3)
                Text(text).font(gFont(size))
                    .foregroundStyle(LinearGradient(
                        colors: [palette.sec, palette.text, palette.acc, palette.sec],
                        startPoint: UnitPoint(x: frac * 2 - 1, y: 0.5),
                        endPoint: UnitPoint(x: frac * 2, y: 0.5)))
            }
        } else {
            Text(text).font(gFont(size)).foregroundColor(palette.sec)
        }
    }
}

struct ThinkingView: View {
    var palette: Palette
    var level: MotionLevel
    var body: some View {
        HStack(spacing: 10) {
            TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { tl in
                let t = tl.date.timeIntervalSinceReferenceDate
                let spin = level == .full ? (t.truncatingRemainder(dividingBy: 1.4) / 1.4) * 360 : 0
                let pulse = level == .full ? 0.94 + 0.06 * (0.5 + 0.5 * sin(t / 0.95 * Double.pi)) : 1
                BrandMark(size: 26, textColor: palette.text, accent: palette.acc)
                    .rotationEffect(.degrees(spin))
                    .scaleEffect(pulse)
                    .opacity(level == .full ? 0.75 + 0.25 * (0.5 + 0.5 * sin(t / 0.95 * Double.pi)) : 1)
            }
            .frame(width: 30, height: 30)
            ShimmerText(text: "يفكر…", palette: palette, level: level)
            Spacer()
        }
        .padding(.horizontal, 4).padding(.vertical, 8)
    }
}

struct CheckmarkView: View {
    var color: Color
    @State private var progress: CGFloat = 0
    var body: some View {
        Path { p in
            p.move(to: CGPoint(x: 0.20 * 24, y: 0.54 * 24))
            p.addLine(to: CGPoint(x: 0.42 * 24, y: 0.74 * 24))
            p.addLine(to: CGPoint(x: 0.82 * 24, y: 0.28 * 24))
        }
        .trim(from: 0, to: progress)
        .stroke(color, style: StrokeStyle(lineWidth: 24 * 0.12, lineCap: .round, lineJoin: .round))
        .frame(width: 24, height: 24)
        .onAppear { withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: 0.32)) { progress = 1 } }
    }
}

struct LikeBurst: View {
    var color: Color
    var trigger: Int
    @State private var animate = false
    var body: some View {
        ZStack {
            ForEach(0..<6, id: \.self) { i in
                let angle = Double(i * 60 - 90) * Double.pi / 180
                Circle().fill(color)
                    .frame(width: animate ? 3.4 : 6.8, height: animate ? 3.4 : 6.8)
                    .offset(x: animate ? cos(angle) * 27 : cos(angle) * 6,
                            y: animate ? sin(angle) * 27 : sin(angle) * 6)
                    .opacity(animate ? 0 : 1)
            }
        }
        .allowsHitTesting(false)
        .onChange(of: trigger) { _ in
            animate = false
            withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: 0.55)) { animate = true }
        }
    }
}

enum VoiceState { case idle, listening, thinking, speaking }

struct VoiceOrb: View {
    var state: VoiceState
    var amplitude: CGFloat = 0
    var palette: Palette
    var size: CGFloat = 136
    var level: MotionLevel = .full
    var body: some View {
        ZStack {
            TimelineView(.animation(minimumInterval: 1.0 / 60.0)) { tl in
                Canvas { ctx, canvasSize in
                    draw(ctx: &ctx, size: canvasSize, t: tl.date.timeIntervalSinceReferenceDate)
                }
            }
            .frame(width: size, height: size)
            GIcon(name: state == .listening || state == .speaking ? "stop" : "mic", size: 32,
                  color: state == .listening || state == .speaking ? palette.onAcc : palette.acc)
        }
        .frame(width: size, height: size)
    }
    private func draw(ctx: inout GraphicsContext, size: CGSize, t: Double) {
        let cx = size.width / 2, cy = size.height / 2
        let baseR = size.width * 0.28
        let cycle = state == .thinking ? 1.6 : 2.4
        let phase = level == .off ? 0 : (t.truncatingRemainder(dividingBy: cycle) / cycle) * 2 * Double.pi
        let breathe = level == .off ? 0.5 : 0.5 - 0.5 * cos(t / 1.1 * Double.pi)
        func circle(_ r: CGFloat, _ alpha: Double, stroke: Bool = false, lw: CGFloat = 2.5) {
            let rect = CGRect(x: cx - r, y: cy - r, width: r * 2, height: r * 2)
            if stroke {
                ctx.stroke(Path(ellipseIn: rect), with: .color(palette.acc.opacity(alpha)), lineWidth: lw)
            } else {
                ctx.fill(Path(ellipseIn: rect), with: .color(palette.acc.opacity(alpha)))
            }
        }
        switch state {
        case .idle:
            circle(baseR * (1.28 + breathe * 0.08), 0.16)
            circle(baseR, 0.25)
        case .listening:
            let amp = max(0, min(1, amplitude))
            let boost = amp * 0.35 + 0.05 * sin(phase * 2)
            circle(baseR * (1.42 + boost * 1.15), 0.14 + Double(amp) * 0.10)
            var path = Path()
            for s in 0...48 {
                let a = Double(s) / 48 * 2 * Double.pi
                let ripple = sin(a * 5 + phase * 3) * (6 + Double(amp) * 22) + cos(a * 3 - phase * 2) * (4 + Double(amp) * 14)
                let r = Double(baseR) * (1 + Double(amp) * 0.24) + ripple * Double(size.width) / 272
                let pt = CGPoint(x: cx + cos(a) * r, y: cy + sin(a) * r)
                if s == 0 { path.move(to: pt) } else { path.addLine(to: pt) }
            }
            path.closeSubpath()
            ctx.fill(path, with: .color(palette.acc))
            ctx.fill(path, with: .color(palette.acc.opacity(0.55)))
        case .thinking:
            circle(baseR * 1.18, 0.16)
            let arcR = baseR * 1.38
            var arc = Path()
            arc.addArc(center: CGPoint(x: cx, y: cy), radius: arcR,
                       startAngle: .radians(phase), endAngle: .radians(phase + 110 * Double.pi / 180), clockwise: false)
            ctx.stroke(arc, with: .color(palette.acc), style: StrokeStyle(lineWidth: 4, lineCap: .round))
            var arc2 = Path()
            arc2.addArc(center: CGPoint(x: cx, y: cy), radius: arcR * 0.78,
                        startAngle: .radians(phase + Double.pi), endAngle: .radians(phase + Double.pi + 70 * Double.pi / 180), clockwise: false)
            ctx.stroke(arc2, with: .color(palette.acc.opacity(0.45)), style: StrokeStyle(lineWidth: 3, lineCap: .round))
        case .speaking:
            for k in 0..<3 {
                let frac = (phase / (2 * Double.pi) + Double(k) / 3).truncatingRemainder(dividingBy: 1)
                circle(baseR * (0.95 + frac * 0.85), (1 - frac) * 0.35, stroke: true, lw: 2.5)
            }
            circle(baseR * (0.88 + breathe * 0.14), 1)
        }
    }
}

struct EmptyState: View {
    var icon: String
    var title: String
    var subtitle: String
    var palette: Palette
    var level: MotionLevel
    @State private var up = false
    var body: some View {
        VStack(spacing: 12) {
            GIcon(name: icon, size: 54, color: palette.sec)
                .offset(y: level == .full ? (up ? -5 : 5) : 0)
                .onAppear {
                    if level == .full {
                        withAnimation(.easeInOut(duration: 2.6).repeatForever(autoreverses: true)) { up = true }
                    }
                }
            Text(title).font(gFont(16, .semibold)).foregroundColor(palette.text)
            Text(subtitle).font(gFont(12)).foregroundColor(palette.sec)
                .multilineTextAlignment(.center).lineSpacing(5)
        }
        .padding(32)
        .frame(maxWidth: .infinity)
    }
}

struct ShareSheet: UIViewControllerRepresentable {
    var items: [Any]
    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: items, applicationActivities: nil)
    }
    func updateUIViewController(_ vc: UIActivityViewController, context: Context) {}
}

struct WebPreview: UIViewRepresentable {
    var html: String
    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.defaultWebpagePreferences.allowsContentJavaScript = true
        let view = WKWebView(frame: .zero, configuration: config)
        view.isOpaque = false
        view.loadHTMLString(html, baseURL: nil)
        return view
    }
    func updateUIView(_ view: WKWebView, context: Context) {
        view.loadHTMLString(html, baseURL: nil)
    }
}

struct LoopingVideoView: UIViewRepresentable {
    var url: URL
    func makeUIView(context: Context) -> UIView {
        let view = UIView()
        let player = AVPlayer(url: url)
        player.isMuted = true
        player.actionAtItemEnd = .none
        let layer = AVPlayerLayer(player: player)
        layer.videoGravity = .resizeAspectFill
        view.layer.addSublayer(layer)
        context.coordinator.player = player
        context.coordinator.layer = layer
        NotificationCenter.default.addObserver(context.coordinator, selector: #selector(Coordinator.loop),
                                               name: .AVPlayerItemDidPlayToEndTime, object: player.currentItem)
        player.play()
        return view
    }
    func updateUIView(_ view: UIView, context: Context) {
        context.coordinator.layer?.frame = view.bounds
    }
    func makeCoordinator() -> Coordinator { Coordinator() }
    final class Coordinator: NSObject {
        var player: AVPlayer?
        var layer: AVPlayerLayer?
        @objc func loop() { player?.seek(to: .zero); player?.play() }
    }
}

struct BackgroundView: View {
    var file: String?
    var kind: String
    var body: some View {
        if let url = fileURL(file) {
            if kind == "video" {
                LoopingVideoView(url: url).ignoresSafeArea()
            } else if let data = try? Data(contentsOf: url), let img = UIImage(data: data) {
                Image(uiImage: img).resizable().scaledToFill().ignoresSafeArea()
            }
        }
    }
}

// MARK: - Markdown (GobleMarkdown.kt equivalent)

struct MarkdownView: View {
    var text: String
    var palette: Palette
    var scale: CGFloat = 1
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            ForEach(Array(blocks.enumerated()), id: \.offset) { _, block in
                blockView(block)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
    enum Block { case text(String), code(String, String), heading(Int, String), table([[String]]), quote(String) }
    var blocks: [Block] {
        var result: [Block] = []
        var lines = text.components(separatedBy: "\n")
        var i = 0
        while i < lines.count {
            let line = lines[i]
            if line.hasPrefix("```") {
                let lang = String(line.dropFirst(3)).trimmingCharacters(in: .whitespaces)
                var code: [String] = []
                i += 1
                while i < lines.count && !lines[i].hasPrefix("```") { code.append(lines[i]); i += 1 }
                result.append(.code(lang, code.joined(separator: "\n")))
            } else if line.hasPrefix("### ") {
                result.append(.heading(3, String(line.dropFirst(4))))
            } else if line.hasPrefix("## ") {
                result.append(.heading(2, String(line.dropFirst(3))))
            } else if line.hasPrefix("# ") {
                result.append(.heading(1, String(line.dropFirst(2))))
            } else if line.hasPrefix("> ") {
                result.append(.quote(String(line.dropFirst(2))))
            } else if line.trimmingCharacters(in: .whitespaces).hasPrefix("|") {
                var rows: [[String]] = []
                while i < lines.count && lines[i].trimmingCharacters(in: .whitespaces).hasPrefix("|") {
                    let cells = lines[i].split(separator: "|", omittingEmptySubsequences: false)
                        .map { $0.trimmingCharacters(in: .whitespaces) }
                        .filter { !$0.isEmpty && !$0.allSatisfy { $0 == "-" || $0 == ":" } }
                    if !cells.isEmpty { rows.append(cells) }
                    i += 1
                }
                if !rows.isEmpty { result.append(.table(rows)) }
                continue
            } else if !line.trimmingCharacters(in: .whitespaces).isEmpty {
                result.append(.text(line))
            }
            i += 1
        }
        return result
    }
    @ViewBuilder func blockView(_ block: Block) -> some View {
        switch block {
        case .text(let line):
            inlineText(line)
        case .heading(let level, let line):
            Text(line).font(gFont(level == 1 ? 20 : level == 2 ? 17 : 15, .semibold, scale: scale))
                .foregroundColor(palette.text)
        case .quote(let line):
            HStack(spacing: 10) {
                Rectangle().fill(palette.acc).frame(width: 3)
                inlineText(line).foregroundColor(palette.sec)
            }
        case .code(let lang, let code):
            VStack(alignment: .leading, spacing: 0) {
                HStack {
                    Text(lang.isEmpty ? "code" : lang).font(gMono(11, scale: scale)).foregroundColor(palette.sec)
                    Spacer()
                    Button {
                        UIPasteboard.general.string = code
                    } label: { GIcon(name: "content_copy", size: 15, color: palette.sec) }
                }
                .padding(.horizontal, 12).padding(.vertical, 7)
                Divider().background(palette.border)
                ScrollView(.horizontal, showsIndicators: false) {
                    Text(code).font(gMono(12.5, scale: scale)).foregroundColor(palette.text)
                        .textSelection(.enabled).padding(12)
                        .environment(\.layoutDirection, .leftToRight)
                }
            }
            .background(palette.alt)
            .clipShape(RoundedRectangle(cornerRadius: 14))
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.border, lineWidth: 1))
        case .table(let rows):
            ScrollView(.horizontal, showsIndicators: false) {
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(Array(rows.enumerated()), id: \.offset) { r, row in
                        HStack(spacing: 0) {
                            ForEach(Array(row.enumerated()), id: \.offset) { _, cell in
                                Text(cell)
                                    .font(gFont(12.5, r == 0 ? .semibold : .regular, scale: scale))
                                    .foregroundColor(palette.text)
                                    .padding(.horizontal, 10).padding(.vertical, 7)
                                    .frame(minWidth: 90, alignment: .leading)
                                    .background(r == 0 ? palette.alt : palette.surface)
                                    .border(palette.border, width: 0.5)
                            }
                        }
                    }
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 12))
        }
    }
    func inlineText(_ line: String) -> Text {
        var s = line
        var bullet = ""
        if s.hasPrefix("- ") || s.hasPrefix("* ") { bullet = "•  "; s = String(s.dropFirst(2)) }
        if let attr = try? AttributedString(markdown: bullet + s) {
            return Text(attr).font(gFont(15, scale: scale)).foregroundColor(palette.text)
        }
        return Text(bullet + s).font(gFont(15, scale: scale)).foregroundColor(palette.text)
    }
}
