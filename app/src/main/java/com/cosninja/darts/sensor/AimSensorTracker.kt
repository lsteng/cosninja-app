package com.cosninja.darts.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks device accelerometer Y-axis to determine vertical dart aim coordinate normalized to [0f, 1f].
 *
 * Portrait upright hold:
 * - Tilting phone upward / more vertical (accelY near +9.8 m/s²) aims higher on target (y -> 0.0)
 * - Tilting phone flat / downward (accelY near 0..-2 m/s²) aims lower on target (y -> 1.0)
 * - Comfortable aiming posture (accelY ≈ 4.9 m/s²) maps cleanly to center bullseye (y = 0.5)
 */
class AimSensorTracker(context: Context) : SensorEventListener {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean = accelerometer != null

    private val _rawAccelY = MutableStateFlow(4.9f)
    val rawAccelY: StateFlow<Float> = _rawAccelY.asStateFlow()

    private val _normalizedAimY = MutableStateFlow(0.5f)
    val normalizedAimY: StateFlow<Float> = _normalizedAimY.asStateFlow()

    private var smoothedY = 0.5f
    private var registered = false

    fun start() {
        if (registered || accelerometer == null) return
        registered = sensorManager?.registerListener(
            this,
            accelerometer,
            SensorManager.SENSOR_DELAY_GAME
        ) == true
    }

    fun stop() {
        if (!registered) return
        sensorManager?.unregisterListener(this)
        registered = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val accelY = event.values.getOrNull(1) ?: return
        _rawAccelY.value = accelY

        val targetY = mapAccelYToNormalizedY(accelY)
        // Low-pass filter to reduce hand tremor while keeping fast pitch response
        smoothedY += SMOOTHING_ALPHA * (targetY - smoothedY)
        _normalizedAimY.value = smoothedY.coerceIn(0f, 1f)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val SMOOTHING_ALPHA = 0.28f
        private const val MIN_ACCEL_Y = 0.0f
        private const val MAX_ACCEL_Y = 9.8f

        fun mapAccelYToNormalizedY(accelY: Float): Float {
            val clamped = accelY.coerceIn(MIN_ACCEL_Y, MAX_ACCEL_Y)
            // Higher accelY (phone pitched up) -> smaller normalized Y (top of target)
            return (1f - (clamped - MIN_ACCEL_Y) / (MAX_ACCEL_Y - MIN_ACCEL_Y)).coerceIn(0f, 1f)
        }
    }
}
