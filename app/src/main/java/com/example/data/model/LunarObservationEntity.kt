package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Entity representing a physical or telescopic lunar observation record.
 * Stored locally in SQLite to guarantee complete offline functionality.
 */
@Entity(tableName = "lunar_observations")
data class LunarObservationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dateString: String,
    val hijriDate: String,
    val illuminationPercentage: Double,
    val moonPhaseName: String,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0,
    val azimuthDegrees: Double = 0.0,
    val elevationDegrees: Double = 0.0,
    val elongationDegrees: Double = 0.0,
    val isSighted: Boolean = true,
    val opticalAid: String = "Naked Eye",
    val skyCondition: String = "Clear Sky",
    val notes: String = "",
    val observerName: String = "Field Observer",
    val timestamp: Long = System.currentTimeMillis()
)
