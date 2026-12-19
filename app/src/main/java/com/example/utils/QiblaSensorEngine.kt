package com.example.utils

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.*

/**
 * Sensor engine for calculating real-time Qibla orientation, device tilt,
 * magnetic declination, and Kaaba alignment status.
 */
class QiblaSensorEngine(private val context: Context) : SensorEventListener {

    data class QiblaCompassState(
        val deviceHeading: Float = 0f,           // Smoothed azimuth (0..360)
        val qiblaBearing: Float = 0f,            // Target bearing to Kaaba (0..360)
        val relativeAngle: Float = 0f,           // Difference: (qiblaBearing - heading + 360) % 360
        val isAligned: Boolean = false,          // Within alignment threshold
        val alignmentTolerance: Float = 3.5f,    // Degrees tolerance for alignment
        val pitch: Float = 0f,                   // Pitch tilt (-90..+90)
        val roll: Float = 0f,                    // Roll tilt (-180..+180)
        val isDeviceFlat: Boolean = true,        // Within +/- 15 deg of level
        val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
        val distanceKm: Double = 0.0,
        val distanceMiles: Double = 0.0,
        val cardinalDirection: String = "N",
        val trueNorthOffset: Float = 0f,         // Magnetic declination in degrees
        val userLatitude: Double = 0.0,
        val userLongitude: Double = 0.0,
        val hasSensor: Boolean = true
    )

    companion object {
        const val KAABA_LATITUDE = 21.422487
        const val KAABA_LONGITUDE = 39.826206

        /**
         * Computes Great-Circle geodesic initial bearing towards Kaaba.
         */
        fun calculateGeodesicQibla(lat: Double, lon: Double): Double {
            val lat1 = Math.toRadians(lat)
            val lon1 = Math.toRadians(lon)
            val lat2 = Math.toRadians(KAABA_LATITUDE)
            val lon2 = Math.toRadians(KAABA_LONGITUDE)

            val dLon = lon2 - lon1
            val y = sin(dLon)
            val x = cos(lat1) * tan(lat2) - sin(lat1) * cos(dLon)
            var bearing = Math.toDegrees(atan2(y, x))
            return (bearing + 360.0) % 360.0
        }

        /**
         * Computes distance to Kaaba in kilometers via Haversine.
         */
        fun calculateKaabaDistanceKm(lat: Double, lon: Double): Double {
            val lat1 = Math.toRadians(lat)
            val lon1 = Math.toRadians(lon)
            val lat2 = Math.toRadians(KAABA_LATITUDE)
            val lon2 = Math.toRadians(KAABA_LONGITUDE)

            val dLat = lat2 - lat1
            val dLon = lon2 - lon1

            val a = sin(dLat / 2.0).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2.0).pow(2)
            val c = 2.0 * atan2(sqrt(a.coerceAtLeast(0.0)), sqrt((1.0 - a).coerceAtLeast(0.0)))
            return 6371.0 * c
        }

