import Foundation

public enum PrayerCalculationMethod: String, CaseIterable, Identifiable, Sendable {
    case mwl = "Muslim World League (MWL)"
    case isna = "Islamic Society of North America"
    case egypt = "Egyptian General Authority"
    case karachi = "University of Islamic Sciences, Karachi"
    case ummAlQura = "Umm al-Qura (Makkah)"
    case kemenag = "Kemenag / SIHAT (Indonesia)"
    case diyanet = "Diyanet İşleri (Turkey)"
    case dubai = "Dubai / Gulf Region"

    public var id: String { rawValue }

    public var fajrAngle: Double {
        switch self {
        case .mwl, .karachi, .diyanet: return 18.0
        case .isna: return 15.0
        case .egypt: return 19.5
        case .ummAlQura: return 18.5
        case .kemenag: return 20.0
        case .dubai: return 18.2
        }
    }

    public var ishaAngle: Double {
        switch self {
        case .mwl, .diyanet: return 17.0
        case .isna: return 15.0
        case .egypt: return 17.5
        case .karachi, .kemenag: return 18.0
        case .ummAlQura: return 0.0
        case .dubai: return 18.2
        }
    }

    public var ishaFixedMinutes: Double {
        self == .ummAlQura ? 90.0 : 0.0
    }
}

public enum AsrJuristicMethod: String, CaseIterable, Identifiable, Sendable {
    case standard = "Standard (Shafi'i, Maliki, Hanbali)"
    case hanafi = "Hanafi"

    public var id: String { rawValue }
    public var shadowLength: Double { self == .hanafi ? 2.0 : 1.0 }
}

public enum HighLatitudeRule: String, CaseIterable, Identifiable, Sendable {
    case none = "None (Standard)"
    case middleOfNight = "Middle of Night"
    case oneSeventh = "One Seventh of Night"
    case angleBased = "Angle Based"

    public var id: String { rawValue }
}

public struct PrayerTimesResult: Sendable, Equatable {
    public let imsak: String
    public let fajr: String
    public let sunrise: String
    public let dhuhr: String
    public let asr: String
    public let sunset: String
    public let maghrib: String
    public let isha: String
    public let midnight: String
    public let lastThirdOfNight: String
    public let dateStr: String
    public let methodName: String
    public let juristicName: String
    public let elevationDipDeg: Double
    public let refractionArcmin: Double
}

public struct QiblaInfo: Sendable, Equatable {
    public let bearingDegrees: Double
    public let distanceKm: Double
    public let cardinalDirection: String
}

public enum PrayerTimeCalculator {
    public static let kaabaLatitude = 21.422487
    public static let kaabaLongitude = 39.826206

    public static func calculateQibla(latitude: Double, longitude: Double) -> QiblaInfo {
        let safeLat = min(max(latitude.isFinite ? latitude : 0.0, -90.0), 90.0)
        let safeLon = min(max(longitude.isFinite ? longitude : 0.0, -180.0), 180.0)

        let lat1 = safeLat * .pi / 180.0
        let lon1 = safeLon * .pi / 180.0
        let lat2 = kaabaLatitude * .pi / 180.0
        let lon2 = kaabaLongitude * .pi / 180.0

        let dLon = lon2 - lon1
        let y = sin(dLon)
        let x = cos(lat1) * tan(lat2) - sin(lat1) * cos(dLon)
        let bearing = normalizeAngle(atan2(y, x) * 180.0 / .pi)

        let dLat = lat2 - lat1
        let a = pow(sin(dLat / 2.0), 2) + cos(lat1) * cos(lat2) * pow(sin(dLon / 2.0), 2)
        let c = 2.0 * atan2(sqrt(max(0.0, a)), sqrt(max(0.0, 1.0 - a)))
        let distanceKm = 6371.0 * c

        return QiblaInfo(
            bearingDegrees: bearing,
            distanceKm: distanceKm,
            cardinalDirection: cardinalDirection(azimuthDegrees: bearing)
        )
    }

    public static func cardinalDirection(azimuthDegrees: Double) -> String {
        let cardinals = ["N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"]
        let idx = Int((normalizeAngle(azimuthDegrees) + 11.25) / 22.5) % 16
        return cardinals[idx]
    }

