import Foundation

public struct MoonPhaseInfo: Sendable, Equatable {
    public let date: Date
    public let phaseName: String
    public let phaseEmoji: String
    public let illuminationPercentage: Double
    public let fraction: Double
    public let moonAgeDays: Double
    public let phaseAngleDegrees: Double
    public let distanceKm: Double
    public let isSupermoon: BooleanCompat
    public let isMicroMoon: BooleanCompat
    public let zodiacSign: String
}

public typealias BooleanCompat = Bool

public struct LunarForecastPoint: Identifiable, Sendable, Equatable {
    public let id: Int
    public let dayOffset: Int
    public let date: Date
    public let dateLabel: String
    public let hijriLabel: String
    public let illuminationPercentage: Double
    public let phaseName: String
    public let phaseEmoji: String
    public let visibilityCode: String
}

public enum MoonPhaseCalculator {
    private static let synodicMonth = 29.530588853
    private static let perigeeDistKm = 360_000.0
    private static let apogeeDistKm = 405_000.0

    private static let zodiacSigns: [String] = [
        "Aries", "Taurus", "Gemini", "Cancer",
        "Leo", "Virgo", "Libra", "Scorpio",
        "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    ]

    public static func calculateMoonPhase(date: Date = Date()) -> MoonPhaseInfo {
        let jd = (date.timeIntervalSince1970 / 86400.0) + 2440587.5
        let d = jd - 2451545.0

        let l = normalizeAngle(218.316 + 13.176396 * d)
        let mm = normalizeAngle(134.963 + 13.064993 * d)
        let ms = normalizeAngle(357.529 + 0.985600 * d)
        let elongD = normalizeAngle(297.850 + 12.190749 * d)

        let radMm = mm * .pi / 180.0
        let radMs = ms * .pi / 180.0
        let radD = elongD * .pi / 180.0

        let lTrue = normalizeAngle(
            l + 6.289 * sin(radMm) - 1.274 * sin(radMm - 2.0 * radD)
                + 0.658 * sin(2.0 * radD) - 0.214 * sin(2.0 * radMm) - 0.185 * sin(radMs)
        )

        let distanceKm = 385001.0
            - 20905.0 * cos(radMm)
            - 3699.0 * cos(2.0 * radD - radMm)
            - 2956.0 * cos(2.0 * radD)
            - 569.0 * cos(2.0 * radMm)

        let fraction = min(max(0.5 * (1.0 - cos(radD)), 0.0), 1.0)
        let illumination = fraction * 100.0
        let ageDays = (elongD / 360.0) * synodicMonth

        let (phaseName, phaseEmoji) = phaseCategory(elongD)
        let isFull = phaseName == "Full Moon" || illumination >= 95.0
        let zodiacIdx = min(max(Int(lTrue / 30.0), 0), 11)

        return MoonPhaseInfo(
            date: date,
            phaseName: phaseName,
            phaseEmoji: phaseEmoji,
            illuminationPercentage: round(illumination * 10.0) / 10.0,
            fraction: round(fraction * 1000.0) / 1000.0,
            moonAgeDays: round(ageDays * 10.0) / 10.0,
            phaseAngleDegrees: round(elongD * 10.0) / 10.0,
            distanceKm: round(distanceKm * 10.0) / 10.0,
            isSupermoon: isFull && distanceKm <= perigeeDistKm,
            isMicroMoon: isFull && distanceKm >= apogeeDistKm,
            zodiacSign: zodiacSigns[zodiacIdx]
        )
    }

    public static func computeCycleForecast(
        startDate: Date,
        latitude: Double,
        longitude: Double,
        days: Int = 30
    ) -> [LunarForecastPoint] {
        let cal = Calendar(identifier: .gregorian)
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "MMM dd"

        return (0..<days).compactMap { offset in
            guard let date = cal.date(byAdding: .day, value: offset, to: startDate) else { return nil }
            let comps = cal.dateComponents([.year, .month, .day], from: date)
            let y = comps.year ?? 2026
            let m = comps.month ?? 1
            let d = comps.day ?? 1
            let info = calculateMoonPhase(date: date)
            let sunsetPos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(
                year: y, month: m, day: d, latitude: latitude, longitude: longitude
            )
            let hDate = HijriAstronomyCalculator.getTabularHijriDate(year: y, month: m, day: d)
            return LunarForecastPoint(
                id: offset,
                dayOffset: offset,
                date: date,
                dateLabel: formatter.string(from: date),
                hijriLabel: "\(hDate.day) \(hDate.monthName)",
                illuminationPercentage: info.illuminationPercentage,
                phaseName: info.phaseName,
                phaseEmoji: info.phaseEmoji,
                visibilityCode: sunsetPos.visibilityCode
            )
        }
    }

    private static func phaseCategory(_ angle: Double) -> (String, String) {
        switch angle {
        case ..<11.25, 348.75...:
            return ("New Moon", "🌑")
        case 11.25..<78.75:
            return ("Waxing Crescent", "🌒")
        case 78.75..<101.25:
            return ("First Quarter", "🌓")
        case 101.25..<168.75:
            return ("Waxing Gibbous", "🌔")
        case 168.75..<191.25:
            return ("Full Moon", "🌕")
        case 191.25..<258.75:
            return ("Waning Gibbous", "🌖")
        case 258.75..<281.25:
            return ("Third Quarter", "🌗")
        default:
            return ("Waning Crescent", "🌘")
        }
    }

    private static func normalizeAngle(_ angle: Double) -> Double {
        let r = angle.truncatingRemainder(dividingBy: 360.0)
        return r < 0 ? r + 360.0 : r
    }
}
