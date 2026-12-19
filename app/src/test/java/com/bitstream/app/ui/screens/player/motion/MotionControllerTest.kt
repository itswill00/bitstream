package com.bitstream.app.ui.screens.player.motion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionControllerTest {

    @Test
    fun sixtyFpsAtSixtyIsAlreadyAtTarget() {
        assertTrue(isSourceAtTargetRate(60f, 1f, 60))
    }

    @Test
    fun thirtyFpsAtSixtyNeedsInterpolation() {
        assertFalse(isSourceAtTargetRate(30f, 1f, 60))
    }

    @Test
    fun sixtyFpsAtOneTwentyNeedsInterpolation() {
        assertFalse(isSourceAtTargetRate(60f, 1f, 120))
    }

    @Test
    fun doubleSpeedCountsTowardTargetRate() {
        assertTrue(isSourceAtTargetRate(30f, 2f, 60))
    }

    @Test
    fun unknownSourceRateIsNotTreatedAsReady() {
        assertFalse(isSourceAtTargetRate(0f, 1f, 60))
    }
}
