package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.view.Surface
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class MagneticStatus {
    UNKNOWN,
    NOMINAL,
    INTERFERENCE_LOW,
    INTERFERENCE_HIGH,
}

enum class SensorAccuracy(val label: String, val estimatedErrorDegrees: Int) {
    HIGH("HIGH", 2),
    MEDIUM("MEDIUM", 5),
    LOW("LOW", 15),
    UNRELIABLE("UNRELIABLE", 30),
}

enum class GpsStatus {
    PERMISSION_REQUIRED,
    SEARCHING,
    LOCKED,
    UNAVAILABLE,
}

enum class HapticCue {
    CARDINAL,
    STEP_15,
}

data class HapticEvaluation(
    val cue: HapticCue?,
    val updatedAnchorDegrees: Float?,
)

data class CompassUiState(
    val azimuthDegrees: Float = 0f,
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f,
    val cardinalDirection: String = "N",
    val estimatedErrorDegrees: Int = 2,
    val magneticFieldMicroTesla: Float = 0f,
    val magneticStatus: MagneticStatus = MagneticStatus.UNKNOWN,
    val isMagneticInterference: Boolean = false,
    val sensorAccuracy: SensorAccuracy = SensorAccuracy.HIGH,
    val needsCalibration: Boolean = false,
    val isCalibrationDismissed: Boolean = false,
    val usingRotationVector: Boolean = true,
    val hasCompassHardware: Boolean = true,
    val displayRotation: Int = Surface.ROTATION_0,
    val gpsStatus: GpsStatus = GpsStatus.PERMISSION_REQUIRED,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val locationAccuracyMeters: Float? = null,
    val hapticsEnabled: Boolean = true,
    val isLevel: Boolean = true,
)

object CompassMath {
    const val ALPHA: Float = 0.18f
    const val MAGNETIC_LOW_THRESHOLD_UT: Float = 15f
    const val MAGNETIC_HIGH_THRESHOLD_UT: Float = 75f
    private const val HAPTIC_TRIGGER_WINDOW_DEG: Float = 1.6f
    private const val HAPTIC_HYSTERESIS_DEG: Float = 7.5f

    private val CARDINAL_POINTS = arrayOf(
        "N", "NNE", "NE", "ENE",
        "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW",
        "W", "WNW", "NW", "NNW",
    )

