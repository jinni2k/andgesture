package com.jinni.andgesture.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Detects physical taps on the device using the linear acceleration sensor.
 * Reports each confirmed tap via [onTapDetected] callback with System.currentTimeMillis().
 *
 * Tune [TAP_THRESHOLD_MS2] and [DEBOUNCE_MS] based on real-device testing.
 */
class TapDetector(
    private val context: Context,
    private val onTapDetected: (timestampMs: Long) -> Unit
) : SensorEventListener {

    companion object {
        // Acceleration magnitude threshold (m/s²) to register as a tap
        // ~10-15 is a light knock; raise if walking triggers false positives
        private const val TAP_THRESHOLD_MS2 = 12.0f
        // Minimum ms between two consecutive valid taps (debounce)
        private const val DEBOUNCE_MS = 150L
    }

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var lastTapTimeMs = 0L

    fun start() {
        sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        sensorManager?.registerListener(
            this,
            accelerometer,
            SensorManager.SENSOR_DELAY_GAME
        )
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        sensorManager = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        val magnitude = sqrt(
            event.values[0] * event.values[0] +
            event.values[1] * event.values[1] +
            event.values[2] * event.values[2]
        )

        if (magnitude > TAP_THRESHOLD_MS2) {
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastTapTimeMs > DEBOUNCE_MS) {
                lastTapTimeMs = nowMs
                onTapDetected(nowMs)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
