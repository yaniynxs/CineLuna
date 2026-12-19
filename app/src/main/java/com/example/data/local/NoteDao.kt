package com.example.data.local

import androidx.room.*
import com.example.data.model.NoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, timestamp DESC")
    fun getAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun getNoteById(id: Long): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE category = :category ORDER BY isPinned DESC, timestamp DESC")
    fun getNotesByCategory(category: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY isPinned DESC, timestamp DESC")
    fun searchNotes(query: String): Flow<List<NoteEntity>>

    // --- Lunar Phase Timestamp Queries ---
    @Query("SELECT * FROM notes WHERE lunarPhaseTimestamp = :lunarPhaseTimestamp ORDER BY isPinned DESC, timestamp DESC")
    fun getNotesByLunarPhaseTimestamp(lunarPhaseTimestamp: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE lunarPhaseTimestamp BETWEEN :startTimestamp AND :endTimestamp ORDER BY lunarPhaseTimestamp ASC, isPinned DESC")
    fun getNotesInLunarWindow(startTimestamp: Long, endTimestamp: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE lunarPhaseName = :phaseName ORDER BY isPinned DESC, timestamp DESC")
    fun getNotesByLunarPhase(phaseName: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE lunarEventTitle IS NOT NULL AND lunarEventTitle != '' ORDER BY lunarPhaseTimestamp ASC")
    fun getNotesWithLunarEvents(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isPinned = 1 ORDER BY timestamp DESC")
    fun getPinnedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE timestamp BETWEEN :startMillis AND :endMillis ORDER BY isPinned DESC, timestamp DESC")
    fun getNotesInDateRange(startMillis: Long, endMillis: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteByIdDirect(id: Long): NoteEntity?

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun getNoteCount(): Int

    @Query("SELECT COUNT(*) FROM notes")
    fun getNoteCountFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<NoteEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<NoteEntity>): List<Long>

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Query("UPDATE notes SET isPinned = :isPinned WHERE id = :id")
    suspend fun updateNotePinStatus(id: Long, isPinned: Boolean)

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()
}
