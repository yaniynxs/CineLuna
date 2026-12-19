package com.example.utils

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.model.LunarPhaseNoteEntity
import com.example.data.model.NoteEntity
import com.example.data.service.LunarPhaseReport
import com.example.data.service.UpcomingPhaseMilestone
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Metadata for a device calendar discovered via [CalendarContract.Calendars].
 */
data class DeviceCalendarInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val ownerAccount: String,
    val color: Int?,
    val isPrimary: Boolean
)

/**
 * Formatted model representing an exportable lunar event and associated note.
 */
data class LunarCalendarExportItem(
    val title: String,
    val description: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean = false,
    val location: String? = null,
    val reminderMinutes: Int? = 60, // e.g. 60 min before, or null for none
    val lunarPhaseName: String? = null,
    val lunarPhaseEmoji: String? = null,
    val illumination: Double? = null,
    val noteId: Long? = null
)

/**
 * Result report for single or batch calendar export operations.
 */
data class CalendarExportOperationResult(
    val success: Boolean,
    val totalItems: Int,
    val successCount: Int,
    val failureCount: Int,
    val eventUris: List<Uri> = emptyList(),
    val errorMessage: String? = null
)

/**
 * Comprehensive utility managing interaction with the Android Calendar Provider APIs
 * ([CalendarContract.Calendars], [CalendarContract.Events], [CalendarContract.Reminders]).
 *
 * Supports:
 * 1. Discovering native calendars on the user's Android device.
 * 2. Exporting single lunar notes with calculated astronomical ephemeris.
 * 3. Batch exporting collections of notes with associated lunar phase milestones.
 * 4. Setting calendar alert reminders for moon observing sessions.
 * 5. Fallback intent launcher ([Intent.ACTION_INSERT]) for one-touch export without permission requirements.
 */
object LunarCalendarExportManager {

    private const val TAG = "LunarCalendarExport"

    /**
     * Checks if both READ_CALENDAR and WRITE_CALENDAR runtime permissions are granted.
     */
    fun hasCalendarPermissions(context: Context): Boolean {
        val readGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        val writeGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        return readGranted && writeGranted
    }

    /**
     * Queries available native calendars on the device via [CalendarContract.Calendars].
     * Filters for calendars that allow inserting events (CAL_ACCESS_CONTRIBUTOR or higher).
     */
    fun getAvailableCalendars(context: Context): List<DeviceCalendarInfo> {
        if (!hasCalendarPermissions(context)) {
            Log.w(TAG, "Cannot query calendars: missing permissions")
            return emptyList()
        }

        val calendars = mutableListOf<DeviceCalendarInfo>()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.OWNER_ACCOUNT,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.IS_PRIMARY
        )

