package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppDatabase
import com.example.data.local.LunarPhaseNoteDao
import com.example.data.local.NoteDao
import com.example.data.local.TaskDao
import com.example.data.model.LunarPhaseNoteEntity
import com.example.data.model.NoteEntity
import com.example.data.model.TaskEntity

/**
 * Main ViewModel for Notes and Tasks screen and management dialogs,
 * extending [BaseNotesAndTasksViewModel] which provides state management
 * and Gemini API facilitation for creative ideas and planning linked to lunar events.
 */
class NotesAndTasksViewModel(
    noteDao: NoteDao,
    taskDao: TaskDao,
    lunarPhaseNoteDao: LunarPhaseNoteDao? = null
) : BaseNotesAndTasksViewModel(noteDao, taskDao, lunarPhaseNoteDao) {

    init {
        launchIO {
            // Pre-seed practical lunar observation checklist tasks if empty
            val count = taskDao.getTaskCount()
            if (count == 0) {
                taskDao.insertTask(
                    TaskEntity(
                        title = "Calibrate compass & device leveling",
                        description = "Align true north and verify gyroscope pitch accuracy before dusk",
                        priority = 2,
                        priorityLevel = "High",
                        isCompleted = false
                    )
                )
                taskDao.insertTask(
                    TaskEntity(
                        title = "Verify moon lag time & sunset azimuth",
                        description = "Confirm the time interval between sunset and moonset from ephemeris",
                        priority = 1,
                        priorityLevel = "Medium",
                        isCompleted = false
                    )
                )
                taskDao.insertTask(
                    TaskEntity(
                        title = "Inspect western horizon clear line",
                        description = "Monitor cloud coverage percentage 15 minutes prior to local sunset",
                        priority = 1,
                        priorityLevel = "Medium",
                        isCompleted = false
                    )
                )
                taskDao.insertTask(
                    TaskEntity(
                        title = "Review Odeh & Yallop visibility criteria",
                        description = "Check topocentric crescent width and q-value prediction for tonight",
                        priority = 0,
                        priorityLevel = "Low",
                        isCompleted = true
                    )
                )
            }

            // Pre-seed an inspiring creative lunar note if lunar phase notes are empty
            if (lunarPhaseNoteDao != null && lunarPhaseNoteDao.getNoteCount() == 0) {
                val sampleEventTimestamp = System.currentTimeMillis() + 86400000L * 2 // +2 days
                val seedNote = LunarPhaseNoteEntity(
                    title = "Waxing Crescent Astrophotography & Nocturnal Reverie",
                    content = "Plan exposure sequence at 400mm f/5.6. Capture earthshine luminescence against twilight glow right along the 7% illuminated silver crescent.",
                    lunarPhaseTimestamp = sampleEventTimestamp,
                    lunarPhaseName = "Waxing Crescent",
                    lunarPhaseEmoji = "🌒",
                    illuminationPercentage = 7.4,
                    lunarEventTitle = "Young Crescent Earthshine Window",
                    creativeTheme = "Astrophotography & Reflection",
                    tags = "Earthshine, Crescent, Astrophotography, CineLuna",
                    isPinned = true
                )
                lunarPhaseNoteDao.insert(seedNote)

                noteDao.insertNote(
                    NoteEntity(
                        title = seedNote.title,
                        content = seedNote.content,
                        category = "Astrophotography",
                        isPinned = true,
                        lunarPhaseTimestamp = seedNote.lunarPhaseTimestamp,
                        lunarPhaseName = seedNote.lunarPhaseName,
                        lunarPhaseEmoji = seedNote.lunarPhaseEmoji,
                        lunarIllumination = seedNote.illuminationPercentage,
                        lunarEventTitle = seedNote.lunarEventTitle,
                        creativeIdeaTheme = seedNote.creativeTheme
                    )
                )
            }
        }
    }

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NotesAndTasksViewModel::class.java)) {
                val db = AppDatabase.getDatabase(app)
                @Suppress("UNCHECKED_CAST")
                return NotesAndTasksViewModel(db.noteDao(), db.taskDao(), db.lunarPhaseNoteDao()) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
