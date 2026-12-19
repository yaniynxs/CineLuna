import CineLunaCore
import SwiftUI

public struct SettingsAppearanceView: View {
    @Environment(\.cineLunaPalette) private var palette
    @Bindable var appearance: AppearanceSettings
    @Bindable var locationService: AppleLocationAndCompassService

    @State private var urlCheckInput: String = "https://quran.com"
    @State private var urlCheckStatus: String?

    public init(appearance: AppearanceSettings, locationService: AppleLocationAndCompassService) {
        self.appearance = appearance
        self.locationService = locationService
    }

    public var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                astronomicalNightModeCard
                appearanceModePickerCard
                observatoryLocationCard
                securityVerificationCard
            }
            .padding()
            .frame(maxWidth: 820)
            .frame(maxWidth: .infinity)
        }
        .background(palette.background.ignoresSafeArea())
    }

    private var astronomicalNightModeCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Label("Astronomical Night Mode", systemImage: "moon.stars.fill")
                    .font(.headline)
                    .foregroundStyle(palette.primaryText)
                Spacer()
                Toggle(
                    "Night Vision",
                    isOn: Binding(
                        get: { appearance.isNightModeActive },
                        set: { enabled in
                            withAnimation(.easeInOut(duration: 0.2)) {
                                if enabled {
                                    appearance.setMode(.night)
                                } else if appearance.isNightModeActive {
                                    appearance.toggleNightMode()
                                }
                            }
                        }
                    )
                )
                .labelsHidden()
            }

            Text("Deep astronomical blues with crisp high-contrast typography designed for dark-sky hilal observation without blinding dark-adapted eyes.")
                .font(.subheadline)
                .foregroundStyle(palette.secondaryText)
        }
        .padding()
        .background(palette.surfaceElevated, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline, lineWidth: 1)
        )
    }

    private var appearanceModePickerCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("Theme Mode", systemImage: "paintpalette.fill")
                .font(.headline)
                .foregroundStyle(palette.primaryText)

            ForEach(AppThemeMode.allCases) { mode in
                Button {
                    withAnimation(.easeInOut(duration: 0.2)) {
                        appearance.setMode(mode)
                    }
                } label: {
                    HStack(spacing: 12) {
                        Image(systemName: mode.symbolName)
                            .foregroundStyle(appearance.mode == mode ? palette.accent : palette.secondaryText)
                            .frame(width: 24)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(mode.rawValue)
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(palette.primaryText)
                            Text(mode.subtitle)
                                .font(.caption)
                                .foregroundStyle(palette.secondaryText)
                        }
                        Spacer()
                        if appearance.mode == mode {
                            Image(systemName: "checkmark.circle.fill")
                                .foregroundStyle(palette.accent)
                        }
                    }
                    .padding(10)
                    .background(
                        appearance.mode == mode ? palette.accentSoft : palette.surfaceElevated.opacity(0.6),
                        in: RoundedRectangle(cornerRadius: 12, style: .continuous)
                    )
                }
                .buttonStyle(.plain)
            }
        }
        .padding()
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline.opacity(0.6), lineWidth: 1)
        )
    }

    private var observatoryLocationCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Label("Observatory Coordinates", systemImage: "location.fill")
                    .font(.headline)
                    .foregroundStyle(palette.primaryText)
                Spacer()
                Button("Use GPS") {
                    locationService.requestGPSLocation()
                }
                .buttonStyle(.borderedProminent)
                .tint(palette.accent)
            }

            Text(locationService.statusMessage)
                .font(.caption)
                .foregroundStyle(palette.secondaryText)

            LazyVGrid(columns: [GridItem(.adaptive(minimum: 170))], spacing: 8) {
                ForEach(ObserverPreset.presets) { preset in
                    Button {
                        locationService.applyPreset(preset)
                    } label: {
                        HStack {
                            Text(preset.name)
                                .font(.caption.weight(.medium))
                                .lineLimit(1)
                            Spacer()
                        }
                        .padding(.horizontal, 10)
                        .padding(.vertical, 8)
                        .background(
                            locationService.locationName == preset.name ? palette.accentSoft : palette.surfaceElevated,
                            in: RoundedRectangle(cornerRadius: 10, style: .continuous)
                        )
                        .foregroundStyle(palette.primaryText)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .padding()
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline.opacity(0.6), lineWidth: 1)
        )
    }

    private var securityVerificationCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Label("Trusted Ephemeris URL Guard", systemImage: "checkmark.shield.fill")
                .font(.headline)
                .foregroundStyle(palette.primaryText)

            HStack {
                TextField("https://quran.com", text: $urlCheckInput)
                    .textFieldStyle(.roundedBorder)
                Button("Verify") {
                    let ok = SafeBrowsingValidator.isApprovedTrustedURL(urlCheckInput)
                    urlCheckStatus = ok
                        ? "Approved HTTPS trusted domain"
                        : "Blocked: non-HTTPS, credentials in URI, or unapproved host"
                }
                .buttonStyle(.bordered)
                .tint(palette.accent)
            }

            if let urlCheckStatus {
                Text(urlCheckStatus)
                    .font(.caption)
                    .foregroundStyle(urlCheckStatus.hasPrefix("Approved") ? palette.success : palette.warning)
            }
        }
        .padding()
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline.opacity(0.6), lineWidth: 1)
        )
    }
}
