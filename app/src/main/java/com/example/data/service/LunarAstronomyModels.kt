package com.example.data.service

/**
 * Astronomical classification of current lunar visibility relative to the local horizon.
 */
enum class VisibilityState(val displayName: String, val icon: String) {
    ABOVE_HORIZON("High in Sky", "✨"),
    NEAR_HORIZON("Near Horizon", "🌅"),
    RISING("Ascending East", "↗️"),
    SETTING("Descending West", "↘️"),
    BELOW_HORIZON("Below Horizon", "🌑")
}

/**
 * Complete data model representing Lunar Phase ephemeris at a specific instant.
 */
data class LunarPhaseReport(
    val timestampMillis: Long,
    val dateFormatted: String,
    val timeFormatted: String,
    val latitude: Double,
    val longitude: Double,
    val phaseName: String,
    val phaseEmoji: String,
    val illuminationPercentage: Double,
    val illuminationFraction: Double,
    val moonAgeDays: Double,
    val phaseAngleDegrees: Double,
    val distanceKm: Double,
    val isSupermoon: Boolean,
    val isMicroMoon: Boolean,
    val zodiacSign: String,
    val nextNewMoonFormatted: String,
    val nextFullMoonFormatted: String,
    val isWaxing: Boolean
)

/**
 * Real-time topocentric visibility metrics for the observer's exact location.
 */
data class MoonVisibilityReport(
    val timestampMillis: Long,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double,
    val topocentricAltitudeDeg: Double,
    val topocentricAzimuthDeg: Double,
    val cardinalDirection: String,
    val isAboveHorizon: Boolean,
    val visibilityState: VisibilityState,
    val illuminationPercentage: Double,
    val moonriseTimeFormatted: String,
    val moonsetTimeFormatted: String,
    val apparentSemiDiameterArcmin: Double,
    val horizontalParallaxArcmin: Double,
    val atmosphericRefractionArcmin: Double,
    val horizonDipDeg: Double
)

/**
 * Detailed Crescent (Hilal) visibility assessment at sunset according to international criteria.
 */
data class CrescentVisibilityAssessment(
    val timestampMillis: Long,
    val dateString: String,
    val hijriDateString: String,
    val sunsetTimeFormatted: String,
    val moonsetTimeFormatted: String,
    val lagTimeMinutes: Int, // Mukts (Sunset to Moonset interval)
    val arcOfVisionDeg: Double, // ARCV: Topocentric Moon altitude minus Sun altitude
    val differenceInAzimuthDeg: Double, // DAZ: Topocentric Moon azimuth minus Sun azimuth
    val crescentWidthArcmin: Double, // W: Topocentric crescent width
    val moonAltitudeAtSunsetDeg: Double,
    val moonAzimuthAtSunsetDeg: Double,
    val yallopQValue: Double,
    val yallopClassification: String, // A, B, C, D, E, F
    val yallopDescription: String,
    val odehVValue: Double,
    val odehDescription: String,
    val isNakedEyeVisible: Boolean,
    val isOpticalAidRequired: Boolean,
    val isSightingImpossible: Boolean,
    val visibilitySummary: String
)

/**
 * Major upcoming lunar phase event (New Moon, 1st Quarter, Full Moon, 3rd Quarter).
 */
data class UpcomingPhaseMilestone(
    val phaseName: String,
    val phaseEmoji: String,
    val targetTimestampMillis: Long,
    val dateFormatted: String,
    val description: String
)

/**
 * Daily illumination projection point for curve rendering and charts.
 */
data class DailyIlluminationPoint(
    val dayIndex: Int,
    val timestampMillis: Long,
    val dateLabel: String,
    val hijriLabel: String,
    val illumination: Double,
    val phaseEmoji: String,
    val phaseName: String
)

/**
 * Forward prediction result for the next prospective crescent moon sighting.
 */
data class CrescentPredictionResult(
    val targetYear: Int,
    val targetMonth: Int,
    val targetDay: Int,
    val dateFormatted: String,
    val hijriDatePredicted: String,
    val sunsetAltitudeDeg: Double,
    val illuminationPercent: Double,
    val lagTimeMinutes: Int,
    val visibilityCode: String,
    val visibilityDescription: String,
    val recommendationNote: String
)

/**
 * Unified comprehensive snapshot combining phase, topocentric visibility, crescent status,
 * and upcoming events for a single observation instant.
 */
data class CompleteLunarAstronomicalSnapshot(
    val phase: LunarPhaseReport,
    val visibility: MoonVisibilityReport,
    val crescent: CrescentVisibilityAssessment,
    val upcomingQuarters: List<UpcomingPhaseMilestone>,
    val locationSummary: String
)
