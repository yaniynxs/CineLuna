package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sighting_logs")
data class SightingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateString: String,
    val hijriMonth: String,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,
    val azimuth: Double,
    val elongation: Double,
    val sighted: Boolean,
    val isCloudy: Boolean,
    val notes: String,
    val timestamp: Long = System.currentTimeMillis()
)
