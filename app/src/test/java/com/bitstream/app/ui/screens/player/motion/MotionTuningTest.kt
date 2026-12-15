package com.bitstream.app.ui.screens.player.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTuningTest {

    @Test
    fun balancedUsesTheMiddleOfTheReferenceMaskRange() {
        val tuning = MotionTuning.fromMode(MotionTuning.BALANCED)
        assertEquals(0.55f, tuning.maskStrength, 0.0001f)
        assertEquals(1f, tuning.blendCurve, 0.0001f)
    }

    @Test
    fun smootherAndSmoothestWeakenTheOcclusionGate() {
        val balanced = MotionTuning.fromMode(MotionTuning.BALANCED)
        val smoother = MotionTuning.fromMode(MotionTuning.SMOOTHER)
        val smoothest = MotionTuning.fromMode(MotionTuning.SMOOTHEST)

        assertTrue(smoother.maskStrength < balanced.maskStrength)
        assertTrue(smoothest.maskStrength < smoother.maskStrength)
        assertEquals(1f, smoother.blendCurve, 0.0001f)
        assertEquals(1f, smoothest.blendCurve, 0.0001f)
    }

    @Test
    fun anUnknownStoredValueFallsBackToBalanced() {
        assertEquals(
            MotionTuning.fromMode(MotionTuning.BALANCED),
            MotionTuning.fromMode(99)
        )
    }
}