package com.example

import com.example.data.service.DefaultLunarAstronomyService
import com.example.data.service.LunarAstronomyService
import com.example.data.service.LunarAstronomyServiceProvider
import com.example.data.service.VisibilityState
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class LunarAstronomyServiceTest {

    private lateinit var service: LunarAstronomyService

    @Before
    fun setUp() {
        service = DefaultLunarAstronomyService.getInstance()
    }

    @Test
    fun testServiceResolutionViaProvider() {
        val resolved = LunarAstronomyServiceProvider.getService()
        assertNotNull("Resolved service must not be null", resolved)
        assertTrue("Provider should default to DefaultLunarAstronomyService", resolved is DefaultLunarAstronomyService)
    }

    @Test
    fun testCalculateLunarPhase_MakkahCoordinates() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.AUGUST, 14, 12, 0, 0)
        }
        val report = service.calculateLunarPhase(
            latitude = 21.4225,
            longitude = 39.8262,
            timestampMillis = cal.timeInMillis,
            altitudeMeters = 277.0
        )

        assertNotNull(report)
        assertTrue("Illumination must be in 0.0..100.0%", report.illuminationPercentage in 0.0..100.0)
        assertTrue("Illumination fraction must be in 0.0..1.0", report.illuminationFraction in 0.0..1.0)
        assertTrue("Phase angle must be in 0.0..360.0", report.phaseAngleDegrees in 0.0..360.0)
        assertTrue("Moon age must be in 0.0..30.0 days", report.moonAgeDays in 0.0..30.0)
        assertTrue("Earth-Moon distance must be in reasonable range", report.distanceKm in 350000.0..415000.0)
        assertTrue("Phase name must not be empty", report.phaseName.isNotBlank())
        assertTrue("Phase emoji must not be empty", report.phaseEmoji.isNotBlank())
        assertTrue("Zodiac sign must not be empty", report.zodiacSign.isNotBlank())
        assertTrue("Formatted date must not be empty", report.dateFormatted.isNotBlank())
        assertTrue("Formatted time must not be empty", report.timeFormatted.isNotBlank())
    }

    @Test
    fun testCalculateMoonVisibility_TopocentricCoordinates() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.APRIL, 10, 18, 30, 0)
        }
        val report = service.calculateMoonVisibility(
            latitude = 3.1390, // Kuala Lumpur
            longitude = 101.6869,
            timestampMillis = cal.timeInMillis,
            altitudeMeters = 50.0
        )

        assertNotNull(report)
        assertTrue("Azimuth must be in 0.0..360.0", report.topocentricAzimuthDeg in 0.0..360.0)
        assertTrue("Cardinal direction must not be empty", report.cardinalDirection.isNotBlank())
        assertTrue("Semi-diameter must be positive", report.apparentSemiDiameterArcmin > 0.0)
        assertTrue("Horizontal parallax must be positive", report.horizontalParallaxArcmin > 0.0)
        assertTrue("Atmospheric refraction must be positive", report.atmosphericRefractionArcmin > 0.0)
        assertTrue("Horizon dip must be non-negative", report.horizonDipDeg >= 0.0)
        assertNotNull("VisibilityState must be defined", report.visibilityState)
    }

    @Test
    fun testAssessCrescentVisibility_YallopCriteria() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.MARCH, 20, 15, 0, 0)
        }
        val crescent = service.assessCrescentVisibility(
            latitude = 24.7136, // Riyadh
            longitude = 46.6753,
            timestampMillis = cal.timeInMillis,
            altitudeMeters = 612.0
        )

        assertNotNull(crescent)
        assertTrue("Date string must not be empty", crescent.dateString.isNotBlank())
        assertTrue("Hijri date string must not be empty", crescent.hijriDateString.isNotBlank())
        assertTrue("Sunset time must not be empty", crescent.sunsetTimeFormatted.isNotBlank())
        assertTrue("Moonset time must not be empty", crescent.moonsetTimeFormatted.isNotBlank())
        assertTrue("Yallop classification must be one of A-F", crescent.yallopClassification in listOf("A", "B", "C", "D", "E", "F"))
        assertTrue("Yallop description must not be empty", crescent.yallopDescription.isNotBlank())
        assertTrue("Visibility summary must not be empty", crescent.visibilitySummary.isNotBlank())
    }

    @Test
    fun testGetCompleteAstronomicalSnapshot() {
        val snapshot = service.getCompleteAstronomicalSnapshot(
            latitude = -6.2088, // Jakarta
            longitude = 106.8456,
            timestampMillis = 1776000000000L,
            altitudeMeters = 15.0
        )

        assertNotNull(snapshot)
        assertNotNull(snapshot.phase)
        assertNotNull(snapshot.visibility)
        assertNotNull(snapshot.crescent)
        assertTrue("Upcoming quarters list must contain milestones", snapshot.upcomingQuarters.isNotEmpty())
        assertTrue("Location summary must contain coordinates", snapshot.locationSummary.contains("6.2088"))
    }

    @Test
    fun testGetUpcomingPhaseMilestones_DefaultCount() {
        val milestones = service.getUpcomingPhaseMilestones(
            latitude = 51.5074, // London
            longitude = -0.1278,
            timestampMillis = 1776000000000L,
            count = 4
        )

        assertEquals("Must return requested 4 upcoming phase milestones", 4, milestones.size)
        val validPhaseNames = setOf("New Moon", "First Quarter", "Full Moon", "Third Quarter")
        for (m in milestones) {
            assertTrue("Phase name must be a recognized major quarter", m.phaseName in validPhaseNames)
            assertTrue("Phase emoji must be non-empty", m.phaseEmoji.isNotBlank())
            assertTrue("Target timestamp must be valid", m.targetTimestampMillis > 0)
            assertTrue("Formatted date must not be empty", m.dateFormatted.isNotBlank())
        }
    }

    @Test
    fun testGetMonthlyLunarForecast_FullMonthDays() {
        val forecast = service.getMonthlyLunarForecast(
            latitude = 40.7128, // New York
            longitude = -74.0060,
            year = 2026,
            monthZeroBased = Calendar.AUGUST // 31 days
        )

        assertEquals("August 2026 must have 31 daily forecasts", 31, forecast.size)
        for (day in forecast) {
            assertTrue("Illumination percentage in 0..100", day.illuminationPercentage in 0.0..100.0)
            assertTrue("Phase name non-empty", day.phaseName.isNotBlank())
        }
    }

    @Test
    fun testGetIlluminationTrajectory_ThirtyDays() {
        val trajectory = service.getIlluminationTrajectory(
            latitude = 21.4225,
            longitude = 39.8262,
            timestampMillis = 1776000000000L,
            daysCount = 30
        )

        assertEquals("Must return exactly 30 trajectory points", 30, trajectory.size)
        for ((index, point) in trajectory.withIndex()) {
            assertEquals(index, point.dayIndex)
            assertTrue("Illumination in 0..100", point.illumination in 0.0..100.0)
            assertTrue("Date label non-empty", point.dateLabel.isNotBlank())
            assertTrue("Hijri label non-empty", point.hijriLabel.isNotBlank())
        }
    }
}
