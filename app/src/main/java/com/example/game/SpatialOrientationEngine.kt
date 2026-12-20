package com.example.game

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class DeviceOrientation(
    val yawDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val sensorActive: Boolean = false
)

/**
 * Tracks real 3D phone orientation (Rotation Vector -> Gyroscope fallback) remapped cleanly
 * for BOTH normal landscape (ROTATION_90) and flipped/reverse landscape (ROTATION_270).
 * This keeps AR wall drones and multiplayer opponents anchored in real 3D world space!
 */
class SpatialOrientationEngine(private val context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationVectorSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val lastAccel = FloatArray(3)
    private val lastMag = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false

    private var smoothYaw = 0f
    private var smoothPitch = 0f
    private var initialized = false; private var lastEventNs = 0L
    private var pendingRecenter = false
    private var fallbackOffsetYaw = 0f
    private var fallbackOffsetPitch = 0f
    var invertPitch: Boolean = false
    var sensitivity: Float = 1.0f

    private val _orientation = MutableStateFlow(DeviceOrientation())
    val orientation: StateFlow<DeviceOrientation> = _orientation.asStateFlow()

    val hasHardwareSensor: Boolean
        get() = rotationVectorSensor != null || (accelSensor != null && magSensor != null)

    fun start() {
        if (rotationVectorSensor != null) {
            sensorManager.registerListener(this, rotationVectorSensor, 8000)
        } else {
            accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            magSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    fun applyManualDrag(deltaXDeg: Float, deltaYDeg: Float) {
        fallbackOffsetYaw = normalizeAngleDeg(fallbackOffsetYaw + deltaXDeg * sensitivity)
        fallbackOffsetPitch = (fallbackOffsetPitch + deltaYDeg * sensitivity).coerceIn(-65f, 65f)
        if (!_orientation.value.sensorActive) {
            _orientation.value = DeviceOrientation(
                yawDeg = fallbackOffsetYaw,
                pitchDeg = fallbackOffsetPitch,
                sensorActive = false
            )
        }
    }

    fun recenter(): Pair<Float, Float> {
        if (!initialized) pendingRecenter = true
        val current = _orientation.value
        return current.yawDeg to current.pitchDeg
    }

    override fun onSensorChanged(event: SensorEvent) {
        val computed = when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                true
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, lastAccel, 0, 3)
                hasAccel = true
                hasAccel && hasMag && SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, lastMag, 0, 3)
                hasMag = true
                hasAccel && hasMag && SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)
            }
            else -> false
        }
        if (!computed) return

        // Camera forward vector (-Z device axis) in world coordinates.
        // Stable when facing a wall in either landscape direction: yaw is the
        // compass heading of the camera and pitch is its elevation.
        val forwardEast = -rotationMatrix[2]
        val forwardNorth = -rotationMatrix[5]
        val forwardUp = -rotationMatrix[8]
        val rawYaw = Math.toDegrees(kotlin.math.atan2(forwardEast.toDouble(), forwardNorth.toDouble())).toFloat()
        var rawPitch = Math.toDegrees(kotlin.math.asin(forwardUp.coerceIn(-1f, 1f).toDouble())).toFloat()
        if (invertPitch) rawPitch = -rawPitch

        if (!initialized) {
            smoothYaw = rawYaw
            smoothPitch = rawPitch
            initialized = true
            if (pendingRecenter) { fallbackOffsetYaw = normalizeAngleDeg(-smoothYaw); fallbackOffsetPitch = -smoothPitch; pendingRecenter = false }
        } else {
            val yawDelta = shortestAngleDelta(smoothYaw, rawYaw)
            val pitchDelta = rawPitch - smoothPitch
            val deltaMag = kotlin.math.max(kotlin.math.abs(yawDelta), kotlin.math.abs(pitchDelta))
            val dtSec = if (lastEventNs == 0L) 0.008f else ((event.timestamp - lastEventNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f); lastEventNs = event.timestamp; val tauSec = when { deltaMag < 0.6f -> 0.042f; deltaMag < 2.5f -> 0.030f; else -> 0.020f }; val alpha = if (deltaMag < 0.012f) 0f else (1f - kotlin.math.exp(-dtSec / tauSec))
            smoothYaw = normalizeAngleDeg(smoothYaw + yawDelta * alpha)
            smoothPitch = (smoothPitch + pitchDelta * alpha).coerceIn(-75f, 75f)
        }

        _orientation.value = DeviceOrientation(
            yawDeg = normalizeAngleDeg(smoothYaw + fallbackOffsetYaw),
            pitchDeg = (smoothPitch + fallbackOffsetPitch).coerceIn(-75f, 75f),
            sensorActive = true
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    @Suppress("DEPRECATION")
    private fun getCurrentDisplayRotation(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display?.rotation ?: Surface.ROTATION_90
            } else {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                wm.defaultDisplay.rotation
            }
        } catch (_: Exception) {
            Surface.ROTATION_90
        }
    }

    companion object {
        fun normalizeAngleDeg(angle: Float): Float {
            var a = angle % 360f
            if (a > 180f) a -= 360f
            if (a < -180f) a += 360f
            return a
        }

        fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
            return normalizeAngleDeg(toDeg - fromDeg)
        }

        fun isWithinFov(targetDeltaYaw: Float, targetDeltaPitch: Float, halfFovDeg: Float = 38f): Boolean {
            return abs(targetDeltaYaw) <= halfFovDeg && abs(targetDeltaPitch) <= halfFovDeg
        }
    }
}
