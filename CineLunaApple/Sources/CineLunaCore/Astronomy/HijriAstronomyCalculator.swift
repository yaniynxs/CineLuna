import Foundation

public struct MoonPosition: Sendable, Equatable {
    public let altitude: Double
    public let azimuth: Double
    public let elongation: Double
    public let illumination: Double
    public let moonAgeHours: Double
    public let visibilityCode: String
    public let visibilityDescription: String
    public let sunsetTimeStr: String
    public let moonsetTimeStr: String
    public let lagTimeMinutes: Int
}

public struct TabularHijriDate: Sendable, Equatable {
    public let day: Int
    public let month: Int
    public let monthName: String
    public let year: Int

    public var formatted: String {
        "\(day) \(monthName) \(year) AH"
    }
}

public enum HijriAstronomyCalculator {
    public static let hijriMonths: [String] = [
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    ]

    private static let leapCycleRemainders: Set<Int> = [2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29]

    public static func isHijriLeapYear(_ hYear: Int) -> Bool {
        leapCycleRemainders.contains(((hYear % 30) + 30) % 30)
    }

    public static func getTabularHijriDate(year: Int, month: Int, day: Int) -> TabularHijriDate {
        let jd = julianDay(year: year, month: month, day: day, hourDecimal: 12.0)
        let daysSinceEpoch = jd - 1948439.5
        let hijriYear = Int(floor((30.0 * daysSinceEpoch + 10646.0) / 10631.0))
        let yearStartJD = floor((10631.0 * Double(hijriYear) - 10617.0) / 30.0) + 1948439.5
        var remainingDays = max(0, Int(jd - yearStartJD))

        var hijriMonth = 1
        for m in 1...12 {
            let length = (m % 2 != 0) ? 30 : ((m == 12 && isHijriLeapYear(hijriYear)) ? 30 : 29)
            if remainingDays < length {
                hijriMonth = m
                break
            }
            remainingDays -= length
        }
        let hijriDay = min(max(remainingDays + 1, 1), 30)
        let name = hijriMonths[max(0, min(hijriMonth - 1, hijriMonths.count - 1))]
        return TabularHijriDate(day: hijriDay, month: hijriMonth, monthName: name, year: hijriYear)
    }

    public static func gregorianToHijri(year: Int, month: Int, day: Int) -> String {
        getTabularHijriDate(year: year, month: month, day: day).formatted
    }

