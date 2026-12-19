package com.example.data.local

import androidx.room.*
import com.example.data.model.LunarObservationEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for local storage of lunar observations and field logs.
 * Operates completely offline with reactive Kotlin Flow streams.
 */
@Dao
interface LunarObservationDao {

    @Query("SELECT * FROM lunar_observations ORDER BY timestamp DESC")
    fun getAllObservations(): Flow<List<LunarObservationEntity>>

    @Query("SELECT * FROM lunar_observations WHERE id = :id")
    fun getObservationById(id: Long): Flow<LunarObservationEntity?>

    @Query("SELECT * FROM lunar_observations WHERE isSighted = :sighted ORDER BY timestamp DESC")
    fun getObservationsBySighted(sighted: Boolean): Flow<List<LunarObservationEntity>>

    @Query("SELECT * FROM lunar_observations WHERE notes LIKE '%' || :query || '%' OR moonPhaseName LIKE '%' || :query || '%' OR dateString LIKE '%' || :query || '%' OR hijriDate LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchObservations(query: String): Flow<List<LunarObservationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertObservation(observation: LunarObservationEntity): Long

    @Update
    suspend fun updateObservation(observation: LunarObservationEntity)

    @Delete
    suspend fun deleteObservation(observation: LunarObservationEntity)

    @Query("DELETE FROM lunar_observations WHERE id = :id")
    suspend fun deleteObservationById(id: Long)

    @Query("DELETE FROM lunar_observations")
    suspend fun deleteAllObservations()
}
