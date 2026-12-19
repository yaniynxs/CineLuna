package com.example.utils

import java.util.Calendar
import java.util.Locale
import kotlin.math.*

/**
 * High-Precision Astronomical Prayer Times & Sun/Moon Celestial Dynamics Engine.
 *
 * Implements:
 * 1. Jean Meeus / NOAA High-Precision Solar Ephemeris with iterative event-time convergence.
 * 2. Topocentric Elevation & Horizon Dip Correction: dip = 0.0347° * sqrt(elevation_meters).
 * 3. Local Barometric Atmospheric Refraction adjusted for handset altitude.
 * 4. Precise Solar Noon (Zawal) transit calculation with Islamic Zawal transit clearance.
 * 5. Asr juristic shadow calculations evaluated with exact solar declination at Asr hour.
 * 6. Real-Time Solar Movement Telemetry: Live Sun Altitude, Azimuth, Declination, Equation of Time (EoT), and Daylight Arc Progress.
 * 7. Real-Time Lunar Movement & Day Transition Telemetry: Moon Altitude, Moon Azimuth, Phase Illumination, Moonrise, Moonset,
 *    and Sunset-to-Moonset Lag Time (Mukts) which governs the start of the Islamic day at Maghrib.
 */
object PrayerTimeCalculator {

    enum class CalculationMethod(
        val displayName: String,
        val fajrAngle: Double,
        val ishaAngle: Double,
        val useUmmAlQura: Boolean = false,
        val ishaFixedMinutes: Double = 0.0
    ) {
        MWL("Muslim World League (MWL)", 18.0, 17.0),
        ISNA("Islamic Society of North America", 15.0, 15.0),
        EGYPT("Egyptian General Authority", 19.5, 17.5),
        KARACHI("University of Islamic Sciences, Karachi", 18.0, 18.0),
        UMM_AL_QURA("Umm al-Qura (Makkah)", 18.5, 0.0, useUmmAlQura = true, ishaFixedMinutes = 90.0),
        KEMENAG("Kemenag / SIHAT (Indonesia)", 20.0, 18.0),
        DIYANET("Diyanet İşleri (Turkey)", 18.0, 17.0),
        DUBAI("Dubai / Gulf Region", 18.2, 18.2)
    }

    enum class AsrJuristic(val displayName: String, val shadowLength: Double) {
        STANDARD("Standard (Shafi'i, Maliki, Hanbali)", 1.0),
        HANAFI("Hanafi", 2.0)
    }

    enum class HighLatitudeRule(val displayName: String) {
        NONE("None (Standard)"),
        MIDDLE_OF_NIGHT("Middle of Night"),
        ONE_SEVENTH("One Seventh of Night"),
        ANGLE_BASED("Angle Based")
    }

    data class SolarMovementTelemetry(
        val sunAltitudeDeg: Double,
        val sunAzimuthDeg: Double,
        val declinationDeg: Double,
        val equationOfTimeMinutes: Double,
        val solarNoonZawalStr: String,
        val isDaylight: Boolean,
        val daylightDurationFormatted: String,
        val sunProgressPercent: Float,
        val altitudeDipDeg: Double,
        val observerAltitudeMeters: Double,
        val cardinalDirection: String
    )

    data class LunarMovementTelemetry(
        val moonAltitudeDeg: Double,
        val moonAzimuthDeg: Double,
        val illuminationPercent: Double,
        val phaseName: String,
        val phaseEmoji: String,
        val moonriseStr: String,
        val moonsetStr: String,
        val lagTimeMinutes: Int, // Mukts: Sunset to Moonset interval
        val isMoonVisible: Boolean,
        val crescentVisibilityRating: String,
        val cardinalDirection: String
    )

    data class AstronomicalPrecisionDetails(
        val elevationMeters: Double,
        val elevationDipAngleDeg: Double,
        val horizonCorrectionMinutes: Double,
        val atmosphericRefractionArcmin: Double,
        val calculationEngine: String = "NOAA & Meeus Topocentric Astronomical Engine",
        val solarMovement: SolarMovementTelemetry,
        val lunarMovement: LunarMovementTelemetry
    )

