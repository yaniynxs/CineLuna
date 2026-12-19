package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room database entity representing a note stored offline with rich text and lunar metadata.
 */
@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["lunarPhaseTimestamp"]),
        Index(value = ["category"]),
        Index(value = ["isPinned"]),
        Index(value = ["timestamp"])
    ]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val category: String = "General",
    val isPinned: Boolean = false,
    val audioPath: String? = null,
    val audioDurationMs: Long = 0L,
    val audioTranscript: String? = null,
    val isVoiceNote: Boolean = false,

    // Lunar Phase Timestamp & Celestial Event Linking
    val lunarPhaseTimestamp: Long? = null,
    val lunarPhaseName: String? = null,
    val lunarPhaseEmoji: String? = null,
    val lunarIllumination: Double? = null,
    val lunarEventTitle: String? = null,
    val creativeIdeaTheme: String? = null,

    // Additional offline management fields
    val updatedAt: Long = timestamp,
    val isArchived: Boolean = false,
    val colorHex: String? = null,
    val tags: String = ""
)

/**
 * Typealiases providing flexible class names for 'Notes' / 'Note' Room entity.
 */
typealias Notes = NoteEntity
typealias Note = NoteEntity
typealias NotesEntity = NoteEntity

