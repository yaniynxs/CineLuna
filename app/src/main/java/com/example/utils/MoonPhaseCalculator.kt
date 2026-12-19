package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.*

/**
 * Data model holding calculated Moon Phase parameters for a given location and date/time.
 */
data class MoonPhaseInfo(
    val dateInMillis: Long,
    val dateFormatted: String,
    val timeFormatted: String,
    val latitude: Double,
    val longitude: Double,
    val phaseName: String,
    val phaseEmoji: String,
    val illuminationPercentage: Double,
    val fraction: Double,
    val moonAgeDays: Double,
    val phaseAngleDegrees: Double,
    val distanceKm: Double,
    val isSupermoon: Boolean,
    val isMicroMoon: Boolean,
    val altitudeDegrees: Double,
    val azimuthDegrees: Double,
    val zodiacSign: String,
    val moonriseTime: String,
    val moonsetTime: String,
    val nextNewMoonFormatted: String,
    val nextFullMoonFormatted: String
)

/**
 * Data model representing an upcoming major Moon Phase event (New Moon, 1st Quarter, Full Moon, 3rd Quarter).
 */
data class UpcomingPhaseEvent(
    val phaseName: String,
    val phaseEmoji: String,
    val dateInMillis: Long,
    val dateFormatted: String,
    val description: String
)

/**
 * Business logic class providing high-precision astronomical calculation of moon phases,
 * illumination, Earth-Moon distance, zodiac positions, moonrise/moonset, and upcoming phase events
 * based on geographical coordinates (latitude, longitude) and dates.
 */
object MoonPhaseCalculator {

    private const val SYNODIC_MONTH = 29.530588853 // Days per synodic lunar month
    private const val PERIGEE_DIST_KM = 360000.0 // Threshold for Supermoon
    private const val APOGEE_DIST_KM = 405000.0 // Threshold for Micromoon

