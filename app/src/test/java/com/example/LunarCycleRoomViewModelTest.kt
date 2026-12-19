package com.example

import android.content.Context
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.LunarCycleDao
import com.example.data.repository.LunarCycleRepository
import com.example.ui.components.CurrentMoonPhaseIcon
import com.example.ui.components.RoomBackedCurrentMoonPhaseCard
import com.example.ui.viewmodel.LunarCycleFilter
import com.example.ui.viewmodel.LunarCycleUiState
import com.example.ui.viewmodel.LunarCycleViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * Robolectric unit tests validating the Room schema ([LunarCycleEntity], [LunarPhaseEventEntity]),
 * [LunarCycleDao], [LunarCycleRepository], and [LunarCycleViewModel] for calculating and storing
 * lunar cycle data, moon phase dates, and crescent visibility predictions.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LunarCycleRoomViewModelTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: AppDatabase
    private lateinit var dao: LunarCycleDao
    private lateinit var repository: LunarCycleRepository
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.lunarCycleDao()
        repository = LunarCycleRepository(
            lunarCycleDao = dao,
            ioDispatcher = testDispatcher,
            computeDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun testCalculateAndStoreSingleLunarCycle() = runBlocking {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 15, 12, 0, 0)
        }

        val result = repository.calculateAndStoreLunarCycle(
            latitude = 21.4225,
            longitude = 39.8262,
            referenceTimestampMillis = cal.timeInMillis,
            altitudeMeters = 277.0,
            locationName = "Makkah Observatory"
        )

        val cycle = result.cycle
        val events = result.events

        assertTrue("Cycle ID should be positive", cycle.id > 0)
        assertEquals("Makkah Observatory", cycle.locationName)
        assertTrue("Lunation number should be positive", cycle.cycleNumber > 1000)
        assertTrue("Duration should be near synodic month", cycle.cycleDurationDays in 28.0..31.0)

        // Verify chronological order of major phase dates
        assertTrue(cycle.newMoonDateMillis < cycle.firstQuarterDateMillis)
        assertTrue(cycle.firstQuarterDateMillis < cycle.fullMoonDateMillis)
        assertTrue(cycle.fullMoonDateMillis < cycle.thirdQuarterDateMillis)

        // Verify visibility prediction fields
        assertTrue(cycle.visibilityCode in listOf("A", "B", "C", "D", "E", "F"))
        assertTrue(cycle.visibilityDescription.isNotBlank())
        assertTrue(cycle.predictedHijriStartStr.contains("AH"))

        // Verify 30 daily phase & visibility prediction events were persisted and linked
        assertEquals(30, events.size)
        assertTrue(events.all { it.cycleId == cycle.id })
        assertTrue(events.any { it.isMajorMilestone })

        val persisted = dao.getCycleWithEventsById(cycle.id).first()
        assertNotNull(persisted)
        assertEquals(30, persisted?.events?.size)
    }

    @Test
    fun testCascadeDeleteRemovesChildPhaseEvents() = runBlocking {
        val result = repository.calculateAndStoreLunarCycle(
            latitude = 30.0444,
            longitude = 31.2357,
            referenceTimestampMillis = System.currentTimeMillis(),
            locationName = "Cairo"
        )

        val cycleId = result.cycle.id
        assertEquals(30, dao.getEventsForCycle(cycleId).first().size)

        repository.deleteCycle(result.cycle)

        assertEquals(0, dao.getCyclesCount())
        assertTrue(dao.getEventsForCycle(cycleId).first().isEmpty())
    }

    @Test
    fun testMultiCycleForecastStoresDistinctConsecutiveCycles() = runBlocking {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 15, 12, 0, 0)
        }

        val forecast = repository.calculateAndStoreMultiCycleForecast(
            latitude = 21.4225,
            longitude = 39.8262,
            startTimestampMillis = cal.timeInMillis,
            cycleCount = 3,
            locationName = "Makkah"
        )

        assertEquals(3, forecast.size)
        val cycleNumbers = forecast.map { it.cycle.cycleNumber }.distinct()
        assertEquals("Should produce 3 distinct consecutive lunations", 3, cycleNumbers.size)
        assertEquals(cycleNumbers[0] + 1, cycleNumbers[1])
        assertEquals(cycleNumbers[1] + 1, cycleNumbers[2])

        val storedCycles = dao.getAllCycles().first()
        assertEquals(3, storedCycles.size)
    }

    @Test
    fun testLunarCycleViewModelCalculationsFilteringAndBookmarks() = runBlocking {
        val viewModel = LunarCycleViewModel(
            repository = repository,
            initialLat = 21.4225,
            initialLon = 39.8262,
            initialAltitudeMeters = 277.0,
            initialLocationName = "Makkah",
            ioDispatcher = testDispatcher
        )

        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 15, 12, 0, 0)
        }

        viewModel.calculateAndSaveUpcomingCycles(
            cycleCount = 2,
            startTimestampMillis = cal.timeInMillis
        )

        val uiState = viewModel.uiState.first { it is LunarCycleUiState.Success }
        assertTrue("UI state should be Success after calculation", uiState is LunarCycleUiState.Success)

        val saved = dao.getAllCycles().first()
        assertEquals(2, saved.size)

        // Toggle favorite on first cycle
        val firstCycle = saved.first()
        assertFalse(firstCycle.isSavedFavorite)
        viewModel.toggleFavorite(firstCycle)

        val favorites = dao.getFavoriteCycles().first()
        assertEquals(1, favorites.size)
        assertEquals(firstCycle.id, favorites.first().id)

        // Verify ViewModel search & filter updates
        viewModel.setFilterMode(LunarCycleFilter.FAVORITES)
        assertEquals(LunarCycleFilter.FAVORITES, viewModel.filterMode.value)

        viewModel.setSearchQuery(firstCycle.hijriMonthName)
        assertEquals(firstCycle.hijriMonthName, viewModel.searchQuery.value)

        // Update notes
        viewModel.updateCycleNotes(firstCycle.id, "Clear western horizon expected")
        val updated = dao.getCycleByIdSync(firstCycle.id)
        assertEquals("Clear western horizon expected", updated?.notes)
    }

    @Test
    fun testRetrieveCurrentPhaseEventAndRenderCurrentMoonPhaseIcon() {
        val viewModel = LunarCycleViewModel(
            repository = repository,
            initialLat = 21.4225,
            initialLon = 39.8262,
            initialAltitudeMeters = 277.0,
            initialLocationName = "Makkah",
            ioDispatcher = testDispatcher
        )

        val targetCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 16, 12, 0, 0)
        }
        val targetMillis = targetCal.timeInMillis

        val retrievedEvent = runBlocking {
            viewModel.ensureCurrentCycleStoredAndRetrieved(targetMillis)
            val uiState = viewModel.uiState.first { it is LunarCycleUiState.Success }
            assertTrue(uiState is LunarCycleUiState.Success)

            val retrievedCycle = repository.getActiveCycleForTimestamp(targetMillis).first()
            assertNotNull("Active lunar cycle should be retrieved from Room", retrievedCycle)

            val event = repository.getPhaseEventForTimestamp(targetMillis).first()
            assertNotNull("Current daily phase event should be retrieved from Room", event)
            event!!
        }

        composeTestRule.setContent {
            CurrentMoonPhaseIcon(
                illuminationPercent = retrievedEvent.illuminationPercent,
                isWaxing = retrievedEvent.phaseAngleDegrees <= 180.0,
                phaseName = retrievedEvent.phaseName
            )
        }
        composeTestRule.onNodeWithTag("current_moon_phase_icon")
            .assertIsDisplayed()
            .assertContentDescriptionContains(retrievedEvent.phaseName, substring = true)
    }

    @Test
    fun testRoomBackedCurrentMoonPhaseCardDisplaysPersistedPhase() {
        val viewModel = LunarCycleViewModel(
            repository = repository,
            initialLat = 21.4225,
            initialLon = 39.8262,
            initialAltitudeMeters = 277.0,
            initialLocationName = "Makkah",
            ioDispatcher = testDispatcher
        )

        val targetCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 16, 12, 0, 0)
        }
        val targetMillis = targetCal.timeInMillis

        runBlocking {
            viewModel.ensureCurrentCycleStoredAndRetrieved(targetMillis)
            viewModel.uiState.first { it is LunarCycleUiState.Success }
        }

        composeTestRule.setContent {
            RoomBackedCurrentMoonPhaseCard(
                lunarCycleViewModel = viewModel,
                targetTimestampMillis = targetMillis
            )
        }
        composeTestRule.onNodeWithTag("room_current_moon_phase_banner")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("current_moon_phase_icon")
            .assertIsDisplayed()
    }
}
