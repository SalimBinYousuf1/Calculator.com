package com.example.core.sensors

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Detects intentional device shakes from accelerometer events while ignoring
 * slow orientation tilts and single accidental taps.
 */
class ShakeDetector(
    private val onShake: () -> Unit,
    private val gForceThreshold: Float = 2.0f,
    private val slopTimeWindowMs: Long = 750L,
    private val minPeakIntervalMs: Long = 100L,
    private val cooldownMs: Long = 1000L,
    private val requiredPeaks: Int = 2
) : SensorEventListener {

    private var peakCount = 0
    private var windowStartMs = 0L
    private var lastPeakMs = 0L
    private var lastTriggerMs = 0L

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val values = event.values
        if (values.size < 3) return
        val nowMs = if (event.timestamp > 0L) event.timestamp / 1_000_000L else System.currentTimeMillis()
        onAcceleration(values[0], values[1], values[2], nowMs)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun onAcceleration(x: Float, y: Float, z: Float, timestampMs: Long) {
        val gX = x / SensorManager.GRAVITY_EARTH
        val gY = y / SensorManager.GRAVITY_EARTH
        val gZ = z / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

        if (gForce < gForceThreshold) return

        if (lastTriggerMs != 0L && timestampMs - lastTriggerMs < cooldownMs) {
            return
        }

        if (windowStartMs == 0L || timestampMs - windowStartMs > slopTimeWindowMs) {
            windowStartMs = timestampMs
            lastPeakMs = timestampMs
            peakCount = 1
            return
        }

        if (timestampMs - lastPeakMs >= minPeakIntervalMs) {
            lastPeakMs = timestampMs
            peakCount++
            if (peakCount >= requiredPeaks) {
                peakCount = 0
                windowStartMs = 0L
                lastPeakMs = 0L
                lastTriggerMs = timestampMs
                onShake()
            }
        }
    }

    fun reset() {
        peakCount = 0
        windowStartMs = 0L
        lastPeakMs = 0L
    }
}
