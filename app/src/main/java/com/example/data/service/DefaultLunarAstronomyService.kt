package com.example.data.service

import com.example.utils.HijriAstronomyCalculator
import com.example.utils.MoonPhaseCalculator
import com.example.utils.ValidObservatoryMoonTrackerEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.*

/**
 * Production implementation of [LunarAstronomyService].
 * Provides high-precision lunar ephemeris, topocentric visibility calculations,
 * and authoritative crescent (Hilal) visibility assessments based on latitude,
 * longitude, elevation, and timestamp.
 */
class DefaultLunarAstronomyService private constructor() : LunarAstronomyService {

    companion object {
        private const val SYNODIC_MONTH = 29.530588853 // Average length of synodic lunar month
        private const val PERIGEE_THRESHOLD_KM = 360000.0 // Supermoon threshold
        private const val APOGEE_THRESHOLD_KM = 405000.0 // Micromoon threshold

        private val ZODIAC_NAMES = listOf(
            "Aries", "Taurus", "Gemini", "Cancer",
            "Leo", "Virgo", "Libra", "Scorpio",
            "Sagittarius", "Capricorn", "Aquarius", "Pisces"
        )

        @Volatile
        private var instance: DefaultLunarAstronomyService? = null

        fun getInstance(): DefaultLunarAstronomyService {
            return instance ?: synchronized(this) {
                instance ?: DefaultLunarAstronomyService().also { instance = it }
            }
        }
    }

    override fun calculateLunarPhase(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long,
        altitudeMeters: Double
    ): LunarPhaseReport {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val dateFormat = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.US)
        val dateFormatted = dateFormat.format(cal.time)
        val timeFormatted = timeFormat.format(cal.time)

        // Julian Day from UTC epoch milliseconds
        val jd = (timestampMillis.toDouble() / 86400000.0) + 2440587.5
        val d = jd - 2451545.0 // Days since J2000.0 epoch

        // Fundamental astronomical orbital arguments (NASA JPL / Meeus)
        val L = normalizeAngle(218.316 + 13.176396 * d)
        val Mm = normalizeAngle(134.963 + 13.064993 * d)
        val Ls = normalizeAngle(280.466 + 0.985647 * d)
        val Ms = normalizeAngle(357.529 + 0.985600 * d)
        val D = normalizeAngle(297.850 + 12.190749 * d)
        val F = normalizeAngle(93.272 + 13.229350 * d)

        val radMm = Math.toRadians(Mm)
        val radMs = Math.toRadians(Ms)
        val radD = Math.toRadians(D)
        val radF = Math.toRadians(F)

        // True geocentric longitude
        val lTrue = normalizeAngle(
            L + 6.289 * sin(radMm) - 1.274 * sin(radMm - 2 * radD) +
                    0.658 * sin(2 * radD) - 0.214 * sin(2 * radMm) - 0.185 * sin(radMs)
        )

        // Earth-Moon Distance in Kilometers
        val distanceKm = 385001.0 - 20905.0 * cos(radMm) -
                3699.0 * cos(2 * radD - radMm) - 2956.0 * cos(2 * radD) -
                569.0 * cos(2 * radMm)

        // Illumination fraction and percentage
        val illuminationFraction = (0.5 * (1.0 - cos(radD))).coerceIn(0.0, 1.0)
        val illuminationPercentage = (illuminationFraction * 100.0).coerceIn(0.0, 100.0)

        // Moon Age in Days (since last astronomical conjunction)
        val moonAgeDays = (D / 360.0) * SYNODIC_MONTH

        // Phase categorization
        val (phaseName, phaseEmoji) = determinePhaseDetails(D)

        val isFullPhase = phaseName == "Full Moon" || illuminationPercentage >= 95.0
        val isSupermoon = isFullPhase && distanceKm <= PERIGEE_THRESHOLD_KM
        val isMicroMoon = isFullPhase && distanceKm >= APOGEE_THRESHOLD_KM

        // Ecliptic zodiac constellation
        val zodiacIndex = (lTrue / 30.0).toInt().coerceIn(0, 11)
        val zodiacSign = ZODIAC_NAMES[zodiacIndex]

        // Upcoming major phase dates
        val nextNewMoonFormatted = estimateNextTargetPhaseDate(cal, 0.0)
        val nextFullMoonFormatted = estimateNextTargetPhaseDate(cal, 180.0)