        // Select calendars with write access
        val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
        val selectionArgs = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())

        try {
            val cursor: Cursor? = context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Calendars.IS_PRIMARY} DESC, ${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
            )

            cursor?.use {
                val idIdx = it.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameIdx = it.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accountIdx = it.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val ownerIdx = it.getColumnIndexOrThrow(CalendarContract.Calendars.OWNER_ACCOUNT)
                val colorIdx = it.getColumnIndex(CalendarContract.Calendars.CALENDAR_COLOR)
                val primaryIdx = it.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)

                while (it.moveToNext()) {
                    val id = it.getLong(idIdx)
                    val name = it.getString(nameIdx) ?: "Default Calendar"
                    val account = it.getString(accountIdx) ?: "Local"
                    val owner = it.getString(ownerIdx) ?: account
                    val color = if (colorIdx != -1 && !it.isNull(colorIdx)) it.getInt(colorIdx) else null
                    val isPrimary = if (primaryIdx != -1) it.getInt(primaryIdx) == 1 else false

                    calendars.add(
                        DeviceCalendarInfo(
                            id = id,
                            displayName = name,
                            accountName = account,
                            ownerAccount = owner,
                            color = color,
                            isPrimary = isPrimary
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error querying calendars", e)
        }

        // If no writable calendars found with contributor level, query all visible calendars
        if (calendars.isEmpty()) {
            try {
                val fallbackCursor = context.contentResolver.query(
                    CalendarContract.Calendars.CONTENT_URI,
                    projection,
                    null,
                    null,
                    null
                )
                fallbackCursor?.use {
                    val idIdx = it.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                    val nameIdx = it.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                    val accountIdx = it.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                    val ownerIdx = it.getColumnIndexOrThrow(CalendarContract.Calendars.OWNER_ACCOUNT)
                    val colorIdx = it.getColumnIndex(CalendarContract.Calendars.CALENDAR_COLOR)

                    while (it.moveToNext()) {
                        calendars.add(
                            DeviceCalendarInfo(
                                id = it.getLong(idIdx),
                                displayName = it.getString(nameIdx) ?: "Calendar ${it.getLong(idIdx)}",
                                accountName = it.getString(accountIdx) ?: "Device",
                                ownerAccount = it.getString(ownerIdx) ?: "Device",
                                color = if (colorIdx != -1 && !it.isNull(colorIdx)) it.getInt(colorIdx) else null,
                                isPrimary = false
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error querying fallback calendars", e)
            }
        }

        return calendars
    }

    /**
     * Directly inserts a lunar event and associated note into the Android Calendar Provider
     * using [CalendarContract.Events] and optionally adds a reminder in [CalendarContract.Reminders].
     *
     * @param context Application context
     * @param calendarId The target native calendar ID from [DeviceCalendarInfo]
     * @param item Lunar calendar export details
     * @return The URI of the created event, or null if insertion failed.
     */
    fun insertEventToCalendar(
        context: Context,
        calendarId: Long,
        item: LunarCalendarExportItem
    ): Uri? {
        if (!hasCalendarPermissions(context)) {
            Log.w(TAG, "Cannot insert event: missing calendar permissions")
            return null
        }

        try {
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, item.title)
                put(CalendarContract.Events.DESCRIPTION, item.description)
                put(CalendarContract.Events.DTSTART, item.startMillis)
                put(CalendarContract.Events.DTEND, item.endMillis)
                put(CalendarContract.Events.ALL_DAY, if (item.isAllDay) 1 else 0)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
                if (!item.location.isNullOrBlank()) {
                    put(CalendarContract.Events.EVENT_LOCATION, item.location)
                }
                if (item.reminderMinutes != null && item.reminderMinutes > 0) {
                    put(CalendarContract.Events.HAS_ALARM, 1)
                }
            }

            val eventUri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            if (eventUri == null) {
                Log.e(TAG, "Calendar insertion returned null URI")
                return null
            }

            val eventId = ContentUris.parseId(eventUri)

            // Insert reminder if requested
            if (item.reminderMinutes != null && item.reminderMinutes > 0) {
                try {
                    val reminderValues = ContentValues().apply {
                        put(CalendarContract.Reminders.EVENT_ID, eventId)
                        put(CalendarContract.Reminders.MINUTES, item.reminderMinutes)
                        put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                    }
                    context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues)
                } catch (re: Exception) {
                    Log.w(TAG, "Failed to insert reminder for event $eventId", re)
                }
            }

            Log.i(TAG, "Successfully exported lunar event to calendar: $eventUri (ID: $eventId)")
            return eventUri
        } catch (e: Exception) {
            Log.e(TAG, "Error inserting event into CalendarProvider", e)
            return null
        }
    }

    /**
     * Batch exports multiple [LunarCalendarExportItem] items into the specified calendar.
     */
    fun batchExportEvents(
        context: Context,
        calendarId: Long,
        items: List<LunarCalendarExportItem>
    ): CalendarExportOperationResult {
        if (!hasCalendarPermissions(context)) {
            return CalendarExportOperationResult(
                success = false,
                totalItems = items.size,
                successCount = 0,
                failureCount = items.size,
                errorMessage = "Calendar permissions (READ_CALENDAR / WRITE_CALENDAR) not granted."
            )
        }

        if (items.isEmpty()) {
            return CalendarExportOperationResult(
                success = true,
                totalItems = 0,
                successCount = 0,
                failureCount = 0
            )
        }

        val successfulUris = mutableListOf<Uri>()
        var failed = 0

        for (item in items) {
            val uri = insertEventToCalendar(context, calendarId, item)
            if (uri != null) {
                successfulUris.add(uri)
            } else {
                failed++
            }
        }

        return CalendarExportOperationResult(
            success = successfulUris.isNotEmpty(),
            totalItems = items.size,
            successCount = successfulUris.size,
            failureCount = failed,
            eventUris = successfulUris,
            errorMessage = if (failed > 0 && successfulUris.isEmpty()) "Failed to export any events to calendar." else null
        )
    }

    /**
     * Prepares an export item from a [NoteEntity] with linked lunar phase data.
     */
    fun createExportItemFromNote(
        note: NoteEntity,
        isAllDay: Boolean = false,
        reminderMinutes: Int? = 60,
        defaultLocation: String? = "CineLuna Astronomical Observation"
    ): LunarCalendarExportItem {
        val eventTimestamp = note.lunarPhaseTimestamp ?: note.timestamp
        val endTimestamp = if (isAllDay) {
            eventTimestamp + 86400000L
        } else {
            eventTimestamp + (2 * 3600000L) // 2 hours duration by default
        }

        val emoji = note.lunarPhaseEmoji ?: "🌕"
        val phaseName = note.lunarPhaseName ?: "Lunar Event"
        val illumStr = if (note.lunarIllumination != null) " (${String.format(Locale.US, "%.1f%%", note.lunarIllumination)})" else ""

        val title = if (!note.lunarEventTitle.isNullOrBlank()) {
            "$emoji ${note.lunarEventTitle} - ${note.title}"
        } else {
            "$emoji $phaseName$illumStr: ${note.title}"
        }

        val description = buildString {
            appendLine("🌙 LUNAR & ASTRONOMICAL DETAILS")
            appendLine("• Phase: $emoji $phaseName")
            if (note.lunarIllumination != null) {
                appendLine("• Moon Illumination: ${String.format(Locale.US, "%.1f%%", note.lunarIllumination)}")
            }
            if (!note.lunarEventTitle.isNullOrBlank()) {
                appendLine("• Celestial Event: ${note.lunarEventTitle}")
            }
            if (!note.creativeIdeaTheme.isNullOrBlank()) {
                appendLine("• Creative Theme: ${note.creativeIdeaTheme}")
            }
            appendLine("• Category: ${note.category}")
            appendLine()
            appendLine("📝 ASSOCIATED FIELD NOTE")
            appendLine(note.content)
            if (!note.audioTranscript.isNullOrBlank()) {
                appendLine()
                appendLine("🎙️ Audio Transcript: ${note.audioTranscript}")
            }
            appendLine()
            appendLine("────────────")
            appendLine("Exported from CineLuna Lunar & Astronomical Suite")
        }

        return LunarCalendarExportItem(
            title = title,
            description = description,
            startMillis = eventTimestamp,
            endMillis = endTimestamp,
            isAllDay = isAllDay,
            location = defaultLocation,
            reminderMinutes = reminderMinutes,
            lunarPhaseName = note.lunarPhaseName,
            lunarPhaseEmoji = note.lunarPhaseEmoji,
            illumination = note.lunarIllumination,
            noteId = note.id
        )
    }

    /**
     * Prepares an export item from a [LunarPhaseNoteEntity].
     */
    fun createExportItemFromLunarPhaseNote(
        note: LunarPhaseNoteEntity,
        isAllDay: Boolean = false,
        reminderMinutes: Int? = 60
    ): LunarCalendarExportItem {
        val eventTimestamp = note.lunarPhaseTimestamp
        val endTimestamp = if (isAllDay) {
            eventTimestamp + 86400000L
        } else {
            eventTimestamp + (2 * 3600000L)
        }

        val emoji = note.lunarPhaseEmoji
        val phaseName = note.lunarPhaseName
        val illumStr = " (${String.format(Locale.US, "%.1f%%", note.illuminationPercentage)})"

        val title = if (!note.lunarEventTitle.isNullOrBlank()) {
            "$emoji ${note.lunarEventTitle} - ${note.title}"
        } else {
            "$emoji $phaseName$illumStr: ${note.title}"
        }

        val locationStr = if (note.latitude != null && note.longitude != null) {
            "Observatory Coordinates (${String.format(Locale.US, "%.4f, %.4f", note.latitude, note.longitude)})"
        } else {
            "CineLuna Observation Site"
        }

        val description = buildString {
            appendLine("🌙 LUNAR & ASTRONOMICAL EPHEMERIS")
            appendLine("• Phase: $emoji $phaseName")
            appendLine("• Illumination: ${String.format(Locale.US, "%.1f%%", note.illuminationPercentage)}")
            if (note.moonAgeDays > 0) {
                appendLine("• Moon Age: ${String.format(Locale.US, "%.1f days", note.moonAgeDays)}")
            }
            if (!note.lunarEventTitle.isNullOrBlank()) {
                appendLine("• Celestial Milestone: ${note.lunarEventTitle}")
            }
            appendLine("• Creative Theme: ${note.creativeTheme}")
            if (note.tags.isNotBlank()) {
                appendLine("• Tags: ${note.tags}")
            }
            appendLine()
            appendLine("📝 CREATIVE NOTE & REFLECTION")
            appendLine(note.content)
            if (!note.audioTranscript.isNullOrBlank()) {
                appendLine()
                appendLine("🎙️ Voice Transcript: ${note.audioTranscript}")
            }
            appendLine()
            appendLine("────────────")
            appendLine("Exported from CineLuna Lunar & Astronomical Suite")
        }

        return LunarCalendarExportItem(
            title = title,
            description = description,
            startMillis = eventTimestamp,
            endMillis = endTimestamp,
            isAllDay = isAllDay,
            location = locationStr,
            reminderMinutes = reminderMinutes,
            lunarPhaseName = note.lunarPhaseName,
            lunarPhaseEmoji = note.lunarPhaseEmoji,
            illumination = note.illuminationPercentage,
            noteId = note.id
        )
    }

    /**
     * Prepares an export item for an upcoming major lunar phase milestone (e.g. Full Moon, New Moon).
     */
    fun createExportItemFromMilestone(
        milestone: UpcomingPhaseMilestone,
        associatedNote: String? = null,
        reminderMinutes: Int? = 1440 // 1 day before
    ): LunarCalendarExportItem {
        val startMillis = milestone.targetTimestampMillis
        val endMillis = startMillis + (3 * 3600000L) // 3 hours window

        val title = "${milestone.phaseEmoji} Lunar Milestone: ${milestone.phaseName}"
        val description = buildString {
            appendLine("🌙 CELESTIAL MILESTONE")
            appendLine("• Event: ${milestone.phaseEmoji} ${milestone.phaseName}")
            appendLine("• Scheduled Time: ${milestone.dateFormatted}")
            appendLine("• Astronomical Description: ${milestone.description}")
            if (!associatedNote.isNullOrBlank()) {
                appendLine()
                appendLine("📝 ASSOCIATED NOTE & OBSERVATION PLAN")
                appendLine(associatedNote)
            }
            appendLine()
            appendLine("────────────")
            appendLine("Exported from CineLuna Lunar & Astronomical Suite")
        }

        return LunarCalendarExportItem(
            title = title,
            description = description,
            startMillis = startMillis,
            endMillis = endMillis,
            isAllDay = false,
            location = "Night Sky Horizon",
            reminderMinutes = reminderMinutes,
            lunarPhaseName = milestone.phaseName,
            lunarPhaseEmoji = milestone.phaseEmoji,
            illumination = if (milestone.phaseName == "Full Moon") 100.0 else if (milestone.phaseName == "New Moon") 0.0 else 50.0
        )
    }

    /**
     * Creates an [Intent.ACTION_INSERT] intent that opens the device's native calendar app
     * with all lunar event details pre-filled.
     * This provides a seamless zero-permission fallback and allows users to review/edit
     * directly inside Google Calendar / Samsung Calendar.
     */
    fun createCalendarInsertIntent(item: LunarCalendarExportItem): Intent {
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, item.title)
            putExtra(CalendarContract.Events.DESCRIPTION, item.description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, item.startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, item.endMillis)
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, item.isAllDay)
            if (!item.location.isNullOrBlank()) {
                putExtra(CalendarContract.Events.EVENT_LOCATION, item.location)
            }
            if (item.reminderMinutes != null && item.reminderMinutes > 0) {
                putExtra(CalendarContract.Events.HAS_ALARM, true)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Opens the device's native calendar application focused at the specified timestamp.
     */
    fun openCalendarAtDate(context: Context, timestampMillis: Long) {
        try {
            val builder = CalendarContract.CONTENT_URI.buildUpon()
            builder.appendPath("time")
            ContentUris.appendId(builder, timestampMillis)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = builder.build()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch calendar view", e)
        }
    }
}