    public static func calculateMoonPositionAtSunset(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double = 0.0
    ) -> MoonPosition {
        let safeLat = min(max(latitude.isFinite ? latitude : 0.0, -89.9), 89.9)
        let safeLon = min(max(longitude.isFinite ? longitude : 0.0, -180.0), 180.0)
        let localOffset = round(safeLon / 15.0)
        let localSunsetHour = estimateSunsetTime(year: year, month: month, day: day, latitude: safeLat, longitude: safeLon)
        let jdSunset = julianDay(year: year, month: month, day: day, hourDecimal: localSunsetHour - localOffset)
        let t = (jdSunset - 2451545.0) / 36525.0

        // Sun (Simplified Meeus)
        let sunMeanLong = normalizeAngle(280.46646 + 36000.76983 * t)
        let sunMeanAnomaly = normalizeAngle(357.52911 + 35999.05029 * t)
        let sunEclipticLong = normalizeAngle(
            sunMeanLong
                + 1.914602 * sin(deg2rad(sunMeanAnomaly))
                + 0.020094 * sin(deg2rad(2.0 * sunMeanAnomaly))
        )
        let obliquity = 23.439291 - 0.0130041 * t

        let sunDec = rad2deg(asin(sin(deg2rad(obliquity)) * sin(deg2rad(sunEclipticLong))))
        let sunRA = normalizeAngle(
            rad2deg(
                atan2(
                    cos(deg2rad(obliquity)) * sin(deg2rad(sunEclipticLong)),
                    cos(deg2rad(sunEclipticLong))
                )
            )
        )

        // Moon (Simplified Meeus)
        let moonMeanLong = normalizeAngle(218.316447 + 481267.88123 * t)
        let moonMeanAnomaly = normalizeAngle(134.963396 + 477198.8675 * t)
        let moonMeanArgLat = normalizeAngle(93.272095 + 483202.0175 * t)

        let moonEclipticLong = normalizeAngle(
            moonMeanLong
                + 6.288774 * sin(deg2rad(moonMeanAnomaly))
                + 1.274027 * sin(deg2rad(2.0 * moonMeanArgLat - 2.0 * moonMeanAnomaly))
                + 0.658314 * sin(deg2rad(2.0 * moonMeanArgLat))
                + 0.213618 * sin(deg2rad(2.0 * moonMeanAnomaly))
        )
        let moonEclipticLat =
            5.128122 * sin(deg2rad(moonMeanArgLat))
            + 0.280602 * sin(deg2rad(moonMeanAnomaly + moonMeanArgLat))
            + 0.277693 * sin(deg2rad(moonMeanAnomaly - moonMeanArgLat))

        let moonDec = rad2deg(
            asin(
                sin(deg2rad(moonEclipticLat)) * cos(deg2rad(obliquity))
                    + cos(deg2rad(moonEclipticLat)) * sin(deg2rad(obliquity)) * sin(deg2rad(moonEclipticLong))
            )
        )
        let moonRA = normalizeAngle(
            rad2deg(
                atan2(
                    sin(deg2rad(moonEclipticLong)) * cos(deg2rad(obliquity)) - tan(deg2rad(moonEclipticLat)) * sin(deg2rad(obliquity)),
                    cos(deg2rad(moonEclipticLong))
                )
            )
        )

        // Local Sidereal Time & Hour Angles
        let gmst = normalizeAngle(280.46061837 + 360.98564736629 * (jdSunset - 2451545.0))
        let lst = normalizeAngle(gmst + safeLon)
        let sunHA = normalizeAngle(lst - sunRA)
        let moonHA = normalizeAngle(lst - moonRA)

        let latRad = deg2rad(safeLat)
        let sunAlt = rad2deg(
            asin(
                clamp(
                    sin(latRad) * sin(deg2rad(sunDec)) + cos(latRad) * cos(deg2rad(sunDec)) * cos(deg2rad(sunHA)),
                    min: -1.0,
                    max: 1.0
                )
            )
        )
        let geoMoonAlt = rad2deg(
            asin(
                clamp(
                    sin(latRad) * sin(deg2rad(moonDec)) + cos(latRad) * cos(deg2rad(moonDec)) * cos(deg2rad(moonHA)),
                    min: -1.0,
                    max: 1.0
                )
            )
        )
        let moonAz = normalizeAngle(
            rad2deg(
                atan2(
                    -sin(deg2rad(moonHA)),
                    tan(deg2rad(moonDec)) * cos(latRad) - sin(latRad) * cos(deg2rad(moonHA))
                )
            )
        )

        // Topocentric parallax, horizon dip & atmospheric refraction
        let horizontalParallax = 0.95
        var moonAlt = geoMoonAlt - horizontalParallax * cos(deg2rad(geoMoonAlt))
        let dipOfHorizon = 0.0293 * sqrt(max(0.0, altitudeMeters))
        moonAlt -= dipOfHorizon
        if moonAlt > -1.5 {
            let refraction = 1.02 / tan(deg2rad(max(0.01, moonAlt + 10.3 / (moonAlt + 5.11)))) / 60.0
            moonAlt += refraction
        }

        let elongation = rad2deg(
            acos(
                clamp(
                    sin(deg2rad(sunDec)) * sin(deg2rad(moonDec))
                        + cos(deg2rad(sunDec)) * cos(deg2rad(moonDec)) * cos(deg2rad(sunRA - moonRA)),
                    min: -1.0,
                    max: 1.0
                )
            )
        )
        let illumination = 50.0 * (1.0 - cos(deg2rad(elongation)))
        let ageInDays = (fmodPositive(moonMeanLong - sunMeanLong, 360.0) / 360.0) * 29.53059
        let moonAgeHours = ageInDays * 24.0
        let lagTimeMinutes = max(0, Int(fmodPositive(moonRA - sunRA, 360.0) * 4.0))

        // Yallop / Odeh Crescent Criterion
        let arcOfVision = moonAlt - sunAlt
        let semiDiameter = 0.27245 * horizontalParallax
        let crescentWidth = max(0.0, semiDiameter * (1.0 - cos(deg2rad(elongation))) * 60.0)
        let arcvReq = 11.8371 - 6.3226 * crescentWidth + 0.7319 * pow(crescentWidth, 2) - 0.1018 * pow(crescentWidth, 3)
        let q = (arcOfVision - arcvReq) / 10.0

        let (code, desc): (String, String)
        if moonAlt < 0 {
            (code, desc) = ("F", "Invisible (Below Horizon / Inverted)")
        } else if elongation < 7.0 {
            (code, desc) = ("E", "Invisible (Below 7° Danjon Limit)")
        } else if q > 0.216 {
            (code, desc) = ("A", "Easily Visible to Naked Eye (Class A)")
        } else if q > -0.060 {
            (code, desc) = ("B", "Visible to Naked Eye under Perfect Skies (Class B)")
        } else if q > -0.160 {
            (code, desc) = ("C", "May Require Binoculars or Optical Aid (Class C)")
        } else if q > -0.232 {
            (code, desc) = ("D", "Visible with Astronomical Telescope Only (Class D)")
        } else if q > -0.293 {
            (code, desc) = ("E", "Not Visible with Conventional Telescope (Class E)")
        } else {
            (code, desc) = ("F", "Below Astronomical Threshold (Class F)")
        }

        let sunsetStr = formatDecimalHour(localSunsetHour)
        let moonsetStr = formatDecimalHour(localSunsetHour + Double(lagTimeMinutes) / 60.0)

        return MoonPosition(
            altitude: roundDouble(moonAlt, 2),
            azimuth: roundDouble(moonAz, 2),
            elongation: roundDouble(elongation, 2),
            illumination: roundDouble(illumination, 2),
            moonAgeHours: roundDouble(moonAgeHours, 1),
            visibilityCode: code,
            visibilityDescription: desc,
            sunsetTimeStr: sunsetStr,
            moonsetTimeStr: moonsetStr,
            lagTimeMinutes: lagTimeMinutes
        )
    }

