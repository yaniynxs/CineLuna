package com.example.utils

import java.util.Calendar
import java.util.Locale
import kotlin.math.*

object HijriAstronomyCalculator {

    data class MoonPosition(
        val altitude: Double,    // Topocentric altitude in degrees
        val azimuth: Double,     // Topocentric azimuth in degrees
        val elongation: Double,  // Geocentric Moon-Sun elongation in degrees
        val illumination: Double, // Phase illumination percentage (0-100)
        val moonAgeHours: Double, // Hours since astronomical conjunction
        val visibilityCode: String, // A, B, C, D, E, F
        val visibilityDescription: String,
        val sunsetTimeStr: String,
        val moonsetTimeStr: String,
        val lagTimeMinutes: Int
    )

    // Hijri Month names in order
    val HIJRI_MONTHS = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    /**
     * Tabular Islamic Calendar conversion (Civil Tabular Algorithm)
     * Epoch: 16 July 622 CE (JD = 1948439.5)
     */
    fun gregorianToHijri(year: Int, month: Int, day: Int): String {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day, 12, 0, 0)
        val jd = getJulianDay(year, month, day, 12.0)
        
        // Days since Hijri epoch
        val daysSinceEpoch = jd - 1948439.5
        
        // Tabular calculations
        val hijriYear = floor((30.0 * daysSinceEpoch + 10646.0) / 10631.0).toInt()
        val yearStartJD = floor((10631.0 * hijriYear - 10617.0) / 30.0) + 1948439.5
        val daysInYear = (jd - yearStartJD).toInt().coerceAtLeast(0)
        
        // Find Month and Day
        var hijriMonth = 1
        var tempDays = daysInYear
        for (m in 1..12) {
            val mLength = if (m % 2 != 0) 30 else {
                if (m == 12 && isHijriLeapYear(hijriYear)) 30 else 29
            }
            if (tempDays < mLength) {
                hijriMonth = m
                break
            }
            tempDays -= mLength
        }
        val hijriDay = (tempDays + 1).coerceIn(1, 30)
        
