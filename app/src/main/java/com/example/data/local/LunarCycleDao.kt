package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.LunarCycleEntity
import com.example.data.model.LunarCycleWithEvents
import com.example.data.model.LunarPhaseEventEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for storing, querying, and managing calculated lunar cycles,
 * phase milestone dates, and daily crescent visibility predictions offline in Room.
 */
@Dao
interface LunarCycleDao {

    @Query("SELECT * FROM lunar_cycles ORDER BY newMoonDateMillis ASC")
    fun getAllCycles(): Flow<List<LunarCycleEntity>>

    @Transaction
    @Query("SELECT * FROM lunar_cycles ORDER BY newMoonDateMillis ASC")
    fun getAllCyclesWithEvents(): Flow<List<LunarCycleWithEvents>>

    @Transaction
    @Query("SELECT * FROM lunar_cycles WHERE id = :cycleId")
    fun getCycleWithEventsById(cycleId: Long): Flow<LunarCycleWithEvents?>

    @Query("SELECT * FROM lunar_cycles WHERE id = :cycleId")
    suspend fun getCycleByIdSync(cycleId: Long): LunarCycleEntity?

    @Transaction
    @Query("SELECT * FROM lunar_cycles ORDER BY newMoonDateMillis DESC LIMIT 1")
    fun getLatestCycleWithEvents(): Flow<LunarCycleWithEvents?>

    @Transaction
    @Query(
        "SELECT * FROM lunar_cycles WHERE newMoonDateMillis <= :timestampMillis " +
            "ORDER BY newMoonDateMillis DESC LIMIT 1"
    )
    fun getCycleContainingTimestamp(timestampMillis: Long): Flow<LunarCycleWithEvents?>

    @Query(
        "SELECT * FROM lunar_phase_events " +
            "WHERE eventDateMillis BETWEEN :startMillis AND :endMillis " +
            "ORDER BY ABS(eventDateMillis - :targetMillis) ASC LIMIT 1"
    )
    fun getPhaseEventInRange(
        startMillis: Long,
        endMillis: Long,
        targetMillis: Long
    ): Flow<LunarPhaseEventEntity?>

    @Query(
        "SELECT * FROM lunar_cycles WHERE cycleNumber = :cycleNumber " +
            "AND ABS(latitude - :latitude) < 0.05 AND ABS(longitude - :longitude) < 0.05 LIMIT 1"
    )
    suspend fun findCycleByNumberAndLocation(
        cycleNumber: Int,
        latitude: Double,
        longitude: Double
    ): LunarCycleEntity?

    @Query("SELECT * FROM lunar_cycles WHERE isSavedFavorite = 1 ORDER BY newMoonDateMillis ASC")
    fun getFavoriteCycles(): Flow<List<LunarCycleEntity>>

    @Query("SELECT * FROM lunar_cycles WHERE isNakedEyeVisible = 1 ORDER BY newMoonDateMillis ASC")
    fun getNakedEyeVisibleCycles(): Flow<List<LunarCycleEntity>>

    @Query(
        "SELECT * FROM lunar_cycles " +
            "WHERE ABS(latitude - :latitude) <= :toleranceDeg AND ABS(longitude - :longitude) <= :toleranceDeg " +
            "ORDER BY newMoonDateMillis ASC"
    )
    fun getCyclesForLocation(
        latitude: Double,
        longitude: Double,
        toleranceDeg: Double = 0.1
    ): Flow<List<LunarCycleEntity>>

    @Query(
        "SELECT * FROM lunar_cycles " +
            "WHERE cycleTitle LIKE '%' || :query || '%' " +
            "OR hijriMonthName LIKE '%' || :query || '%' " +
            "OR locationName LIKE '%' || :query || '%' " +
            "OR visibilityDescription LIKE '%' || :query || '%' " +
            "OR notes LIKE '%' || :query || '%' " +
            "ORDER BY newMoonDateMillis ASC"
    )
    fun searchCycles(query: String): Flow<List<LunarCycleEntity>>

    @Query("SELECT * FROM lunar_phase_events WHERE cycleId = :cycleId ORDER BY dayIndexInCycle ASC")
    fun getEventsForCycle(cycleId: Long): Flow<List<LunarPhaseEventEntity>>

    @Query("SELECT * FROM lunar_phase_events WHERE cycleId = :cycleId AND isMajorMilestone = 1 ORDER BY dayIndexInCycle ASC")
    fun getMajorPhaseEventsForCycle(cycleId: Long): Flow<List<LunarPhaseEventEntity>>

    @Query("SELECT * FROM lunar_phase_events WHERE visibilityCode IN (:codes) ORDER BY eventDateMillis ASC")
    fun getEventsByVisibilityCodes(codes: List<String>): Flow<List<LunarPhaseEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycle(cycle: LunarCycleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhaseEvents(events: List<LunarPhaseEventEntity>): List<Long>

    @Query("DELETE FROM lunar_phase_events WHERE cycleId = :cycleId")
    suspend fun deleteEventsForCycle(cycleId: Long)

    @Transaction
    suspend fun insertCycleWithEvents(
        cycle: LunarCycleEntity,
        events: List<LunarPhaseEventEntity>
    ): Long {
        val insertedCycleId = insertCycle(cycle)
        deleteEventsForCycle(insertedCycleId)
        val linkedEvents = events.map { it.copy(cycleId = insertedCycleId) }
        insertPhaseEvents(linkedEvents)
        return insertedCycleId
    }

    @Update
    suspend fun updateCycle(cycle: LunarCycleEntity)

    @Query("UPDATE lunar_cycles SET isSavedFavorite = :isFavorite WHERE id = :cycleId")
    suspend fun updateFavoriteStatus(cycleId: Long, isFavorite: Boolean)

    @Query("UPDATE lunar_cycles SET notes = :notes WHERE id = :cycleId")
    suspend fun updateCycleNotes(cycleId: Long, notes: String)

    @Delete
    suspend fun deleteCycle(cycle: LunarCycleEntity)

    @Query("DELETE FROM lunar_cycles WHERE id = :cycleId")
    suspend fun deleteCycleById(cycleId: Long)

    @Query("DELETE FROM lunar_cycles")
    suspend fun deleteAllCycles()

    @Query("SELECT COUNT(*) FROM lunar_cycles")
    suspend fun getCyclesCount(): Int
}
