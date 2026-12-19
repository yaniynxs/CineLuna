package com.example.data.repository

import com.example.data.local.LunarPhaseNoteDao
import com.example.data.model.LunarPhaseNoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Repository abstracting data access for [LunarPhaseNoteEntity].
 * Implements the Repository pattern according to Android Architecture guidelines,
 * providing clean Flow observers and coroutine dispatchers for CRUD and lunar linking operations.
 */
class LunarPhaseNotesRepository(
    private val lunarPhaseNoteDao: LunarPhaseNoteDao
) {
    /** Reactive stream of all notes, ordered by pin status and creation date */
    val allNotes: Flow<List<LunarPhaseNoteEntity>> = lunarPhaseNoteDao.getAllNotes()

    /** Distinct timestamps of all recorded lunar phase notes */
    val recordedLunarTimestamps: Flow<List<Long>> = lunarPhaseNoteDao.getAllRecordedLunarPhaseTimestamps()

    /** Notes linked to special named celestial/lunar events */
    val lunarEventNotes: Flow<List<LunarPhaseNoteEntity>> = lunarPhaseNoteDao.getNotesWithLunarEvents()

    fun getNotesForPhaseTimestamp(timestamp: Long): Flow<List<LunarPhaseNoteEntity>> {
        return lunarPhaseNoteDao.getNotesForLunarPhaseTimestamp(timestamp)
    }

    fun getNotesBetweenTimestamps(startTimestamp: Long, endTimestamp: Long): Flow<List<LunarPhaseNoteEntity>> {
        return lunarPhaseNoteDao.getNotesBetweenLunarTimestamps(startTimestamp, endTimestamp)
    }

    fun getNotesByPhaseName(phaseName: String): Flow<List<LunarPhaseNoteEntity>> {
        return lunarPhaseNoteDao.getNotesByLunarPhaseName(phaseName)
    }

    fun getNotesByTheme(theme: String): Flow<List<LunarPhaseNoteEntity>> {
        return lunarPhaseNoteDao.getNotesByCreativeTheme(theme)
    }

    fun searchNotes(query: String): Flow<List<LunarPhaseNoteEntity>> {
        return lunarPhaseNoteDao.searchNotes(query)
    }

    fun countNotesForPhaseTimestamp(timestamp: Long): Flow<Int> {
        return lunarPhaseNoteDao.countNotesForLunarTimestamp(timestamp)
    }

    fun getNoteById(id: Long): Flow<LunarPhaseNoteEntity?> {
        return lunarPhaseNoteDao.getNoteById(id)
    }

    suspend fun insert(note: LunarPhaseNoteEntity): Long = withContext(Dispatchers.IO) {
        lunarPhaseNoteDao.insert(note)
    }

    suspend fun update(note: LunarPhaseNoteEntity) = withContext(Dispatchers.IO) {
        lunarPhaseNoteDao.update(note)
    }

    suspend fun delete(note: LunarPhaseNoteEntity) = withContext(Dispatchers.IO) {
        lunarPhaseNoteDao.delete(note)
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        lunarPhaseNoteDao.deleteById(id)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        lunarPhaseNoteDao.deleteAll()
    }

    /**
     * Helper to quickly create and persist a creative note associated with a lunar phase.
     */
    suspend fun createCreativeIdeaForLunarPhase(
        title: String,
        content: String,
        lunarPhaseTimestamp: Long,
        lunarPhaseName: String,
        lunarPhaseEmoji: String = "🌕",
        illuminationPercentage: Double = 0.0,
        lunarEventTitle: String? = null,
        creativeTheme: String = "Creative Inspiration",
        tags: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val note = LunarPhaseNoteEntity(
            title = title,
            content = content,
            lunarPhaseTimestamp = lunarPhaseTimestamp,
            lunarPhaseName = lunarPhaseName,
            lunarPhaseEmoji = lunarPhaseEmoji,
            illuminationPercentage = illuminationPercentage,
            lunarEventTitle = lunarEventTitle,
            creativeTheme = creativeTheme,
            tags = tags
        )
        lunarPhaseNoteDao.insert(note)
    }
}
