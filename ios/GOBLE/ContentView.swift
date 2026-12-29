import SwiftUI
import WebKit

// GOBLE iPhone shell — made by Mido.
// It presents the exact same GOBLE app (same buttons, shapes, colors, strings,
// screens and features as Android/website) connected to the same server.
// Nothing is simplified: home, chat streaming, drawer, tools, outputs,
// projects, assistants, memory, saved, settings, backgrounds and voice UI
// are the identical interface.

enum GobleConfig {
    static let appURL = URL(string: "https://mido-mb.github.io/goble-downloads/?online=1&ios=1")!
    static let serverURL = URL(string: "https://goble.mido11mb.workers.dev")!
    static let ipaURL = URL(string: "https://github.com/mido-mb/goble-downloads/releases/download/ios/GOBLE.ipa")!
    static var currentVersion: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.3"
    }
}

extension Color {
    static let gobleBG = Color(red: 0x1C / 255, green: 0x1B / 255, blue: 0x19 / 255)
    static let gobleSurface = Color(red: 0x26 / 255, green: 0x25 / 255, blue: 0x22 / 255)
    static let gobleText = Color(red: 0xEC / 255, green: 0xEA / 255, blue: 0xE3 / 255)
    static let gobleSecondary = Color(red: 0xA8 / 255, green: 0xA5 / 255, blue: 0x9C / 255)
    static let gobleAccent = Color(red: 0xE8 / 255, green: 0x76 / 255, blue: 0x2D / 255)
}

/// Exact BrandMark geometry from the app: 16% stroke, 285 degree arc from 42
/// degrees in text color, horizontal accent bar from center to the right edge.
struct BrandMark: View {
    var size: CGFloat = 96
    var body: some View {
        ZStack {
            Circle()
                .trim(from: 0, to: 285.0 / 360.0)
                .stroke(Color.gobleText, style: StrokeStyle(lineWidth: size * 0.16, lineCap: .butt))
                .rotationEffect(.degrees(42))
                .frame(width: size * 0.776, height: size * 0.776)
            Rectangle()
                .fill(Color.gobleAccent)
                .frame(width: size * 0.388, height: size * 0.16)
                .offset(x: size * 0.194)
        }
        .frame(width: size, height: size)
    }
}

struct ContentView: View {
    @State private var loaded = false
    @State private var failed = false
    @State private var reloadToken = 0
    @State private var showUpdate = false
    @State private var latestVersion = ""

    var body: some View {
        ZStack {
            Color.gobleBG.ignoresSafeArea()
            GobleWebView(loaded: $loaded, failed: $failed, reloadToken: reloadToken)
                .ignoresSafeArea()
            if !loaded && !failed {
                VStack(spacing: 18) {
                    BrandMark(size: 96)
                    Text("GOBLE")
                        .font(.system(size: 20, weight: .bold))
                        .tracking(3)
                        .foregroundColor(.gobleText)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color.gobleBG)
            }
            if failed {
                VStack(spacing: 16) {
                    BrandMark(size: 72)
                    Text("تعذّر الاتصال بالسيرفر. تحقق من الإنترنت وحاول مجدداً")
                        .foregroundColor(.gobleSecondary)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 32)
                    Button(action: {
                        failed = false
                        loaded = false
                        reloadToken += 1
                    }) {
                        Text("حاول مجدداً")
                            .font(.system(size: 16, weight: .semibold))
                            .foregroundColor(Color(red: 0x17 / 255, green: 0x17 / 255, blue: 0x2B / 255))
                            .frame(maxWidth: 320)
                            .padding(.vertical, 15)
                            .background(Color.gobleAccent)
                            .cornerRadius(16)
                    }
                    .padding(.horizontal, 24)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color.gobleBG)
            }
        }
        .alert(isPresented: $showUpdate) {
            Alert(
                title: Text("يوجد تحديث جديد"),
                message: Text("الإصدار \(latestVersion) متاح. حمّل ملف IPA الجديد ووقّعه بـ AltStore أو SideStore."),
                primaryButton: .default(Text("تحديث الآن")) {
                    UIApplication.shared.open(GobleConfig.ipaURL)
                },
                secondaryButton: .cancel(Text("لاحقاً"))
            )
        }
        .onAppear(perform: checkForUpdate)
    }

    private func checkForUpdate() {
        let url = GobleConfig.serverURL.appendingPathComponent("version")
        URLSession.shared.dataTask(with: url) { data, _, _ in
            guard let data = data,
                  let object = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let latest = (object["latestVersionName"] as? String) ?? (object["version"] as? String),
                  Self.isNewer(latest, than: GobleConfig.currentVersion) else { return }
            DispatchQueue.main.async {
                latestVersion = latest
                showUpdate = true
            }
        }.resume()
    }

    static func isNewer(_ lhs: String, than rhs: String) -> Bool {
        let a = lhs.split(separator: ".").map { Int($0) ?? 0 }
        let b = rhs.split(separator: ".").map { Int($0) ?? 0 }
        for i in 0..<max(a.count, b.count) {
            let x = i < a.count ? a[i] : 0
            let y = i < b.count ? b[i] : 0
            if x != y { return x > y }
        }
        return false
    }
}