    fun normalizeDegrees(degrees: Float): Float {
        val mod = degrees % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    fun shortestAngleDelta(fromDegrees: Float, toDegrees: Float): Float {
        var delta = (toDegrees - fromDegrees) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    fun smoothAngle(currentDegrees: Float, targetDegrees: Float, alpha: Float = ALPHA): Float {
        val delta = shortestAngleDelta(currentDegrees, targetDegrees)
        return normalizeDegrees(currentDegrees + alpha * delta)
    }

    fun cardinalDirection(degrees: Float): String {
        val normalized = normalizeDegrees(degrees)
        val index = ((normalized / 22.5f).roundToInt()) % 16
        return CARDINAL_POINTS[index]
    }

    fun magneticFieldMagnitude(x: Float, y: Float, z: Float): Float {
        return sqrt(x * x + y * y + z * z)
    }

    fun evaluateMagneticStatus(microTesla: Float): MagneticStatus {
        return when {
            microTesla <= 0f -> MagneticStatus.UNKNOWN
            microTesla < MAGNETIC_LOW_THRESHOLD_UT -> MagneticStatus.INTERFERENCE_LOW
            microTesla > MAGNETIC_HIGH_THRESHOLD_UT -> MagneticStatus.INTERFERENCE_HIGH
            else -> MagneticStatus.NOMINAL
        }
    }

    fun remappedAxesForRotation(surfaceRotation: Int): Pair<Int, Int> {
        return when (surfaceRotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
    }

    fun evaluateHapticCrossing(
        degrees: Float,
        lastFiredMarkDegrees: Float?,
        isInitialSample: Boolean = false,
    ): HapticEvaluation {
        val normalized = normalizeDegrees(degrees)
        val stepIndex = ((normalized / 15f).roundToInt() % 24 + 24) % 24
        val nearestMark = (stepIndex * 15).toFloat()
        val distanceToMark = abs(shortestAngleDelta(normalized, nearestMark))

        if (isInitialSample) {
            val initialAnchor = if (distanceToMark <= HAPTIC_TRIGGER_WINDOW_DEG) nearestMark else null
            return HapticEvaluation(cue = null, updatedAnchorDegrees = initialAnchor)
        }

        if (distanceToMark <= HAPTIC_TRIGGER_WINDOW_DEG &&
            (lastFiredMarkDegrees == null ||
                abs(shortestAngleDelta(lastFiredMarkDegrees, nearestMark)) >= HAPTIC_HYSTERESIS_DEG)
        ) {
            val isCardinal = stepIndex % 6 == 0
            return HapticEvaluation(
                cue = if (isCardinal) HapticCue.CARDINAL else HapticCue.STEP_15,
                updatedAnchorDegrees = nearestMark,
            )
        }

        return HapticEvaluation(cue = null, updatedAnchorDegrees = lastFiredMarkDegrees)
    }

    fun formatSingleCoordinate(value: Double, positiveHemisphere: String, negativeHemisphere: String): String {
        val hemisphere = if (value >= 0) positiveHemisphere else negativeHemisphere
        return String.format(Locale.US, "%.4f° %s", abs(value), hemisphere)
    }
}

class CompassController(
    context: Context,
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager =
        appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager =
        appContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(appContext)

    private val rotationVectorSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometerSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magneticFieldSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _azimuth = MutableStateFlow(0f)
    val azimuth: StateFlow<Float> = _azimuth.asStateFlow()

    private val _state = MutableStateFlow(
        CompassUiState(
            usingRotationVector = rotationVectorSensor != null,
            hasCompassHardware = rotationVectorSensor != null ||
                (accelerometerSensor != null && magneticFieldSensor != null),
            gpsStatus = if (hasLocationPermission()) GpsStatus.SEARCHING else GpsStatus.PERMISSION_REQUIRED,
        ),
    )
    val state: StateFlow<CompassUiState> = _state.asStateFlow()

    private val _hapticCues = MutableSharedFlow<HapticCue>(
        replay = 0,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val hapticCues: SharedFlow<HapticCue> = _hapticCues.asSharedFlow()

    private val rotationMatrix = FloatArray(9)
    private val remappedRotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val accelValues = FloatArray(3)
    private val magValues = FloatArray(3)

    private var hasAccelSample = false
    private var hasMagSample = false
    private var hasInitialHeading = false
    private var smoothedAzimuth = 0f
    private var smoothedPitch = 0f
    private var smoothedRoll = 0f
    private var lastEmittedAzimuth = -1f
    private var lastEmittedDisplayDeg = -1
    private var lastMagneticUiUpdateMs = 0L
    private var lastHapticAnchorDegrees: Float? = null
    private var hasInitializedHaptic = false
    private var lastHapticTimestampMs = 0L
    private var sensorsRegistered = false
    private var locationUpdatesActive = false

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) {
                val rotation = currentDisplayRotation()
                _state.update { it.copy(displayRotation = rotation) }
            }
        }
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            applyLocation(location)
        }
    }

    fun start() {
        val rotation = currentDisplayRotation()
        _state.update {
            it.copy(
                displayRotation = rotation,
                hasCompassHardware = rotationVectorSensor != null ||
                    (accelerometerSensor != null && magneticFieldSensor != null),
                usingRotationVector = rotationVectorSensor != null,
            )
        }
        registerDisplayListener()
        registerSensors()
        refreshLocationTracking()
    }

    fun stop() {
        unregisterSensors()
        unregisterDisplayListener()
        stopLocationUpdates()
    }

    fun onLocationPermissionUpdated() {
        refreshLocationTracking()
    }