        fun getCardinalName(degrees: Double): String {
            val cardinals = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
            val index = ((degrees + 11.25) / 22.5).toInt() % 16
            return cardinals[index]
        }
    }

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _compassState = MutableStateFlow(QiblaCompassState())
    val compassState: StateFlow<QiblaCompassState> = _compassState.asStateFlow()

    private var rotationVectorSensor: Sensor? = null
    private var accelerometerSensor: Sensor? = null
    private var magnetometerSensor: Sensor? = null

    private val rotationMatrix = FloatArray(9)
    private val remappedRotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    private val accelerometerReading = FloatArray(3)
    private val magnetometerReading = FloatArray(3)
    private var hasAccelerometer = false
    private var hasMagnetometer = false

    private var currentLat = 0.0
    private var currentLon = 0.0
    private var magneticDeclination = 0f
    private var wasAlignedLastFrame = false

    init {
        rotationVectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        if (rotationVectorSensor == null) {
            accelerometerSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            magnetometerSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        }
        val hasAnySensor = rotationVectorSensor != null || (accelerometerSensor != null && magnetometerSensor != null)
        _compassState.value = _compassState.value.copy(hasSensor = hasAnySensor)
    }

    fun setLocation(latitude: Double, longitude: Double) {
        val safeLat = if (latitude.isFinite()) latitude.coerceIn(-90.0, 90.0) else 0.0
        val safeLon = if (longitude.isFinite()) longitude.coerceIn(-180.0, 180.0) else 0.0
        currentLat = safeLat
        currentLon = safeLon

        // Calculate magnetic declination to get True North
        try {
            val geoField = GeomagneticField(
                safeLat.toFloat(),
                safeLon.toFloat(),
                0f,
                System.currentTimeMillis()
            )
            magneticDeclination = if (geoField.declination.isFinite()) geoField.declination else 0f
        } catch (_: Exception) {
            magneticDeclination = 0f
        }

        val bearing = calculateGeodesicQibla(safeLat, safeLon)
        val distKm = calculateKaabaDistanceKm(safeLat, safeLon)
        val distMi = distKm * 0.621371

        _compassState.value = _compassState.value.copy(
            qiblaBearing = bearing.toFloat(),
            distanceKm = distKm,
            distanceMiles = distMi,
            cardinalDirection = getCardinalName(bearing),
            trueNorthOffset = magneticDeclination,
            userLatitude = safeLat,
            userLongitude = safeLon
        )
        updateRelativeAngle(_compassState.value.deviceHeading)
    }

    private var activeListenerCount = 0

    @Synchronized
    fun startListening() {
        val mgr = sensorManager ?: return
        val wasIdle = activeListenerCount == 0
        activeListenerCount++
        if (!wasIdle) return

        try {
            rotationVectorSensor?.let {
                mgr.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                return
            }

            accelerometerSensor?.let {
                mgr.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
            magnetometerSensor?.let {
                mgr.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        } catch (_: Exception) {
            // Device policy or sensor service restriction; retain hasSensor state cleanly
        }
    }

    @Synchronized
    fun stopListening() {
        if (activeListenerCount > 0) {
            activeListenerCount--
        }
        if (activeListenerCount == 0) {
            try {
                sensorManager?.unregisterListener(this)
            } catch (_: Exception) {}
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val values = event?.values ?: return
        if (values.size < 3) return
        for (i in 0 until minOf(values.size, 4)) {
            if (!values[i].isFinite()) return
        }

        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
                processOrientationMatrix(event.accuracy)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(values, 0, accelerometerReading, 0, 3)
                hasAccelerometer = true
                if (hasMagnetometer) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelerometerReading, magnetometerReading)) {
                        processOrientationMatrix(event.accuracy)
                    }
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(values, 0, magnetometerReading, 0, 3)
                hasMagnetometer = true
                if (hasAccelerometer) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelerometerReading, magnetometerReading)) {
                        processOrientationMatrix(event.accuracy)
                    }
                }
            }
        }
    }

    private fun getCurrentDisplayRotation(): Int {
        return try {
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        } catch (_: Exception) {
            Surface.ROTATION_0
        }
    }

    private fun processOrientationMatrix(sensorAccuracy: Int) {
        val (axisX, axisY) = when (getCurrentDisplayRotation()) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        val activeMatrix = if (SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedRotationMatrix)) {
            remappedRotationMatrix
        } else {
            rotationMatrix
        }
        SensorManager.getOrientation(activeMatrix, orientation)
        if (!orientation[0].isFinite() || !orientation[1].isFinite() || !orientation[2].isFinite()) return

        // Azimuth in radians -> convert to degrees (0..360)
        var azimuthDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
        azimuthDeg = (azimuthDeg + 360f) % 360f

        // Adjust for magnetic declination to get True North
        val trueAzimuth = (azimuthDeg + magneticDeclination + 360f) % 360f

        val pitchDeg = Math.toDegrees(orientation[1].toDouble()).toFloat()
        val rollDeg = Math.toDegrees(orientation[2].toDouble()).toFloat()

        // Low-pass filter for smooth UI needle with circular interpolation
        val currentHeading = _compassState.value.deviceHeading
        val smoothedHeading = smoothAngle(currentHeading, trueAzimuth, 0.18f)

        val isFlat = abs(pitchDeg) <= 20f && abs(rollDeg) <= 20f

        _compassState.value = _compassState.value.copy(
            deviceHeading = smoothedHeading,
            pitch = pitchDeg,
            roll = rollDeg,
            isDeviceFlat = isFlat,
            accuracy = sensorAccuracy
        )

        updateRelativeAngle(smoothedHeading)
    }

    private fun updateRelativeAngle(heading: Float) {
        val qibla = _compassState.value.qiblaBearing
        val rawDiff = (qibla - heading + 360f) % 360f
        
        // Offset range -180 to +180
        val offset = if (rawDiff > 180f) rawDiff - 360f else rawDiff
        val isAligned = abs(offset) <= _compassState.value.alignmentTolerance

        if (isAligned && !wasAlignedLastFrame) {
            triggerHapticPulse()
        }
        wasAlignedLastFrame = isAligned

        _compassState.value = _compassState.value.copy(
            relativeAngle = rawDiff,
            isAligned = isAligned
        )
    }

    private fun smoothAngle(current: Float, target: Float, factor: Float): Float {
        var diff = target - current
        while (diff < -180f) diff += 360f
        while (diff > 180f) diff -= 360f
        return (current + factor * diff + 360f) % 360f
    }

    fun triggerHapticPulse() {
        try {
            vibrator?.let { v ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(50)
                }
            }
        } catch (e: Exception) {
            // Ignore if vibration permissions are disabled
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        _compassState.value = _compassState.value.copy(accuracy = accuracy)
    }
}
