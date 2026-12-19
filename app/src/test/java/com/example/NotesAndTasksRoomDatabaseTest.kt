package com.example

import android.content.Context
import androidx.room.Room
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.NotesAndTasksDao
import com.example.data.model.NoteEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskPriority
import com.example.data.repository.NotesAndTasksRepository
import com.example.ui.NotesAndTasksScreen
import com.example.ui.components.NoteDateRangeUtils
import com.example.ui.viewmodel.NotesAndTasksViewModel
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit test validating Room database entities, DAOs, and repository
 * for offline storage of notes and task items.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotesAndTasksRoomDatabaseTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: AppDatabase
    private lateinit var dao: NotesAndTasksDao
    private lateinit var repository: NotesAndTasksRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.notesAndTasksDao()
        repository = NotesAndTasksRepository(dao)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testInsertAndRetrieveNoteOffline() = runBlocking {
        val note = NoteEntity(
            title = "Crescent Moon Observation",
            content = "Observed 3.5% illumination at sunset azimuth 285°.",
            category = "Field Log",
            isPinned = true,
            lunarPhaseName = "Waxing Crescent",
            lunarIllumination = 3.5
        )

        val generatedId = dao.insertNote(note)
        assertTrue("Generated ID should be positive", generatedId > 0)

        val allNotes = dao.getAllNotes().first()
        assertEquals("Should have exactly 1 note stored offline", 1, allNotes.size)

        val retrieved = allNotes[0]
        assertEquals("Crescent Moon Observation", retrieved.title)
        assertEquals("Field Log", retrieved.category)
        assertTrue("Note should be pinned", retrieved.isPinned)
        assertEquals("Waxing Crescent", retrieved.lunarPhaseName)
        assertEquals(3.5, retrieved.lunarIllumination ?: 0.0, 0.001)
    }

    @Test
    fun testUpdateAndDeleteNoteOffline() = runBlocking {
        val note = NoteEntity(
            title = "Draft Note",
            content = "Initial content"
        )
        val id = dao.insertNote(note)

        val updated = note.copy(id = id, title = "Updated Note Title", content = "Updated content", isPinned = true)
        dao.updateNote(updated)

        val retrieved = dao.getNoteByIdDirect(id)
        assertNotNull(retrieved)
        assertEquals("Updated Note Title", retrieved?.title)
        assertTrue(retrieved?.isPinned == true)

        dao.deleteNoteById(id)
        val afterDelete = dao.getAllNotes().first()
        assertTrue("Notes list should be empty after deletion", afterDelete.isEmpty())
    }

    @Test
    fun testSearchNotesOffline() = runBlocking {
        dao.insertNote(NoteEntity(title = "Astrophotography Setup", content = "Mounting 200mm telephoto lens", category = "Equip"))
        dao.insertNote(NoteEntity(title = "Hijri Moon Sighting", content = "Hilal sighting confirmed", category = "Religious"))
        dao.insertNote(NoteEntity(title = "Solar Noon Record", content = "Measuring shadow length", category = "Science"))

        val searchTele = dao.searchNotes("telephoto").first()
        assertEquals(1, searchTele.size)
        assertEquals("Astrophotography Setup", searchTele[0].title)

        val searchHilal = dao.searchNotes("Hilal").first()
        assertEquals(1, searchHilal.size)
        assertEquals("Hijri Moon Sighting", searchHilal[0].title)
    }

    @Test
    fun testInsertAndRetrieveTaskItemsOffline() = runBlocking {
        val task1 = TaskEntity(
            title = "Calibrate Digital Inclinometer",
            description = "Zero out pitch and roll on steady tripod plate",
            priority = 2,
            isCompleted = false,
            orderIndex = 0
        )
        val task2 = TaskEntity(
            title = "Log Telescope Eyepiece Specs",
            description = "Plössl 25mm magnification 48x",
            priority = 1,
            isCompleted = true,
            orderIndex = 1
        )

        dao.insertTask(task1)
        val id2 = dao.insertTask(task2)

        val allTasks = dao.getAllTasks().first()
        assertEquals("Should have 2 tasks in offline database", 2, allTasks.size)

        val pending = dao.getPendingTasks().first()
        assertEquals(1, pending.size)
        assertEquals("Calibrate Digital Inclinometer", pending[0].title)

        val completed = dao.getCompletedTasks().first()
        assertEquals(1, completed.size)
        assertEquals("Log Telescope Eyepiece Specs", completed[0].title)

        // Toggle task completion status
        dao.updateTaskCompletionStatus(id2, false)
        val pendingAfterToggle = dao.getPendingTasks().first()
        assertEquals(2, pendingAfterToggle.size)
    }

    @Test
    fun testNotesAndTasksRepositoryOfflineOperations() = runBlocking {
        val note = NoteEntity(title = "Repo Note", content = "Saved via repository pattern")
        val task = TaskEntity(title = "Repo Task", priority = 2)

        val noteId = repository.addNote(note)
        val taskId = repository.addTask(task)

        assertTrue(noteId > 0)
        assertTrue(taskId > 0)

        val notes = repository.allNotes.first()
        val tasks = repository.allTasks.first()

        assertEquals(1, notes.size)
        assertEquals(1, tasks.size)

        assertEquals("Repo Note", notes[0].title)
        assertEquals("Repo Task", tasks[0].title)

        repository.clearAllOfflineData()
        val emptyNotes = repository.allNotes.first()
        val emptyTasks = repository.allTasks.first()

        assertTrue(emptyNotes.isEmpty())
        assertTrue(emptyTasks.isEmpty())
    }

    @Test
    fun testTaskPriorityLevelsAndQueriesOffline() = runBlocking {
        val lowTask = TaskEntity(
            title = "Check ambient temperature",
            description = "Optional sensor reading",
            priority = 0,
            priorityLevel = "Low"
        )
        val mediumTask = TaskEntity(
            title = "Clean eyepiece optical elements",
            description = "Use microfiber lens cloth",
            priority = 1,
            priorityLevel = "Medium"
        )
        val highTask = TaskEntity(
            title = "Crucial crescent horizon scan",
            description = "Hilal visibility critical window at sunset",
            priority = 2,
            priorityLevel = "High"
        )

        dao.insertTask(lowTask)
        dao.insertTask(mediumTask)
        dao.insertTask(highTask)

        val highTasksByLevel = dao.getTasksByPriorityLevel("High").first()
        assertEquals(1, highTasksByLevel.size)
        assertEquals("Crucial crescent horizon scan", highTasksByLevel[0].title)
        assertEquals("High", highTasksByLevel[0].priorityLevel)
        assertEquals(TaskPriority.HIGH, highTasksByLevel[0].taskPriority)

        val mediumTasksByLevel = dao.getTasksByPriorityLevel("Medium").first()
        assertEquals(1, mediumTasksByLevel.size)
        assertEquals("Clean eyepiece optical elements", mediumTasksByLevel[0].title)
        assertEquals("Medium", mediumTasksByLevel[0].priorityLevel)
        assertEquals(TaskPriority.MEDIUM, mediumTasksByLevel[0].taskPriority)

        val lowTasksByLevel = dao.getTasksByPriorityLevel("Low").first()
        assertEquals(1, lowTasksByLevel.size)
        assertEquals("Check ambient temperature", lowTasksByLevel[0].title)
        assertEquals("Low", lowTasksByLevel[0].priorityLevel)
        assertEquals(TaskPriority.LOW, lowTasksByLevel[0].taskPriority)

        // Query repository by priority level
        val repoHigh = repository.getTasksByPriorityLevel("High").first()
        assertEquals(1, repoHigh.size)
        assertEquals(TaskPriority.HIGH, repoHigh[0].taskPriority)
    }

    @Test
    fun testTaskPriorityEnumAndHelperSynchronization() {
        val defaultTask = TaskEntity(title = "Default Medium Task")
        assertEquals(1, defaultTask.priority)
        assertEquals("Medium", defaultTask.priorityLevel)
        assertEquals(TaskPriority.MEDIUM, defaultTask.taskPriority)

        val updatedToHigh = defaultTask.withPriority(2)
        assertEquals(2, updatedToHigh.priority)
        assertEquals("High", updatedToHigh.priorityLevel)
        assertEquals(TaskPriority.HIGH, updatedToHigh.taskPriority)

        val updatedToLow = defaultTask.withPriority(TaskPriority.LOW)
        assertEquals(0, updatedToLow.priority)
        assertEquals("Low", updatedToLow.priorityLevel)
        assertEquals(TaskPriority.LOW, updatedToLow.taskPriority)

        assertEquals(TaskPriority.LOW, TaskPriority.fromString("low"))
        assertEquals(TaskPriority.MEDIUM, TaskPriority.fromString("Medium"))
        assertEquals(TaskPriority.HIGH, TaskPriority.fromString("HIGH"))
        assertEquals(TaskPriority.MEDIUM, TaskPriority.fromString("unknown"))
    }

    @Test
    fun testNotesEntityAndNoteRepositoryOffline() = runBlocking {
        val noteRepo = com.example.data.repository.NoteRepository(database.notesDao())
        val note: com.example.data.model.Notes = com.example.data.model.Notes(
            title = "Offline Crescent Note",
            content = "Stored via Notes entity and NoteRepository",
            category = "Astronomy"
        )

        val id = noteRepo.insert(note)
        assertTrue(id > 0)

        val retrieved = noteRepo.getNoteByIdDirect(id)
        assertNotNull(retrieved)
        assertEquals("Offline Crescent Note", retrieved?.title)
        assertEquals("Stored via Notes entity and NoteRepository", retrieved?.content)

        val count = noteRepo.getCount()
        assertEquals(1, count)

        noteRepo.togglePin(id, true)
        val pinned = noteRepo.pinnedNotes.first()
        assertEquals(1, pinned.size)
        assertTrue(pinned[0].isPinned)

        val searchResult = noteRepo.searchNotes("Crescent").first()
        assertEquals(1, searchResult.size)

        noteRepo.deleteById(id)
        val afterDelete = noteRepo.allNotes.first()
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun testTasksEntityAndTaskRepositoryOffline() = runBlocking {
        val taskRepo = com.example.data.repository.TaskRepository(database.tasksDao())
        val task: com.example.data.model.Tasks = com.example.data.model.Tasks(
            title = "Verify Ephemeris Tables",
            description = "Download lunar coordinate tables for offline field session",
            priority = 2,
            priorityLevel = "High"
        )

        val id = taskRepo.insert(task)
        assertTrue(id > 0)

        val retrieved = taskRepo.getTaskByIdDirect(id)
        assertNotNull(retrieved)
        assertEquals("Verify Ephemeris Tables", retrieved?.title)
        assertEquals("High", retrieved?.priorityLevel)

        val pending = taskRepo.pendingTasks.first()
        assertEquals(1, pending.size)

        taskRepo.toggleCompleted(id, true)
        val completed = taskRepo.completedTasks.first()
        assertEquals(1, completed.size)

        taskRepo.deleteCompleted()
        val remaining = taskRepo.allTasks.first()
        assertTrue(remaining.isEmpty())
    }

    @Test
    fun testGetNotesInDateRangeRoomQuery() = runBlocking {
        val noteDao = database.noteDao()
        val now = 1_794_744_000_000L // Nov 15, 2026
        val dayMs = 86_400_000L

        noteDao.insertNote(NoteEntity(title = "Old Note", content = "10 days ago", timestamp = now - 10 * dayMs))
        noteDao.insertNote(NoteEntity(title = "Target Note", content = "3 days ago", timestamp = now - 3 * dayMs))
        noteDao.insertNote(NoteEntity(title = "Future Note", content = "Today", timestamp = now))

        val filtered = noteDao.getNotesInDateRange(now - 5 * dayMs, now - 1 * dayMs).first()
        assertEquals(1, filtered.size)
        assertEquals("Target Note", filtered[0].title)

        val unifiedFiltered = dao.getNotesInDateRange(now - 5 * dayMs, now).first()
        assertEquals(2, unifiedFiltered.size)
        assertEquals(listOf("Future Note", "Target Note"), unifiedFiltered.map { it.title })
    }

    @Test
    fun testNoteDateRangeUtilsUtcAndLocalBoundaries() {
        val utcZone = TimeZone.getTimeZone("UTC")
        val laZone = TimeZone.getTimeZone("America/Los_Angeles")

        val utcMidnight = Calendar.getInstance(utcZone).apply {
            set(2026, Calendar.NOVEMBER, 16, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val localStart = NoteDateRangeUtils.utcPickerMillisToLocalDayStart(utcMidnight, laZone)
        val localEnd = NoteDateRangeUtils.utcPickerMillisToLocalDayEnd(utcMidnight, laZone)

        val startCal = Calendar.getInstance(laZone).apply { timeInMillis = localStart }
        val endCal = Calendar.getInstance(laZone).apply { timeInMillis = localEnd }

        assertEquals(2026, startCal.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, startCal.get(Calendar.MONTH))
        assertEquals(16, startCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, startCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, startCal.get(Calendar.MINUTE))
        assertEquals(0, startCal.get(Calendar.SECOND))
        assertEquals(0, startCal.get(Calendar.MILLISECOND))

        assertEquals(2026, endCal.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, endCal.get(Calendar.MONTH))
        assertEquals(16, endCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(23, endCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(59, endCal.get(Calendar.MINUTE))
        assertEquals(59, endCal.get(Calendar.SECOND))
        assertEquals(999, endCal.get(Calendar.MILLISECOND))

        val roundTripUtc = NoteDateRangeUtils.localMillisToUtcPickerMillis(localEnd, laZone)
        assertEquals(utcMidnight, roundTripUtc)

        val singleDayLabel = NoteDateRangeUtils.formatDateRangeLabel(localStart, localEnd, Locale.US, laZone)
        assertEquals("Nov 16, 2026", singleDayLabel)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun testViewModelDateRangeAndSearchFiltering() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        try {
            runBlocking {
                val noteDao = database.noteDao()
                val taskDao = database.taskDao()
                val now = System.currentTimeMillis()
                val dayMs = 86_400_000L

                noteDao.insertNote(NoteEntity(title = "Today Crescent", content = "Clear horizon", timestamp = now))
                noteDao.insertNote(NoteEntity(title = "Five Days Ago Nebula", content = "Dark sky", timestamp = now - 5 * dayMs))
                noteDao.insertNote(NoteEntity(title = "Forty Days Ago Eclipse", content = "Archive", timestamp = now - 40 * dayMs))

                val viewModel = NotesAndTasksViewModel(noteDao, taskDao, null)
                val collectJob = launch { viewModel.notes.collect { } }
                try {
                    val initial = withTimeout(5_000L) {
                        viewModel.notes.first { it.size == 3 }
                    }
                    assertEquals(3, initial.size)

                    viewModel.updateNoteDateRange(
                        NoteDateRangeUtils.localDaysAgoStartMillis(6, now),
                        NoteDateRangeUtils.localDayEndMillis(now),
                        "Last 7 Days"
                    )
                    val weekNotes = withTimeout(5_000L) {
                        viewModel.notes.first { it.size == 2 }
                    }
                    assertEquals(2, weekNotes.size)
                    assertFalse(weekNotes.any { it.title == "Forty Days Ago Eclipse" })

                    viewModel.updateSearchQuery("Crescent")
                    val searchedNotes = withTimeout(5_000L) {
                        viewModel.notes.first { it.size == 1 }
                    }
                    assertEquals(1, searchedNotes.size)
                    assertEquals("Today Crescent", searchedNotes[0].title)

                    viewModel.clearSearchQuery()
                    viewModel.clearNoteDateRange()
                    val restoredNotes = withTimeout(5_000L) {
                        viewModel.notes.first { it.size == 3 }
                    }
                    assertEquals(3, restoredNotes.size)
                } finally {
                    collectJob.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun testNotesScreenDateRangePickerFiltersNotesAndOpensDialog() {
        val noteDao = database.noteDao()
        val taskDao = database.taskDao()
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        runBlocking {
            noteDao.insertNote(NoteEntity(title = "Today Sighting Log", content = "Sharp crescent", timestamp = now))
            noteDao.insertNote(NoteEntity(title = "Last Month Log", content = "Older note", timestamp = now - 15 * dayMs))
        }

        val viewModel = NotesAndTasksViewModel(noteDao, taskDao, null)

        composeTestRule.setContent {
            NotesAndTasksScreen(viewModel = viewModel, initialTab = 3)
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            viewModel.notes.value.size == 2
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("notes_date_range_filter_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notes_date_filter_all").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("notes_date_filter_today").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("notes_date_filter_7d").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("notes_date_filter_30d").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("notes_date_range_picker_btn").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("Today Sighting Log").assertIsDisplayed()
        composeTestRule.onNodeWithText("Last Month Log").assertIsDisplayed()

        // Filter to Today -> old note disappears
        composeTestRule.onNodeWithTag("notes_date_filter_today").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Today Sighting Log").assertIsDisplayed()
        composeTestRule.onNodeWithText("Last Month Log").assertDoesNotExist()
        composeTestRule.onNodeWithTag("notes_clear_date_range_btn").assertIsDisplayed()

        // Filter to Last 30 Days -> both notes return
        composeTestRule.onNodeWithTag("notes_date_filter_30d").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Today Sighting Log").assertIsDisplayed()
        composeTestRule.onNodeWithText("Last Month Log").assertIsDisplayed()

        // Open Material 3 DateRangePicker dialog
        composeTestRule.onNodeWithTag("notes_date_range_picker_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notes_date_range_picker_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notes_m3_date_range_picker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_date_range_btn").assertIsDisplayed()

        composeTestRule.onNodeWithTag("cancel_date_range_dialog_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notes_date_range_picker_dialog").assertDoesNotExist()
    }
}
