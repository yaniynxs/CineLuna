package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing an individual daily moon phase snapshot & sunset visibility
 * prediction belonging to a parent [LunarCycleEntity].
 */
@Entity(
    tableName = "lunar_phase_events",
    foreignKeys = [
        ForeignKey(
            entity = LunarCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["cycleId"]),
        Index(value = ["eventDateMillis"]),
        Index(value = ["phaseName"]),
        Index(value = ["visibilityCode"])
    ]
)
data class LunarPhaseEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** Foreign key reference to parent [LunarCycleEntity.id] */
    val cycleId: Long,

    /** Day index within the synodic cycle (0 = Conjunction Day .. 29) */
    val dayIndexInCycle: Int,

    /** Epoch timestamp (millis) for this date's sunset/evening observation window */
    val eventDateMillis: Long,

    /** Formatted Gregorian date string (e.g. "Nov 15, 2026") */
    val dateFormatted: String,

    /** Formatted Hijri date string (e.g. "5 Jumada al-Akhirah 1448 AH") */
    val hijriDateStr: String,

    /** Moon phase name (e.g. "New Moon", "Waxing Crescent", "First Quarter", "Full Moon") */
    val phaseName: String,

    /** Moon phase emoji */
    val phaseEmoji: String,

    /** True if this day coincides with a major quarter milestone or first visible crescent */
    val isMajorMilestone: Boolean = false,

    /** Disk illumination percentage (0.0 - 100.0%) */
    val illuminationPercent: Double,

    /** Moon age in fractional days since New Moon */
    val moonAgeDays: Double,

    /** Phase angle / elongation in degrees (0° - 360°) */
    val phaseAngleDegrees: Double,

    /** Topocentric Earth-Moon distance in kilometers */
    val distanceKm: Double,

    /** Ecliptic zodiac sign constellation */
    val zodiacSign: String,

    /** Topocentric altitude at sunset in degrees */
    val sunsetAltitudeDeg: Double,

    /** Topocentric azimuth at sunset in degrees */
    val sunsetAzimuthDeg: Double,

    /** Sun-Moon elongation in degrees */
    val elongationDeg: Double,

    /** Lag time between sunset and moonset in minutes */
    val lagTimeMinutes: Int,

    /** Yallop visibility classification code ("A".."F") */
    val visibilityCode: String,

    /** Human-readable visibility prediction summary */
    val visibilityPrediction: String,

    /** True if visible to the naked eye (Class A or B) */
    val isNakedEyeVisible: Boolean,

    /** Local moonrise time string */
    val moonriseTime: String,

    /** Local moonset time string */
    val moonsetTime: String
)
