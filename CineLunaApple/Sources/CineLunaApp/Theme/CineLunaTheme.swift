import Observation
import SwiftUI

public enum AppThemeMode: String, CaseIterable, Identifiable, Sendable {
    case system = "System"
    case light = "Light"
    case dark = "Dark"
    case night = "Night Mode"

    public var id: String { rawValue }

    public var subtitle: String {
        switch self {
        case .system: return "Follow iOS / macOS appearance"
        case .light: return "Crisp daylight observatory palette"
        case .dark: return "Balanced obsidian twilight palette"
        case .night: return "Deep astronomical blue for night-vision preservation"
        }
    }

    public var symbolName: String {
        switch self {
        case .system: return "circle.lefthalf.filled"
        case .light: return "sun.max.fill"
        case .dark: return "moon.fill"
        case .night: return "moon.stars.fill"
        }
    }

    public var preferredColorScheme: ColorScheme? {
        switch self {
        case .system: return nil
        case .light: return .light
        case .dark, .night: return .dark
        }
    }
}

public struct CineLunaThemePalette: Sendable {
    public let background: Color
    public let surface: Color
    public let surfaceElevated: Color
    public let outline: Color
    public let primaryText: Color
    public let secondaryText: Color
    public let accent: Color
    public let accentSoft: Color
    public let warning: Color
    public let success: Color
    public let isAstronomicalNight: Bool

    public static func palette(for mode: AppThemeMode, systemScheme: ColorScheme) -> CineLunaThemePalette {
        switch mode {
        case .night:
            // Deep astronomical blues with high-contrast stars/text for night-vision adaptation
            return CineLunaThemePalette(
                background: Color(hex: 0x01040D),
                surface: Color(hex: 0x030A1C),
                surfaceElevated: Color(hex: 0x07132E),
                outline: Color(hex: 0x28559A),
                primaryText: Color(hex: 0xF3F7FF),
                secondaryText: Color(hex: 0xB8CBEF),
                accent: Color(hex: 0x7CC4FF),
                accentSoft: Color(hex: 0x0C1E45),
                warning: Color(hex: 0xFFD166),
                success: Color(hex: 0x6EE7B7),
                isAstronomicalNight: true
            )
        case .light:
            return lightPalette
        case .dark:
            return darkPalette
        case .system:
            return systemScheme == .dark ? darkPalette : lightPalette
        }
    }

    private static let lightPalette = CineLunaThemePalette(
        background: Color(hex: 0xF4F6FA),
        surface: Color(hex: 0xFFFFFF),
        surfaceElevated: Color(hex: 0xEBF1FA),
        outline: Color(hex: 0xCBD5E1),
        primaryText: Color(hex: 0x0F172A),
        secondaryText: Color(hex: 0x475569),
        accent: Color(hex: 0x1D4ED8),
        accentSoft: Color(hex: 0xDBEAFE),
        warning: Color(hex: 0xB45309),
        success: Color(hex: 0x047857),
        isAstronomicalNight: false
    )

    private static let darkPalette = CineLunaThemePalette(
        background: Color(hex: 0x090D16),
        surface: Color(hex: 0x111827),
        surfaceElevated: Color(hex: 0x1E293B),
        outline: Color(hex: 0x334155),
        primaryText: Color(hex: 0xF8FAFC),
        secondaryText: Color(hex: 0x94A3B8),
        accent: Color(hex: 0x60A5FA),
        accentSoft: Color(hex: 0x1E3A8A).opacity(0.45),
        warning: Color(hex: 0xFBBF24),
        success: Color(hex: 0x34D399),
        isAstronomicalNight: false
    )
}

@Observable
public final class AppearanceSettings {
    private static let modeKey = "cineluna_theme_mode"
    private static let prevNonNightKey = "cineluna_prev_non_night_mode"

    public var mode: AppThemeMode {
        didSet {
            UserDefaults.standard.set(mode.rawValue, forKey: Self.modeKey)
        }
    }

    private var previousNonNightMode: AppThemeMode

    public init() {
        let savedRaw = UserDefaults.standard.string(forKey: Self.modeKey)
        let savedMode = AppThemeMode(rawValue: savedRaw ?? "") ?? .system
        let prevRaw = UserDefaults.standard.string(forKey: Self.prevNonNightKey)
        let prevMode = AppThemeMode(rawValue: prevRaw ?? "") ?? .system
        self.mode = savedMode
        self.previousNonNightMode = (prevMode == .night) ? .system : prevMode
    }

    public var isNightModeActive: Bool {
        mode == .night
    }

    public func setMode(_ newMode: AppThemeMode) {
        if mode != .night {
            previousNonNightMode = mode
            UserDefaults.standard.set(mode.rawValue, forKey: Self.prevNonNightKey)
        }
        mode = newMode
    }

    public func toggleNightMode() {
        if mode == .night {
            mode = previousNonNightMode == .night ? .system : previousNonNightMode
        } else {
            previousNonNightMode = mode
            UserDefaults.standard.set(mode.rawValue, forKey: Self.prevNonNightKey)
            mode = .night
        }
    }
}

private struct CineLunaPaletteKey: EnvironmentKey {
    static let defaultValue = CineLunaThemePalette.palette(for: .system, systemScheme: .dark)
}

public extension EnvironmentValues {
    var cineLunaPalette: CineLunaThemePalette {
        get { self[CineLunaPaletteKey.self] }
        set { self[CineLunaPaletteKey.self] = newValue }
    }
}

public struct NightModeToolbarButton: View {
    @Bindable var appearance: AppearanceSettings
    @Environment(\.cineLunaPalette) private var palette

    public init(appearance: AppearanceSettings) {
        self.appearance = appearance
    }

    public var body: some View {
        Button {
            withAnimation(.easeInOut(duration: 0.2)) {
                appearance.toggleNightMode()
            }
        } label: {
            Label(
                appearance.isNightModeActive ? "Exit Night Mode" : "Night Mode",
                systemImage: appearance.isNightModeActive ? "moon.stars.fill" : "moon.stars"
            )
            .foregroundStyle(appearance.isNightModeActive ? palette.warning : palette.accent)
        }
        .help("Toggle Astronomical Night Mode (⌘⇧N)")
        .accessibilityLabel(appearance.isNightModeActive ? "Disable Astronomical Night Mode" : "Enable Astronomical Night Mode")
    }
}

public extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }
}
