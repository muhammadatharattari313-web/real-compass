package com.example

import android.hardware.SensorManager
import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompassMathTest {

    @Test
    fun `smoothAngle takes shortest arc across 360 boundary`() {
        val smoothedUp = CompassMath.smoothAngle(currentDegrees = 358f, targetDegrees = 2f, alpha = 0.25f)
        assertEquals(359f, smoothedUp, 0.01f)

        val smoothedDown = CompassMath.smoothAngle(currentDegrees = 2f, targetDegrees = 358f, alpha = 0.25f)
        assertEquals(1f, smoothedDown, 0.01f)
    }

    @Test
    fun `magnetic status detects nominal and anomaly thresholds`() {
        assertEquals(MagneticStatus.NOMINAL, CompassMath.evaluateMagneticStatus(45f))
        assertEquals(MagneticStatus.INTERFERENCE_HIGH, CompassMath.evaluateMagneticStatus(85f))
        assertEquals(MagneticStatus.INTERFERENCE_LOW, CompassMath.evaluateMagneticStatus(10f))
    }

    @Test
    fun `cardinal direction maps 16-point compass rose accurately`() {
        assertEquals("N", CompassMath.cardinalDirection(0f))
        assertEquals("NNE", CompassMath.cardinalDirection(12f))
        assertEquals("E", CompassMath.cardinalDirection(90f))
        assertEquals("SW", CompassMath.cardinalDirection(225f))
        assertEquals("NNW", CompassMath.cardinalDirection(348f))
    }

    @Test
    fun `remappedAxesForRotation covers all 4 surface rotations`() {
        assertEquals(
            SensorManager.AXIS_X to SensorManager.AXIS_Y,
            CompassMath.remappedAxesForRotation(Surface.ROTATION_0),
        )
        assertEquals(
            SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X,
            CompassMath.remappedAxesForRotation(Surface.ROTATION_90),
        )
        assertEquals(
            SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y,
            CompassMath.remappedAxesForRotation(Surface.ROTATION_180),
        )
        assertEquals(
            SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X,
            CompassMath.remappedAxesForRotation(Surface.ROTATION_270),
        )
    }

    @Test
    fun `haptic evaluation fires on cardinal and 15 deg steps without chatter`() {
        val initEval = CompassMath.evaluateHapticCrossing(
            degrees = 10f,
            lastFiredMarkDegrees = null,
            isInitialSample = true,
        )
        assertNull(initEval.cue)

        val hit15 = CompassMath.evaluateHapticCrossing(
            degrees = 15.2f,
            lastFiredMarkDegrees = initEval.updatedAnchorDegrees,
        )
        assertEquals(HapticCue.STEP_15, hit15.cue)

        // Jittering around 15 deg should not re-trigger
        val jitter15 = CompassMath.evaluateHapticCrossing(
            degrees = 14.8f,
            lastFiredMarkDegrees = hit15.updatedAnchorDegrees,
        )
        assertNull(jitter15.cue)

        val hitNorth = CompassMath.evaluateHapticCrossing(
            degrees = 359.5f,
            lastFiredMarkDegrees = jitter15.updatedAnchorDegrees,
        )
        assertEquals(HapticCue.CARDINAL, hitNorth.cue)
        assertTrue(hitNorth.updatedAnchorDegrees == 0f)
    }

    @Test
    fun `gps bearing and distance calculate real headings for non-magnetometer devices`() {
        // Moving due North (~111m per 0.001 deg latitude)
        val northBearing = CompassMath.bearingBetween(24.8600, 67.0011, 24.8610, 67.0011)
        assertEquals(0f, northBearing, 0.5f)
        val distanceNorth = CompassMath.distanceMetersBetween(24.8600, 67.0011, 24.8610, 67.0011)
        assertTrue(distanceNorth in 105.0..115.0)

        // Moving due East along equator
        val eastBearing = CompassMath.bearingBetween(0.0, 67.0000, 0.0, 67.0010)
        assertEquals(90f, eastBearing, 0.5f)
    }

    @Test
    fun `accelerometer tilt reads level when phone is flat`() {
        val (pitch, roll) = CompassMath.tiltFromAccelerometer(0f, 0f, 9.81f)
        assertEquals(0f, pitch, 0.5f)
        assertEquals(0f, roll, 0.5f)
    }
}
