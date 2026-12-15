package com.bitstream.app.ui.screens.player.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTuningTest {

    @Test
    fun balancedKeepsUpstreamMasksAndReTiming() {
        val tuning = MotionTuning.fromMode(MotionTuning.BALANCED)
        assertEquals(100, tuning.areaMask)
        assertEquals(100, tuning.coverStrength)
        assertFalse(tuning.uniformTicks)
    }

    @Test
    fun smootherAndSmoothestTradeArtifactsForFluidity() {
        val smoother = MotionTuning.fromMode(MotionTuning.SMOOTHER)
        val smoothest = MotionTuning.fromMode(MotionTuning.SMOOTHEST)
        val balanced = MotionTuning.fromMode(MotionTuning.BALANCED)

        assertTrue(smoother.uniformTicks)
        assertTrue(smoothest.uniformTicks)
        assertTrue(smoother.forceStandard)
        assertTrue(smoothest.forceStandard)
        assertFalse(balanced.forceStandard)
        assertTrue(smoother.areaMask < 100)
        assertTrue(smoothest.areaMask < smoother.areaMask)
        assertEquals(100, smoother.coverStrength)
        assertTrue(smoothest.coverStrength < 100)

        // The field density is the whole point of these modes: 640 is twice the
        // balanced level per axis, 1280 four times, which is FlowSync's 160x90.
        assertTrue(smoother.level0LongSide > balanced.level0LongSide)
        assertTrue(smoothest.level0LongSide > smoother.level0LongSide)
        assertEquals(1280, smoothest.level0LongSide)
    }

    @Test
    fun theFieldGridGrowsWithTheSearchLevel() {
        fun gridFor(mode: Int): Pair<Int, Int> {
            val tuning = MotionTuning.fromMode(mode)
            val levels = ComputeMotionPlan.levels(1920, 1080, tuning.level0LongSide)
            val grid = ComputeMotionPlan.fieldSize(levels[0])
            return grid.w to grid.h
        }

        assertEquals(40 to 23, gridFor(MotionTuning.BALANCED))
        assertEquals(80 to 45, gridFor(MotionTuning.SMOOTHER))
        assertEquals(160 to 90, gridFor(MotionTuning.SMOOTHEST))
    }

    @Test
    fun anUnknownStoredValueFallsBackToBalanced() {
        assertEquals(
            MotionTuning.fromMode(MotionTuning.BALANCED),
            MotionTuning.fromMode(99)
        )
    }
}