package com.example.data.repository

import com.example.data.local.NotesAndTasksDao
import com.example.data.model.NoteEntity
import com.example.data.model.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Repository layer abstracting offline Room storage for Notes and Task Items.
 * Adheres strictly to modern Android architecture principles:
 * - Exposes reactive Flow streams for UI observation
 * - Dispatches all mutation queries on Dispatchers.IO
 */
class NotesAndTasksRepository(
    private val dao: NotesAndTasksDao
) {
    // --- Reactive Data Streams ---
    val allNotes: Flow<List<NoteEntity>> = dao.getAllNotes()
    val allTasks: Flow<List<TaskEntity>> = dao.getAllTasks()
    val pendingTasks: Flow<List<TaskEntity>> = dao.getPendingTasks()
    val completedTasks: Flow<List<TaskEntity>> = dao.getCompletedTasks()
    val pinnedNotes: Flow<List<NoteEntity>> = dao.getPinnedNotes()
    val pendingTaskCount: Flow<Int> = dao.getPendingTaskCountFlow()

    // --- Note Query Operations ---
    fun getNoteById(id: Long): Flow<NoteEntity?> = dao.getNoteById(id)

    fun getNotesByCategory(category: String): Flow<List<NoteEntity>> = dao.getNotesByCategory(category)

    fun searchNotes(query: String): Flow<List<NoteEntity>> = dao.searchNotes(query)

    fun getNotesByLunarPhase(timestamp: Long): Flow<List<NoteEntity>> = dao.getNotesByLunarPhaseTimestamp(timestamp)

    suspend fun getNoteCount(): Int = withContext(Dispatchers.IO) {
        dao.getNoteCount()
    }

    // --- Note Mutation Operations ---
    suspend fun addNote(note: NoteEntity): Long = withContext(Dispatchers.IO) {
        dao.insertNote(note)
    }

    suspend fun addNotes(notes: List<NoteEntity>): List<Long> = withContext(Dispatchers.IO) {
        dao.insertNotes(notes)
    }

    suspend fun updateNote(note: NoteEntity) = withContext(Dispatchers.IO) {
        dao.updateNote(note)
    }

    suspend fun deleteNote(note: NoteEntity) = withContext(Dispatchers.IO) {
        dao.deleteNote(note)
    }

    suspend fun deleteNoteById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteNoteById(id)
    }

    suspend fun toggleNotePin(id: Long, isPinned: Boolean) = withContext(Dispatchers.IO) {
        dao.updateNotePinStatus(id, isPinned)
    }

    suspend fun deleteAllNotes() = withContext(Dispatchers.IO) {
        dao.deleteAllNotes()
    }

    // --- Task Query Operations ---
    fun getTaskById(id: Long): Flow<TaskEntity?> = dao.getTaskById(id)

    fun getTasksByPriority(priority: Int): Flow<List<TaskEntity>> = dao.getTasksByPriority(priority)
    fun getTasksByPriorityLevel(priorityLevel: String): Flow<List<TaskEntity>> = dao.getTasksByPriorityLevel(priorityLevel)

    fun getTasksByCategory(category: String): Flow<List<TaskEntity>> = dao.getTasksByCategory(category)

    fun searchTasks(query: String): Flow<List<TaskEntity>> = dao.searchTasks(query)

    suspend fun getTaskCount(): Int = withContext(Dispatchers.IO) {
        dao.getTaskCount()
    }

    // --- Task Mutation Operations ---
    suspend fun addTask(task: TaskEntity): Long = withContext(Dispatchers.IO) {
        dao.insertTask(task)
    }

    suspend fun addTasks(tasks: List<TaskEntity>): List<Long> = withContext(Dispatchers.IO) {
        dao.insertTasks(tasks)
    }

    suspend fun updateTask(task: TaskEntity) = withContext(Dispatchers.IO) {
        dao.updateTask(task)
    }

    suspend fun updateTasks(tasks: List<TaskEntity>) = withContext(Dispatchers.IO) {
        dao.updateTasks(tasks)
    }

    suspend fun deleteTask(task: TaskEntity) = withContext(Dispatchers.IO) {
        dao.deleteTask(task)
    }

    suspend fun deleteTaskById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteTaskById(id)
    }

    suspend fun toggleTaskCompleted(id: Long, isCompleted: Boolean) = withContext(Dispatchers.IO) {
        val completedAt = if (isCompleted) System.currentTimeMillis() else null
        dao.updateTaskCompletionStatus(id, isCompleted, completedAt)
    }

    suspend fun updateTaskOrder(id: Long, orderIndex: Int) = withContext(Dispatchers.IO) {
        dao.updateTaskOrder(id, orderIndex)
    }

    suspend fun deleteAllTasks() = withContext(Dispatchers.IO) {
        dao.deleteAllTasks()
    }

    suspend fun deleteCompletedTasks() = withContext(Dispatchers.IO) {
        dao.deleteCompletedTasks()
    }

    // --- Unified Offline Storage Management ---
    suspend fun clearAllOfflineData() = withContext(Dispatchers.IO) {
        dao.clearAllOfflineData()
    }
}
