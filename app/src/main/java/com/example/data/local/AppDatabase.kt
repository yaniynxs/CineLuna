package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ChatMessageEntity
import com.example.data.model.LunarCycleEntity
import com.example.data.model.LunarObservationEntity
import com.example.data.model.LunarPhaseEventEntity
import com.example.data.model.LunarPhaseNoteEntity
import com.example.data.model.NoteEntity
import com.example.data.model.SightingLogEntity
import com.example.data.model.TaskEntity

@Database(
    entities = [
        LunarObservationEntity::class,
        SightingLogEntity::class,
        ChatMessageEntity::class,
        NoteEntity::class,
        TaskEntity::class,
        LunarPhaseNoteEntity::class,
        LunarCycleEntity::class,
        LunarPhaseEventEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lunarObservationDao(): LunarObservationDao
    abstract fun sightingLogDao(): SightingLogDao
    abstract fun chatDao(): ChatDao
    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao
    abstract fun notesAndTasksDao(): NotesAndTasksDao
    abstract fun lunarPhaseNoteDao(): LunarPhaseNoteDao
    abstract fun lunarCycleDao(): LunarCycleDao

    // Convenience accessors for notes and tasks
    fun notesDao(): NoteDao = noteDao()
    fun tasksDao(): TaskDao = taskDao()

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "assistant_database"
                )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
