import CineLunaCore
import SwiftUI

public struct QiblaDirectionView: View {
    @Environment(\.cineLunaPalette) private var palette
    @Bindable var locationService: AppleLocationAndCompassService

    public init(locationService: AppleLocationAndCompassService) {
        self.locationService = locationService
    }

    private var qibla: QiblaInfo {
        PrayerTimeCalculator.calculateQibla(
            latitude: locationService.latitude,
            longitude: locationService.longitude
        )
    }

    private var relativeQiblaAngle: Double {
        let heading = locationService.headingDegrees ?? 0.0
        return qibla.bearingDegrees - heading
    }

    public var body: some View {
        ScrollView {
            VStack(spacing: 18) {
                VStack(spacing: 6) {
                    Text("Qibla Direction")
                        .font(.title2.bold())
                        .foregroundStyle(palette.primaryText)
                    Text(locationService.locationName)
                        .font(.subheadline)
                        .foregroundStyle(palette.secondaryText)
                }

                compassCard

                telemetryCard
            }
            .padding()
            .frame(maxWidth: 720)
            .frame(maxWidth: .infinity)
        }
        .background(palette.background.ignoresSafeArea())
        .onAppear {
            locationService.startCompassHeading()
        }
        .onDisappear {
            locationService.stopCompassHeading()
        }
    }

    private var compassCard: some View {
        VStack(spacing: 16) {
            ZStack {
                QiblaCompassDialCanvas(
                    headingDegrees: locationService.headingDegrees ?? 0.0,
                    bearingDegrees: qibla.bearingDegrees,
                    accentColor: palette.accent,
                    warningColor: palette.warning,
                    outlineColor: palette.outline,
                    labelColor: palette.primaryText
                )
                .frame(width: 260, height: 260)
                .accessibilityLabel("Qibla bearing \(String(format: "%.1f", qibla.bearingDegrees)) degrees \(qibla.cardinalDirection)")

                VStack(spacing: 2) {
                    Image(systemName: "location.north.fill")
                        .font(.title2)
                        .foregroundStyle(palette.warning)
                        .rotationEffect(.degrees(relativeQiblaAngle))
                        .animation(.easeOut(duration: 0.2), value: relativeQiblaAngle)
                }
            }

            if let heading = locationService.headingDegrees {
                let delta = abs(((qibla.bearingDegrees - heading + 540).truncatingRemainder(dividingBy: 360)) - 180)
                Text(delta <= 5.0 ? "Aligned with Kaaba" : String(format: "Live Compass Heading: %.0f°", heading))
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(delta <= 5.0 ? palette.success : palette.accent)
            } else {
                Text("Geodesic Bearing from True North (iOS magnetometer activates on iPhone/iPad)")
                    .font(.caption)
                    .multilineTextAlignment(.center)
                    .foregroundStyle(palette.secondaryText)
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .stroke(palette.outline, lineWidth: 1)
        )
    }

    private var telemetryCard: some View {
        HStack(spacing: 12) {
            statBox(
                title: "Bearing",
                value: String(format: "%.1f° %@", qibla.bearingDegrees, qibla.cardinalDirection)
            )
            statBox(
                title: "Distance to Kaaba",
                value: String(format: "%.0f km", qibla.distanceKm)
            )
            statBox(
                title: "Coordinates",
                value: String(format: "%.2f°, %.2f°", locationService.latitude, locationService.longitude)
            )
        }
    }

    private func statBox(title: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.caption)
                .foregroundStyle(palette.secondaryText)
            Text(value)
                .font(.subheadline.bold())
                .foregroundStyle(palette.primaryText)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding()
        .background(palette.surfaceElevated, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(palette.outline.opacity(0.6), lineWidth: 1)
        )
    }
}

private struct QiblaCompassDialCanvas: View {
    let headingDegrees: Double
    let bearingDegrees: Double
    let accentColor: Color
    let warningColor: Color
    let outlineColor: Color
    let labelColor: Color

    var body: some View {
        Canvas { context, size in
            let center = CGPoint(x: size.width / 2, y: size.height / 2)
            let radius = min(size.width, size.height) * 0.45

            let outerRect = CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2)
            context.stroke(Path(ellipseIn: outerRect), with: .color(outlineColor), lineWidth: 2)

            // Degree tick marks rotated inversely by live heading
            for deg in stride(from: 0, to: 360, by: 15) {
                let rad = (Double(deg) - headingDegrees - 90.0) * .pi / 180.0
                let isCardinal = deg % 90 == 0
                let inner = radius * (isCardinal ? 0.84 : 0.90)
                let p1 = CGPoint(x: center.x + inner * cos(rad), y: center.y + inner * sin(rad))
                let p2 = CGPoint(x: center.x + radius * cos(rad), y: center.y + radius * sin(rad))
                var tick = Path()
                tick.move(to: p1)
                tick.addLine(to: p2)
                context.stroke(
                    tick,
                    with: .color(isCardinal ? accentColor : outlineColor.opacity(0.8)),
                    lineWidth: isCardinal ? 2.5 : 1.0
                )
            }

            // Qibla target marker on ring
            let qiblaRad = (bearingDegrees - headingDegrees - 90.0) * .pi / 180.0
            let qx = center.x + (radius * 0.74) * cos(qiblaRad)
            let qy = center.y + (radius * 0.74) * sin(qiblaRad)
            let markerRect = CGRect(x: qx - 6, y: qy - 6, width: 12, height: 12)
            context.fill(Path(ellipseIn: markerRect), with: .color(warningColor))

            // North dot
            let nRad = (-headingDegrees - 90.0) * .pi / 180.0
            let nx = center.x + (radius * 0.72) * cos(nRad)
            let ny = center.y + (radius * 0.72) * sin(nRad)
            context.draw(
                Text("N").font(.caption.bold()).foregroundColor(labelColor),
                at: CGPoint(x: nx, y: ny)
            )
        }
    }
}
