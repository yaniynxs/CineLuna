package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.LunarCycleEntity
import com.example.data.model.LunarCycleWithEvents
import com.example.data.model.LunarPhaseEventEntity
import com.example.data.repository.LunarCycleRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LunarCycleFilter(val label: String) {
    ALL("All Cycles"),
    FAVORITES("Favorites"),
    NAKED_EYE("Naked Eye"),
    OPTICAL("Optical Aid"),
    SUPERMOON("Supermoon")
}

sealed class LunarCycleUiState {
    object Idle : LunarCycleUiState()
    object Calculating : LunarCycleUiState()
    data class Success(val message: String, val latestCycle: LunarCycleWithEvents? = null) : LunarCycleUiState()
    data class Error(val message: String) : LunarCycleUiState()
}

/**
 * ViewModel responsible for calculating synodic lunar cycle data (moon phase dates,
 * crescent visibility predictions, and daily ephemeris snapshots) and persisting them
 * offline via Room's [LunarCycleRepository].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LunarCycleViewModel(
    private val repository: LunarCycleRepository,
    initialLat: Double = 21.4225,
    initialLon: Double = 39.8262,
    initialAltitudeMeters: Double = 277.0,
    initialLocationName: String = "Makkah, Saudi Arabia",
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : BaseRoomViewModel(ioDispatcher = ioDispatcher) {

    private val _latitude = MutableStateFlow(initialLat)
    val latitude: StateFlow<Double> = _latitude.asStateFlow()

    private val _longitude = MutableStateFlow(initialLon)
    val longitude: StateFlow<Double> = _longitude.asStateFlow()

    private val _altitudeMeters = MutableStateFlow(initialAltitudeMeters)
    val altitudeMeters: StateFlow<Double> = _altitudeMeters.asStateFlow()

    private val _locationName = MutableStateFlow(initialLocationName)
    val locationName: StateFlow<String> = _locationName.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterMode = MutableStateFlow(LunarCycleFilter.ALL)
    val filterMode: StateFlow<LunarCycleFilter> = _filterMode.asStateFlow()

    private val _selectedCycleId = MutableStateFlow<Long?>(null)
    val selectedCycleId: StateFlow<Long?> = _selectedCycleId.asStateFlow()

    private val _activeTimestampMillis = MutableStateFlow(System.currentTimeMillis())
    val activeTimestampMillis: StateFlow<Long> = _activeTimestampMillis.asStateFlow()

    private val _uiState = MutableStateFlow<LunarCycleUiState>(LunarCycleUiState.Idle)
    val uiState: StateFlow<LunarCycleUiState> = _uiState.asStateFlow()

    /** All stored lunar cycles ordered chronologically by New Moon conjunction */
    val savedCycles: StateFlow<List<LunarCycleEntity>> = repository.allCycles
        .asStateFlowInScope(emptyList())

    /** All stored lunar cycles paired with their 30 daily phase & visibility predictions */
    val savedCyclesWithEvents: StateFlow<List<LunarCycleWithEvents>> = repository.allCyclesWithEvents
        .asStateFlowInScope(emptyList())

    /** Filtered & searched lunar cycles reactive stream */
    val filteredCycles: StateFlow<List<LunarCycleEntity>> = combine(
        savedCycles,
        _searchQuery,
        _filterMode
    ) { cycles, query, filter ->
        val q = query.trim().lowercase()
        cycles.filter { cycle ->
            val matchesFilter = when (filter) {
                LunarCycleFilter.ALL -> true
                LunarCycleFilter.FAVORITES -> cycle.isSavedFavorite
                LunarCycleFilter.NAKED_EYE -> cycle.isNakedEyeVisible
                LunarCycleFilter.OPTICAL -> cycle.isOpticalAidRequired
                LunarCycleFilter.SUPERMOON -> cycle.isSupermoonCycle
            }
            val matchesQuery = q.isEmpty() ||
                cycle.cycleTitle.lowercase().contains(q) ||
                cycle.hijriMonthName.lowercase().contains(q) ||
                cycle.locationName.lowercase().contains(q) ||
                cycle.visibilityDescription.lowercase().contains(q) ||
                cycle.newMoonDateFormatted.lowercase().contains(q) ||
                cycle.fullMoonDateFormatted.lowercase().contains(q) ||
                cycle.notes.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    /** Currently selected lunar cycle with its full daily phase & visibility timeline */
    val selectedCycleWithEvents: StateFlow<LunarCycleWithEvents?> = _selectedCycleId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.getCycleWithEvents(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    /** Daily phase events for the currently selected lunar cycle */
    val selectedCycleEvents: StateFlow<List<LunarPhaseEventEntity>> = _selectedCycleId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getEventsForCycle(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /** Active lunar cycle retrieved from Room containing [activeTimestampMillis] */
    val currentCycleWithEvents: StateFlow<LunarCycleWithEvents?> = _activeTimestampMillis
        .flatMapLatest { ts ->
            repository.getActiveCycleForTimestamp(ts)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    /** Daily moon phase snapshot retrieved from Room nearest to [activeTimestampMillis] */
    val currentPhaseEvent: StateFlow<LunarPhaseEventEntity?> = _activeTimestampMillis
        .flatMapLatest { ts ->
            repository.getPhaseEventForTimestamp(ts)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun updateLocation(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double = _altitudeMeters.value,
        locationName: String = ""
    ) {
        _latitude.value = latitude
        _longitude.value = longitude
        _altitudeMeters.value = altitudeMeters
        if (locationName.isNotBlank()) {
            _locationName.value = locationName
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterMode(mode: LunarCycleFilter) {
        _filterMode.value = mode
    }

    fun selectCycle(cycleId: Long?) {
        _selectedCycleId.value = cycleId
    }

    fun setActiveTimestamp(timestampMillis: Long) {
        _activeTimestampMillis.value = timestampMillis
    }

    /**
     * Ensures the lunar cycle covering [referenceTimestampMillis] is stored in Room and updates
     * [activeTimestampMillis] so [currentCycleWithEvents] and [currentPhaseEvent] emit fresh data.
     */
    fun ensureCurrentCycleStoredAndRetrieved(referenceTimestampMillis: Long = _activeTimestampMillis.value) {
        _activeTimestampMillis.value = referenceTimestampMillis
        val alreadyCovers = currentCycleWithEvents.value?.let { existing ->
            val cycleEnd = existing.cycle.newMoonDateMillis + (existing.cycle.cycleDurationDays * 86_400_000.0).toLong()
            referenceTimestampMillis in existing.cycle.newMoonDateMillis..cycleEnd
        } == true
        if (!alreadyCovers && _uiState.value !is LunarCycleUiState.Calculating) {
            calculateAndSaveCycle(referenceTimestampMillis)
        }
    }

    /**
     * Calculates and saves the lunar cycle for the given timestamp and current coordinates.
     */
    fun calculateAndSaveCycle(referenceTimestampMillis: Long = System.currentTimeMillis()) {
        _activeTimestampMillis.value = referenceTimestampMillis
        viewModelScope.launch {
            _uiState.value = LunarCycleUiState.Calculating
            try {
                val result = repository.calculateAndStoreLunarCycle(
                    latitude = _latitude.value,
                    longitude = _longitude.value,
                    referenceTimestampMillis = referenceTimestampMillis,
                    altitudeMeters = _altitudeMeters.value,
                    locationName = _locationName.value
                )
                _selectedCycleId.value = result.cycle.id
                _uiState.value = LunarCycleUiState.Success(
                    message = "Calculated & saved ${result.cycle.cycleTitle}",
                    latestCycle = result
                )
            } catch (e: Exception) {
                _uiState.value = LunarCycleUiState.Error(
                    e.localizedMessage ?: "Failed to calculate lunar cycle"
                )
            }
        }
    }

    /**
     * Calculates and stores multiple upcoming lunar cycles in the Room database.
     */
    fun calculateAndSaveUpcomingCycles(
        cycleCount: Int = 3,
        startTimestampMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            _uiState.value = LunarCycleUiState.Calculating
            try {
                val results = repository.calculateAndStoreMultiCycleForecast(
                    latitude = _latitude.value,
                    longitude = _longitude.value,
                    startTimestampMillis = startTimestampMillis,
                    cycleCount = cycleCount,
                    altitudeMeters = _altitudeMeters.value,
                    locationName = _locationName.value
                )
                results.firstOrNull()?.let { first ->
                    _selectedCycleId.value = first.cycle.id
                }
                _uiState.value = LunarCycleUiState.Success(
                    message = "Calculated & stored ${results.size} lunar cycles",
                    latestCycle = results.firstOrNull()
                )
            } catch (e: Exception) {
                _uiState.value = LunarCycleUiState.Error(
                    e.localizedMessage ?: "Failed to calculate upcoming lunar cycles"
                )
            }
        }
    }

    fun toggleFavorite(cycle: LunarCycleEntity) {
        launchIO {
            repository.toggleFavorite(cycle.id, !cycle.isSavedFavorite)
        }
    }

    fun updateCycleNotes(cycleId: Long, notes: String) {
        launchIO {
            repository.updateCycleNotes(cycleId, notes)
        }
    }

    fun deleteCycle(cycle: LunarCycleEntity) {
        launchIO {
            if (_selectedCycleId.value == cycle.id) {
                _selectedCycleId.value = null
            }
            repository.deleteCycle(cycle)
        }
    }

    fun clearAllCycles() {
        launchIO {
            _selectedCycleId.value = null
            repository.clearAllCycles()
        }
    }

    fun dismissStatus() {
        _uiState.value = LunarCycleUiState.Idle
    }

    class Factory(
        private val application: Application? = null,
        private val customRepository: LunarCycleRepository? = null,
        private val initialLat: Double = 21.4225,
        private val initialLon: Double = 39.8262,
        private val initialAltitudeMeters: Double = 277.0,
        private val initialLocationName: String = "Makkah, Saudi Arabia"
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LunarCycleViewModel::class.java)) {
                val repo = customRepository ?: run {
                    val app = requireNotNull(application) {
                        "Application or customRepository must be provided to LunarCycleViewModel.Factory"
                    }
                    val db = AppDatabase.getDatabase(app)
                    LunarCycleRepository(db.lunarCycleDao())
                }
                return LunarCycleViewModel(
                    repository = repo,
                    initialLat = initialLat,
                    initialLon = initialLon,
                    initialAltitudeMeters = initialAltitudeMeters,
                    initialLocationName = initialLocationName
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class ${modelClass.name}")
        }
    }
}
