package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing a user note specifically linked to a lunar phase timestamp.
 * Allows users, astronomers, night photographers, and creative writers to associate
 * creative ideas, poetic reflections, camera shot plans, and ritual logs with specific
 * lunar events and celestial milestones (e.g., Full Moon, New Moon, Crescent Sighting, Supermoon).
 */
@Entity(
    tableName = "lunar_phase_notes",
    indices = [
        Index(value = ["lunarPhaseTimestamp"]),
        Index(value = ["lunarPhaseName"]),
        Index(value = ["creativeTheme"])
    ]
)
data class LunarPhaseNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** User-provided title or headline for the creative thought */
    val title: String,

    /** Detailed content, reflection, poetic idea, or astrophotography planning notes */
    val content: String,

    /**
     * Exact epoch timestamp (millis) of the associated lunar phase or celestial event.
     * Used for exact temporal correlation with astronomical ephemeris and lunar cycles.
     */
    val lunarPhaseTimestamp: Long,

    /**
     * Canonical name of the lunar phase (e.g. "Full Moon", "New Moon", "Waxing Crescent",
     * "First Quarter", "Waxing Gibbous", "Waning Gibbous", "Third Quarter", "Waning Crescent").
     */
    val lunarPhaseName: String,

    /** Lunar phase emoji representation (e.g., "🌕", "🌑", "🌓", "🌒") */
    val lunarPhaseEmoji: String = "🌕",

    /** Percentage of moon disk illuminated at this phase (0.0 to 100.0%) */
    val illuminationPercentage: Double = 0.0,

    /**
     * Special named lunar or astronomical event title, if applicable
     * (e.g. "Perigee Supermoon", "Harvest Moon", "Hilal Crescent Sighting", "Total Lunar Eclipse").
     */
    val lunarEventTitle: String? = null,

    /** Age of the moon in fractional days at the event timestamp */
    val moonAgeDays: Double = 0.0,

    /**
     * Creative theme or artistic category
     * (e.g. "Creative Inspiration", "Astrophotography", "Poetry & Reflection", "Observational Sketch",
     * "Night Sky Lighting", "Music & Melody", "Ritual & Meditation").
     */
    val creativeTheme: String = "Creative Inspiration",

    /** Comma-separated keywords or searchable tags */
    val tags: String = "",

    /** Whether this note is pinned to the top of lists */
    val isPinned: Boolean = false,

    /** Optional local audio file path for attached voice recordings */
    val audioPath: String? = null,

    /** Duration in milliseconds of attached audio */
    val audioDurationMs: Long = 0L,

    /** Optional speech-to-text transcript of the voice note */
    val audioTranscript: String? = null,

    /** True if this was created via the voice dictation interface */
    val isVoiceNote: Boolean = false,

    /** Observer's latitude when recording the creative idea */
    val latitude: Double? = null,

    /** Observer's longitude when recording the creative idea */
    val longitude: Double? = null,

    /** Epoch timestamp (millis) when this note record was created */
    val createdAt: Long = System.currentTimeMillis(),

    /** Epoch timestamp (millis) when this note record was last updated */
    val updatedAt: Long = System.currentTimeMillis()
)
