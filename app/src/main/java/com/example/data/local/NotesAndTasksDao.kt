package com.example.data.local

import androidx.room.*
import com.example.data.model.NoteEntity
import com.example.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow

/**
 * Unified Room DAO to manage offline storage for notes and task items.
 * Provides reactive Flow streams for UI observation and suspend functions for CRUD operations.
 */
@Dao
interface NotesAndTasksDao {

    // ==========================================
    // --- NOTES OFFLINE STORAGE OPERATIONS ---
    // ==========================================

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, timestamp DESC")
    fun getAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun getNoteById(id: Long): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteByIdDirect(id: Long): NoteEntity?

    @Query("SELECT * FROM notes WHERE category = :category ORDER BY isPinned DESC, timestamp DESC")
    fun getNotesByCategory(category: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isPinned = 1 ORDER BY timestamp DESC")
    fun getPinnedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY isPinned DESC, timestamp DESC")
    fun searchNotes(query: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE lunarPhaseTimestamp = :lunarPhaseTimestamp ORDER BY isPinned DESC, timestamp DESC")
    fun getNotesByLunarPhaseTimestamp(lunarPhaseTimestamp: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE timestamp BETWEEN :startMillis AND :endMillis ORDER BY isPinned DESC, timestamp DESC")
    fun getNotesInDateRange(startMillis: Long, endMillis: Long): Flow<List<NoteEntity>>

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun getNoteCount(): Int

    @Query("SELECT COUNT(*) FROM notes")
    fun getNoteCountFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<NoteEntity>): List<Long>

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Query("UPDATE notes SET isPinned = :isPinned WHERE id = :id")
    suspend fun updateNotePinStatus(id: Long, isPinned: Boolean)

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()

    // ==========================================
    // --- TASKS OFFLINE STORAGE OPERATIONS ---
    // ==========================================

    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, orderIndex ASC, priority DESC, timestamp DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun getTaskById(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskByIdDirect(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 ORDER BY orderIndex ASC, priority DESC, timestamp DESC")
    fun getPendingTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isCompleted = 1 ORDER BY completedAt DESC, timestamp DESC")
    fun getCompletedTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE priority = :priority ORDER BY isCompleted ASC, timestamp DESC")
    fun getTasksByPriority(priority: Int): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE priorityLevel = :priorityLevel ORDER BY isCompleted ASC, timestamp DESC")
    fun getTasksByPriorityLevel(priorityLevel: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE category = :category ORDER BY isCompleted ASC, priority DESC, timestamp DESC")
    fun getTasksByCategory(category: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY isCompleted ASC, timestamp DESC")
    fun searchTasks(query: String): Flow<List<TaskEntity>>

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun getTaskCount(): Int

    @Query("SELECT COUNT(*) FROM tasks WHERE isCompleted = 0")
    fun getPendingTaskCountFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>): List<Long>

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Update
    suspend fun updateTasks(tasks: List<TaskEntity>)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("UPDATE tasks SET isCompleted = :isCompleted, completedAt = :completedAt WHERE id = :id")
    suspend fun updateTaskCompletionStatus(id: Long, isCompleted: Boolean, completedAt: Long? = null)

    @Query("UPDATE tasks SET orderIndex = :newOrderIndex WHERE id = :id")
    suspend fun updateTaskOrder(id: Long, newOrderIndex: Int)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("DELETE FROM tasks WHERE isCompleted = 1")
    suspend fun deleteCompletedTasks()

    // ==========================================
    // --- UNIFIED OFFLINE TRANSACTION OPS ---
    // ==========================================

    @Transaction
    suspend fun clearAllOfflineData() {
        deleteAllNotes()
        deleteAllTasks()
    }
}
