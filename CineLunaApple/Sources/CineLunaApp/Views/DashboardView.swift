import Charts
import CineLunaCore
import SwiftData
import SwiftUI

public struct DashboardView: View {
    @Environment(\.cineLunaPalette) private var palette
    @Environment(\.modelContext) private var modelContext

    @Bindable var locationService: AppleLocationAndCompassService
    @State private var selectedDate: Date = Date()
    @State private var snapshotBanner: String?

    public init(locationService: AppleLocationAndCompassService) {
        self.locationService = locationService
    }

    private var dateComponents: (year: Int, month: Int, day: Int) {
        let cal = Calendar(identifier: .gregorian)
        let c = cal.dateComponents([.year, .month, .day], from: selectedDate)
        return (c.year ?? 2026, c.month ?? 1, c.day ?? 1)
    }

    private var hijriDate: TabularHijriDate {
        let c = dateComponents
        return HijriAstronomyCalculator.getTabularHijriDate(year: c.year, month: c.month, day: c.day)
    }

    private var phaseInfo: MoonPhaseInfo {
        MoonPhaseCalculator.calculateMoonPhase(date: selectedDate)
    }

    private var sunsetMoon: MoonPosition {
        let c = dateComponents
        return HijriAstronomyCalculator.calculateMoonPositionAtSunset(
            year: c.year,
            month: c.month,
            day: c.day,
            latitude: locationService.latitude,
            longitude: locationService.longitude,
            altitudeMeters: locationService.elevationMeters
        )
    }

    private var forecastPoints: [LunarForecastPoint] {
        MoonPhaseCalculator.computeCycleForecast(
            startDate: selectedDate,
            latitude: locationService.latitude,
            longitude: locationService.longitude,
            days: 30
        )
    }

    public var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                observatoryHeaderCard
                lunarHeroCard
                crescentVisibilityCard
                cycleForecastChartCard
            }
            .padding()
            .frame(maxWidth: 820)
            .frame(maxWidth: .infinity)
        }
        .background(palette.background.ignoresSafeArea())
    }

    private var observatoryHeaderCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    Text(hijriDate.formatted)
                        .font(.title2.bold())
                        .foregroundStyle(palette.primaryText)
                    Text(locationService.locationName)
                        .font(.subheadline)
                        .foregroundStyle(palette.secondaryText)
                }
                Spacer()
                DatePicker(
                    "Observation Date",
                    selection: $selectedDate,
                    displayedComponents: .date
                )
                .labelsHidden()
            }

            HStack(spacing: 8) {
                Button("Today") {
                    selectedDate = Date()
                }
                .buttonStyle(.bordered)
                .tint(palette.accent)

                Button {
                    savePhaseSnapshot()
                } label: {
                    Label("Log Phase", systemImage: "bookmark.fill")
                }
                .buttonStyle(.borderedProminent)
                .tint(palette.accent)

                if let snapshotBanner {
                    Text(snapshotBanner)
                        .font(.caption.weight(.medium))
                        .foregroundStyle(palette.success)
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

    private var lunarHeroCard: some View {
        HStack(spacing: 20) {
            MoonPhaseVisualCanvas(
                phaseAngleDegrees: phaseInfo.phaseAngleDegrees,
                illuminationFraction: phaseInfo.fraction,
                accentColor: palette.accent,
                isNightMode: palette.isAstronomicalNight
            )
            .frame(width: 112, height: 112)
            .accessibilityLabel("\(phaseInfo.phaseName), \(String(format: "%.1f", phaseInfo.illuminationPercentage)) percent illuminated")

            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 8) {
                    Text(phaseInfo.phaseEmoji)
                        .font(.title2)
                    Text(phaseInfo.phaseName)
                        .font(.title3.bold())
                        .foregroundStyle(palette.primaryText)
                }

                Text(String(format: "Illumination: %.1f%% • Age: %.1f days", phaseInfo.illuminationPercentage, phaseInfo.moonAgeDays))
                    .font(.subheadline)
                    .foregroundStyle(palette.secondaryText)

                Text(String(format: "Distance: %.0f km • Zodiac: %@", phaseInfo.distanceKm, phaseInfo.zodiacSign))
                    .font(.caption)
                    .foregroundStyle(palette.secondaryText)

                if phaseInfo.isSupermoon {
                    badgePill("Supermoon (Perigee)", color: palette.warning)
                } else if phaseInfo.isMicroMoon {
                    badgePill("Micromoon (Apogee)", color: palette.accent)
                }
            }
            Spacer()
        }
        .padding()
        .background(palette.surfaceElevated, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline, lineWidth: 1)
        )
    }

    private var crescentVisibilityCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Label("Sunset Crescent Ephemeris (Yallop)", systemImage: "sparkles")
                    .font(.headline)
                    .foregroundStyle(palette.primaryText)
                Spacer()
                badgePill("Class \(sunsetMoon.visibilityCode)", color: visibilityColor(sunsetMoon.visibilityCode))
            }

            Text(sunsetMoon.visibilityDescription)
                .font(.subheadline)
                .foregroundStyle(palette.secondaryText)

            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
                metricCell(title: "Sunset", value: sunsetMoon.sunsetTimeStr)
                metricCell(title: "Moonset", value: sunsetMoon.moonsetTimeStr)
                metricCell(title: "Lag Time", value: "\(sunsetMoon.lagTimeMinutes) min")
                metricCell(title: "Altitude", value: String(format: "%.2f°", sunsetMoon.altitude))
                metricCell(title: "Azimuth", value: String(format: "%.2f°", sunsetMoon.azimuth))
                metricCell(title: "Elongation", value: String(format: "%.2f°", sunsetMoon.elongation))
            }
        }
        .padding()
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline.opacity(0.6), lineWidth: 1)
        )
    }

    private var cycleForecastChartCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("30-Day Lunar Illumination Cycle", systemImage: "chart.xyaxis.line")
                .font(.headline)
                .foregroundStyle(palette.primaryText)

            Chart(forecastPoints) { point in
                AreaMark(
                    x: .value("Day", point.dayOffset),
                    y: .value("Illumination %", point.illuminationPercentage)
                )
                .foregroundStyle(palette.accent.opacity(0.22))

                LineMark(
                    x: .value("Day", point.dayOffset),
                    y: .value("Illumination %", point.illuminationPercentage)
                )
                .foregroundStyle(palette.accent)
                .lineStyle(StrokeStyle(lineWidth: 2.5, lineCap: .round))
            }
            .chartYScale(domain: 0...100)
            .chartXAxis {
                AxisMarks(values: [0, 7, 14, 21, 29]) { val in
                    if let idx = val.as(Int.self), idx < forecastPoints.count {
                        AxisValueLabel(forecastPoints[idx].dateLabel)
                            .foregroundStyle(palette.secondaryText)
                    }
                }
            }
            .chartYAxis {
                AxisMarks(position: .leading) {
                    AxisGridLine().foregroundStyle(palette.outline.opacity(0.4))
                    AxisValueLabel().foregroundStyle(palette.secondaryText)
                }
            }
            .frame(height: 190)
        }
        .padding()
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline.opacity(0.6), lineWidth: 1)
        )
    }

    private func metricCell(title: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.caption)
                .foregroundStyle(palette.secondaryText)
            Text(value)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(palette.primaryText)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(10)
        .background(palette.surfaceElevated, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
    }

    private func badgePill(_ text: String, color: Color) -> some View {
        Text(text)
            .font(.caption.bold())
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .background(color.opacity(0.18), in: Capsule())
            .foregroundStyle(color)
    }

    private func visibilityColor(_ code: String) -> Color {
        switch code {
        case "A", "B": return palette.success
        case "C", "D": return palette.warning
        default: return palette.secondaryText
        }
    }

    private func savePhaseSnapshot() {
        let record = LunarPhaseRecord(
            recordedAt: selectedDate,
            phaseName: phaseInfo.phaseName,
            illuminationPercentage: phaseInfo.illuminationPercentage,
            moonAgeDays: phaseInfo.moonAgeDays,
            distanceKm: phaseInfo.distanceKm,
            zodiacSign: phaseInfo.zodiacSign,
            isSupermoon: phaseInfo.isSupermoon
        )
        modelContext.insert(record)
        snapshotBanner = "Saved to SwiftData"
    }
}