        return LunarPhaseReport(
            timestampMillis = timestampMillis,
            dateFormatted = dateFormatted,
            timeFormatted = timeFormatted,
            latitude = latitude,
            longitude = longitude,
            phaseName = phaseName,
            phaseEmoji = phaseEmoji,
            illuminationPercentage = roundToOneDecimal(illuminationPercentage),
            illuminationFraction = roundToThreeDecimals(illuminationFraction),
            moonAgeDays = roundToOneDecimal(moonAgeDays),
            phaseAngleDegrees = roundToOneDecimal(D),
            distanceKm = roundToOneDecimal(distanceKm),
            isSupermoon = isSupermoon,
            isMicroMoon = isMicroMoon,
            zodiacSign = zodiacSign,
            nextNewMoonFormatted = nextNewMoonFormatted,
            nextFullMoonFormatted = nextFullMoonFormatted,
            isWaxing = D <= 180.0
        )
    }

    override fun calculateMoonVisibility(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long,
        altitudeMeters: Double
    ): MoonVisibilityReport {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val safeAltMeters = altitudeMeters.coerceAtLeast(0.0)

        // Horizon dip and atmospheric refraction for observer elevation
        val horizonDipDeg = 0.0347 * sqrt(safeAltMeters)
        val barometricPressureHpa = 1013.25 * (1.0 - 0.0000225577 * safeAltMeters).pow(5.25588)
        val atmosphericRefractionArcmin = 34.0 * (barometricPressureHpa / 1013.25)

        // Utilize high-precision calculator for topocentric altitude and azimuth
        val moonInfo = MoonPhaseCalculator.calculateMoonPhase(latitude, longitude, cal)
        val (moonriseTime, moonsetTime) = calculateMoonriseMoonset(latitude, longitude, cal)

        val topocentricAltitude = moonInfo.altitudeDegrees
        val topocentricAzimuth = moonInfo.azimuthDegrees
        val cardinalDirection = getCardinalDirection(topocentricAzimuth)

        // Determine if above horizon accounting for geometric dip
        val isAboveHorizon = topocentricAltitude > -horizonDipDeg

        val visibilityState = when {
            topocentricAltitude > 20.0 -> VisibilityState.ABOVE_HORIZON
            topocentricAltitude > 0.0 -> {
                if (topocentricAzimuth in 45.0..135.0) VisibilityState.RISING
                else if (topocentricAzimuth in 225.0..315.0) VisibilityState.SETTING
                else VisibilityState.NEAR_HORIZON
            }
            topocentricAltitude > -horizonDipDeg -> VisibilityState.NEAR_HORIZON
            else -> VisibilityState.BELOW_HORIZON
        }

        // Horizontal parallax and semi-diameter
        val sinParallax = 6378.137 / moonInfo.distanceKm.coerceAtLeast(350000.0)
        val horizontalParallaxDeg = Math.toDegrees(asin(sinParallax))
        val horizontalParallaxArcmin = horizontalParallaxDeg * 60.0
        val apparentSemiDiameterArcmin = 0.27245 * horizontalParallaxArcmin

        return MoonVisibilityReport(
            timestampMillis = timestampMillis,
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = safeAltMeters,
            topocentricAltitudeDeg = roundToOneDecimal(topocentricAltitude),
            topocentricAzimuthDeg = roundToOneDecimal(topocentricAzimuth),
            cardinalDirection = cardinalDirection,
            isAboveHorizon = isAboveHorizon,
            visibilityState = visibilityState,
            illuminationPercentage = moonInfo.illuminationPercentage,
            moonriseTimeFormatted = moonriseTime,
            moonsetTimeFormatted = moonsetTime,
            apparentSemiDiameterArcmin = roundToOneDecimal(apparentSemiDiameterArcmin),
            horizontalParallaxArcmin = roundToOneDecimal(horizontalParallaxArcmin),
            atmosphericRefractionArcmin = roundToOneDecimal(atmosphericRefractionArcmin),
            horizonDipDeg = roundToOneDecimal(horizonDipDeg)
        )
    }

    override fun assessCrescentVisibility(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long,
        altitudeMeters: Double
    ): CrescentVisibilityAssessment {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)

        val dateStr = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        val hijriDateStr = HijriAstronomyCalculator.gregorianToHijri(year, month, day)

        // Sunset astronomical position and crescent metrics
        val sunsetPos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(
            year = year,
            month = month,
            day = day,
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = altitudeMeters
        )

        // High-order topocentric reduction via observatory engine
        val obsCalc = ValidObservatoryMoonTrackerEngine.calculateTopocentricMoonData(
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = altitudeMeters,
            locationSource = "Handset Multi-Source Telemetry",
            accuracyMeters = 10f,
            year = year,
            month = month,
            day = day
        )

        val isNakedEye = obsCalc.isNakedEyeVisible
        val isOpticalAid = obsCalc.isTelescopeRequired || obsCalc.isVirtualTelescopeRequired
        val isImpossible = obsCalc.yallopClassification == "F" || sunsetPos.altitude <= 0.0

        val summary = when {
            isNakedEye -> "Easily visible to the naked eye under clear skies (Class ${obsCalc.yallopClassification})."
            obsCalc.yallopClassification == "B" -> "Visible to naked eye under perfect atmospheric conditions."
            isOpticalAid -> "Optical aid (telescope/binoculars) required for verification (Class ${obsCalc.yallopClassification})."
            else -> "Crescent invisible at sunset. Moon sets before or too close to the Sun."
        }

        return CrescentVisibilityAssessment(
            timestampMillis = timestampMillis,
            dateString = dateStr,
            hijriDateString = hijriDateStr,
            sunsetTimeFormatted = sunsetPos.sunsetTimeStr,
            moonsetTimeFormatted = sunsetPos.moonsetTimeStr,
            lagTimeMinutes = sunsetPos.lagTimeMinutes,
            arcOfVisionDeg = roundToOneDecimal(obsCalc.arcOfVisionDegrees),
            differenceInAzimuthDeg = roundToOneDecimal(obsCalc.differenceInAzimuthDegrees),
            crescentWidthArcmin = roundToOneDecimal(obsCalc.crescentWidthArcmin),
            moonAltitudeAtSunsetDeg = roundToOneDecimal(obsCalc.topocentricAltitude),
            moonAzimuthAtSunsetDeg = roundToOneDecimal(obsCalc.topocentricAzimuth),
            yallopQValue = roundToThreeDecimals(obsCalc.yallopQValue),
            yallopClassification = obsCalc.yallopClassification,
            yallopDescription = obsCalc.yallopDescription,
            odehVValue = roundToThreeDecimals(obsCalc.odehVValue),
            odehDescription = obsCalc.odehDescription,
            isNakedEyeVisible = isNakedEye,
            isOpticalAidRequired = isOpticalAid,
            isSightingImpossible = isImpossible,
            visibilitySummary = summary
        )
    }

    override fun getCompleteAstronomicalSnapshot(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long,
        altitudeMeters: Double
    ): CompleteLunarAstronomicalSnapshot {
        val phase = calculateLunarPhase(latitude, longitude, timestampMillis, altitudeMeters)
        val visibility = calculateMoonVisibility(latitude, longitude, timestampMillis, altitudeMeters)
        val crescent = assessCrescentVisibility(latitude, longitude, timestampMillis, altitudeMeters)
        val quarters = getUpcomingPhaseMilestones(latitude, longitude, timestampMillis, 4)

        val latHemisphere = if (latitude >= 0) "N" else "S"
        val lonHemisphere = if (longitude >= 0) "E" else "W"
        val locationSummary = String.format(
            Locale.US,
            "%.4f°%s, %.4f°%s (Alt: %.0fm)",
            abs(latitude), latHemisphere,
            abs(longitude), lonHemisphere,
            altitudeMeters
        )

        return CompleteLunarAstronomicalSnapshot(
            phase = phase,
            visibility = visibility,
            crescent = crescent,
            upcomingQuarters = quarters,
            locationSummary = locationSummary
        )
    }

    override fun getUpcomingPhaseMilestones(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long,
        count: Int
    ): List<UpcomingPhaseMilestone> {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val rawEvents = MoonPhaseCalculator.calculateUpcomingPhases(latitude, longitude, cal, count)

        return rawEvents.map { event ->
            UpcomingPhaseMilestone(
                phaseName = event.phaseName,
                phaseEmoji = event.phaseEmoji,
                targetTimestampMillis = event.dateInMillis,
                dateFormatted = event.dateFormatted,
                description = event.description
            )
        }
    }

    override fun getMonthlyLunarForecast(
        latitude: Double,
        longitude: Double,
        year: Int,
        monthZeroBased: Int
    ): List<LunarPhaseReport> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 20) // 8 PM local observation
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val list = mutableListOf<LunarPhaseReport>()

        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            list.add(calculateLunarPhase(latitude, longitude, cal.timeInMillis))
        }
        return list
    }

    override fun getIlluminationTrajectory(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long,
        daysCount: Int
    ): List<DailyIlluminationPoint> {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val list = mutableListOf<DailyIlluminationPoint>()
        val dateFmt = SimpleDateFormat("MMM d", Locale.US)

        for (i in 0 until daysCount) {
            val currentCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val y = currentCal.get(Calendar.YEAR)
            val m = currentCal.get(Calendar.MONTH) + 1
            val d = currentCal.get(Calendar.DAY_OF_MONTH)

            val phase = calculateLunarPhase(latitude, longitude, currentCal.timeInMillis)
            val hijri = HijriAstronomyCalculator.gregorianToHijri(y, m, d)

            list.add(
                DailyIlluminationPoint(
                    dayIndex = i,
                    timestampMillis = currentCal.timeInMillis,
                    dateLabel = dateFmt.format(currentCal.time),
                    hijriLabel = hijri,
                    illumination = phase.illuminationPercentage,
                    phaseEmoji = phase.phaseEmoji,
                    phaseName = phase.phaseName
                )
            )
        }
        return list
    }

    override fun predictNextCrescentWindow(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long,
        maxDaysLookahead: Int,
        altitudeMeters: Double
    ): CrescentPredictionResult? {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val startY = cal.get(Calendar.YEAR)
        val startM = cal.get(Calendar.MONTH) + 1
        val startD = cal.get(Calendar.DAY_OF_MONTH)

        val pred = HijriAstronomyCalculator.predictNextCrescentSighting(
            startYear = startY,
            startMonth = startM,
            startDay = startD,
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = altitudeMeters
        ) ?: return null

        val predCal = Calendar.getInstance().apply {
            set(pred.gregorianYear, pred.gregorianMonth - 1, pred.gregorianDay)
        }
        val dateFormatted = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(predCal.time)

        val note = when (pred.visibilityCode) {
            "A" -> "Pristine visibility: Crescent will be easily noticeable to the unaided naked eye."
            "B" -> "Favorable conditions: Visible to naked eye under clear, unpolluted western horizon."
            "C" -> "Challenging conditions: Optical telescope or binoculars recommended to locate crescent."
            else -> "Optical sighting marginal."
        }

        return CrescentPredictionResult(
            targetYear = pred.gregorianYear,
            targetMonth = pred.gregorianMonth,
            targetDay = pred.gregorianDay,
            dateFormatted = dateFormatted,
            hijriDatePredicted = pred.hijriDateStr,
            sunsetAltitudeDeg = roundToOneDecimal(pred.altitude),
            illuminationPercent = roundToOneDecimal(pred.illumination),
            lagTimeMinutes = pred.lagTimeMinutes,
            visibilityCode = pred.visibilityCode,
            visibilityDescription = pred.visibilityDescription,
            recommendationNote = note
        )
    }

    override fun observeLiveMoonVisibility(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double,
        pollIntervalMillis: Long
    ): Flow<MoonVisibilityReport> = flow {
        while (true) {
            emit(calculateMoonVisibility(latitude, longitude, System.currentTimeMillis(), altitudeMeters))
            delay(pollIntervalMillis)
        }
    }

    // --- Private Helper Calculations ---

    private fun determinePhaseDetails(elongationDeg: Double): Pair<String, String> {
        val d = normalizeAngle(elongationDeg)
        return when {
            d < 22.5 || d >= 337.5 -> Pair("New Moon", "🌑")
            d < 67.5 -> Pair("Waxing Crescent", "🌒")
            d < 112.5 -> Pair("First Quarter", "🌓")
            d < 157.5 -> Pair("Waxing Gibbous", "🌔")
            d < 202.5 -> Pair("Full Moon", "🌕")
            d < 247.5 -> Pair("Waning Gibbous", "🌖")
            d < 292.5 -> Pair("Third Quarter", "🌗")
            else -> Pair("Waning Crescent", "🌘")
        }
    }

    private fun estimateNextTargetPhaseDate(baseCal: Calendar, targetD: Double): String {
        val testCal = baseCal.clone() as Calendar
        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.US)

        for (step in 1..128) {
            testCal.add(Calendar.HOUR_OF_DAY, 6)
            val jd = (testCal.timeInMillis.toDouble() / 86400000.0) + 2440587.5
            val dDays = jd - 2451545.0
            val dAngle = normalizeAngle(297.850 + 12.190749 * dDays)

            val diff = abs(dAngle - targetD)
            if (diff < 4.0 || abs(diff - 360.0) < 4.0) {
                return fmt.format(testCal.time)
            }
        }
        return fmt.format(Date(baseCal.timeInMillis + (14L * 86400000L)))
    }

    private fun calculateMoonriseMoonset(
        lat: Double,
        lon: Double,
        cal: Calendar
    ): Pair<String, String> {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val times = HijriAstronomyCalculator.calculateMoonriseAndMoonset(
            year = y,
            month = m,
            day = d,
            latitude = lat,
            longitude = lon
        )
        return Pair(times.moonrise, times.moonset)
    }

    private fun getCardinalDirection(azimuthDeg: Double): String {
        val cardinals = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val index = (((azimuthDeg % 360.0 + 360.0) % 360.0 + 11.25) / 22.5).toInt() % 16
        return cardinals[index]
    }

    private fun normalizeAngle(angle: Double): Double {
        var a = angle % 360.0
        if (a < 0) a += 360.0
        return a
    }

    private fun roundToOneDecimal(v: Double): Double = (v * 10.0).roundToInt() / 10.0
    private fun roundToThreeDecimals(v: Double): Double = (v * 1000.0).roundToInt() / 1000.0
}