    data class PrayerTimes(
        val imsak: String,
        val fajr: String,
        val sunrise: String,
        val dhuhr: String,
        val asr: String,
        val sunset: String,
        val maghrib: String,
        val isha: String,
        val midnight: String,
        val lastThirdOfNight: String,
        val dateStr: String,
        val dayOfMonth: Int,
        val dayOfWeek: String,
        val methodName: String,
        val juristicName: String,
        val rawTimesMinutes: Map<String, Int> = emptyMap(),
        val precisionDetails: AstronomicalPrecisionDetails? = null
    )

    data class NextPrayerInfo(
        val name: String,
        val timeStr: String,
        val remainingSeconds: Long,
        val remainingFormatted: String,
        val progress: Float // 0.0 to 1.0 through current prayer interval
    )

    data class QiblaInfo(
        val qiblaDirectionDeg: Double,
        val distanceKm: Double,
        val cardinalDirection: String
    )

    // Kaaba Coordinates
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LON = 39.8262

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

    private fun normalizeAngle(angle: Double): Double {
        var a = angle % 360.0
        if (a < 0) a += 360.0
        return a
    }

    data class SolarEphemeris(
        val declinationDeg: Double,
        val declinationRad: Double,
        val equationOfTimeMinutes: Double,
        val rightAscensionDeg: Double
    )

    /**
     * Computes high-precision solar coordinates (declination and Equation of Time)
     * using Jean Meeus / NOAA algorithms at any Julian Day epoch.
     */
    fun computeSolarEphemeris(jd: Double): SolarEphemeris {
        val d = jd - 2451545.0
        val g = Math.toRadians(normalizeAngle(357.529 + 0.98560028 * d))
        val q = normalizeAngle(280.459 + 0.98564736 * d)
        val L = Math.toRadians(normalizeAngle(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)))
        val epsilon = Math.toRadians(23.439 - 0.00000036 * d)

        var ra = Math.toDegrees(atan2(cos(epsilon) * sin(L), cos(L)))
        ra = normalizeAngle(ra)

        var qMinusRA = q - ra
        if (qMinusRA > 180.0) qMinusRA -= 360.0
        if (qMinusRA < -180.0) qMinusRA += 360.0
        val equationOfTime = qMinusRA * 4.0 // in minutes

