package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing a complete synodic lunar cycle (lunation) calculated and stored
 * offline for a specific geographic location, including major moon phase milestone dates
 * and first-crescent visibility predictions (Yallop & Odeh criteria).
 */
@Entity(
    tableName = "lunar_cycles",
    indices = [
        Index(value = ["newMoonDateMillis"]),
        Index(value = ["fullMoonDateMillis"]),
        Index(value = ["visibilityCode"]),
        Index(value = ["isSavedFavorite"])
    ]
)
data class LunarCycleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** Astronomical Brown Lunation Number (BLN) or sequential cycle index */
    val cycleNumber: Int,

    /** Human-readable title, e.g. "Lunation #1285 • Jumada al-Akhirah 1448 AH" */
    val cycleTitle: String,

    /** Primary Hijri month corresponding to this lunar cycle */
    val hijriMonthName: String,

    /** Hijri year corresponding to this lunar cycle */
    val hijriYear: Int,

    /** Observer latitude in decimal degrees */
    val latitude: Double,

    /** Observer longitude in decimal degrees */
    val longitude: Double,

    /** Observer elevation above sea level in meters */
    val altitudeMeters: Double = 0.0,

    /** Descriptive observer location label */
    val locationName: String = "Observer Site",

    // --- Major Moon Phase Dates ---

    /** Exact epoch timestamp (millis) of astronomical Conjunction / New Moon */
    val newMoonDateMillis: Long,
    val newMoonDateFormatted: String,

    /** Exact epoch timestamp (millis) of First Quarter (90° elongation) */
    val firstQuarterDateMillis: Long,
    val firstQuarterDateFormatted: String,

    /** Exact epoch timestamp (millis) of Full Moon (180° elongation) */
    val fullMoonDateMillis: Long,
    val fullMoonDateFormatted: String,

    /** Exact epoch timestamp (millis) of Third/Last Quarter (270° elongation) */
    val thirdQuarterDateMillis: Long,
    val thirdQuarterDateFormatted: String,

    /** Calculated synodic cycle duration in days (~29.53 days) */
    val cycleDurationDays: Double = 29.530589,

    // --- Crescent Visibility Predictions ---

    /** Epoch timestamp (millis) of the predicted first visible crescent evening */
    val predictedCrescentDateMillis: Long,
    val predictedCrescentDateFormatted: String,

    /** Predicted Hijri date string on the evening of first crescent visibility */
    val predictedHijriStartStr: String,

    /** Yallop classification code ("A", "B", "C", "D", "E", "F") */
    val visibilityCode: String,

    /** Human-readable crescent visibility assessment */
    val visibilityDescription: String,

    /** Yallop q-criterion metric at predicted sunset */
    val yallopQValue: Double,

    /** Odeh V-criterion metric at predicted sunset */
    val odehVValue: Double,

    /** Moon illumination percentage at predicted sunset (0.0 - 100.0%) */
    val illuminationAtSunsetPercent: Double,

    /** Topocentric Moon altitude at predicted sunset in degrees */
    val moonAltitudeAtSunsetDeg: Double,

    /** Topocentric Moon azimuth at predicted sunset in degrees */
    val moonAzimuthAtSunsetDeg: Double,

    /** Sun-Moon elongation at predicted sunset in degrees */
    val elongationDeg: Double,

    /** Moon age in hours since conjunction at predicted sunset */
    val moonAgeAtSunsetHours: Double,

    /** Sunset-to-moonset lag time (Mukts) in minutes */
    val lagTimeMinutes: Int,

    /** Whether the predicted crescent is visible to the unaided naked eye (Class A/B) */
    val isNakedEyeVisible: Boolean,

    /** Whether optical aid (binoculars/telescope) is required (Class C/D) */
    val isOpticalAidRequired: Boolean,

    /** True if the Full Moon in this cycle occurs near perigee (<= 360,000 km) */
    val isSupermoonCycle: Boolean = false,

    /** True if the Full Moon in this cycle occurs near apogee (>= 405,000 km) */
    val isMicroMoonCycle: Boolean = false,

    /** Earth-Moon distance at Full Moon in kilometers */
    val peakFullMoonDistanceKm: Double = 384400.0,

    /** Whether the user bookmarked/starred this cycle */
    val isSavedFavorite: Boolean = false,

    /** User notes for planning observations during this lunar cycle */
    val notes: String = "",

    /** Epoch timestamp (millis) when this cycle record was computed and cached */
    val calculatedAtMillis: Long = System.currentTimeMillis()
)
