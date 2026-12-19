import SwiftData
import SwiftUI

@main
public struct CineLunaAppleApp: App {
    @State private var appearance = AppearanceSettings()
    @State private var locationService = AppleLocationAndCompassService()

    public init() {}

    public var body: some Scene {
        WindowGroup {
            ContentView(appearance: appearance, locationService: locationService)
                #if os(macOS)
                .frame(minWidth: 880, minHeight: 620)
                #endif
        }
        .modelContainer(for: [
            SightingLogRecord.self,
            FieldNoteRecord.self,
            LunarPhaseRecord.self
        ])
        #if os(macOS)
        .commands {
            CommandMenu("Observatory") {
                Button(appearance.isNightModeActive ? "Exit Astronomical Night Mode" : "Enable Astronomical Night Mode") {
                    withAnimation(.easeInOut(duration: 0.2)) {
                        appearance.toggleNightMode()
                    }
                }
                .keyboardShortcut("n", modifiers: [.command, .shift])
            }
        }
        #endif
    }
}