struct GobleWebView: UIViewRepresentable {
    @Binding var loaded: Bool
    @Binding var failed: Bool
    var reloadToken: Int

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIView(context: Context) -> WKWebView {
        let configuration = WKWebViewConfiguration()
        configuration.allowsInlineMediaPlayback = true
        configuration.mediaTypesRequiringUserActionForPlayback = []
        configuration.defaultWebpagePreferences.allowsContentJavaScript = true
        configuration.websiteDataStore = .default()
        let webView = WKWebView(frame: .zero, configuration: configuration)
        webView.navigationDelegate = context.coordinator
        webView.uiDelegate = context.coordinator
        webView.isOpaque = false
        webView.backgroundColor = UIColor(red: 0x1C / 255, green: 0x1B / 255, blue: 0x19 / 255, alpha: 1)
        webView.scrollView.backgroundColor = webView.backgroundColor
        if #available(iOS 15.0, *) {
            webView.underPageBackgroundColor = webView.backgroundColor
        }
        webView.customUserAgent = (webView.value(forKey: "userAgent") as? String ?? "") + " GOBLE-iOS/" + GobleConfig.currentVersion
        webView.load(URLRequest(url: GobleConfig.appURL))
        context.coordinator.lastReloadToken = reloadToken
        return webView
    }

    func updateUIView(_ webView: WKWebView, context: Context) {
        if context.coordinator.lastReloadToken != reloadToken {
            context.coordinator.lastReloadToken = reloadToken
            webView.load(URLRequest(url: GobleConfig.appURL))
        }
    }

    final class Coordinator: NSObject, WKNavigationDelegate, WKUIDelegate {
        var parent: GobleWebView
        var lastReloadToken = 0
        init(_ parent: GobleWebView) { self.parent = parent }

        func webView(_ webView: WKWebView, decidePolicyFor navigationAction: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
            if let url = navigationAction.request.url,
               url.host == "github.com",
               url.path.contains("/releases/download/") {
                UIApplication.shared.open(url)
                decisionHandler(.cancel)
                return
            }
            if navigationAction.targetFrame == nil, let url = navigationAction.request.url {
                webView.load(URLRequest(url: url))
                decisionHandler(.cancel)
                return
            }
            decisionHandler(.allow)
        }

        func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) {
            parent.loaded = true
            parent.failed = false
        }

        func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) {
            if (error as NSError).code != NSURLErrorCancelled { parent.failed = true }
        }

        func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) {
            if (error as NSError).code != NSURLErrorCancelled { parent.failed = true }
        }

        func webView(_ webView: WKWebView, createWebViewWith configuration: WKWebViewConfiguration, for navigationAction: WKNavigationAction, windowFeatures: WKWindowFeatures) -> WKWebView? {
            if let url = navigationAction.request.url {
                webView.load(URLRequest(url: url))
            }
            return nil
        }

        @available(iOS 15.0, *)
        func webView(_ webView: WKWebView, requestMediaCapturePermissionFor origin: WKSecurityOrigin, initiatedByFrame frame: WKFrameInfo, type: WKMediaCaptureType, decisionHandler: @escaping (WKPermissionDecision) -> Void) {
            decisionHandler(.grant)
        }
    }
}