    fun toggleHaptics() {
        _state.update { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    }

    fun dismissCalibrationBanner() {
        _state.update { it.copy(isCalibrationDismissed = true) }
    }

    private fun registerDisplayListener() {
        runCatching {
            displayManager.registerDisplayListener(displayListener, null)
        }
    }

    private fun unregisterDisplayListener() {
        runCatching {
            displayManager.unregisterDisplayListener(displayListener)
        }
    }

    private fun registerSensors() {
        if (sensorsRegistered) return
        val hasPrimaryFusion = rotationVectorSensor != null
        val hasFallbackPair = accelerometerSensor != null && magneticFieldSensor != null

        if (!hasPrimaryFusion && !hasFallbackPair) {
            _state.update { it.copy(hasCompassHardware = false) }
            return
        }

        if (hasPrimaryFusion) {
            sensorManager.registerListener(
                this,
                rotationVectorSensor,
                SensorManager.SENSOR_DELAY_GAME,
            )
        } else {
            sensorManager.registerListener(
                this,
                accelerometerSensor,
                SensorManager.SENSOR_DELAY_GAME,
            )
        }

        magneticFieldSensor?.let { mag ->
            sensorManager.registerListener(
                this,
                mag,
                SensorManager.SENSOR_DELAY_GAME,
            )
        }
        sensorsRegistered = true
    }

    private fun unregisterSensors() {
        if (!sensorsRegistered) return
        sensorManager.unregisterListener(this)
        sensorsRegistered = false
    }

    @SuppressLint("MissingPermission")
    fun refreshLocationTracking() {
        if (!hasLocationPermission()) {
            stopLocationUpdates()
            _state.update { it.copy(gpsStatus = GpsStatus.PERMISSION_REQUIRED) }
            return
        }

        val providersEnabled = isAnyLocationProviderEnabled()
        if (!providersEnabled && _state.value.latitude == null) {
            _state.update { it.copy(gpsStatus = GpsStatus.UNAVAILABLE) }
        } else if (_state.value.gpsStatus != GpsStatus.LOCKED) {
            _state.update { it.copy(gpsStatus = GpsStatus.SEARCHING) }
        }

        if (locationUpdatesActive) return

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    applyLocation(location)
                }
            }

        val hasFine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val priority = if (hasFine) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val request = LocationRequest.Builder(priority, 10_000L)
            .setMinUpdateIntervalMillis(4_000L)
            .setMaxUpdateDelayMillis(15_000L)
            .build()

