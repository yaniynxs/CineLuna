package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.service.CompleteLunarAstronomicalSnapshot
import com.example.data.service.CrescentVisibilityAssessment
import com.example.data.service.LunarAstronomyService
import com.example.data.service.LunarAstronomyServiceProvider
import com.example.data.service.LunarPhaseReport
import com.example.data.service.MoonVisibilityReport
import com.example.utils.MoonPhaseCalculator
import com.example.utils.MoonPhaseInfo
import com.example.utils.UpcomingPhaseEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * UI State envelope for Moon Phase calculations.
 */
sealed class MoonPhaseUiState {
    object Loading : MoonPhaseUiState()
    data class Success(val info: MoonPhaseInfo) : MoonPhaseUiState()
    data class Error(val message: String) : MoonPhaseUiState()
}

/**
 * ViewModel managing business logic and reactive calculation of moon phase data based on
 * geographical coordinates (latitude, longitude) and dates, powered by the service layer.
 */
class MoonPhaseViewModel(
    initialLat: Double = 21.4225, // Default Mecca, Saudi Arabia coordinates
    initialLon: Double = 39.8262,
    initialLocationName: String = "Mecca, Saudi Arabia",
    private val lunarService: LunarAstronomyService = LunarAstronomyServiceProvider.getService()
) : ViewModel() {

    // Inputs: Geographical coordinates & Selected Date
    private val _latitude = MutableStateFlow(initialLat)
    val latitude: StateFlow<Double> = _latitude.asStateFlow()

    private val _longitude = MutableStateFlow(initialLon)
    val longitude: StateFlow<Double> = _longitude.asStateFlow()

    private val _locationName = MutableStateFlow(initialLocationName)
    val locationName: StateFlow<String> = _locationName.asStateFlow()

    private val _selectedDate = MutableStateFlow(Calendar.getInstance())
    val selectedDate: StateFlow<Calendar> = _selectedDate.asStateFlow()

    // Calculated state flows combining inputs
    val moonPhaseInfo: StateFlow<MoonPhaseInfo> = combine(
        _latitude,
        _longitude,
        _selectedDate
    ) { lat, lon, cal ->
        MoonPhaseCalculator.calculateMoonPhase(lat, lon, cal)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MoonPhaseCalculator.calculateMoonPhase(initialLat, initialLon, Calendar.getInstance())
    )

    // Service-layer powered Lunar Phase Report
    val lunarPhaseReport: StateFlow<LunarPhaseReport> = combine(
        _latitude,
        _longitude,
        _selectedDate
    ) { lat, lon, cal ->
        lunarService.calculateLunarPhase(lat, lon, cal.timeInMillis)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = lunarService.calculateLunarPhase(initialLat, initialLon, System.currentTimeMillis())
    )

    // Service-layer powered Moon Visibility Report
    val moonVisibilityReport: StateFlow<MoonVisibilityReport> = combine(
        _latitude,
        _longitude,
        _selectedDate
    ) { lat, lon, cal ->
        lunarService.calculateMoonVisibility(lat, lon, cal.timeInMillis)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = lunarService.calculateMoonVisibility(initialLat, initialLon, System.currentTimeMillis())
    )

    // Service-layer powered Crescent Visibility Assessment
    val crescentAssessment: StateFlow<CrescentVisibilityAssessment> = combine(
        _latitude,
        _longitude,
        _selectedDate
    ) { lat, lon, cal ->
        lunarService.assessCrescentVisibility(lat, lon, cal.timeInMillis)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = lunarService.assessCrescentVisibility(initialLat, initialLon, System.currentTimeMillis())
    )

    // Service-layer powered Complete Astronomical Snapshot
    val completeSnapshot: StateFlow<CompleteLunarAstronomicalSnapshot> = combine(
        _latitude,
        _longitude,
        _selectedDate
    ) { lat, lon, cal ->
        lunarService.getCompleteAstronomicalSnapshot(lat, lon, cal.timeInMillis)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = lunarService.getCompleteAstronomicalSnapshot(initialLat, initialLon, System.currentTimeMillis())
    )

    val upcomingPhaseEvents: StateFlow<List<UpcomingPhaseEvent>> = combine(
        _latitude,
        _longitude,
        _selectedDate
    ) { lat, lon, cal ->
        MoonPhaseCalculator.calculateUpcomingPhases(lat, lon, cal, count = 4)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MoonPhaseCalculator.calculateUpcomingPhases(initialLat, initialLon, Calendar.getInstance(), count = 4)
    )

    val monthlyPhases: StateFlow<List<MoonPhaseInfo>> = combine(
        _latitude,
        _longitude,
        _selectedDate
    ) { lat, lon, cal ->
        MoonPhaseCalculator.calculateMonthlyPhases(
            latitude = lat,
            longitude = lon,
            year = cal.get(Calendar.YEAR),
            monthZeroBased = cal.get(Calendar.MONTH)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val uiState: StateFlow<MoonPhaseUiState> = moonPhaseInfo.map { info ->
        try {
            MoonPhaseUiState.Success(info)
        } catch (e: Exception) {
            MoonPhaseUiState.Error(e.localizedMessage ?: "Calculation error")
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MoonPhaseUiState.Loading
    )

    // User Actions & Mutators

    fun updateLocation(lat: Double, lon: Double, name: String = "") {
        _latitude.value = lat
        _longitude.value = lon
        if (name.isNotBlank()) {
            _locationName.value = name
        }
    }

    fun updateDate(calendar: Calendar) {
        _selectedDate.value = calendar.clone() as Calendar
    }

    fun updateDate(year: Int, monthZeroBased: Int, day: Int) {
        val newCal = (_selectedDate.value.clone() as Calendar).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
        }
        _selectedDate.value = newCal
    }

    fun selectToday() {
        _selectedDate.value = Calendar.getInstance()
    }

    fun nextDay() {
        val newCal = (_selectedDate.value.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 1)
        }
        _selectedDate.value = newCal
    }

    fun previousDay() {
        val newCal = (_selectedDate.value.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -1)
        }
        _selectedDate.value = newCal
    }

    fun nextMonth() {
        val newCal = (_selectedDate.value.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        _selectedDate.value = newCal
    }

    fun previousMonth() {
        val newCal = (_selectedDate.value.clone() as Calendar).apply {
            add(Calendar.MONTH, -1)
        }
        _selectedDate.value = newCal
    }

    /**
     * Factory for constructing MoonPhaseViewModel with custom initial parameters.
     */
    class Factory(
        private val initialLat: Double = 21.4225,
        private val initialLon: Double = 39.8262,
        private val locationName: String = "Mecca, Saudi Arabia",
        private val lunarService: LunarAstronomyService = LunarAstronomyServiceProvider.getService()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MoonPhaseViewModel::class.java)) {
                return MoonPhaseViewModel(initialLat, initialLon, locationName, lunarService) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class ${modelClass.name}")
        }
    }
}