    public static func julianDay(year: Int, month: Int, day: Int, hourDecimal: Double) -> Double {
        var y = year
        var m = month
        if m <= 2 {
            y -= 1
            m += 12
        }
        let a = floor(Double(y) / 100.0)
        let b = 2.0 - a + floor(a / 4.0)
        let jd = floor(365.25 * Double(y + 4716)) + floor(30.6001 * Double(m + 1)) + Double(day) + b - 1524.5
        return jd + (hourDecimal / 24.0)
    }

    private static func estimateSunsetTime(year: Int, month: Int, day: Int, latitude: Double, longitude: Double) -> Double {
        var comps = DateComponents()
        comps.year = year
        comps.month = month
        comps.day = day
        let cal = Calendar(identifier: .gregorian)
        let date = cal.date(from: comps) ?? Date()
        let dayOfYear = cal.ordinality(of: .day, in: .year, for: date) ?? 180

        let dec = 23.45 * sin(deg2rad(360.0 / 365.0 * Double(dayOfYear - 80)))
        let latRad = deg2rad(clamp(latitude, min: -89.9, max: 89.9))
        let decRad = deg2rad(dec)
        let cosProd = cos(latRad) * cos(decRad)
        let h: Double
        if abs(cosProd) < 1e-6 {
            h = 90.0
        } else {
            let cosH = (sin(deg2rad(-0.833)) - sin(latRad) * sin(decRad)) / cosProd
            if cosH < -1.0 { h = 180.0 }
            else if cosH > 1.0 { h = 0.0 }
            else { h = rad2deg(acos(cosH)) }
        }
        let meanSolarTransit = 12.0 - (longitude / 15.0)
        let sunsetUTC = meanSolarTransit + (h / 15.0)
        let localOffset = round(longitude / 15.0)
        let localSunset = fmodPositive(sunsetUTC + localOffset, 24.0)
        return (12.5...23.5).contains(localSunset) ? localSunset : 18.0
    }

    private static func formatDecimalHour(_ decimalHour: Double) -> String {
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

    private static func deg2rad(_ deg: Double) -> Double { deg * .pi / 180.0 }
    private static func rad2deg(_ rad: Double) -> Double { rad * 180.0 / .pi }

    private static func clamp(_ v: Double, min minVal: Double, max maxVal: Double) -> Double {
        Swift.min(Swift.max(v, minVal), maxVal)
    }

    private static func roundDouble(_ value: Double, _ places: Int) -> Double {
        guard value.isFinite else { return 0.0 }
        let factor = pow(10.0, Double(places))
        return round(value * factor) / factor
    }
}