        runCatching {
            fusedLocationClient.requestLocationUpdates(
                request,
                locationCallback,
                Looper.getMainLooper(),
            )
            locationUpdatesActive = true
        }.onFailure {
            _state.update { it.copy(gpsStatus = GpsStatus.UNAVAILABLE) }
        }
    }

    private fun stopLocationUpdates() {
        if (!locationUpdatesActive) return
        runCatching {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
        locationUpdatesActive = false
    }

    private fun applyLocation(location: Location) {
        _state.update {
            it.copy(
                gpsStatus = GpsStatus.LOCKED,
                latitude = location.latitude,
                longitude = location.longitude,
                altitudeMeters = if (location.hasAltitude()) location.altitude else null,
                locationAccuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
            )
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                val safeVector = if (event.values.size > 4) {
                    event.values.copyOf(4)
                } else {
                    event.values
                }
                SensorManager.getRotationMatrixFromVector(rotationMatrix, safeVector)
                processRotationMatrix()
            }

            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, accelValues, 0, minOf(event.values.size, 3))
                hasAccelSample = true
                if (rotationVectorSensor == null && hasMagSample) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)) {
                        processRotationMatrix()
                    }
                }
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, magValues, 0, minOf(event.values.size, 3))
                hasMagSample = true

                val magnitude = CompassMath.magneticFieldMagnitude(
                    magValues[0],
                    magValues[1],
                    magValues[2],
                )
                val status = CompassMath.evaluateMagneticStatus(magnitude)
                val interference = status == MagneticStatus.INTERFERENCE_HIGH ||
                    status == MagneticStatus.INTERFERENCE_LOW

                val nowMs = SystemClock.elapsedRealtime()
                val interferenceChanged = interference != _state.value.isMagneticInterference
                if (interferenceChanged || nowMs - lastMagneticUiUpdateMs >= 200L) {
                    lastMagneticUiUpdateMs = nowMs
                    _state.update { current ->
                        val errorDeg = if (interference) {
                            maxOf(current.sensorAccuracy.estimatedErrorDegrees, 15)
                        } else {
                            current.sensorAccuracy.estimatedErrorDegrees
                        }
                        current.copy(
                            magneticFieldMicroTesla = magnitude,
                            magneticStatus = status,
                            isMagneticInterference = interference,
                            estimatedErrorDegrees = errorDeg,
                        )
                    }
                }

                if (rotationVectorSensor == null && hasAccelSample) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)) {
                        processRotationMatrix()
                    }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD ||
            (sensor.type == Sensor.TYPE_ROTATION_VECTOR && magneticFieldSensor == null)
        ) {
            val mapped = when (accuracy) {
                SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> SensorAccuracy.HIGH
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> SensorAccuracy.MEDIUM
                SensorManager.SENSOR_STATUS_ACCURACY_LOW -> SensorAccuracy.LOW
                else -> SensorAccuracy.UNRELIABLE
            }
            val needsCal = mapped == SensorAccuracy.LOW || mapped == SensorAccuracy.UNRELIABLE
            _state.update { current ->
                val errorDeg = if (current.isMagneticInterference) {
                    maxOf(mapped.estimatedErrorDegrees, 15)
                } else {
                    mapped.estimatedErrorDegrees
                }
                current.copy(
                    sensorAccuracy = mapped,
                    estimatedErrorDegrees = errorDeg,
                    needsCalibration = needsCal,
                    isCalibrationDismissed = if (!needsCal) false else current.isCalibrationDismissed,
                )
            }
        }
    }

    private fun processRotationMatrix() {
        val displayRot = currentDisplayRotation()
        val (axisX, axisY) = CompassMath.remappedAxesForRotation(displayRot)
        val remappedOk = SensorManager.remapCoordinateSystem(
            rotationMatrix,
            axisX,
            axisY,
            remappedRotationMatrix,
        )
        val matrixForOrientation = if (remappedOk) remappedRotationMatrix else rotationMatrix
        SensorManager.getOrientation(matrixForOrientation, orientationAngles)

        val rawAzimuth = CompassMath.normalizeDegrees(
            Math.toDegrees(orientationAngles[0].toDouble()).toFloat(),
        )
        val rawPitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
        val rawRoll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

        if (!hasInitialHeading) {
            smoothedAzimuth = rawAzimuth
            smoothedPitch = rawPitch
            smoothedRoll = rawRoll
            hasInitialHeading = true
        } else {
            smoothedAzimuth = CompassMath.smoothAngle(
                currentDegrees = smoothedAzimuth,
                targetDegrees = rawAzimuth,
                alpha = CompassMath.ALPHA,
            )
            smoothedPitch += CompassMath.ALPHA * (rawPitch - smoothedPitch)
            smoothedRoll += CompassMath.ALPHA * (rawRoll - smoothedRoll)
        }

        if (lastEmittedAzimuth < 0f ||
            abs(CompassMath.shortestAngleDelta(lastEmittedAzimuth, smoothedAzimuth)) >= 0.08f
        ) {
            lastEmittedAzimuth = smoothedAzimuth
            _azimuth.value = smoothedAzimuth
        }

        val displayDeg = (smoothedAzimuth.roundToInt() % 360 + 360) % 360
        val currentState = _state.value
        val tiltChanged = abs(currentState.pitchDegrees - smoothedPitch) >= 0.4f ||
            abs(currentState.rollDegrees - smoothedRoll) >= 0.4f
        if (displayDeg != lastEmittedDisplayDeg ||
            tiltChanged ||
            currentState.displayRotation != displayRot
        ) {
            lastEmittedDisplayDeg = displayDeg
            _state.update { current ->
                current.copy(
                    azimuthDegrees = smoothedAzimuth,
                    pitchDegrees = smoothedPitch,
                    rollDegrees = smoothedRoll,
                    cardinalDirection = CompassMath.cardinalDirection(smoothedAzimuth),
                    displayRotation = displayRot,
                    isLevel = abs(smoothedPitch) <= 3.0f && abs(smoothedRoll) <= 3.0f,
                )
            }
        }

        maybeEmitHaptic(smoothedAzimuth, _state.value.hapticsEnabled)
    }

    private fun maybeEmitHaptic(azimuthDegrees: Float, hapticsEnabled: Boolean) {
        val evaluation = CompassMath.evaluateHapticCrossing(
            degrees = azimuthDegrees,
            lastFiredMarkDegrees = lastHapticAnchorDegrees,
            isInitialSample = !hasInitializedHaptic,
        )
        hasInitializedHaptic = true
        lastHapticAnchorDegrees = evaluation.updatedAnchorDegrees
        val cue = evaluation.cue ?: return
        if (!hapticsEnabled) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastHapticTimestampMs < 110L) return
        lastHapticTimestampMs = now
        _hapticCues.tryEmit(cue)
    }

    private fun currentDisplayRotation(): Int {
        return displayManager.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun isAnyLocationProviderEnabled(): Boolean {
        return runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }
}

class CompassViewModel(application: Application) : AndroidViewModel(application) {
    val controller = CompassController(application)
    val azimuth: StateFlow<Float> = controller.azimuth
    val state: StateFlow<CompassUiState> = controller.state
    val hapticCues: SharedFlow<HapticCue> = controller.hapticCues

    fun start() = controller.start()
    fun stop() = controller.stop()
    fun onLocationPermissionUpdated() = controller.onLocationPermissionUpdated()
    fun toggleHaptics() = controller.toggleHaptics()
    fun dismissCalibrationBanner() = controller.dismissCalibrationBanner()

    override fun onCleared() {
        controller.stop()
        super.onCleared()
    }
}