private struct MoonPhaseVisualCanvas: View {
    let phaseAngleDegrees: Double
    let illuminationFraction: Double
    let accentColor: Color
    let isNightMode: Bool

    var body: some View {
        Canvas { context, size in
            let center = CGPoint(x: size.width / 2, y: size.height / 2)
            let radius = min(size.width, size.height) * 0.40

            // Subtle observatory stars
            let starOffsets: [(Double, Double, Double)] = [
                (0.14, 0.18, 1.4), (0.86, 0.22, 1.2),
                (0.18, 0.84, 1.1), (0.84, 0.78, 1.5),
                (0.50, 0.08, 1.1)
            ]
            for (sx, sy, sr) in starOffsets {
                let starRect = CGRect(x: size.width * sx - sr, y: size.height * sy - sr, width: sr * 2, height: sr * 2)
                context.fill(Path(ellipseIn: starRect), with: .color(accentColor.opacity(isNightMode ? 0.85 : 0.45)))
            }

            // Moon shadow disc
            let discRect = CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2)
            context.fill(Path(ellipseIn: discRect), with: .color(Color(hex: 0x0B152B)))

            // Lit disc proportion via terminator sweep
            let litPath = Path { path in
                let isWaxing = phaseAngleDegrees <= 180.0
                let steps = 48
                let k = cos(phaseAngleDegrees * .pi / 180.0)
                for i in 0...steps {
                    let t = Double(i) / Double(steps)
                    let theta = -(.pi / 2.0) + t * .pi
                    let edgeX = (isWaxing ? 1.0 : -1.0) * radius * cos(theta)
                    let y = center.y + radius * sin(theta)
                    if i == 0 {
                        path.move(to: CGPoint(x: center.x + edgeX, y: y))
                    } else {
                        path.addLine(to: CGPoint(x: center.x + edgeX, y: y))
                    }
                }
                for i in stride(from: steps, through: 0, by: -1) {
                    let t = Double(i) / Double(steps)
                    let theta = -(.pi / 2.0) + t * .pi
                    let terminatorX = (isWaxing ? 1.0 : -1.0) * radius * cos(theta) * k
                    let y = center.y + radius * sin(theta)
                    path.addLine(to: CGPoint(x: center.x + terminatorX, y: y))
                }
                path.closeSubpath()
            }

            let litColor = isNightMode ? Color(hex: 0xD8EAFF) : Color(hex: 0xF8FAFC)
            context.fill(litPath, with: .color(litColor.opacity(max(0.15, illuminationFraction > 0.01 ? 0.96 : 0.15))))
            context.stroke(Path(ellipseIn: discRect), with: .color(accentColor.opacity(0.65)), lineWidth: 1.5)
        }
    }
}
