package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.LunarPhaseNoteEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for [LunarPhaseNoteEntity].
 * Provides reactive Room queries (Flow) and suspend functions to manage user notes
 * linked to specific lunar phase timestamps and astronomical events.
 */
@Dao
interface LunarPhaseNoteDao {

    /**
     * Observes all notes ordered by pinned status and creation date.
     */
    @Query("SELECT * FROM lunar_phase_notes ORDER BY isPinned DESC, createdAt DESC")
    fun getAllNotes(): Flow<List<LunarPhaseNoteEntity>>

    /**
     * Observes a specific note by its primary key ID.
     */
    @Query("SELECT * FROM lunar_phase_notes WHERE id = :id")
    fun getNoteById(id: Long): Flow<LunarPhaseNoteEntity?>

    /**
     * Synchronously fetches a specific note by ID for background operations.
     */
    @Query("SELECT * FROM lunar_phase_notes WHERE id = :id")
    suspend fun getNoteByIdSync(id: Long): LunarPhaseNoteEntity?

    /**
     * Observes all notes linked to an exact lunar phase timestamp.
     */
    @Query("SELECT * FROM lunar_phase_notes WHERE lunarPhaseTimestamp = :timestamp ORDER BY isPinned DESC, createdAt DESC")
    fun getNotesForLunarPhaseTimestamp(timestamp: Long): Flow<List<LunarPhaseNoteEntity>>

    /**
     * Observes all notes associated with lunar phases falling within an epoch timestamp window
     * (e.g. within a specific lunation cycle, week, or month).
     */
    @Query("SELECT * FROM lunar_phase_notes WHERE lunarPhaseTimestamp BETWEEN :startTimestamp AND :endTimestamp ORDER BY lunarPhaseTimestamp ASC, isPinned DESC")
    fun getNotesBetweenLunarTimestamps(startTimestamp: Long, endTimestamp: Long): Flow<List<LunarPhaseNoteEntity>>

    /**
     * Observes all notes linked to a specific named lunar phase
     * (e.g. "Full Moon", "New Moon", "Waxing Crescent").
     */
    @Query("SELECT * FROM lunar_phase_notes WHERE lunarPhaseName = :phaseName ORDER BY isPinned DESC, createdAt DESC")
    fun getNotesByLunarPhaseName(phaseName: String): Flow<List<LunarPhaseNoteEntity>>

    /**
     * Observes all notes linked to named celestial events (e.g., "Supermoon", "Eclipse").
     */
    @Query("SELECT * FROM lunar_phase_notes WHERE lunarEventTitle IS NOT NULL AND lunarEventTitle != '' ORDER BY lunarPhaseTimestamp ASC")
    fun getNotesWithLunarEvents(): Flow<List<LunarPhaseNoteEntity>>

    /**
     * Observes all notes filtered by creative inspiration theme.
     */
    @Query("SELECT * FROM lunar_phase_notes WHERE creativeTheme = :theme ORDER BY isPinned DESC, createdAt DESC")
    fun getNotesByCreativeTheme(theme: String): Flow<List<LunarPhaseNoteEntity>>

    /**
     * Performs a full-text search across titles, contents, themes, phase names, and tags.
     */
    @Query("SELECT * FROM lunar_phase_notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR creativeTheme LIKE '%' || :query || '%' OR lunarPhaseName LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY isPinned DESC, createdAt DESC")
    fun searchNotes(query: String): Flow<List<LunarPhaseNoteEntity>>

    /**
     * Returns the count of notes associated with a particular lunar timestamp.
     */
    @Query("SELECT COUNT(*) FROM lunar_phase_notes WHERE lunarPhaseTimestamp = :timestamp")
    fun countNotesForLunarTimestamp(timestamp: Long): Flow<Int>

    /**
     * Retrieves all distinct lunar phase timestamps that have associated user notes,
     * allowing calendars and lunar trackers to highlight dates with creative entries.
     */
    @Query("SELECT DISTINCT lunarPhaseTimestamp FROM lunar_phase_notes ORDER BY lunarPhaseTimestamp ASC")
    fun getAllRecordedLunarPhaseTimestamps(): Flow<List<Long>>

    /**
     * Total count of all recorded lunar phase notes.
     */
    @Query("SELECT COUNT(*) FROM lunar_phase_notes")
    suspend fun getNoteCount(): Int

    /**
     * Inserts a single note into the database. Replaces on conflict.
     * @return The row ID of the newly inserted note.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: LunarPhaseNoteEntity): Long

    /**
     * Inserts a batch of notes into the database.
     * @return The list of generated row IDs.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<LunarPhaseNoteEntity>): List<Long>

    /**
     * Updates an existing note.
     */
    @Update
    suspend fun update(note: LunarPhaseNoteEntity)

    /**
     * Deletes a specific note entity.
     */
    @Delete
    suspend fun delete(note: LunarPhaseNoteEntity)

    /**
     * Deletes a note by its primary key ID.
     */
    @Query("DELETE FROM lunar_phase_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    /**
     * Deletes all notes linked to a specific lunar phase timestamp.
     */
    @Query("DELETE FROM lunar_phase_notes WHERE lunarPhaseTimestamp = :timestamp")
    suspend fun deleteNotesByLunarPhaseTimestamp(timestamp: Long)

    /**
     * Deletes all lunar phase notes.
     */
    @Query("DELETE FROM lunar_phase_notes")
    suspend fun deleteAll()
}
