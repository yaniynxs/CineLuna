package com.example.data.repository

import com.example.data.local.NoteDao
import com.example.data.model.NoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Dedicated Repository for managing offline-first Room persistence for Notes.
 * Abstracts DAO interactions and dispatches database operations on Dispatchers.IO.
 */
class NoteRepository(
    private val noteDao: NoteDao
) {
    val allNotes: Flow<List<NoteEntity>> = noteDao.getAllNotes()
    val pinnedNotes: Flow<List<NoteEntity>> = noteDao.getPinnedNotes()

    fun getNoteById(id: Long): Flow<NoteEntity?> = noteDao.getNoteById(id)

    suspend fun getNoteByIdDirect(id: Long): NoteEntity? = withContext(Dispatchers.IO) {
        noteDao.getNoteByIdDirect(id)
    }

    fun getNotesByCategory(category: String): Flow<List<NoteEntity>> = noteDao.getNotesByCategory(category)

    fun searchNotes(query: String): Flow<List<NoteEntity>> = noteDao.searchNotes(query)

    suspend fun insert(note: NoteEntity): Long = withContext(Dispatchers.IO) {
        noteDao.insert(note)
    }

    suspend fun insertNotes(notes: List<NoteEntity>): List<Long> = withContext(Dispatchers.IO) {
        noteDao.insertNotes(notes)
    }

    suspend fun insertAll(notes: List<NoteEntity>): List<Long> = withContext(Dispatchers.IO) {
        noteDao.insertAll(notes)
    }

    suspend fun update(note: NoteEntity) = withContext(Dispatchers.IO) {
        noteDao.update(note)
    }

    suspend fun delete(note: NoteEntity) = withContext(Dispatchers.IO) {
        noteDao.delete(note)
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        noteDao.deleteNoteById(id)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        noteDao.deleteAllNotes()
    }

    suspend fun togglePin(id: Long, isPinned: Boolean) = withContext(Dispatchers.IO) {
        noteDao.updateNotePinStatus(id, isPinned)
    }

    suspend fun getCount(): Int = withContext(Dispatchers.IO) {
        noteDao.getNoteCount()
    }
}

/**
 * Typealiases for flexible naming matching 'Notes' entity.
 */
typealias NotesRepository = NoteRepository
