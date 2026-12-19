import CineLunaCore
import SwiftUI

public struct PrayerTimesView: View {
    @Environment(\.cineLunaPalette) private var palette
    @Bindable var locationService: AppleLocationAndCompassService

    @State private var selectedDate: Date = Date()
    @State private var method: PrayerCalculationMethod = .kemenag
    @State private var asrMethod: AsrJuristicMethod = .standard
    @State private var highLatRule: HighLatitudeRule = .angleBased

    public init(locationService: AppleLocationAndCompassService) {
        self.locationService = locationService
    }

    private var prayerResult: PrayerTimesResult {
        PrayerTimeCalculator.calculateTimes(
            latitude: locationService.latitude,
            longitude: locationService.longitude,
            date: selectedDate,
            timeZone: .current,
            method: method,
            asrJuristic: asrMethod,
            highLatRule: highLatRule,
            altitudeMeters: locationService.elevationMeters
        )
    }

    public var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                // Daily Prayer Timetable positioned directly at the top
                dailyTimetableTopCard
                calculationParametersCard
                atmosphericTelemetryCard
            }
            .padding()
            .frame(maxWidth: 820)
            .frame(maxWidth: .infinity)
        }
        .background(palette.background.ignoresSafeArea())
    }

    private var dailyTimetableTopCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    Text("Daily Prayer Timetable")
                        .font(.title2.bold())
                        .foregroundStyle(palette.primaryText)
                    Text("\(locationService.locationName) • \(prayerResult.dateStr)")
                        .font(.subheadline)
                        .foregroundStyle(palette.secondaryText)
                }
                Spacer()
                DatePicker("Date", selection: $selectedDate, displayedComponents: .date)
                    .labelsHidden()
            }

            let rows: [(String, String, String)] = [
                ("Imsak", prayerResult.imsak, "moon.haze.fill"),
                ("Fajr", prayerResult.fajr, "sunrise"),
                ("Sunrise", prayerResult.sunrise, "sun.horizon.fill"),
                ("Dhuhr", prayerResult.dhuhr, "sun.max.fill"),
                ("Asr", prayerResult.asr, "sun.min.fill"),
                ("Sunset", prayerResult.sunset, "sunset"),
                ("Maghrib", prayerResult.maghrib, "sunset.fill"),
                ("Isha", prayerResult.isha, "moon.stars.fill")
            ]

            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
                ForEach(rows, id: \.0) { name, time, symbol in
                    HStack {
                        Image(systemName: symbol)
                            .foregroundStyle(palette.accent)
                            .frame(width: 24)
                        Text(name)
                            .font(.subheadline.weight(.medium))
                            .foregroundStyle(palette.primaryText)
                        Spacer()
                        Text(time)
                            .font(.headline.monospacedDigit())
                            .foregroundStyle(palette.accent)
                    }
                    .padding(.horizontal, 12)
                    .padding(.vertical, 10)
                    .background(palette.surfaceElevated, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                }
            }

            Divider().overlay(palette.outline)

            HStack {
                Label("Midnight: \(prayerResult.midnight)", systemImage: "moon.zzz.fill")
                Spacer()
                Label("Last Third: \(prayerResult.lastThirdOfNight)", systemImage: "sparkles")
            }
            .font(.footnote.weight(.medium))
            .foregroundStyle(palette.secondaryText)
        }
        .padding()
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline, lineWidth: 1)
        )
    }

    private var calculationParametersCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("Calculation Standards", systemImage: "slider.horizontal.3")
                .font(.headline)
                .foregroundStyle(palette.primaryText)

            HStack {
                Text("Authority")
                    .foregroundStyle(palette.secondaryText)
                Spacer()
                Picker("Calculation Method", selection: $method) {
                    ForEach(PrayerCalculationMethod.allCases) { item in
                        Text(item.rawValue).tag(item)
                    }
                }
                .pickerStyle(.menu)
            }

            HStack {
                Text("Asr Juristic")
                    .foregroundStyle(palette.secondaryText)
                Spacer()
                Picker("Asr Juristic", selection: $asrMethod) {
                    ForEach(AsrJuristicMethod.allCases) { item in
                        Text(item.rawValue).tag(item)
                    }
                }
                .pickerStyle(.menu)
            }

            HStack {
                Text("High Latitude")
                    .foregroundStyle(palette.secondaryText)
                Spacer()
                Picker("High Latitude Rule", selection: $highLatRule) {
                    ForEach(HighLatitudeRule.allCases) { item in
                        Text(item.rawValue).tag(item)
                    }
                }
                .pickerStyle(.menu)
            }
        }
        .padding()
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline.opacity(0.6), lineWidth: 1)
        )
    }

    private var atmosphericTelemetryCard: some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text("Atmospheric & Elevation Correction")
                    .font(.subheadline.bold())
                    .foregroundStyle(palette.primaryText)
                Text(String(format: "Elevation: %.0fm • Horizon Dip: %.3f° • Refraction: %.1f'", locationService.elevationMeters, prayerResult.elevationDipDeg, prayerResult.refractionArcmin))
                    .font(.caption)
                    .foregroundStyle(palette.secondaryText)
            }
            Spacer()
        }
        .padding()
        .background(palette.surfaceElevated, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
    }
}
