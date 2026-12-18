package com.bitstream.app.ui.screens.player.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CpuMotionMathTest {

    private fun grayFrame(width: Int, height: Int, value: (Int, Int) -> Int): ByteArray {
        val px = ByteArray(width * height * 4)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val v = value(x, y).coerceIn(0, 255)
                val i = (y * width + x) * 4
                px[i] = v.toByte()
                px[i + 1] = v.toByte()
                px[i + 2] = v.toByte()
                px[i + 3] = 255.toByte()
            }
        }
        return px
    }

    private fun gridOf(frame: ByteArray, w: Int, h: Int, gw: Int, gh: Int): FloatArray {
        val out = FloatArray(gw * gh)
        CpuMotionMath.lumaGrid(frame, w, h, gw, gh, out)
        return out
    }

    @Test
    fun lumaWeightsGreenMostAndIgnoresAlpha() {
        val px = byteArrayOf(255.toByte(), 0, 0, 128.toByte(), 0, 255.toByte(), 0, 0)
        assertEquals(76.245f, CpuMotionMath.luma(px, 0), 0.01f)
        assertEquals(149.685f, CpuMotionMath.luma(px, 4), 0.01f)
    }

    @Test
    fun identicalFramesEstimateZeroFlow() {
        val frame = grayFrame(64, 36) { x, y -> (x * 3 + y * 5) % 251 }
        val grid = gridOf(frame, 64, 36, 16, 9)
        val result = CpuMotionMath.estimateFlow(grid, grid.copyOf(), 16, 9, 4f, 4f, 3, 1.5f)
        assertEquals(0f, result.meanAbsDiff, 0.001f)
        assertTrue(result.flowX.all { it == 0f })
        assertTrue(result.flowY.all { it == 0f })
    }

    @Test
    fun aBrightBlockMovingRightIsFound() {
        // A vertical bright bar that shifts 8 px right (2 cells of 4 px).
        val w = 64
        val h = 36
        val ref = grayFrame(w, h) { x, _ -> if (x in 20..27) 255 else 0 }
        val curr = grayFrame(w, h) { x, _ -> if (x in 28..35) 255 else 0 }
        val result = CpuMotionMath.estimateFlow(
            gridOf(ref, w, h, 16, 9),
            gridOf(curr, w, h, 16, 9),
            16, 9, 4f, 4f, radius = 3, staticBias = 0.4f
        )
        // Cells covering the bar in the reference (x cells 5 and 6, centres at
        // 22 and 26 px) should report a rightward flow of about 2 cells.
        val barCells = listOf(5, 6).map { result.flowX[it] }
        assertTrue("bar flow should point right, was $barCells", barCells.all { it >= 4f })
        assertTrue(result.meanAbsDiff > 10f)
    }

    @Test
    fun hierarchicalSearchRefinesAFullGridFromTheCoarsePass() {
        val w = 64
        val h = 36
        val ref = grayFrame(w, h) { x, _ -> if (x in 20..27) 255 else 0 }
        val curr = grayFrame(w, h) { x, _ -> if (x in 28..35) 255 else 0 }
        val result = CpuMotionMath.estimateFlowHierarchical(
            refFine = gridOf(ref, w, h, 16, 9),
            currFine = gridOf(curr, w, h, 16, 9),
            refCoarse = gridOf(ref, w, h, 8, 5),
            currCoarse = gridOf(curr, w, h, 8, 5),
            fineW = 16,
            fineH = 9,
            coarseW = 8,
            coarseH = 5,
            fineCellW = 4f,
            fineCellH = 4f,
            coarseCellW = 8f,
            coarseCellH = 7.2f,
            coarseRadius = 3,
            refineRadius = 2,
            staticBias = 0.4f,
        )
        val barCells = listOf(5, 6).map { result.flowX[it] }
        assertTrue("bar flow should point right, was $barCells", barCells.all { it >= 4f })
        assertTrue(result.meanAbsDiff > 10f)
    }

    @Test
    fun aSceneCutHasALargeMeanDifference() {
        val dark = grayFrame(32, 18) { _, _ -> 0 }
        val bright = grayFrame(32, 18) { _, _ -> 255 }
        val result = CpuMotionMath.estimateFlow(
            gridOf(dark, 32, 18, 8, 5),
            gridOf(bright, 32, 18, 8, 5),
            8, 5, 4f, 4f, radius = 2, staticBias = 1.5f
        )
        assertEquals(255f, result.meanAbsDiff, 0.01f)
    }

    @Test
    fun staticBiasKeepsStaticCellsStill() {
        // A repeating pattern where a neighbour cell matches equally well: the
        // bias must keep the zero displacement.
        val w = 32
        val h = 18
        val frame = grayFrame(w, h) { x, _ -> (x % 8) * 32 }
        val grid = gridOf(frame, w, h, 8, 5)
        val result = CpuMotionMath.estimateFlow(grid, grid.copyOf(), 8, 5, 4f, 4f, 2, 99f)
        assertTrue(result.flowX.all { it == 0f })
    }
}
