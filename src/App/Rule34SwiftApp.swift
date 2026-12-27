import SwiftUI

extension Color {
    #if os(iOS)
    static let alcyoneAccent = Color.white
    #else
    static let alcyoneAccent = Color(red: 1.0, green: 160.0 / 255.0, blue: 10.0 / 255.0)
    #endif
}

@main
struct Rule34SwiftApp: App {
    @StateObject private var settings = AppSettings()

    var body: some Scene {
        #if os(macOS)
        WindowGroup {
            ContentView(settings: settings)
                .preferredColorScheme(.dark)
                .tint(.alcyoneAccent)
                .updatePrompts()
                .frame(minWidth: 900, minHeight: 600)
        }
        .defaultSize(width: 1200, height: 800)
        .windowStyle(.titleBar)
        .windowToolbarStyle(.unified)
        #else
        WindowGroup {
            ContentView(settings: settings)
                .preferredColorScheme(.dark)
                .tint(.alcyoneAccent)
                .updatePrompts()
        }
        #endif
    }
}