    public static func calculateTimes(
        latitude: Double,
        longitude: Double,
        date: Date,
        timeZone: TimeZone = .current,
        method: PrayerCalculationMethod = .mwl,
        asrJuristic: AsrJuristicMethod = .standard,
        highLatRule: HighLatitudeRule = .angleBased,
        altitudeMeters: Double = 0.0
    ) -> PrayerTimesResult {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = timeZone
        let comps = cal.dateComponents([.year, .month, .day], from: date)
        let year = comps.year ?? 2026
        let month = comps.month ?? 1
        let day = comps.day ?? 1
        let tzOffsetHours = Double(timeZone.secondsFromGMT(for: date)) / 3600.0

        let safeLat = min(max(latitude.isFinite ? latitude : 0.0, -89.9), 89.9)
        let safeLon = min(max(longitude.isFinite ? longitude : 0.0, -180.0), 180.0)
        let latRad = safeLat * .pi / 180.0
        let safeAlt = max(0.0, altitudeMeters)

        let horizonDipDeg = 0.0347 * sqrt(safeAlt)
        let pressureHpa = 1013.25 * pow(max(0.1, 1.0 - 0.0000225577 * safeAlt), 5.25588)
        let refractionArcmin = 34.0 * (pressureHpa / 1013.25)
        let totalSunsetDepression = (refractionArcmin / 60.0) + (16.0 / 60.0) + horizonDipDeg

        let jdNoon = HijriAstronomyCalculator.julianDay(year: year, month: month, day: day, hourDecimal: 12.0)
        let noonEph = computeSolarEphemeris(jd: jdNoon)
        let dhuhrTransitUTC = 12.0 - (safeLon / 15.0) - (noonEph.eqOfTimeMin / 60.0)
        let dhuhrTransitLocal = dhuhrTransitUTC + tzOffsetHours
        let dhuhr = dhuhrTransitLocal + (1.5 / 60.0)

        func solveHourAngle(targetAltDeg: Double, estimatedLocalHour: Double) -> Double {
            let jdAtHour = HijriAstronomyCalculator.julianDay(year: year, month: month, day: day, hourDecimal: estimatedLocalHour - tzOffsetHours)
            let eph = computeSolarEphemeris(jd: jdAtHour)
            let altRad = targetAltDeg * .pi / 180.0
            let cosProd = cos(latRad) * cos(eph.declinationRad)
            guard abs(cosProd) >= 1e-6 else { return .nan }
            let cosH = (sin(altRad) - sin(latRad) * sin(eph.declinationRad)) / cosProd
            guard (-1.0...1.0).contains(cosH) else { return .nan }
            return acos(cosH) * 180.0 / .pi
        }

        let initialSunHA = solveHourAngle(targetAltDeg: -totalSunsetDepression, estimatedLocalHour: 6.0)
        let sunrise: Double = {
            guard !initialSunHA.isNaN else { return dhuhr - 6.0 }
            let refined = solveHourAngle(targetAltDeg: -totalSunsetDepression, estimatedLocalHour: dhuhr - initialSunHA / 15.0)
            return refined.isNaN ? (dhuhr - 6.0) : (dhuhr - refined / 15.0)
        }()

        let sunset: Double = {
            guard !initialSunHA.isNaN else { return dhuhr + 6.0 }
            let refined = solveHourAngle(targetAltDeg: -totalSunsetDepression, estimatedLocalHour: dhuhr + initialSunHA / 15.0)
            return refined.isNaN ? (dhuhr + 6.0) : (dhuhr + refined / 15.0)
        }()

        let targetFajrAlt = -(method.fajrAngle + horizonDipDeg)
        let initialFajrHA = solveHourAngle(targetAltDeg: targetFajrAlt, estimatedLocalHour: 4.5)
        let fajr: Double = {
            if initialFajrHA.isNaN {
                switch highLatRule {
                case .middleOfNight: return sunrise - (sunset - sunrise) / 2.0
                case .oneSeventh: return sunrise - (24.0 - (sunset - sunrise)) / 7.0
                case .angleBased: return sunrise - (method.fajrAngle / 60.0) * (24.0 - (sunset - sunrise))
                case .none: return sunrise - 1.5
                }
            } else {
                let refined = solveHourAngle(targetAltDeg: targetFajrAlt, estimatedLocalHour: dhuhr - initialFajrHA / 15.0)
                return refined.isNaN ? (dhuhr - initialFajrHA / 15.0) : (dhuhr - refined / 15.0)
            }
        }()

        let estAsrHour = dhuhr + 3.25
        let asrEph = computeSolarEphemeris(jd: HijriAstronomyCalculator.julianDay(year: year, month: month, day: day, hourDecimal: estAsrHour - tzOffsetHours))
        let diffAsr = abs(latRad - asrEph.declinationRad)
        let asrTargetAlt = atan(1.0 / (asrJuristic.shadowLength + tan(diffAsr))) * 180.0 / .pi
        let initialAsrHA = solveHourAngle(targetAltDeg: asrTargetAlt, estimatedLocalHour: estAsrHour)
        let asr: Double = {
            guard !initialAsrHA.isNaN else { return dhuhr + 3.0 }
            let refined = solveHourAngle(targetAltDeg: asrTargetAlt, estimatedLocalHour: dhuhr + initialAsrHA / 15.0)
            return refined.isNaN ? (dhuhr + initialAsrHA / 15.0) : (dhuhr + refined / 15.0)
        }()

        let isha: Double = {
            if method.ishaFixedMinutes > 0 {
                return sunset + method.ishaFixedMinutes / 60.0
            }
            let targetIshaAlt = -(method.ishaAngle + horizonDipDeg)
            let initialIshaHA = solveHourAngle(targetAltDeg: targetIshaAlt, estimatedLocalHour: 19.5)
            if initialIshaHA.isNaN {
                switch highLatRule {
                case .middleOfNight: return sunset + (24.0 - (sunset - sunrise)) / 2.0
                case .oneSeventh: return sunset + (24.0 - (sunset - sunrise)) / 7.0
                case .angleBased: return sunset + (method.ishaAngle / 60.0) * (24.0 - (sunset - sunrise))
                case .none: return sunset + 1.5
                }
            } else {
                let refined = solveHourAngle(targetAltDeg: targetIshaAlt, estimatedLocalHour: dhuhr + initialIshaHA / 15.0)
                return refined.isNaN ? (dhuhr + initialIshaHA / 15.0) : (dhuhr + refined / 15.0)
            }
        }()

        let imsak = fajr - (10.0 / 60.0)
        let nightDuration = fmodPositive(fajr + 24.0 - sunset, 24.0)
        let midnight = fmodPositive(sunset + nightDuration / 2.0, 24.0)
        let lastThird = fmodPositive(sunset + nightDuration * 2.0 / 3.0, 24.0)

        let dateStr = String(format: "%04d-%02d-%02d", locale: Locale(identifier: "en_US_POSIX"), year, month, day)

        return PrayerTimesResult(
            imsak: formatTime(imsak),
            fajr: formatTime(fajr),
            sunrise: formatTime(sunrise),
            dhuhr: formatTime(dhuhr),
            asr: formatTime(asr),
            sunset: formatTime(sunset),
            maghrib: formatTime(sunset),
            isha: formatTime(isha),
            midnight: formatTime(midnight),
            lastThirdOfNight: formatTime(lastThird),
            dateStr: dateStr,
            methodName: method.rawValue,
            juristicName: asrJuristic.rawValue,
            elevationDipDeg: horizonDipDeg,
            refractionArcmin: refractionArcmin
        )
    }

