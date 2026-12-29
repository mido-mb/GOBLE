import SwiftUI

// GOBLE for iPhone — made by Mido.
// Wraps the exact same GOBLE interface/features as the Android app and website
// (same buttons, shapes, colors, strings and server), so nothing is simplified.
@main
struct GOBLEApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                .preferredColorScheme(.dark)
        }
    }
}
