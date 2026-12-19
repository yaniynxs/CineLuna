package com.example.data.repository

import com.example.data.local.LunarCycleDao
import com.example.data.model.LunarCycleEntity
import com.example.data.model.LunarCycleWithEvents
import com.example.data.model.LunarPhaseEventEntity
import com.example.data.service.LunarAstronomyService
import com.example.data.service.LunarAstronomyServiceProvider
import com.example.utils.HijriAstronomyCalculator
import com.example.utils.MoonPhaseCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Repository abstracting Room DAO access and astronomical lunar cycle calculations.
 * Computes complete synodic lunation cycles (New Moon, First Quarter, Full Moon, Third Quarter),
 * daily phase snapshots, and Yallop/Odeh crescent visibility predictions for offline storage.
 */
class LunarCycleRepository(
    private val lunarCycleDao: LunarCycleDao,
    private val lunarService: LunarAstronomyService = LunarAstronomyServiceProvider.getService(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    companion object {
        private const val SYNODIC_MONTH_DAYS = 29.530588853
        private const val MILLIS_PER_DAY = 86_400_000L
        private const val BROWN_LUNATION_1_JD = 2423436.4 // Jan 17, 1923 (Brown Lunation #1)
        private const val PERIGEE_THRESHOLD_KM = 360_000.0
        private const val APOGEE_THRESHOLD_KM = 405_000.0
    }

    // Reactive Room Flow Streams
    val allCycles: Flow<List<LunarCycleEntity>> = lunarCycleDao.getAllCycles()
    val allCyclesWithEvents: Flow<List<LunarCycleWithEvents>> = lunarCycleDao.getAllCyclesWithEvents()
    val favoriteCycles: Flow<List<LunarCycleEntity>> = lunarCycleDao.getFavoriteCycles()
    val nakedEyeVisibleCycles: Flow<List<LunarCycleEntity>> = lunarCycleDao.getNakedEyeVisibleCycles()

    val latestCycleWithEvents: Flow<LunarCycleWithEvents?> = lunarCycleDao.getLatestCycleWithEvents()

    fun getCycleWithEvents(cycleId: Long): Flow<LunarCycleWithEvents?> =
        lunarCycleDao.getCycleWithEventsById(cycleId)

    fun getActiveCycleForTimestamp(timestampMillis: Long): Flow<LunarCycleWithEvents?> =
        lunarCycleDao.getCycleContainingTimestamp(timestampMillis)

    fun getPhaseEventForTimestamp(timestampMillis: Long): Flow<LunarPhaseEventEntity?> {
        val windowHalfDayMs = 36 * 3600_000L
        return lunarCycleDao.getPhaseEventInRange(
            startMillis = timestampMillis - windowHalfDayMs,
            endMillis = timestampMillis + windowHalfDayMs,
            targetMillis = timestampMillis
        )
    }

    fun getEventsForCycle(cycleId: Long): Flow<List<LunarPhaseEventEntity>> =
        lunarCycleDao.getEventsForCycle(cycleId)

    fun getMajorEventsForCycle(cycleId: Long): Flow<List<LunarPhaseEventEntity>> =
        lunarCycleDao.getMajorPhaseEventsForCycle(cycleId)

    fun getCyclesForLocation(latitude: Double, longitude: Double): Flow<List<LunarCycleEntity>> =
        lunarCycleDao.getCyclesForLocation(latitude, longitude)

    fun searchCycles(query: String): Flow<List<LunarCycleEntity>> =
        lunarCycleDao.searchCycles(query)

    /**
     * Calculates the complete synodic lunar cycle containing [referenceTimestampMillis]
     * (including all 4 major phase dates and 30 daily sunset visibility predictions),
     * stores it atomically in Room, and returns the persisted [LunarCycleWithEvents].
     */
    suspend fun calculateAndStoreLunarCycle(
        latitude: Double,
        longitude: Double,
        referenceTimestampMillis: Long = System.currentTimeMillis(),
        altitudeMeters: Double = 0.0,
        locationName: String = "Observer Site"
    ): LunarCycleWithEvents = withContext(computeDispatcher) {
        val cycleAnchorMillis = findCycleStartNewMoonMillis(referenceTimestampMillis)
        computeAndPersistSingleCycle(
            newMoonApproxMillis = cycleAnchorMillis,
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = altitudeMeters,
            locationName = locationName
        )
    }

    /**
     * Calculates and persists [cycleCount] consecutive synodic lunar cycles starting from
     * the cycle containing [startTimestampMillis].
     */
    suspend fun calculateAndStoreMultiCycleForecast(
        latitude: Double,
        longitude: Double,
        startTimestampMillis: Long = System.currentTimeMillis(),
        cycleCount: Int = 3,
        altitudeMeters: Double = 0.0,
        locationName: String = "Observer Site"
    ): List<LunarCycleWithEvents> = withContext(computeDispatcher) {
        val count = cycleCount.coerceIn(1, 12)
        val firstNewMoonMillis = findCycleStartNewMoonMillis(startTimestampMillis)
        val results = mutableListOf<LunarCycleWithEvents>()

        for (i in 0 until count) {
            val targetApprox = firstNewMoonMillis + (i * SYNODIC_MONTH_DAYS * MILLIS_PER_DAY).toLong()
            val refinedNewMoon = refineTargetElongationMillis(targetApprox, 0.0)
            val saved = computeAndPersistSingleCycle(
                newMoonApproxMillis = refinedNewMoon,
                latitude = latitude,
                longitude = longitude,
                altitudeMeters = altitudeMeters,
                locationName = locationName
            )
            results.add(saved)
        }
        results
    }

    suspend fun toggleFavorite(cycleId: Long, isFavorite: Boolean) = withContext(ioDispatcher) {
        lunarCycleDao.updateFavoriteStatus(cycleId, isFavorite)
    }

    suspend fun updateCycleNotes(cycleId: Long, notes: String) = withContext(ioDispatcher) {
        lunarCycleDao.updateCycleNotes(cycleId, notes)
    }

    suspend fun deleteCycle(cycle: LunarCycleEntity) = withContext(ioDispatcher) {
        lunarCycleDao.deleteCycle(cycle)
    }

    suspend fun deleteCycleById(cycleId: Long) = withContext(ioDispatcher) {
        lunarCycleDao.deleteCycleById(cycleId)
    }

    suspend fun clearAllCycles() = withContext(ioDispatcher) {
        lunarCycleDao.deleteAllCycles()
    }

    // --- Internal Calculation & Persistence Pipeline ---

    private suspend fun computeAndPersistSingleCycle(
        newMoonApproxMillis: Long,
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double,
        locationName: String
    ): LunarCycleWithEvents {
        val newMoonMillis = refineTargetElongationMillis(newMoonApproxMillis, 0.0)
        val firstQuarterMillis = refineTargetElongationMillis(
            newMoonMillis + (SYNODIC_MONTH_DAYS * 0.25 * MILLIS_PER_DAY).toLong(),
            90.0
        )
        val fullMoonMillis = refineTargetElongationMillis(
            newMoonMillis + (SYNODIC_MONTH_DAYS * 0.50 * MILLIS_PER_DAY).toLong(),
            180.0
        )
        val thirdQuarterMillis = refineTargetElongationMillis(
            newMoonMillis + (SYNODIC_MONTH_DAYS * 0.75 * MILLIS_PER_DAY).toLong(),
            270.0
        )
        val nextNewMoonMillis = refineTargetElongationMillis(
            newMoonMillis + (SYNODIC_MONTH_DAYS * MILLIS_PER_DAY).toLong(),
            0.0
        )

        val cycleDurationDays = ((nextNewMoonMillis - newMoonMillis).toDouble() / MILLIS_PER_DAY)
            .let { if (it in 28.0..31.0) it else SYNODIC_MONTH_DAYS }

        val dateTimeFormat = SimpleDateFormat("MMM d, yyyy 'at' hh:mm a", Locale.US)
        val dayFormat = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)

        val newMoonFormatted = dateTimeFormat.format(Date(newMoonMillis))
        val firstQuarterFormatted = dateTimeFormat.format(Date(firstQuarterMillis))
        val fullMoonFormatted = dateTimeFormat.format(Date(fullMoonMillis))
        val thirdQuarterFormatted = dateTimeFormat.format(Date(thirdQuarterMillis))

        // Compute Brown Lunation Number
        val newMoonJd = millisToJulianDate(newMoonMillis)
        val lunationNumber = floor((newMoonJd - BROWN_LUNATION_1_JD) / SYNODIC_MONTH_DAYS).toInt() + 1

        // Full Moon distance for Supermoon / Micromoon detection
        val fullMoonReport = lunarService.calculateLunarPhase(latitude, longitude, fullMoonMillis, altitudeMeters)
        val isSupermoon = fullMoonReport.distanceKm <= PERIGEE_THRESHOLD_KM
        val isMicroMoon = fullMoonReport.distanceKm >= APOGEE_THRESHOLD_KM

        // Generate 30 daily phase & visibility records across the cycle
        val baseCal = Calendar.getInstance().apply {
            timeInMillis = newMoonMillis
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val dailyEvents = mutableListOf<LunarPhaseEventEntity>()
        val newMoonDayKey = dayKey(newMoonMillis)
        val q1DayKey = dayKey(firstQuarterMillis)
        val fullDayKey = dayKey(fullMoonMillis)
        val q3DayKey = dayKey(thirdQuarterMillis)

        var firstVisibleCrescentIdx: Int? = null
        var bestEarlyCrescentIdx: Int? = null

        for (dayIdx in 0 until 30) {
            val dayCal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, dayIdx) }
            val dayMillis = dayCal.timeInMillis
            val y = dayCal.get(Calendar.YEAR)
            val m = dayCal.get(Calendar.MONTH) + 1
            val d = dayCal.get(Calendar.DAY_OF_MONTH)

            val phaseInfo = MoonPhaseCalculator.calculateMoonPhase(latitude, longitude, dayCal)
            val crescent = lunarService.assessCrescentVisibility(latitude, longitude, dayMillis, altitudeMeters)
            val moonPos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(
                y, m, d, latitude, longitude, altitudeMeters
            )
            val currentDayKey = dayKey(dayMillis)

            val isQuarterMilestone = currentDayKey == newMoonDayKey ||
                currentDayKey == q1DayKey ||
                currentDayKey == fullDayKey ||
                currentDayKey == q3DayKey

            // Track first visible crescent evening in early cycle (day 0..5)
            if (dayIdx in 0..5) {
                if (firstVisibleCrescentIdx == null &&
                    (crescent.yallopClassification == "A" || crescent.yallopClassification == "B")
                ) {
                    firstVisibleCrescentIdx = dayIdx
                }
                if (bestEarlyCrescentIdx == null &&
                    crescent.yallopClassification in listOf("A", "B", "C", "D")
                ) {
                    bestEarlyCrescentIdx = dayIdx
                }
            }

            val phaseDisplayName = when (currentDayKey) {
                newMoonDayKey -> "New Moon"
                q1DayKey -> "First Quarter"
                fullDayKey -> "Full Moon"
                q3DayKey -> "Third Quarter"
                else -> phaseInfo.phaseName
            }

            val phaseDisplayEmoji = when (phaseDisplayName) {
                "New Moon" -> "🌑"
                "First Quarter" -> "🌓"
                "Full Moon" -> "🌕"
                "Third Quarter" -> "🌗"
                else -> phaseInfo.phaseEmoji
            }

            dailyEvents.add(
                LunarPhaseEventEntity(
                    cycleId = 0L, // Linked inside @Transaction insertCycleWithEvents
                    dayIndexInCycle = dayIdx,
                    eventDateMillis = dayMillis,
                    dateFormatted = dayFormat.format(Date(dayMillis)),
                    hijriDateStr = crescent.hijriDateString,
                    phaseName = phaseDisplayName,
                    phaseEmoji = phaseDisplayEmoji,
                    isMajorMilestone = isQuarterMilestone,
                    illuminationPercent = moonPos.illumination,
                    moonAgeDays = (moonPos.moonAgeHours / 24.0 * 10.0).roundToInt() / 10.0,
                    phaseAngleDegrees = phaseInfo.phaseAngleDegrees,
                    distanceKm = phaseInfo.distanceKm,
                    zodiacSign = phaseInfo.zodiacSign,
                    sunsetAltitudeDeg = crescent.moonAltitudeAtSunsetDeg,
                    sunsetAzimuthDeg = crescent.moonAzimuthAtSunsetDeg,
                    elongationDeg = moonPos.elongation,
                    lagTimeMinutes = crescent.lagTimeMinutes,
                    visibilityCode = crescent.yallopClassification,
                    visibilityPrediction = crescent.visibilitySummary,
                    isNakedEyeVisible = crescent.isNakedEyeVisible,
                    moonriseTime = phaseInfo.moonriseTime,
                    moonsetTime = phaseInfo.moonsetTime
                )
            )
        }

        val predictedCrescentIndex = (firstVisibleCrescentIdx ?: bestEarlyCrescentIdx ?: 2)
            .coerceIn(0, dailyEvents.lastIndex)

        val finalEvents = dailyEvents.mapIndexed { idx, event ->
            if (idx == predictedCrescentIndex) event.copy(isMajorMilestone = true) else event
        }

        val predictedEvent = finalEvents[predictedCrescentIndex]
        val predictedAssessment = lunarService.assessCrescentVisibility(
            latitude = latitude,
            longitude = longitude,
            timestampMillis = predictedEvent.eventDateMillis,
            altitudeMeters = altitudeMeters
        )

        val predCal = Calendar.getInstance().apply { timeInMillis = predictedEvent.eventDateMillis }
        val hijriDate = HijriAstronomyCalculator.getTabularHijriDate(
            predCal.get(Calendar.YEAR),
            predCal.get(Calendar.MONTH) + 1,
            predCal.get(Calendar.DAY_OF_MONTH)
        )

        // Preserve ID, favorite flag, and notes if this lunation & location was already stored
        val existing = withContext(ioDispatcher) {
            lunarCycleDao.findCycleByNumberAndLocation(lunationNumber, latitude, longitude)
        }

        val cleanLocation = locationName.ifBlank {
            String.format(Locale.US, "%.2f°, %.2f°", latitude, longitude)
        }

        val cycleEntity = LunarCycleEntity(
            id = existing?.id ?: 0L,
            cycleNumber = lunationNumber,
            cycleTitle = "Lunation #$lunationNumber • ${hijriDate.monthName} ${hijriDate.year} AH",
            hijriMonthName = hijriDate.monthName,
            hijriYear = hijriDate.year,
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = altitudeMeters,
            locationName = cleanLocation,
            newMoonDateMillis = newMoonMillis,
            newMoonDateFormatted = newMoonFormatted,
            firstQuarterDateMillis = firstQuarterMillis,
            firstQuarterDateFormatted = firstQuarterFormatted,
            fullMoonDateMillis = fullMoonMillis,
            fullMoonDateFormatted = fullMoonFormatted,
            thirdQuarterDateMillis = thirdQuarterMillis,
            thirdQuarterDateFormatted = thirdQuarterFormatted,
            cycleDurationDays = (cycleDurationDays * 100.0).roundToInt() / 100.0,
            predictedCrescentDateMillis = predictedEvent.eventDateMillis,
            predictedCrescentDateFormatted = predictedEvent.dateFormatted,
            predictedHijriStartStr = predictedAssessment.hijriDateString,
            visibilityCode = predictedAssessment.yallopClassification,
            visibilityDescription = predictedAssessment.visibilitySummary,
            yallopQValue = predictedAssessment.yallopQValue,
            odehVValue = predictedAssessment.odehVValue,
            illuminationAtSunsetPercent = predictedEvent.illuminationPercent,
            moonAltitudeAtSunsetDeg = predictedAssessment.moonAltitudeAtSunsetDeg,
            moonAzimuthAtSunsetDeg = predictedAssessment.moonAzimuthAtSunsetDeg,
            elongationDeg = predictedEvent.elongationDeg,
            moonAgeAtSunsetHours = (predictedEvent.moonAgeDays * 24.0 * 10.0).roundToInt() / 10.0,
            lagTimeMinutes = predictedAssessment.lagTimeMinutes,
            isNakedEyeVisible = predictedAssessment.isNakedEyeVisible,
            isOpticalAidRequired = predictedAssessment.isOpticalAidRequired,
            isSupermoonCycle = isSupermoon,
            isMicroMoonCycle = isMicroMoon,
            peakFullMoonDistanceKm = fullMoonReport.distanceKm,
            isSavedFavorite = existing?.isSavedFavorite ?: false,
            notes = existing?.notes ?: "",
            calculatedAtMillis = System.currentTimeMillis()
        )

        val insertedId = withContext(ioDispatcher) {
            lunarCycleDao.insertCycleWithEvents(cycleEntity, finalEvents)
        }
        val persistedCycle = cycleEntity.copy(id = insertedId)
        val persistedEvents = finalEvents.map { it.copy(cycleId = insertedId) }
        return LunarCycleWithEvents(cycle = persistedCycle, events = persistedEvents)
    }

    /**
     * Finds the New Moon conjunction timestamp for the lunar cycle containing [timestampMillis].
     */
    private fun findCycleStartNewMoonMillis(timestampMillis: Long): Long {
        val currentElongation = calculateMeanElongationDeg(timestampMillis)
        val daysSinceNewMoon = (currentElongation / 360.0) * SYNODIC_MONTH_DAYS
        val approxNewMoon = timestampMillis - (daysSinceNewMoon * MILLIS_PER_DAY).toLong()
        return refineTargetElongationMillis(approxNewMoon, 0.0)
    }

    /**
     * Refines a timestamp near an astronomical phase target (0°, 90°, 180°, 270°)
     * to within ~15 minutes by scanning +-36 hours around [approxMillis].
     */
    private fun refineTargetElongationMillis(approxMillis: Long, targetDeg: Double): Long {
        var bestMillis = approxMillis
        var minError = Double.MAX_VALUE
        val stepMillis = 15 * 60 * 1000L // 15-minute resolution
        val searchWindowSteps = (36 * 60) / 15 // +-36 hours

        for (step in -searchWindowSteps..searchWindowSteps) {
            val candidate = approxMillis + step * stepMillis
            val elongation = calculateMeanElongationDeg(candidate)
            val diff = angularDistanceDeg(elongation, targetDeg)
            if (diff < minError) {
                minError = diff
                bestMillis = candidate
            }
        }
        return bestMillis
    }

    private fun calculateMeanElongationDeg(timestampMillis: Long): Double {
        val jd = millisToJulianDate(timestampMillis)
        val d = jd - 2451545.0
        var angle = (297.850 + 12.190749 * d) % 360.0
        if (angle < 0) angle += 360.0
        return angle
    }

    private fun angularDistanceDeg(a: Double, b: Double): Double {
        val diff = abs(a - b) % 360.0
        return if (diff > 180.0) 360.0 - diff else diff
    }

    private fun millisToJulianDate(timestampMillis: Long): Double {
        return (timestampMillis.toDouble() / 86_400_000.0) + 2440587.5
    }

    private fun dayKey(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }
}
