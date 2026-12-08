package com.example.core.sensors

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import kotlin.math.abs

/**
 * Detects when a user holding the phone in landscape (or tilted flat in hand)
 * pivots/lifts the top edge upward into an upright portrait posture while keeping
 * the base of the phone steady in hand.
 *
 * Requires seeing a non-upright / landscape baseline first so opening Advanced mode
 * while already holding the phone upright does not immediately bounce back.
 */
class LiftToPortraitDetector(
    private val onLiftToPortrait: () -> Unit,
    private val nonUprightMaxY: Float = 5.0f,
    private val minBaselineHoldMs: Long = 120L,
    private val uprightMinY: Float = 6.8f,
    private val uprightMinHoldMs: Long = 110L,
    private val cooldownMs: Long = 1200L
) : SensorEventListener {

    private var nonUprightStartMs: Long = 0L
    private var sawLandscapeOrTiltedBaseline: Boolean = false
    private var uprightStartMs: Long = 0L
    private var lastTriggerMs: Long = 0L

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val values = event.values
        if (values.size < 3) return
        val nowMs = if (event.timestamp > 0L) event.timestamp / 1_000_000L else System.currentTimeMillis()
        onAcceleration(values[0], values[1], values[2], nowMs)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun onAcceleration(x: Float, y: Float, z: Float, timestampMs: Long) {
        if (lastTriggerMs != 0L && timestampMs - lastTriggerMs < cooldownMs) {
            return
        }

        val isLandscapeOrTilted = y < nonUprightMaxY && (abs(x) >= 4.5f || abs(z) >= 4.5f || y < 3.5f)
        if (isLandscapeOrTilted) {
            uprightStartMs = 0L
            if (nonUprightStartMs == 0L) {
                nonUprightStartMs = timestampMs
            }
            if (timestampMs - nonUprightStartMs >= minBaselineHoldMs) {
                sawLandscapeOrTiltedBaseline = true
            }
            return
        }

        nonUprightStartMs = 0L
        val isUprightPortrait = y >= uprightMinY && y > abs(x) * 1.35f
        if (sawLandscapeOrTiltedBaseline && isUprightPortrait) {
            if (uprightStartMs == 0L) {
                uprightStartMs = timestampMs
                return
            }
            if (timestampMs - uprightStartMs >= uprightMinHoldMs) {
                sawLandscapeOrTiltedBaseline = false
                uprightStartMs = 0L
                nonUprightStartMs = 0L
                lastTriggerMs = timestampMs
                onLiftToPortrait()
            }
        } else {
            uprightStartMs = 0L
        }
    }

    fun reset() {
        nonUprightStartMs = 0L
        sawLandscapeOrTiltedBaseline = false
        uprightStartMs = 0L
    }
}