        val monthName = HIJRI_MONTHS.getOrElse(hijriMonth - 1) { "Unknown" }
        return "$hijriDay $monthName $hijriYear AH"
    }

    private fun isHijriLeapYear(hYear: Int): Boolean {
        // Tabular leap years in 30-year cycle: 2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29
        val leapPattern = setOf(2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29)
        return leapPattern.contains(hYear % 30)
    }

    data class TabularHijriDate(
        val day: Int,
        val month: Int,
        val monthName: String,
        val year: Int
    )

    fun getTabularHijriDate(year: Int, month: Int, day: Int): TabularHijriDate {
        val jd = getJulianDay(year, month, day, 12.0)
        
        // Days since Hijri epoch
        val daysSinceEpoch = jd - 1948439.5
        
        // Tabular calculations
        val hijriYear = floor((30.0 * daysSinceEpoch + 10646.0) / 10631.0).toInt()
        val yearStartJD = floor((10631.0 * hijriYear - 10617.0) / 30.0) + 1948439.5
        val daysInYear = (jd - yearStartJD).toInt().coerceAtLeast(0)
        
        // Find Month and Day
        var hijriMonth = 1
        var tempDays = daysInYear
        for (m in 1..12) {
            val mLength = if (m % 2 != 0) 30 else {
                if (m == 12 && isHijriLeapYear(hijriYear)) 30 else 29
            }
            if (tempDays < mLength) {
                hijriMonth = m
                break
            }
            tempDays -= mLength
        }
        val hijriDay = (tempDays + 1).coerceIn(1, 30)
        val monthName = HIJRI_MONTHS.getOrElse(hijriMonth - 1) { "Unknown" }
        return TabularHijriDate(hijriDay, hijriMonth, monthName, hijriYear)
    }

    private fun getJulianDay(year: Int, month: Int, day: Int, hourDecimal: Double): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
        return jd + (hourDecimal / 24.0)
    }

    /**
     * Calculates Moon position at sunset for a given location and date
     */
    fun calculateMoonPositionAtSunset(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double = 0.0
    ): MoonPosition {
        // 1. Calculate approximate sunset time for this location
        val localOffset = round(longitude / 15.0)
        val localSunsetHour = estimateSunsetTime(year, month, day, latitude, longitude)
        val jdSunset = getJulianDay(year, month, day, localSunsetHour - localOffset) // UTC JD consistent with localOffset

        // Century time parameter T
        val t = (jdSunset - 2451545.0) / 36525.0

        // 2. Sun's Coordinates (Simplified Meeus)
        val sunMeanLong = normalizeAngle(280.46646 + 36000.76983 * t)
        val sunMeanAnomaly = normalizeAngle(357.52911 + 35999.05029 * t)
        val sunEclipticLong = normalizeAngle(sunMeanLong + 1.914602 * sin(Math.toRadians(sunMeanAnomaly)) + 0.020094 * sin(Math.toRadians(2 * sunMeanAnomaly)))
        val obliquity = 23.439291 - 0.0130041 * t

        // Convert Sun to Equatorial (Right Ascension / Declination)
        val sunDec = Math.toDegrees(asin(sin(Math.toRadians(obliquity)) * sin(Math.toRadians(sunEclipticLong))))
        val sunRA = normalizeAngle(Math.toDegrees(atan2(cos(Math.toRadians(obliquity)) * sin(Math.toRadians(sunEclipticLong)), cos(Math.toRadians(sunEclipticLong)))))

        // 3. Moon's Coordinates (Simplified Meeus)
        val moonMeanLong = normalizeAngle(218.316447 + 481267.88123 * t)
        val moonMeanAnomaly = normalizeAngle(134.963396 + 477198.8675 * t)
        val moonMeanArgLat = normalizeAngle(93.272095 + 483202.0175 * t)

        // Moon Ecliptic Longitude and Latitude (with main perturbation terms)
        val moonEclipticLong = normalizeAngle(
            moonMeanLong + 6.288774 * sin(Math.toRadians(moonMeanAnomaly)) +
                    1.274027 * sin(Math.toRadians(2 * moonMeanArgLat - 2 * moonMeanAnomaly)) +
                    0.658314 * sin(Math.toRadians(2 * moonMeanArgLat)) +
                    0.213618 * sin(Math.toRadians(2 * moonMeanAnomaly))
        )
        val moonEclipticLat = (
            5.128122 * sin(Math.toRadians(moonMeanArgLat)) +
                    0.280602 * sin(Math.toRadians(moonMeanAnomaly + moonMeanArgLat)) +
                    0.277693 * sin(Math.toRadians(moonMeanAnomaly - moonMeanArgLat))
        )

        // Convert Moon to Equatorial
        val moonDec = Math.toDegrees(asin(
            sin(Math.toRadians(moonEclipticLat)) * cos(Math.toRadians(obliquity)) +
                    cos(Math.toRadians(moonEclipticLat)) * sin(Math.toRadians(obliquity)) * sin(Math.toRadians(moonEclipticLong))
        ))
        val moonRA = normalizeAngle(Math.toDegrees(atan2(
            sin(Math.toRadians(moonEclipticLong)) * cos(Math.toRadians(obliquity)) - tan(Math.toRadians(moonEclipticLat)) * sin(Math.toRadians(obliquity)),
            cos(Math.toRadians(moonEclipticLong))
        )))

        // 4. Local Sidereal Time (LST)
        val gmst = normalizeAngle(280.46061837 + 360.98564736629 * (jdSunset - 2451545.0))
        val lst = normalizeAngle(gmst + longitude)

        // 5. Hour Angles
        val sunHA = normalizeAngle(lst - sunRA)
        val moonHA = normalizeAngle(lst - moonRA)

        // 6. Convert Sun & Moon to Horizontal (Altitude / Azimuth)
        val sunAlt = Math.toDegrees(asin((
            sin(Math.toRadians(latitude)) * sin(Math.toRadians(sunDec)) +
                    cos(Math.toRadians(latitude)) * cos(Math.toRadians(sunDec)) * cos(Math.toRadians(sunHA))
        ).coerceIn(-1.0, 1.0)))
        val sunAz = normalizeAngle(Math.toDegrees(atan2(
            -sin(Math.toRadians(sunHA)),
            tan(Math.toRadians(sunDec)) * cos(Math.toRadians(latitude)) - sin(Math.toRadians(latitude)) * cos(Math.toRadians(sunHA))
        )))

        val geoMoonAlt = Math.toDegrees(asin((
            sin(Math.toRadians(latitude)) * sin(Math.toRadians(moonDec)) +
                    cos(Math.toRadians(latitude)) * cos(Math.toRadians(moonDec)) * cos(Math.toRadians(moonHA))
        ).coerceIn(-1.0, 1.0)))
        val moonAz = normalizeAngle(Math.toDegrees(atan2(
            -sin(Math.toRadians(moonHA)),
            tan(Math.toRadians(moonDec)) * cos(Math.toRadians(latitude)) - sin(Math.toRadians(latitude)) * cos(Math.toRadians(moonHA))
        )))

        // Topocentric Parallax Correction (Moon is ~384,400km away, horizontal parallax ~0.95° / 57')
        val horizontalParallax = 0.95 // degrees
        val parallaxCorrection = horizontalParallax * cos(Math.toRadians(geoMoonAlt))
        var moonAlt = geoMoonAlt - parallaxCorrection

        // Dip of the horizon for observer elevation above sea level
        val dipOfHorizon = 0.0293 * sqrt(max(0.0, altitudeMeters))
        moonAlt -= dipOfHorizon

        // Topocentric atmospheric refraction correction for low-altitude moon
        if (moonAlt > -1.5) {
            val refraction = 1.02 / tan(Math.toRadians(max(0.01, moonAlt + 10.3 / (moonAlt + 5.11)))) / 60.0
            moonAlt += refraction
        }

        // 7. Elongation and Illumination
        // Geocentric separation between Sun and Moon
        val elongation = Math.toDegrees(acos(
            (sin(Math.toRadians(sunDec)) * sin(Math.toRadians(moonDec)) +
                    cos(Math.toRadians(sunDec)) * cos(Math.toRadians(moonDec)) * cos(Math.toRadians(sunRA - moonRA))).coerceIn(-1.0, 1.0)
        ))
        
        // Standard Moon Phase Illumination equation
        val illumination = 50.0 * (1.0 - cos(Math.toRadians(elongation)))

        // Estimate moon age (approximate hours since conjunction)
        // Average moon cycle is 29.53 days (708 hours)
        val ageInDays = ((moonMeanLong - sunMeanLong + 360.0) % 360.0) / 360.0 * 29.53059
        val moonAgeHours = ageInDays * 24.0

        // 8. Lag Time
        // Lag time is the difference in time between sunset and moonset.
        // Approx 4 minutes per degree of RA separation
        val lagTimeMinutes = max(0, ((moonRA - sunRA + 360.0) % 360.0 * 4.0).toInt())

        // 9. Crescent Visibility Prediction (Royal Greenwich Observatory Yallop & Al-Khatim Odeh Standards)
        val arcOfVision = moonAlt - sunAlt
        val semiDiameter = 0.27245 * horizontalParallax
        val crescentWidth = semiDiameter * (1.0 - cos(Math.toRadians(elongation))) * 60.0 // arcminutes
        val W = crescentWidth.coerceAtLeast(0.0)

        val arcvReq = 11.8371 - 6.3226 * W + 0.7319 * W.pow(2) - 0.1018 * W.pow(3)
        val q = (arcOfVision - arcvReq) / 10.0
        
        val (code, desc) = when {
            moonAlt < 0 -> Pair("F", "Invisible (Below Horizon / Inverted)")
            elongation < 7.0 -> Pair("E", "Invisible (Below 7° Danjon Limit)")
            q > 0.216 -> Pair("A", "Easily Visible to Naked Eye (Class A)")
            q > -0.060 -> Pair("B", "Visible to Naked Eye under Perfect Skies (Class B)")
            q > -0.160 -> Pair("C", "May Require Binoculars or Optical Aid (Class C)")
            q > -0.232 -> Pair("D", "Visible with Astronomical Telescope Only (Class D)")
            q > -0.293 -> Pair("E", "Not Visible with Conventional Telescope (Class E)")
            else -> Pair("F", "Below Astronomical Threshold (Class F)")
        }

        val sunsetMinStr = formatDecimalHour(localSunsetHour)
        val moonsetHour = localSunsetHour + (lagTimeMinutes / 60.0)
        val moonsetMinStr = formatDecimalHour(moonsetHour)

        return MoonPosition(
            altitude = roundDouble(moonAlt, 2),
            azimuth = roundDouble(moonAz, 2),
            elongation = roundDouble(elongation, 2),
            illumination = roundDouble(illumination, 2),
            moonAgeHours = roundDouble(moonAgeHours, 1),
            visibilityCode = code,
            visibilityDescription = desc,
            sunsetTimeStr = sunsetMinStr,
            moonsetTimeStr = moonsetMinStr,
            lagTimeMinutes = lagTimeMinutes
        )
    }

    private fun formatDecimalHour(decimalHour: Double): String {
        if (decimalHour.isNaN() || decimalHour.isInfinite()) return "--:--"
        val totalMinutes = ((((decimalHour % 24.0) + 24.0) % 24.0) * 60.0).roundToInt() % 1440
        return String.format(Locale.US, "%02d:%02d", totalMinutes / 60, totalMinutes % 60)
    }

    private fun estimateSunsetTime(year: Int, month: Int, day: Int, latitude: Double, longitude: Double): Double {
        // Simple formula for approximate sunset local decimal hour
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        
        // Solar declination approximation
        val dec = 23.45 * sin(Math.toRadians(360.0 / 365.0 * (dayOfYear - 80)))
        
        // Hour angle of sunset
        val latRad = Math.toRadians(latitude.coerceIn(-89.9, 89.9))
        val decRad = Math.toRadians(dec)
        val cosProd = cos(latRad) * cos(decRad)
        val h = if (abs(cosProd) < 1e-6) {
            90.0
        } else {
            val cosH = (sin(Math.toRadians(-0.833)) - sin(latRad) * sin(decRad)) / cosProd
            if (cosH < -1.0) 180.0 else if (cosH > 1.0) 0.0 else Math.toDegrees(acos(cosH))
        }
        
        // Solar Transit (noon) approximation
        val meanSolarTransit = 12.0 - (longitude / 15.0)
        // Sunset decimal hour (UTC)
        val sunsetUTC = meanSolarTransit + (h / 15.0)
        
        // Convert to local timezone (approximate from longitude)
        val localOffset = round(longitude / 15.0)
        val localSunset = (sunsetUTC + localOffset + 24.0) % 24.0
        
        // Bound checks for extreme polar summers/winters
        return if (localSunset in 12.5..23.5) localSunset else 18.0
    }

    private fun normalizeAngle(angle: Double): Double {
        var a = angle % 360.0
        if (a < 0) a += 360.0
        return a
    }

    private fun roundDouble(value: Double, places: Int): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        val factor = 10.0.pow(places.toDouble())
        return round(value * factor) / factor
    }

    data class NextCrescentPrediction(
        val gregorianYear: Int,
        val gregorianMonth: Int,
        val gregorianDay: Int,
        val hijriDateStr: String,
        val visibilityCode: String,
        val visibilityDescription: String,
        val moonAgeHours: Double,
        val illumination: Double,
        val altitude: Double,
        val sunsetTimeStr: String,
        val moonsetTimeStr: String,
        val lagTimeMinutes: Int
    )

    fun predictNextCrescentSighting(
        startYear: Int,
        startMonth: Int,
        startDay: Int,
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double = 0.0
    ): NextCrescentPrediction? {
        val cal = Calendar.getInstance()
        cal.set(startYear, startMonth - 1, startDay)
        
        var previousCode = ""
        val startPos = calculateMoonPositionAtSunset(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            latitude,
            longitude,
            altitudeMeters
        )
        previousCode = startPos.visibilityCode
        
        for (i in 1..60) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            
            val pos = calculateMoonPositionAtSunset(y, m, d, latitude, longitude, altitudeMeters)
            val currentCode = pos.visibilityCode
            
            val wasInvisible = previousCode == "D" || previousCode == "E" || previousCode == "F"
            val isVisible = currentCode == "A" || currentCode == "B" || currentCode == "C"
            
            if (wasInvisible && isVisible) {
                val hijriStr = gregorianToHijri(y, m, d)
                return NextCrescentPrediction(
                    gregorianYear = y,
                    gregorianMonth = m,
                    gregorianDay = d,
                    hijriDateStr = hijriStr,
                    visibilityCode = currentCode,
                    visibilityDescription = pos.visibilityDescription,
                    moonAgeHours = pos.moonAgeHours,
                    illumination = pos.illumination,
                    altitude = pos.altitude,
                    sunsetTimeStr = pos.sunsetTimeStr,
                    moonsetTimeStr = pos.moonsetTimeStr,
                    lagTimeMinutes = pos.lagTimeMinutes
                )
            }
            previousCode = currentCode
        }
        
        cal.set(startYear, startMonth - 1, startDay)
        for (i in 1..60) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val pos = calculateMoonPositionAtSunset(y, m, d, latitude, longitude)
            if (pos.visibilityCode == "A" || pos.visibilityCode == "B" || pos.visibilityCode == "C") {
                val hijriStr = gregorianToHijri(y, m, d)
                return NextCrescentPrediction(
                    gregorianYear = y,
                    gregorianMonth = m,
                    gregorianDay = d,
                    hijriDateStr = hijriStr,
                    visibilityCode = pos.visibilityCode,
                    visibilityDescription = pos.visibilityDescription,
                    moonAgeHours = pos.moonAgeHours,
                    illumination = pos.illumination,
                    altitude = pos.altitude,
                    sunsetTimeStr = pos.sunsetTimeStr,
                    moonsetTimeStr = pos.moonsetTimeStr,
                    lagTimeMinutes = pos.lagTimeMinutes
                )
            }
        }
        return null
    }

    fun calculateMoonAltAz(
        year: Int,
        month: Int,
        day: Int,
        localHour: Double,
        latitude: Double,
        longitude: Double
    ): Pair<Double, Double> {
        val jd = getJulianDay(year, month, day, localHour + (longitude / -15.0)) // UTC JD
        val t = (jd - 2451545.0) / 36525.0
        
        val obliquity = 23.439291 - 0.0130041 * t
        
        // Moon's coordinates
        val moonMeanLong = normalizeAngle(218.316447 + 481267.88123 * t)
        val moonMeanAnomaly = normalizeAngle(134.963396 + 477198.8675 * t)
        val moonMeanArgLat = normalizeAngle(93.272095 + 483202.0175 * t)
        val moonEclipticLong = normalizeAngle(
            moonMeanLong + 6.288774 * sin(Math.toRadians(moonMeanAnomaly)) +
                    1.274027 * sin(Math.toRadians(2 * moonMeanArgLat - 2 * moonMeanAnomaly)) +
                    0.658314 * sin(Math.toRadians(2 * moonMeanArgLat)) +
                    0.213618 * sin(Math.toRadians(2 * moonMeanAnomaly))
        )
        val moonEclipticLat = (
            5.128122 * sin(Math.toRadians(moonMeanArgLat)) +
                    0.280602 * sin(Math.toRadians(moonMeanAnomaly + moonMeanArgLat)) +
                    0.277693 * sin(Math.toRadians(moonMeanAnomaly - moonMeanArgLat))
        )
        
        val moonDec = Math.toDegrees(asin((
            sin(Math.toRadians(moonEclipticLat)) * cos(Math.toRadians(obliquity)) +
                    cos(Math.toRadians(moonEclipticLat)) * sin(Math.toRadians(obliquity)) * sin(Math.toRadians(moonEclipticLong))
        ).coerceIn(-1.0, 1.0)))
        val moonRA = normalizeAngle(Math.toDegrees(atan2(
            sin(Math.toRadians(moonEclipticLong)) * cos(Math.toRadians(obliquity)) - tan(Math.toRadians(moonEclipticLat)) * sin(Math.toRadians(obliquity)),
            cos(Math.toRadians(moonEclipticLong))
        )))
        
        val gmst = normalizeAngle(280.46061837 + 360.98564736629 * (jd - 2451545.0))
        val lst = normalizeAngle(gmst + longitude)
        val moonHA = normalizeAngle(lst - moonRA)
        
        var moonAlt = Math.toDegrees(asin((
            sin(Math.toRadians(latitude)) * sin(Math.toRadians(moonDec)) +
                    cos(Math.toRadians(latitude)) * cos(Math.toRadians(moonDec)) * cos(Math.toRadians(moonHA))
        ).coerceIn(-1.0, 1.0)))
        val moonAz = normalizeAngle(Math.toDegrees(atan2(
            -sin(Math.toRadians(moonHA)),
            tan(Math.toRadians(moonDec)) * cos(Math.toRadians(latitude)) - sin(Math.toRadians(latitude)) * cos(Math.toRadians(moonHA))
        )))
        
        if (moonAlt > -1.0) {
            val refraction = 1.02 / tan(Math.toRadians(max(0.01, moonAlt + 10.3 / (moonAlt + 5.11)))) / 60.0
            moonAlt += refraction
        }
        
        return Pair(moonAlt, moonAz)
    }

    data class RiseSetTimes(
        val moonrise: String,
        val moonset: String
    )

    fun calculateMoonriseAndMoonset(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double
    ): RiseSetTimes {
        var riseTime = "--:--"
        var setTime = "--:--"
        
        val alts = DoubleArray(25)
        for (h in 0..24) {
            alts[h] = calculateMoonAltAz(year, month, day, h.toDouble(), latitude, longitude).first
        }
        
        var foundRise = false
        var foundSet = false
        
        for (h in 0..23) {
            val y1 = alts[h]
            val y2 = alts[h+1]
            
            // Check for crossing at 0.0
            if (y1 < 0.0 && y2 >= 0.0) {
                // Rise crossing
                val denom = (y2 - y1).let { if (abs(it) < 1e-6) 1e-6 else it }
                val fraction = (-y1 / denom).coerceIn(0.0, 1.0)
                val decHour = h.toDouble() + fraction
                val totalMins = (decHour * 60.0).roundToInt().coerceIn(0, 1439)
                riseTime = String.format(Locale.US, "%02d:%02d", totalMins / 60, totalMins % 60)
                foundRise = true
            } else if (y1 > 0.0 && y2 <= 0.0) {
                // Set crossing
                val denom = (y1 - y2).let { if (abs(it) < 1e-6) 1e-6 else it }
                val fraction = (y1 / denom).coerceIn(0.0, 1.0)
                val decHour = h.toDouble() + fraction
                val totalMins = (decHour * 60.0).roundToInt().coerceIn(0, 1439)
                setTime = String.format(Locale.US, "%02d:%02d", totalMins / 60, totalMins % 60)
                foundSet = true
            }
        }
        
        if (!foundRise) {
            val allPositive = alts.all { it > 0.0 }
            riseTime = if (allPositive) "Always Visible" else "No Rise"
        }
        if (!foundSet) {
            val allPositive = alts.all { it > 0.0 }
            setTime = if (allPositive) "Always Visible" else "No Set"
        }
        
        return RiseSetTimes(riseTime, setTime)
    }
}
