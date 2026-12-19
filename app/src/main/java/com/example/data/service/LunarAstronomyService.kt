package com.example.data.service

import kotlinx.coroutines.flow.Flow

/**
 * Service layer interface for calculating lunar phases and moon visibility
 * based on latitude, longitude, and current timestamp to support the app's core astronomical functionality.
 */
interface LunarAstronomyService {

    /**
     * Calculates comprehensive lunar phase and ephemeris data for the given coordinates and timestamp.
     *
     * @param latitude Observer's latitude in degrees (-90.0 to +90.0)
     * @param longitude Observer's longitude in degrees (-180.0 to +180.0)
     * @param timestampMillis Epoch milliseconds representing the exact observation instant (defaults to current time)
     * @param altitudeMeters Observer's elevation above sea level in meters (defaults to 0.0)
     * @return [LunarPhaseReport] complete lunar phase information
     */
    fun calculateLunarPhase(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long = System.currentTimeMillis(),
        altitudeMeters: Double = 0.0
    ): LunarPhaseReport

    /**
     * Calculates topocentric moon visibility parameters for the observer's exact location and timestamp.
     * Evaluates whether the Moon is currently above the horizon, topocentric altitude, azimuth,
     * moonrise/moonset, and horizon depression adjustments.
     *
     * @param latitude Observer's latitude in degrees
     * @param longitude Observer's longitude in degrees
     * @param timestampMillis Epoch milliseconds representing the exact observation instant
     * @param altitudeMeters Observer's elevation above sea level in meters
     * @return [MoonVisibilityReport] real-time visibility data
     */
    fun calculateMoonVisibility(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long = System.currentTimeMillis(),
        altitudeMeters: Double = 0.0
    ): MoonVisibilityReport

    /**
     * Calculates crescent (Hilal) visibility at sunset for the calendar date of the given timestamp,
     * including Yallop criteria, Odeh criteria, Arc of Vision (ARCV), Difference in Azimuth (DAZ),
     * crescent width (W), and sunset-to-moonset lag time (Mukts).
     *
     * @param latitude Observer's latitude in degrees
     * @param longitude Observer's longitude in degrees
     * @param timestampMillis Epoch milliseconds representing the date of observation
     * @param altitudeMeters Observer's elevation above sea level in meters
     * @return [CrescentVisibilityAssessment] authoritative Islamic and astronomical crescent sighting assessment
     */
    fun assessCrescentVisibility(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long = System.currentTimeMillis(),
        altitudeMeters: Double = 0.0
    ): CrescentVisibilityAssessment

    /**
     * Returns a combined comprehensive astronomical snapshot uniting phase, topocentric visibility,
     * lunar events, and crescent status for the given observer coordinates and timestamp.
     */
    fun getCompleteAstronomicalSnapshot(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long = System.currentTimeMillis(),
        altitudeMeters: Double = 0.0
    ): CompleteLunarAstronomicalSnapshot

    /**
     * Computes upcoming major lunar phase events (New Moon, First Quarter, Full Moon, Third Quarter)
     * starting from the provided timestamp.
     *
     * @param latitude Observer's latitude in degrees
     * @param longitude Observer's longitude in degrees
     * @param timestampMillis Epoch milliseconds to begin looking forward from
     * @param count Number of upcoming phase milestones to compute (default 4)
     * @return List of [UpcomingPhaseMilestone]
     */
    fun getUpcomingPhaseMilestones(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long = System.currentTimeMillis(),
        count: Int = 4
    ): List<UpcomingPhaseMilestone>

    /**
     * Computes daily lunar phase and visibility forecast across an entire calendar month.
     *
     * @param latitude Observer's latitude in degrees
     * @param longitude Observer's longitude in degrees
     * @param year Target calendar year (e.g. 2026)
     * @param monthZeroBased Target calendar month (0 = January, 11 = December)
     * @return List of daily [LunarPhaseReport]
     */
    fun getMonthlyLunarForecast(
        latitude: Double,
        longitude: Double,
        year: Int,
        monthZeroBased: Int
    ): List<LunarPhaseReport>

    /**
     * Computes the 30-day illumination trajectory for curve charts and visualizer widgets.
     *
     * @param latitude Observer's latitude in degrees
     * @param longitude Observer's longitude in degrees
     * @param timestampMillis Anchor timestamp
     * @param daysCount Number of days to project forward (default 30)
     * @return List of [DailyIlluminationPoint]
     */
    fun getIlluminationTrajectory(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long = System.currentTimeMillis(),
        daysCount: Int = 30
    ): List<DailyIlluminationPoint>

    /**
     * Searches forward to predict the next viable crescent moon sighting opportunity
     * within a specified lookahead window.
     *
     * @param latitude Observer's latitude in degrees
     * @param longitude Observer's longitude in degrees
     * @param timestampMillis Starting timestamp
     * @param maxDaysLookahead Maximum days to inspect (default 45)
     * @param altitudeMeters Observer's elevation
     * @return [CrescentPredictionResult] or null if not found within window
     */
    fun predictNextCrescentWindow(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long = System.currentTimeMillis(),
        maxDaysLookahead: Int = 45,
        altitudeMeters: Double = 0.0
    ): CrescentPredictionResult?

    /**
     * Emits reactive real-time lunar visibility updates.
     *
     * @param latitude Observer's latitude
     * @param longitude Observer's longitude
     * @param altitudeMeters Observer's altitude
     * @param pollIntervalMillis Frequency of updates (default 60,000ms / 1 min)
     * @return [Flow] of [MoonVisibilityReport]
     */
    fun observeLiveMoonVisibility(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double = 0.0,
        pollIntervalMillis: Long = 60000L
    ): Flow<MoonVisibilityReport>
}
