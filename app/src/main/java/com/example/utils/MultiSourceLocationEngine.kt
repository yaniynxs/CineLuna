package com.example.utils

import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object MultiSourceLocationEngine {
    private val geocodeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    enum class LocationSourceType(val displayName: String, val icon: String) {
        HYBRID_COMBINED("Hybrid Combined (GPS + BTS + Wi-Fi)", "🌐"),
        GPS_SATELLITE("GPS Satellite Constellation", "🛰️"),
        CELLULAR_BTS("Cellular BTS Base Station", "📡"),
        WIFI_NETWORK("Wi-Fi Network Positioning", "📶"),
        MANUAL_PRESET("Manual Station Override", "📍")
    }

    data class LocationTelemetry(
        val latitude: Double,
        val longitude: Double,
        val altitude: Double = 0.0,
        val accuracyMeters: Float = 10f,
        val sourceType: LocationSourceType = LocationSourceType.HYBRID_COMBINED,
        val sourceDescription: String = "Combined Multi-Source Location (BTS / Wi-Fi / GPS)",
        val cityName: String = "Auto-Resolved Station",
        val countryName: String = "",
        val timestamp: Long = System.currentTimeMillis(),
        val isLive: Boolean = true
    )

    private val _currentTelemetry = MutableStateFlow(
        LocationTelemetry(
            latitude = -6.2088,
            longitude = 106.8456,
            altitude = 12.0,
            accuracyMeters = 8.5f,
            sourceType = LocationSourceType.HYBRID_COMBINED,
            sourceDescription = "Combined Multi-Source Signal (BTS + Wi-Fi + GPS)",
            cityName = "Jakarta (Default Observatory)",
            countryName = "Indonesia",
            isLive = false
        )
    )
    val currentTelemetry: StateFlow<LocationTelemetry> = _currentTelemetry.asStateFlow()

    private val _isAcquiring = MutableStateFlow(false)
    val isAcquiring: StateFlow<Boolean> = _isAcquiring.asStateFlow()

    /**
     * Executes adaptive multi-source combined location acquisition.
     * Evaluates GPS satellite constellation, mobile cellular BTS signals, and Wi-Fi networks.
     */
    fun acquireCombinedLocation(
        context: Context,
        onSuccess: (LocationTelemetry) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        _isAcquiring.value = true
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (locationManager == null) {
                _isAcquiring.value = false
                onError("Location Manager unavailable on this device")
                return
            }

            val hasFine = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED

            if (!hasFine && !hasCoarse) {
                _isAcquiring.value = false
                val deniedTelemetry = _currentTelemetry.value.copy(
                    sourceDescription = "Permission Denied — Using Preset Coordinates",
                    isLive = false
                )
                _currentTelemetry.value = deniedTelemetry
                onError("Location permission not granted. Please allow location access to auto-detect nearest BTS/Wi-Fi/GPS.")
                return
            }

            val isGpsEnabled = try { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) } catch (_: Exception) { false }
            val isNetworkEnabled = try { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) } catch (_: Exception) { false }
            val isPassiveEnabled = try { locationManager.isProviderEnabled(LocationManager.PASSIVE_PROVIDER) } catch (_: Exception) { false }

            // 1. Gather all last known candidate locations from all available providers
            val candidates = mutableListOf<Pair<Location, LocationSourceType>>()

            if (isGpsEnabled && hasFine) {
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let {
                    candidates.add(it to LocationSourceType.GPS_SATELLITE)
                }
            }

            if (isNetworkEnabled) {
                locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)?.let {
                    // Network provider uses cellular BTS signals + Wi-Fi SSID database
                    val type = if (it.accuracy < 25f) LocationSourceType.WIFI_NETWORK else LocationSourceType.CELLULAR_BTS
                    candidates.add(it to type)
                }
            }

            if (isPassiveEnabled) {
                locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)?.let {
                    candidates.add(it to LocationSourceType.HYBRID_COMBINED)
                }
            }

            // 2. Select the most accurate and recent location if available
            val bestCandidate = candidates.minByOrNull { (loc, _) ->
                val ageSeconds = (System.currentTimeMillis() - loc.time) / 1000.0
                // Score based on accuracy and recency penalty
                loc.accuracy + (ageSeconds * 0.05).toFloat()
            }

            if (bestCandidate != null) {
                val (loc, sourceType) = bestCandidate
                val fallbackCity = "Coordinates (${String.format(Locale.US, "%.2f, %.2f", loc.latitude, loc.longitude)})"
                val description = when (sourceType) {
                    LocationSourceType.GPS_SATELLITE -> "GPS Satellite Fix (Accuracy ±${loc.accuracy.toInt()}m)"
                    LocationSourceType.CELLULAR_BTS -> "Nearest Cellular BTS Tower (Accuracy ±${loc.accuracy.toInt()}m)"
                    LocationSourceType.WIFI_NETWORK -> "Wi-Fi Access Point Network (Accuracy ±${loc.accuracy.toInt()}m)"
                    LocationSourceType.HYBRID_COMBINED -> "Combined Hybrid Lock (BTS + Wi-Fi + GPS)"
                    LocationSourceType.MANUAL_PRESET -> "Manual Station Preset"
                }

                val telemetry = LocationTelemetry(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    altitude = loc.altitude,
                    accuracyMeters = loc.accuracy,
                    sourceType = sourceType,
                    sourceDescription = description,
                    cityName = fallbackCity,
                    countryName = "",
                    timestamp = loc.time,
                    isLive = true
                )
                _currentTelemetry.value = telemetry
                _isAcquiring.value = false
                onSuccess(telemetry)
                resolveCityNameAsync(context.applicationContext, loc.latitude, loc.longitude, telemetry.timestamp)
            } else {
                // 3. Trigger live multi-provider listener update if last known is stale or unavailable
                val providerQueue = buildList {
                    if (isNetworkEnabled) add(LocationManager.NETWORK_PROVIDER)
                    if (isGpsEnabled && hasFine) add(LocationManager.GPS_PROVIDER)
                }

                if (providerQueue.isNotEmpty()) {
                    val executor = ContextCompat.getMainExecutor(context)

                    fun requestFromProvider(providerIndex: Int) {
                        if (providerIndex >= providerQueue.size) {
                            _isAcquiring.value = false
                            onError("Location provider was unable to acquire coordinates. Using observatory preset.")
                            return
                        }
                        val activeProvider = providerQueue[providerIndex]
                        val completed = AtomicBoolean(false)
                        val cancellationSignal = CancellationSignal()

                        val timeoutJob = geocodeScope.launch {
                            delay(12_000L)
                            if (completed.compareAndSet(false, true)) {
                                try {
                                    cancellationSignal.cancel()
                                } catch (_: Exception) {}
                                geocodeScope.launch(Dispatchers.Main) {
                                    requestFromProvider(providerIndex + 1)
                                }
                            }
                        }

                        val handleLocationResult = { loc: Location? ->
                            if (completed.compareAndSet(false, true)) {
                                timeoutJob.cancel()
                                if (loc != null) {
                                    val type = if (activeProvider == LocationManager.GPS_PROVIDER) {
                                        LocationSourceType.GPS_SATELLITE
                                    } else {
                                        if (loc.accuracy < 25f) LocationSourceType.WIFI_NETWORK else LocationSourceType.CELLULAR_BTS
                                    }
                                    val fallbackCity = "Coordinates (${String.format(Locale.US, "%.2f, %.2f", loc.latitude, loc.longitude)})"
                                    val desc = "Live Combined Signal (${if (type == LocationSourceType.GPS_SATELLITE) "GPS Satellites" else "Cellular BTS + Wi-Fi"}, ±${loc.accuracy.toInt()}m)"

                                    val telemetry = LocationTelemetry(
                                        latitude = loc.latitude,
                                        longitude = loc.longitude,
                                        altitude = loc.altitude,
                                        accuracyMeters = loc.accuracy,
                                        sourceType = type,
                                        sourceDescription = desc,
                                        cityName = fallbackCity,
                                        countryName = "",
                                        timestamp = loc.time,
                                        isLive = true
                                    )
                                    _currentTelemetry.value = telemetry
                                    _isAcquiring.value = false
                                    onSuccess(telemetry)
                                    resolveCityNameAsync(context.applicationContext, loc.latitude, loc.longitude, telemetry.timestamp)
                                } else {
                                    requestFromProvider(providerIndex + 1)
                                }
                            }
                        }

                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                locationManager.getCurrentLocation(activeProvider, cancellationSignal, executor) { loc ->
                                    handleLocationResult(loc)
                                }
                            } else {
                                @Suppress("DEPRECATION")
                                androidx.core.location.LocationManagerCompat.getCurrentLocation(
                                    locationManager,
                                    activeProvider,
                                    cancellationSignal,
                                    executor,
                                    androidx.core.util.Consumer<Location?> { loc ->
                                        handleLocationResult(loc)
                                    }
                                )
                            }
                        } catch (_: Exception) {
                            timeoutJob.cancel()
                            if (completed.compareAndSet(false, true)) {
                                requestFromProvider(providerIndex + 1)
                            }
                        }
                    }

                    requestFromProvider(0)
                } else {
                    _isAcquiring.value = false
                    onError("Location providers (BTS/Wi-Fi/GPS) are currently offline. Using default observatory coordinates.")
                }
            }
        } catch (e: Exception) {
            _isAcquiring.value = false
            onError("Location acquisition error: ${e.localizedMessage}")
        }
    }

    /**
     * Sets manual coordinates (e.g., from search or observatory selection).
     */
    fun setManualCoordinates(
        context: Context,
        lat: Double,
        lon: Double,
        name: String
    ): LocationTelemetry {
        val fallbackCity = "Coordinates (${String.format(Locale.US, "%.2f, %.2f", lat, lon)})"
        val telemetry = LocationTelemetry(
            latitude = lat,
            longitude = lon,
            altitude = 0.0,
            accuracyMeters = 0.0f,
            sourceType = LocationSourceType.MANUAL_PRESET,
            sourceDescription = "Manual Astronomical Station Override: $name",
            cityName = if (name.isNotBlank()) name else fallbackCity,
            countryName = "",
            timestamp = System.currentTimeMillis(),
            isLive = false
        )
        _currentTelemetry.value = telemetry
        resolveCityNameAsync(context.applicationContext, lat, lon, telemetry.timestamp, preserveCustomCity = name.isNotBlank())
        return telemetry
    }

    /**
     * Resolves human-readable city & country names via Geocoder asynchronously without blocking the UI thread.
     */
    private fun resolveCityNameAsync(
        appContext: Context,
        lat: Double,
        lon: Double,
        requestTimestamp: Long,
        preserveCustomCity: Boolean = false
    ) {
        if (!Geocoder.isPresent()) return

        fun applyAddress(city: String, country: String) {
            val current = _currentTelemetry.value
            if (current.timestamp == requestTimestamp) {
                _currentTelemetry.value = current.copy(
                    cityName = if (preserveCustomCity) current.cityName else city,
                    countryName = country
                )
            }
        }

        try {
            val geocoder = Geocoder(appContext, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geocoder.getFromLocation(lat, lon, 1) { addresses ->
                    if (addresses.isNotEmpty()) {
                        val addr = addresses[0]
                        val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea
                            ?: "Obs. Station (${String.format(Locale.US, "%.2f, %.2f", lat, lon)})"
                        val country = addr.countryName ?: ""
                        applyAddress(city, country)
                    }
                }
            } else {
                geocodeScope.launch {
                    try {
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(lat, lon, 1)
                        if (!addresses.isNullOrEmpty()) {
                            val addr = addresses[0]
                            val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea
                                ?: "Obs. Station (${String.format(Locale.US, "%.2f, %.2f", lat, lon)})"
                            val country = addr.countryName ?: ""
                            applyAddress(city, country)
                        }
                    } catch (_: Exception) {}
                }
            }
        } catch (_: Exception) {}
    }
}