    private struct SolarEph {
        let declinationRad: Double
        let eqOfTimeMin: Double
    }

    private static func computeSolarEphemeris(jd: Double) -> SolarEph {
        let d = jd - 2451545.0
        let g = normalizeAngle(357.529 + 0.98560028 * d) * .pi / 180.0
        let q = normalizeAngle(280.459 + 0.98564736 * d)
        let l = normalizeAngle(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)) * .pi / 180.0
        let eps = (23.439 - 0.00000036 * d) * .pi / 180.0
        let ra = normalizeAngle(atan2(cos(eps) * sin(l), cos(l)) * 180.0 / .pi)
        var qMinusRA = q - ra
        if qMinusRA > 180.0 { qMinusRA -= 360.0 }
        if qMinusRA < -180.0 { qMinusRA += 360.0 }
        let decRad = asin(sin(eps) * sin(l))
        return SolarEph(declinationRad: decRad, eqOfTimeMin: qMinusRA * 4.0)
    }

    private static func formatTime(_ decimalHour: Double) -> String {
        guard decimalHour.isFinite else { return "--:--" }
        let totalMinutes = Int(round(fmodPositive(decimalHour, 24.0) * 60.0)) % 1440
        return String(format: "%02d:%02d", locale: Locale(identifier: "en_US_POSIX"), totalMinutes / 60, totalMinutes % 60)
    }

    private static func normalizeAngle(_ angle: Double) -> Double {
        fmodPositive(angle, 360.0)
    }

    private static func fmodPositive(_ value: Double, _ mod: Double) -> Double {
        let r = value.truncatingRemainder(dividingBy: mod)
        return r < 0 ? r + mod : r
    }
}