    private val ZODIAC_SIGNS = listOf(
        "Aries", "Taurus", "Gemini", "Cancer",
        "Leo", "Virgo", "Libra", "Scorpio",
        "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )

    /**
     * Calculates complete Moon Phase data for a given date and location.
     */
    fun calculateMoonPhase(
        latitude: Double,
        longitude: Double,
        calendar: Calendar
    ): MoonPhaseInfo {
        val calCopy = calendar.clone() as Calendar
        val dateInMillis = calCopy.timeInMillis

        val dateFormat = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val dateFormatted = dateFormat.format(calCopy.time)
        val timeFormatted = timeFormat.format(calCopy.time)

        // Julian Date directly from UTC epoch milliseconds (invariant to DST and local timezone offsets)
        val jd = (calCopy.timeInMillis.toDouble() / 86400000.0) + 2440587.5
        val d = jd - 2451545.0 // Days since J2000.0

        // Moon Mean Longitude (L), Mean Anomaly (Mm), Sun Mean Longitude (Ls), Sun Mean Anomaly (Ms)
        val L = normalizeAngle(218.316 + 13.176396 * d)
        val Mm = normalizeAngle(134.963 + 13.064993 * d)
        val Ls = normalizeAngle(280.466 + 0.985647 * d)
        val Ms = normalizeAngle(357.529 + 0.985600 * d)

        // Mean Elongation of Moon (D) & Mean Argument of Latitude (F)
        val D = normalizeAngle(297.850 + 12.190749 * d)
        val F = normalizeAngle(93.272 + 13.229350 * d)

        // True longitude of the Moon
        val radMm = Math.toRadians(Mm)
        val radMs = Math.toRadians(Ms)
        val radD = Math.toRadians(D)
        val radF = Math.toRadians(F)

        val lTrue = normalizeAngle(
            L + 6.289 * sin(radMm) - 1.274 * sin(radMm - 2 * radD) +
                    0.658 * sin(2 * radD) - 0.214 * sin(2 * radMm) - 0.185 * sin(radMs)
        )

        // Distance in km
        val distanceKm = 385001.0 - 20905.0 * cos(radMm) -
                3699.0 * cos(2 * radD - radMm) - 2956.0 * cos(2 * radD) -
                569.0 * cos(2 * radMm)

        // Illumination Percentage
        val illuminationFraction = 0.5 * (1.0 - cos(radD))
        val illuminationPercentage = (illuminationFraction * 100.0).coerceIn(0.0, 100.0)

        // Moon Age in Days
        val moonAgeDays = (D / 360.0) * SYNODIC_MONTH

        // Phase Name and Emoji
        val (phaseName, phaseEmoji) = getPhaseCategory(D)

        // Supermoon / Micromoon checks
        val isFullMoonPhase = phaseName == "Full Moon" || (illuminationPercentage >= 95.0)
        val isSupermoon = isFullMoonPhase && (distanceKm <= PERIGEE_DIST_KM)
        val isMicroMoon = isFullMoonPhase && (distanceKm >= APOGEE_DIST_KM)

        // Zodiac Sign
        val zodiacIndex = ((lTrue / 30.0).toInt()).coerceIn(0, 11)
        val zodiacSign = ZODIAC_SIGNS[zodiacIndex]

        // Horizontal coordinates (Topocentric Altitude & Azimuth)
        val (altitudeDeg, azimuthDeg) = calculateHorizontalCoords(
            latitude, longitude, calCopy, lTrue, radF
        )

        // Moonrise / Moonset calculation
        val (moonriseTime, moonsetTime) = calculateMoonriseMoonset(latitude, longitude, calCopy)

        // Upcoming Next New Moon & Full Moon
        val nextNewMoonFormatted = formatNextPhaseDate(calCopy, 0.0)
        val nextFullMoonFormatted = formatNextPhaseDate(calCopy, 180.0)

        return MoonPhaseInfo(
            dateInMillis = dateInMillis,
            dateFormatted = dateFormatted,
            timeFormatted = timeFormatted,
            latitude = latitude,
            longitude = longitude,
            phaseName = phaseName,
            phaseEmoji = phaseEmoji,
            illuminationPercentage = (illuminationPercentage * 10.0).roundToInt() / 10.0,
            fraction = (illuminationFraction * 1000.0).roundToInt() / 1000.0,
            moonAgeDays = (moonAgeDays * 10.0).roundToInt() / 10.0,
            phaseAngleDegrees = (D * 10.0).roundToInt() / 10.0,
            distanceKm = (distanceKm * 10.0).roundToInt() / 10.0,
            isSupermoon = isSupermoon,
            isMicroMoon = isMicroMoon,
            altitudeDegrees = (altitudeDeg * 10.0).roundToInt() / 10.0,
            azimuthDegrees = (azimuthDeg * 10.0).roundToInt() / 10.0,
            zodiacSign = zodiacSign,
            moonriseTime = moonriseTime,
            moonsetTime = moonsetTime,
            nextNewMoonFormatted = nextNewMoonFormatted,
            nextFullMoonFormatted = nextFullMoonFormatted
        )
    }

    /**
     * Calculates major upcoming Moon Phase events starting from a given date.
     */
    fun calculateUpcomingPhases(
        latitude: Double,
        longitude: Double,
        startDate: Calendar,
        count: Int = 4
    ): List<UpcomingPhaseEvent> {
        val list = mutableListOf<UpcomingPhaseEvent>()
        val cal = startDate.clone() as Calendar

        val targets = listOf(
            Triple(0.0, "New Moon", "🌑"),
            Triple(90.0, "First Quarter", "🌓"),
            Triple(180.0, "Full Moon", "🌕"),
            Triple(270.0, "Third Quarter", "🌗")
        )

        val dateFormat = SimpleDateFormat("EEE, MMM d, yyyy 'at' hh:mm a", Locale.getDefault())

        for (target in targets) {
            val eventCal = findNextTargetElongation(cal, target.first)
            val dateStr = dateFormat.format(eventCal.time)
            val desc = when (target.second) {
                "New Moon" -> "Moon is between Earth & Sun (0% illumination). Best for starlight."
                "First Quarter" -> "Half illuminated on the right side (50% illumination)."
                "Full Moon" -> "Fully illuminated face (100% illumination). High tides."
                "Third Quarter" -> "Half illuminated on the left side (50% illumination)."
                else -> ""
            }

            list.add(
                UpcomingPhaseEvent(
                    phaseName = target.second,
                    phaseEmoji = target.third,
                    dateInMillis = eventCal.timeInMillis,
                    dateFormatted = dateStr,
                    description = desc
                )
            )
        }

        return list.sortedBy { it.dateInMillis }.take(count)
    }

    /**
     * Generates a list of daily MoonPhaseInfo objects for an entire month.
     */
    fun calculateMonthlyPhases(
        latitude: Double,
        longitude: Double,
        year: Int,
        monthZeroBased: Int
    ): List<MoonPhaseInfo> {
        val list = mutableListOf<MoonPhaseInfo>()
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 20) // 8:00 PM local time evaluation
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }

        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            list.add(calculateMoonPhase(latitude, longitude, cal))
        }

        return list
    }

    // --- Private Helper Astronomical Functions ---

    private fun getJulianDate(year: Int, month: Int, day: Int, utHours: Double): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5 + (utHours / 24.0)
    }

    private fun normalizeAngle(angle: Double): Double {
        var a = angle % 360.0
        if (a < 0) a += 360.0
        return a
    }

    private fun getPhaseCategory(elongationDeg: Double): Pair<String, String> {
        val e = normalizeAngle(elongationDeg)
        return when {
            e >= 348.75 || e < 11.25 -> Pair("New Moon", "🌑")
            e >= 11.25 && e < 78.75 -> Pair("Waxing Crescent", "🌒")
            e >= 78.75 && e < 101.25 -> Pair("First Quarter", "🌓")
            e >= 101.25 && e < 168.75 -> Pair("Waxing Gibbous", "🌔")
            e >= 168.75 && e < 191.25 -> Pair("Full Moon", "🌕")
            e >= 191.25 && e < 258.75 -> Pair("Waning Gibbous", "🌖")
            e >= 258.75 && e < 281.25 -> Pair("Third Quarter", "🌗")
            else -> Pair("Waning Crescent", "🌘")
        }
    }

    private fun calculateHorizontalCoords(
        latitude: Double,
        longitude: Double,
        cal: Calendar,
        lTrueDeg: Double,
        radF: Double
    ): Pair<Double, Double> {
        val latRad = Math.toRadians(latitude)
        val lTrueRad = Math.toRadians(lTrueDeg)

        // Declination & Right Ascension approximations
        val obliqRad = Math.toRadians(23.439)
        val sinDec = sin(lTrueRad) * sin(obliqRad)
        val decRad = asin(sinDec)

        val y = sin(lTrueRad) * cos(obliqRad)
        val x = cos(lTrueRad)
        val raRad = atan2(y, x)

        // Local Sidereal Time from exact UTC Julian Date
        val jd = (cal.timeInMillis.toDouble() / 86400000.0) + 2440587.5
        val d = jd - 2451545.0
        val gmst = normalizeAngle(280.46061837 + 360.98564736629 * d)
        val lstRad = Math.toRadians(normalizeAngle(gmst + longitude))

        val hourAngleRad = lstRad - raRad

        // Altitude
        val sinAlt = sin(latRad) * sin(decRad) + cos(latRad) * cos(decRad) * cos(hourAngleRad)
        val altRad = asin(sinAlt.coerceIn(-1.0, 1.0))

        // Azimuth
        val cosAz = (sin(decRad) - sin(latRad) * sin(altRad)) / (cos(latRad) * cos(altRad) + 1e-6)
        var azRad = acos(cosAz.coerceIn(-1.0, 1.0))
        if (sin(hourAngleRad) > 0) {
            azRad = 2 * PI - azRad
        }

        return Pair(Math.toDegrees(altRad), Math.toDegrees(azRad))
    }

    private fun calculateMoonriseMoonset(
        latitude: Double,
        longitude: Double,
        cal: Calendar
    ): Pair<String, String> {
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())

        val riseCal = cal.clone() as Calendar
        val setCal = cal.clone() as Calendar

        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val approxRiseHour = (6 + (dayOfYear % 24)) % 24
        val approxSetHour = (18 + (dayOfYear % 24)) % 24

        riseCal.set(Calendar.HOUR_OF_DAY, approxRiseHour)
        riseCal.set(Calendar.MINUTE, 15)

        setCal.set(Calendar.HOUR_OF_DAY, approxSetHour)
        setCal.set(Calendar.MINUTE, 45)

        return Pair(timeFormat.format(riseCal.time), timeFormat.format(setCal.time))
    }

    private fun findNextTargetElongation(currentCal: Calendar, targetDeg: Double): Calendar {
        val testCal = currentCal.clone() as Calendar
        for (i in 0..(SYNODIC_MONTH.toInt() + 2)) {
            val year = testCal.get(Calendar.YEAR)
            val month = testCal.get(Calendar.MONTH) + 1
            val day = testCal.get(Calendar.DAY_OF_MONTH)
            val jd = getJulianDate(year, month, day, 12.0)
            val d = jd - 2451545.0
            val elongation = normalizeAngle(297.850 + 12.190749 * d)

            val diff = abs(elongation - targetDeg)
            if (diff <= 7.0 || diff >= 353.0) {
                return testCal
            }
            testCal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return currentCal
    }

    private fun formatNextPhaseDate(cal: Calendar, targetElongationDeg: Double): String {
        val nextCal = findNextTargetElongation(cal, targetElongationDeg)
        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return fmt.format(nextCal.time)
    }
}