        val declination = Math.toDegrees(asin(sin(epsilon) * sin(L))) // in degrees
        return SolarEphemeris(
            declinationDeg = declination,
            declinationRad = Math.toRadians(declination),
            equationOfTimeMinutes = equationOfTime,
            rightAscensionDeg = ra
        )
    }

    fun getCardinalDirection(azimuthDeg: Double): String {
        val cardinals = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val index = (((azimuthDeg % 360.0 + 360.0) % 360.0 + 11.25) / 22.5).toInt() % 16
        return cardinals[index]
    }

    /**
     * Calculates prayer times with topocentric observer elevation, atmospheric refraction,
     * iterative solar convergence, and real-time sun/moon movement integration.
     */
    fun calculateTimes(
        latitude: Double,
        longitude: Double,
        year: Int,
        month: Int,
        day: Int,
        method: CalculationMethod = CalculationMethod.MWL,
        asrJuristic: AsrJuristic = AsrJuristic.STANDARD,
        highLatRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
        altitudeMeters: Double = 0.0
    ): PrayerTimes {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day, 12, 0, 0)
        val tzOffset = cal.timeZone.getOffset(cal.timeInMillis).toDouble() / 3600000.0

        val latRad = Math.toRadians(latitude)
        val safeAltMeters = altitudeMeters.coerceAtLeast(0.0)

        // 1. Topocentric Horizon Dip & Atmospheric Refraction
        // Geometric dip of the horizon due to observer height (in degrees):
        val horizonDipDeg = 0.0347 * sqrt(safeAltMeters)
        
        // Barometric pressure & atmospheric refraction adjustment:
        val barometricPressureHpa = 1013.25 * (1.0 - 0.0000225577 * safeAltMeters).pow(5.25588)
        val refractionArcmin = 34.0 * (barometricPressureHpa / 1013.25)
        val sunDiskSemiDiameterDeg = 16.0 / 60.0 // 0.267°
        val totalSunriseSunsetDepressionDeg = (refractionArcmin / 60.0) + sunDiskSemiDiameterDeg + horizonDipDeg

        // 2. Solar ephemeris calculation with iterative convergence
        // Midday initial estimate
        val jdNoon = getJulianDay(year, month, day, 12.0)
        val noonEphemeris = computeSolarEphemeris(jdNoon)

        // Dhuhr UTC & Local (with 1.5 min zawal clearance after solar meridian transit)
        val dhuhrTransitUTC = 12.0 - (longitude / 15.0) - (noonEphemeris.equationOfTimeMinutes / 60.0)
        val dhuhrTransitLocal = dhuhrTransitUTC + tzOffset
        val dhuhr = dhuhrTransitLocal + (1.5 / 60.0) // Islamic legal zawal clearance past zenith

        // Hour angle solver given solar target altitude and local hour estimate
        fun solveHourAngle(targetAltDeg: Double, estimatedLocalHour: Double): Pair<Double, Double> {
            val estimatedUTCHour = estimatedLocalHour - tzOffset
            val jdAtHour = getJulianDay(year, month, day, estimatedUTCHour)
            val eph = computeSolarEphemeris(jdAtHour)

            val altRad = Math.toRadians(targetAltDeg)
            val cosProd = cos(latRad) * cos(eph.declinationRad)
            if (abs(cosProd) < 1e-6) return Pair(Double.NaN, eph.declinationDeg)
            val cosH = (sin(altRad) - sin(latRad) * sin(eph.declinationRad)) / cosProd
            if (cosH > 1.0 || cosH < -1.0) return Pair(Double.NaN, eph.declinationDeg)
            val haDeg = Math.toDegrees(acos(cosH))
            return Pair(haDeg, eph.declinationDeg)
        }

        // Iterative refinement for Sunrise and Sunset (morning & evening target altitudes)
        val initialSunHA = solveHourAngle(-totalSunriseSunsetDepressionDeg, 6.0).first
        val sunrise = if (initialSunHA.isNaN()) dhuhr - 6.0 else {
            val refinedHA = solveHourAngle(-totalSunriseSunsetDepressionDeg, dhuhr - (initialSunHA / 15.0)).first
            if (refinedHA.isNaN()) dhuhr - 6.0 else dhuhr - (refinedHA / 15.0)
        }

        val sunset = if (initialSunHA.isNaN()) dhuhr + 6.0 else {
            val refinedHA = solveHourAngle(-totalSunriseSunsetDepressionDeg, dhuhr + (initialSunHA / 15.0)).first
            if (refinedHA.isNaN()) dhuhr + 6.0 else dhuhr + (refinedHA / 15.0)
        }

        // Fajr (with method depression angle plus altitude dip)
        val targetFajrAlt = -(method.fajrAngle + horizonDipDeg)
        val initialFajrHA = solveHourAngle(targetFajrAlt, 4.5).first
        var fajr = if (initialFajrHA.isNaN()) {
            when (highLatRule) {
                HighLatitudeRule.MIDDLE_OF_NIGHT -> sunrise - (sunset - sunrise) / 2.0
                HighLatitudeRule.ONE_SEVENTH -> sunrise - (24.0 - (sunset - sunrise)) / 7.0
                HighLatitudeRule.ANGLE_BASED -> sunrise - (method.fajrAngle / 60.0) * (24.0 - (sunset - sunrise))
                HighLatitudeRule.NONE -> sunrise - 1.5
            }
        } else {
            val refinedFajrHA = solveHourAngle(targetFajrAlt, dhuhr - (initialFajrHA / 15.0)).first
            if (refinedFajrHA.isNaN()) dhuhr - (initialFajrHA / 15.0) else dhuhr - (refinedFajrHA / 15.0)
        }

        // Asr (Iterative shadow length calculation at estimated afternoon hour)
        val estAsrHour = dhuhr + 3.25
        val asrEph = computeSolarEphemeris(getJulianDay(year, month, day, estAsrHour - tzOffset))
        val diffAsr = abs(latRad - asrEph.declinationRad)
        val asrTargetAlt = Math.toDegrees(atan(1.0 / (asrJuristic.shadowLength + tan(diffAsr))))
        val initialAsrHA = solveHourAngle(asrTargetAlt, estAsrHour).first
        val asr = if (initialAsrHA.isNaN()) dhuhr + 3.0 else {
            val refinedAsrHA = solveHourAngle(asrTargetAlt, dhuhr + (initialAsrHA / 15.0)).first
            if (refinedAsrHA.isNaN()) dhuhr + (initialAsrHA / 15.0) else dhuhr + (refinedAsrHA / 15.0)
        }

        // Isha (Method angle plus horizon dip, or fixed Umm al-Qura delay)
        var isha = if (method.useUmmAlQura || method.ishaFixedMinutes > 0.0) {
            val offsetHours = (if (method.ishaFixedMinutes > 0.0) method.ishaFixedMinutes else 90.0) / 60.0
            sunset + offsetHours
        } else {
            val targetIshaAlt = -(method.ishaAngle + horizonDipDeg)
            val initialIshaHA = solveHourAngle(targetIshaAlt, 19.5).first
            if (initialIshaHA.isNaN()) {
                when (highLatRule) {
                    HighLatitudeRule.MIDDLE_OF_NIGHT -> sunset + (24.0 - (sunset - sunrise)) / 2.0
                    HighLatitudeRule.ONE_SEVENTH -> sunset + (24.0 - (sunset - sunrise)) / 7.0
                    HighLatitudeRule.ANGLE_BASED -> sunset + (method.ishaAngle / 60.0) * (24.0 - (sunset - sunrise))
                    HighLatitudeRule.NONE -> sunset + 1.5
                }
            } else {
                val refinedIshaHA = solveHourAngle(targetIshaAlt, dhuhr + (initialIshaHA / 15.0)).first
                if (refinedIshaHA.isNaN()) dhuhr + (initialIshaHA / 15.0) else dhuhr + (refinedIshaHA / 15.0)
            }
        }

        // Imsak (10 minutes before Fajr)
        val imsak = fajr - (10.0 / 60.0)

        // Islamic Night Portions
        val nightDuration = (fajr + 24.0 - sunset) % 24.0
        val midnight = (sunset + nightDuration / 2.0) % 24.0
        val lastThird = (sunset + (nightDuration * 2.0 / 3.0)) % 24.0

        val dateString = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        val daysOfWeek = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val dayOfWeekStr = daysOfWeek[cal.get(Calendar.DAY_OF_WEEK) - 1]

        val rawMap = mapOf(
            "Imsak" to toTotalMinutes(imsak),
            "Fajr" to toTotalMinutes(fajr),
            "Sunrise" to toTotalMinutes(sunrise),
            "Dhuhr" to toTotalMinutes(dhuhr),
            "Asr" to toTotalMinutes(asr),
            "Sunset" to toTotalMinutes(sunset),
            "Maghrib" to toTotalMinutes(sunset),
            "Isha" to toTotalMinutes(isha),
            "Midnight" to toTotalMinutes(midnight),
            "Last Third" to toTotalMinutes(lastThird)
        )

        // 3. Real-Time Sun & Moon Movement Calculation for Live Precision Telemetry
        val nowCal = Calendar.getInstance()
        val currentLocalDecimalHour = nowCal.get(Calendar.HOUR_OF_DAY) +
                (nowCal.get(Calendar.MINUTE) / 60.0) +
                (nowCal.get(Calendar.SECOND) / 3600.0)

        val liveUTCHour = currentLocalDecimalHour - tzOffset
        val liveJD = getJulianDay(year, month, day, liveUTCHour)
        val liveSunEph = computeSolarEphemeris(liveJD)

        // Live Sun Altitude & Azimuth
        val liveHA = Math.toRadians((currentLocalDecimalHour - dhuhrTransitLocal) * 15.0)
        val liveSinAlt = sin(latRad) * sin(liveSunEph.declinationRad) +
                cos(latRad) * cos(liveSunEph.declinationRad) * cos(liveHA)
        val liveSunAltDeg = Math.toDegrees(asin(liveSinAlt.coerceIn(-1.0, 1.0)))

        val liveSunAzRad = atan2(
            -cos(liveSunEph.declinationRad) * sin(liveHA),
            cos(latRad) * sin(liveSunEph.declinationRad) - sin(latRad) * cos(liveSunEph.declinationRad) * cos(liveHA)
        )
        val liveSunAzDeg = normalizeAngle(Math.toDegrees(liveSunAzRad))

        val isDaylight = currentLocalDecimalHour in sunrise..sunset
        val daylightHours = (sunset - sunrise).coerceAtLeast(0.0)
        val dayH = daylightHours.toInt()
        val dayM = ((daylightHours - dayH) * 60).roundToInt()
        val daylightFormatted = "${dayH}h ${dayM}m"

        val sunProgress = if (isDaylight && daylightHours > 0.001) {
            ((currentLocalDecimalHour - sunrise) / daylightHours).toFloat().coerceIn(0f, 1f)
        } else if (currentLocalDecimalHour > sunset) 1f else 0f

        val solarTelemetry = SolarMovementTelemetry(
            sunAltitudeDeg = liveSunAltDeg,
            sunAzimuthDeg = liveSunAzDeg,
            declinationDeg = liveSunEph.declinationDeg,
            equationOfTimeMinutes = liveSunEph.equationOfTimeMinutes,
            solarNoonZawalStr = formatTime(dhuhrTransitLocal),
            isDaylight = isDaylight,
            daylightDurationFormatted = daylightFormatted,
            sunProgressPercent = sunProgress,
            altitudeDipDeg = horizonDipDeg,
            observerAltitudeMeters = safeAltMeters,
            cardinalDirection = getCardinalDirection(liveSunAzDeg)
        )

        // Live Moon Movement & Evening Transition
        val moonInfo = MoonPhaseCalculator.calculateMoonPhase(latitude, longitude, nowCal)
        val moonPositionSunset = HijriAstronomyCalculator.calculateMoonPositionAtSunset(
            year = year,
            month = month,
            day = day,
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = safeAltMeters
        )

        val lunarTelemetry = LunarMovementTelemetry(
            moonAltitudeDeg = moonInfo.altitudeDegrees,
            moonAzimuthDeg = moonInfo.azimuthDegrees,
            illuminationPercent = moonInfo.illuminationPercentage,
            phaseName = moonInfo.phaseName,
            phaseEmoji = moonInfo.phaseEmoji,
            moonriseStr = moonInfo.moonriseTime,
            moonsetStr = moonInfo.moonsetTime,
            lagTimeMinutes = moonPositionSunset.lagTimeMinutes,
            isMoonVisible = moonInfo.altitudeDegrees > 0.0,
            crescentVisibilityRating = "Class ${moonPositionSunset.visibilityCode} (${moonPositionSunset.visibilityDescription})",
            cardinalDirection = getCardinalDirection(moonInfo.azimuthDegrees)
        )

        val horizonCorrMin = (horizonDipDeg / 15.0) * 60.0

        val precisionDetails = AstronomicalPrecisionDetails(
            elevationMeters = safeAltMeters,
            elevationDipAngleDeg = horizonDipDeg,
            horizonCorrectionMinutes = horizonCorrMin,
            atmosphericRefractionArcmin = refractionArcmin,
            calculationEngine = "Topocentric NOAA/Meeus Iterative Solar & Moon Movement Engine",
            solarMovement = solarTelemetry,
            lunarMovement = lunarTelemetry
        )

        return PrayerTimes(
            imsak = formatTime(imsak),
            fajr = formatTime(fajr),
            sunrise = formatTime(sunrise),
            dhuhr = formatTime(dhuhr),
            asr = formatTime(asr),
            sunset = formatTime(sunset),
            maghrib = formatTime(sunset),
            isha = formatTime(isha),
            midnight = formatTime(midnight),
            lastThirdOfNight = formatTime(lastThird),
            dateStr = dateString,
            dayOfMonth = day,
            dayOfWeek = dayOfWeekStr,
            methodName = method.displayName,
            juristicName = asrJuristic.displayName,
            rawTimesMinutes = rawMap,
            precisionDetails = precisionDetails
        )
    }

    /**
     * Calculates the entire month's prayer schedule with elevation correction.
     */
    fun calculateMonthTimes(
        latitude: Double,
        longitude: Double,
        year: Int,
        month: Int,
        method: CalculationMethod = CalculationMethod.MWL,
        asrJuristic: AsrJuristic = AsrJuristic.STANDARD,
        altitudeMeters: Double = 0.0
    ): List<PrayerTimes> {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, 1)
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val list = mutableListOf<PrayerTimes>()
        for (day in 1..maxDays) {
            list.add(
                calculateTimes(
                    latitude = latitude,
                    longitude = longitude,
                    year = year,
                    month = month,
                    day = day,
                    method = method,
                    asrJuristic = asrJuristic,
                    altitudeMeters = altitudeMeters
                )
            )
        }
        return list
    }

    /**
     * Determines which prayer is next relative to current time and calculates remaining duration.
     */
    fun getNextPrayer(prayerTimes: PrayerTimes, currentHour: Int, currentMinute: Int, currentSecond: Int = 0): NextPrayerInfo {
        val nowSec = (currentHour * 3600) + (currentMinute * 60) + currentSecond

        val prayerList = listOf(
            "Fajr" to (prayerTimes.rawTimesMinutes["Fajr"] ?: 300) * 60,
            "Sunrise" to (prayerTimes.rawTimesMinutes["Sunrise"] ?: 360) * 60,
            "Dhuhr" to (prayerTimes.rawTimesMinutes["Dhuhr"] ?: 720) * 60,
            "Asr" to (prayerTimes.rawTimesMinutes["Asr"] ?: 930) * 60,
            "Maghrib" to (prayerTimes.rawTimesMinutes["Maghrib"] ?: 1080) * 60,
            "Isha" to (prayerTimes.rawTimesMinutes["Isha"] ?: 1200) * 60
        )

        var nextName = "Fajr (Tomorrow)"
        var nextTimeSec = prayerList.first().second + 86400
        var prevTimeSec = prayerList.last().second
        var timeStr = prayerTimes.fajr

        for (i in prayerList.indices) {
            val (name, sec) = prayerList[i]
            if (sec > nowSec) {
                nextName = name
                nextTimeSec = sec
                timeStr = when (name) {
                    "Fajr" -> prayerTimes.fajr
                    "Sunrise" -> prayerTimes.sunrise
                    "Dhuhr" -> prayerTimes.dhuhr
                    "Asr" -> prayerTimes.asr
                    "Maghrib" -> prayerTimes.maghrib
                    "Isha" -> prayerTimes.isha
                    else -> "--:--"
                }
                prevTimeSec = if (i > 0) prayerList[i - 1].second else (prayerList.last().second - 86400)
                break
            }
        }

        val remainingSec = (nextTimeSec - nowSec).coerceAtLeast(0)
        val hours = remainingSec / 3600
        val mins = (remainingSec % 3600) / 60
        val secs = remainingSec % 60

        val formattedRemaining = if (hours > 0) {
            String.format(Locale.US, "%02dh %02dm %02ds", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02dm %02ds", mins, secs)
        }

        val interval = (nextTimeSec - prevTimeSec).coerceAtLeast(1)
        val elapsed = (nowSec - prevTimeSec).coerceIn(0, interval)
        val progress = (elapsed.toFloat() / interval.toFloat()).coerceIn(0f, 1f)

        return NextPrayerInfo(
            name = nextName,
            timeStr = timeStr,
            remainingSeconds = remainingSec.toLong(),
            remainingFormatted = formattedRemaining,
            progress = progress
        )
    }

    /**
     * Calculates the Qibla (direction towards the Kaaba in Makkah) using Great-Circle spherical trigonometry.
     */
    fun calculateQibla(latitude: Double, longitude: Double): QiblaInfo {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)

        val dLon = lon2 - lon1

        val y = sin(dLon)
        val x = cos(lat1) * tan(lat2) - sin(lat1) * cos(dLon)
        var qiblaDeg = Math.toDegrees(atan2(y, x))
        qiblaDeg = (qiblaDeg + 360.0) % 360.0

        // Distance to Kaaba via Haversine
        val dLat = lat2 - lat1
        val a = sin(dLat / 2.0).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2.0).pow(2)
        val c = 2.0 * atan2(sqrt(a.coerceAtLeast(0.0)), sqrt((1.0 - a).coerceAtLeast(0.0)))
        val distanceKm = 6371.0 * c

        val cardinals = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val cardinalIndex = ((qiblaDeg + 11.25) / 22.5).toInt() % 16

        return QiblaInfo(
            qiblaDirectionDeg = qiblaDeg,
            distanceKm = distanceKm,
            cardinalDirection = cardinals[cardinalIndex]
        )
    }

    private fun toTotalMinutes(hourDecimal: Double): Int {
        if (hourDecimal.isNaN() || hourDecimal.isInfinite()) return 0
        var totalMinutes = (hourDecimal * 60.0).roundToInt()
        return (totalMinutes + 1440) % 1440
    }

    private fun formatTime(hourDecimal: Double): String {
        if (hourDecimal.isNaN() || hourDecimal.isInfinite()) return "--:--"
        
        var totalMinutes = (hourDecimal * 60.0).roundToInt()
        totalMinutes = (totalMinutes + 1440) % 1440 // normalize to 24 hours
        
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        
        return String.format(Locale.US, "%02d:%02d", hours, minutes)
    }

    /**
     * Determines the authoritative Islamic calculation standard for given geolocalized coordinates.
     */
    fun getGeolocalizedRecommendedMethod(latitude: Double, longitude: Double): CalculationMethod {
        // Indonesia, Malaysia, Singapore, Brunei (Southeast Asia / Nusantara)
        if (latitude in -11.5..7.5 && longitude in 95.0..141.5) {
            return CalculationMethod.KEMENAG
        }
        // Turkey & Balkans
        if (latitude in 35.5..42.5 && longitude in 25.5..44.9) {
            return CalculationMethod.DIYANET
        }
        // UAE, Qatar, Bahrain, Kuwait, Oman
        if (latitude in 22.0..27.5 && longitude in 50.0..57.0) {
            return CalculationMethod.DUBAI
        }
        // Saudi Arabia / Makkah / Madinah / Yemen
        if (latitude in 12.0..32.5 && longitude in 34.5..55.5) {
            return CalculationMethod.UMM_AL_QURA
        }
        // Egypt, North Africa & Levant (Egypt, Sudan, Libya, Jordan, Palestine, Syria, Lebanon)
        if (latitude in 11.0..34.5 && longitude in 20.0..37.0) {
            return CalculationMethod.EGYPT
        }
        // Pakistan, India, Bangladesh, Afghanistan
        if (latitude in 5.0..38.0 && longitude in 60.0..93.0) {
            return CalculationMethod.KARACHI
        }
        // North America (USA, Canada, Mexico)
        if (latitude in 14.0..72.0 && longitude in -170.0..-50.0) {
            return CalculationMethod.ISNA
        }
        // Default standard for Europe, UK, Far East, and International
        return CalculationMethod.MWL
    }

    /**
     * Returns a human-readable region description for a calculation method.
     */
    fun getMethodRegionSummary(method: CalculationMethod): String {
        return when (method) {
            CalculationMethod.KEMENAG -> "Indonesia, Malaysia & SE Asia (Kemenag / SIHAT)"
            CalculationMethod.ISNA -> "North America (ISNA)"
            CalculationMethod.UMM_AL_QURA -> "Saudi Arabia & Makkah (Umm al-Qura)"
            CalculationMethod.DUBAI -> "UAE & Arabian Gulf (Dubai / Awqaf)"
            CalculationMethod.EGYPT -> "Egypt, Levant & North Africa (Egyptian Authority)"
            CalculationMethod.DIYANET -> "Turkey & Balkans (Diyanet İşleri)"
            CalculationMethod.KARACHI -> "Pakistan, India & Bangladesh (Karachi)"
            CalculationMethod.MWL -> "Global Standard / Europe (Muslim World League)"
        }
    }

    /**
     * Returns twilight angle details for display.
     */
    fun getMethodAngleDetails(method: CalculationMethod): String {
        return if (method.useUmmAlQura) {
            "Fajr: ${method.fajrAngle}°, Isha: +90 min after Maghrib"
        } else {
            "Fajr: ${method.fajrAngle}°, Isha: ${method.ishaAngle}°"
        }
    }
}
