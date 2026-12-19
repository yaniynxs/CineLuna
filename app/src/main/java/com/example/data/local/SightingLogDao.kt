package com.example.data.local

import androidx.room.*
import com.example.data.model.SightingLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SightingLogDao {
    @Query("SELECT * FROM sighting_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<SightingLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SightingLogEntity)

    @Delete
    suspend fun deleteLog(log: SightingLogEntity)

    @Query("DELETE FROM sighting_logs")
    suspend fun deleteAllLogs()
}
