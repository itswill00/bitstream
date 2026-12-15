package com.bitstream.app.ui.screens.player.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTuningTest {

    @Test
    fun balancedRunsTheReferenceGridWithAStrongGate() {
        val tuning = MotionTuning.fromMode(MotionTuning.BALANCED)
        assertEquals(160, tuning.fineW)
        assertEquals(90, tuning.fineH)
        assertEquals(0.70f, tuning.maskStrength, 0.0001f)
        assertEquals(1f, tuning.blendCurve, 0.0001f)
    }

    @Test
    fun higherModesRefineTheGridAndLoosenTheGate() {
        val balanced = MotionTuning.fromMode(MotionTuning.BALANCED)
        val smoother = MotionTuning.fromMode(MotionTuning.SMOOTHER)
        val smoothest = MotionTuning.fromMode(MotionTuning.SMOOTHEST)

        assertTrue(smoother.fineW > balanced.fineW)
        assertTrue(smoothest.fineW > smoother.fineW)
        assertTrue(smoother.maskStrength < balanced.maskStrength)
        assertTrue(smoothest.maskStrength < smoother.maskStrength)
    }

    @Test
    fun theGridStaysSixteenByNine() {
        for (mode in 0..2) {
            val tuning = MotionTuning.fromMode(mode)
            assertEquals(tuning.fineW * 9, tuning.fineH * 16)
        }
    }

    @Test
    fun anUnknownStoredValueFallsBackToBalanced() {
        assertEquals(
            MotionTuning.fromMode(MotionTuning.BALANCED),
            MotionTuning.fromMode(99)
        )
    }
}