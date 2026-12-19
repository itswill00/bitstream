package com.bitstream.app.ui.screens.player.motion

/**
 * Qualitative cost estimate for the current smooth-motion combination, shown
 * in settings as a load meter. The work scales with the estimation grid area
 * (the smoothness tiers are 1x, 2.25x and 4x the reference grid) and with the
 * output rate; the CPU path now runs a full fine grid seeded by a coarse pass,
 * and pays full-frame readback, upload and a per-pixel warp, modelled as a
 * fixed penalty factor. The result is a relative meter for comparing choices,
 * not a measurement.
 */
internal object SmoothMotionEstimate {

    const val LEVEL_LOW = 0
    const val LEVEL_MEDIUM = 1
    const val LEVEL_HIGH = 2
    const val LEVEL_VERY_HIGH = 3

    data class Estimate(val level: Int, val factor: Double)

    fun estimate(backend: Int, smoothness: Int, capFps: Int, panelHz: Int): Estimate {
        val gridFactor = when (smoothness) {
            MotionTuning.SMOOTHER -> 2.25
            MotionTuning.SMOOTHEST -> 4.0
            else -> 1.0
        }
        val outputFps = when {
            capFps > 0 -> capFps
            panelHz > 0 -> panelHz
            else -> 60
        }.coerceAtLeast(60)
        val rateFactor = outputFps / 60.0
        val factor = if (backend == MotionTuning.BACKEND_CPU) {
            // Full fine grid plus the coarse pass, and readback + upload +
            // warp per frame.
            gridFactor * 0.9 * rateFactor * CPU_PENALTY
        } else {
            gridFactor * rateFactor
        }
        val level = when {
            factor < 1.6 -> LEVEL_LOW
            factor < 3.0 -> LEVEL_MEDIUM
            factor < 5.5 -> LEVEL_HIGH
            else -> LEVEL_VERY_HIGH
        }
        return Estimate(level, factor)
    }

    private const val CPU_PENALTY = 2.2
}
