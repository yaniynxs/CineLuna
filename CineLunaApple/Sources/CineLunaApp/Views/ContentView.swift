import SwiftUI

public enum AppDestination: String, CaseIterable, Identifiable, Hashable {
    case dashboard = "Lunar"
    case prayer = "Prayer"
    case qibla = "Qibla Direction"
    case notes = "Notes & Logs"
    case settings = "Appearance"

    public var id: String { rawValue }

    public var symbolName: String {
        switch self {
        case .dashboard: return "moon.stars.fill"
        case .prayer: return "clock.fill"
        case .qibla: return "safari.fill"
        case .notes: return "note.text"
        case .settings: return "paintpalette.fill"
        }
    }
}

public struct ContentView: View {
    @Environment(\.colorScheme) private var systemColorScheme
    #if os(iOS)
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    #endif

    @Bindable var appearance: AppearanceSettings
    @Bindable var locationService: AppleLocationAndCompassService
    @State private var selection: AppDestination? = .dashboard
    @State private var activeTab: AppDestination = .dashboard

    public init(appearance: AppearanceSettings, locationService: AppleLocationAndCompassService) {
        self.appearance = appearance
        self.locationService = locationService
    }

    private var palette: CineLunaThemePalette {
        CineLunaThemePalette.palette(for: appearance.mode, systemScheme: systemColorScheme)
    }

    public var body: some View {
        Group {
            #if os(macOS)
            splitNavigationView
            #else
            if horizontalSizeClass == .regular {
                splitNavigationView
            } else {
                compactTabView
            }
            #endif
        }
        .environment(\.cineLunaPalette, palette)
        .preferredColorScheme(appearance.mode.preferredColorScheme)
    }

    private var splitNavigationView: some View {
        NavigationSplitView {
            List(AppDestination.allCases, selection: $selection) { destination in
                Label(destination.rawValue, systemImage: destination.symbolName)
                    .tag(destination)
            }
            .navigationTitle("CineLuna")
            .scrollContentBackground(.hidden)
            .background(palette.surface)
        } detail: {
            NavigationStack {
                destinationView(selection ?? .dashboard)
                    .navigationTitle((selection ?? .dashboard).rawValue)
                    .toolbar {
                        ToolbarItem(placement: .primaryAction) {
                            NightModeToolbarButton(appearance: appearance)
                        }
                    }
            }
        }
        .tint(palette.accent)
    }

    private var compactTabView: some View {
        TabView(selection: $activeTab) {
            ForEach(AppDestination.allCases) { destination in
                NavigationStack {
                    destinationView(destination)
                        .navigationTitle(destination.rawValue)
                        #if os(iOS)
                        .navigationBarTitleDisplayMode(.inline)
                        #endif
                        .toolbar {
                            ToolbarItem(placement: .primaryAction) {
                                NightModeToolbarButton(appearance: appearance)
                            }
                        }
                }
                .tabItem {
                    Label(destination.rawValue, systemImage: destination.symbolName)
                }
                .tag(destination)
            }
        }
        .tint(palette.accent)
    }

    @ViewBuilder
    private func destinationView(_ destination: AppDestination) -> some View {
        switch destination {
        case .dashboard:
            DashboardView(locationService: locationService)
        case .prayer:
            PrayerTimesView(locationService: locationService)
        case .qibla:
            QiblaDirectionView(locationService: locationService)
        case .notes:
            NotesAndLogsView(locationService: locationService)
        case .settings:
            SettingsAppearanceView(appearance: appearance, locationService: locationService)
        }
    }
}
