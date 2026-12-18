package com.bitstream.app.ui.screens.player.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmoothMotionEstimateTest {

    @Test
    fun balancedAtSixtyIsLow() {
        val estimate = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_GPU, MotionTuning.BALANCED, 60, 120
        )
        assertEquals(SmoothMotionEstimate.LEVEL_LOW, estimate.level)
        assertEquals(1.0, estimate.factor, 0.001)
    }

    @Test
    fun smootherAndSmoothestCostMore() {
        val smoother = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_GPU, MotionTuning.SMOOTHER, 60, 120
        )
        val smoothest = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_GPU, MotionTuning.SMOOTHEST, 60, 120
        )
        assertTrue(smoother.factor > 2.0)
        assertTrue(smoothest.factor > smoother.factor)
        assertTrue(smoothest.level > smoother.level)
    }

    @Test
    fun matchScreenUsesThePanelRate() {
        val estimate = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_GPU, MotionTuning.BALANCED, 0, 120
        )
        assertEquals(2.0, estimate.factor, 0.001)
    }

    @Test
    fun aHigherCapCostsMoreThanALowerOne() {
        val at60 = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_GPU, MotionTuning.SMOOTHER, 60, 120
        )
        val at120 = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_GPU, MotionTuning.SMOOTHER, 120, 120
        )
        assertTrue(at120.factor > at60.factor)
    }

    @Test
    fun cpuPaysReadbackPenaltyOnAQuarterGrid() {
        val cpu = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_CPU, MotionTuning.BALANCED, 60, 120
        )
        assertEquals(0.55, cpu.factor, 0.001)
        val cpuSmoothest = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_CPU, MotionTuning.SMOOTHEST, 120, 120
        )
        val gpuSmoothest = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_GPU, MotionTuning.SMOOTHEST, 120, 120
        )
        assertTrue(cpuSmoothest.factor < gpuSmoothest.factor)
    }

    @Test
    fun unknownPanelFallsBackToSixty() {
        val estimate = SmoothMotionEstimate.estimate(
            MotionTuning.BACKEND_GPU, MotionTuning.BALANCED, 0, 0
        )
        assertEquals(1.0, estimate.factor, 0.001)
    }
}
