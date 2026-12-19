package com.example

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.LunarPhaseNoteEntity
import com.example.data.model.NoteEntity
import com.example.data.service.UpcomingPhaseMilestone
import com.example.utils.LunarCalendarExportItem
import com.example.utils.LunarCalendarExportManager
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LunarCalendarExportTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun testCreateExportItemFromNote() {
        val testTimestamp = 1787884800000L // 2026-08-28 (Full Moon)
        val note = NoteEntity(
            id = 42L,
            title = "Perigee Supermoon Astrophotography",
            content = "Setup tripod on hilltop observatory. Test 600mm lens with teleconverter.",
            category = "Astrophotography",
            isPinned = true,
            lunarPhaseTimestamp = testTimestamp,
            lunarPhaseName = "Full Moon",
            lunarPhaseEmoji = "🌕",
            lunarIllumination = 100.0,
            lunarEventTitle = "Perigee Supermoon",
            creativeIdeaTheme = "Astrophotography"
        )

        val exportItem = LunarCalendarExportManager.createExportItemFromNote(
            note = note,
            isAllDay = false,
            reminderMinutes = 60
        )

        assertNotNull(exportItem)
        assertEquals("🌕 Perigee Supermoon - Perigee Supermoon Astrophotography", exportItem.title)
        assertTrue("Description must contain lunar phase", exportItem.description.contains("Full Moon"))
        assertTrue("Description must contain illumination", exportItem.description.contains("100.0%"))
        assertTrue("Description must contain content", exportItem.description.contains("Setup tripod"))
        assertTrue("Description must contain CineLuna attribution", exportItem.description.contains("CineLuna"))
        assertEquals(testTimestamp, exportItem.startMillis)
        assertEquals(testTimestamp + (2 * 3600000L), exportItem.endMillis)
        assertFalse(exportItem.isAllDay)
        assertEquals(60, exportItem.reminderMinutes)
        assertEquals("Full Moon", exportItem.lunarPhaseName)
        assertEquals("🌕", exportItem.lunarPhaseEmoji)
        assertEquals(100.0, exportItem.illumination!!, 0.01)
        assertEquals(42L, exportItem.noteId)
    }

    @Test
    fun testCreateExportItemFromLunarPhaseNote() {
        val testTimestamp = 1786588800000L // 2026-08-13 (New Moon / Crescent)
        val lunarNote = LunarPhaseNoteEntity(
            id = 99L,
            title = "Young Crescent Hilal Sighting",
            content = "Scanning western horizon 15 minutes after sunset. Clear sky conditions.",
            lunarPhaseTimestamp = testTimestamp,
            lunarPhaseName = "Waxing Crescent",
            lunarPhaseEmoji = "🌒",
            illuminationPercentage = 3.8,
            lunarEventTitle = "Hilal Sighting Window",
            moonAgeDays = 1.2,
            creativeTheme = "Observational Astronomy",
            tags = "Hilal, Sighting, Crescent",
            latitude = 21.4225,
            longitude = 39.8262
        )

        val exportItem = LunarCalendarExportManager.createExportItemFromLunarPhaseNote(
            note = lunarNote,
            isAllDay = true,
            reminderMinutes = 1440
        )

        assertNotNull(exportItem)
        assertEquals("🌒 Hilal Sighting Window - Young Crescent Hilal Sighting", exportItem.title)
        assertTrue(exportItem.isAllDay)
        assertEquals(1440, exportItem.reminderMinutes)
        assertTrue("Description must contain moon age", exportItem.description.contains("1.2 days"))
        assertTrue("Description must contain illumination", exportItem.description.contains("3.8%"))
        assertTrue("Description must contain tags", exportItem.description.contains("Hilal, Sighting"))
        assertNotNull(exportItem.location)
        assertTrue("Location should contain coordinates", exportItem.location!!.contains("21.4225"))
    }

    @Test
    fun testCreateExportItemFromMilestone() {
        val milestone = UpcomingPhaseMilestone(
            phaseName = "Full Moon",
            phaseEmoji = "🌕",
            targetTimestampMillis = 1787884800000L,
            dateFormatted = "Fri, Aug 28, 2026",
            description = "100% illumination, peak visibility"
        )

        val exportItem = LunarCalendarExportManager.createExportItemFromMilestone(
            milestone = milestone,
            associatedNote = "Group lunar observation night"
        )

        assertNotNull(exportItem)
        assertTrue(exportItem.title.contains("Full Moon"))
        assertTrue(exportItem.title.contains("🌕"))
        assertTrue(exportItem.description.contains("Fri, Aug 28, 2026"))
        assertTrue(exportItem.description.contains("Group lunar observation night"))
        assertEquals(1440, exportItem.reminderMinutes)
    }

    @Test
    fun testCreateCalendarInsertIntent() {
        val item = LunarCalendarExportItem(
            title = "🌕 Full Moon Observation",
            description = "Detailed celestial note",
            startMillis = 1787884800000L,
            endMillis = 1787892000000L,
            isAllDay = false,
            location = "Observation Deck",
            reminderMinutes = 30
        )

        val intent = LunarCalendarExportManager.createCalendarInsertIntent(item)

        assertNotNull(intent)
        assertEquals(Intent.ACTION_INSERT, intent.action)
        assertEquals(CalendarContract.Events.CONTENT_URI, intent.data)
        assertEquals("🌕 Full Moon Observation", intent.getStringExtra(CalendarContract.Events.TITLE))
        assertEquals("Detailed celestial note", intent.getStringExtra(CalendarContract.Events.DESCRIPTION))
        assertEquals(1787884800000L, intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, 0L))
        assertEquals(1787892000000L, intent.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, 0L))
        assertEquals("Observation Deck", intent.getStringExtra(CalendarContract.Events.EVENT_LOCATION))
        assertTrue(intent.getBooleanExtra(CalendarContract.Events.HAS_ALARM, false))
    }

    @Test
    fun testBatchExportOperationResultHandling() {
        val items = listOf(
            LunarCalendarExportItem(
                title = "Event 1",
                description = "Desc 1",
                startMillis = 1000L,
                endMillis = 2000L
            ),
            LunarCalendarExportItem(
                title = "Event 2",
                description = "Desc 2",
                startMillis = 3000L,
                endMillis = 4000L
            )
        )

        // Without mock calendars/permissions, batch export gracefully reports permission requirement
        val result = LunarCalendarExportManager.batchExportEvents(
            context = context,
            calendarId = 1L,
            items = items
        )

        assertNotNull(result)
        assertEquals(2, result.totalItems)
        assertFalse(result.success)
        assertTrue(result.errorMessage!!.contains("permission"))
    }
}
