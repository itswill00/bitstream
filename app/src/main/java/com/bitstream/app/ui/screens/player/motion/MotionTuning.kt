package com.bitstream.app.ui.screens.player.motion

/**
 * How the FlowSync-derived engine spends its work: estimation detail against
 * occlusion gating.
 *
 * The engine never classifies a whole pair as easy or hard. Every pixel is
 * gated by how well its two warped samples agree, so a badly matched patch
 * blends or falls back on its own instead of stopping the region.
 *
 * Two values decide how often that gate has to fire:
 *
 * - [fineW] x [fineH] is the estimation grid. A vector covers
 *   `frame width / fineW` pixels, so 160x90 averages a 12 px patch at 1080p
 *   while 320x180 resolves 6 px. Detailed texture (leaves, gravel, fabric,
 *   hair) needs its own vector: when two neighbours share one, the two warps
 *   disagree and the blend paints a thin double image.
 * - [maskStrength] scales the occlusion gate. Stronger falls back to the
 *   nearest real frame more readily, which is clean but can step; weaker keeps
 *   the warped pixel, which is fluid but lets a wrong vector ghost.
 *
 * A finer grid costs quadratic GPU time, so the modes trade detail for load:
 * Balanced is FlowSync's own grid, Smoother doubles the area, Smoothest
 * quadruples it. The gate is loosened as the grid improves, because a better
 * vector needs the fallback less.
 *
 * [blendCurve] shapes the temporal blend: 1 is linear (the most fluid), 0 eases
 * near the real frames. FlowSync calls the linear end "max fluidity".
 */
internal data class MotionTuning(
    val fineW: Int,
    val fineH: Int,
    val maskStrength: Float,
    val blendCurve: Float,
) {
    companion object {
        /** Stored preference values. */
        const val BALANCED = 0
        const val SMOOTHER = 1
        const val SMOOTHEST = 2

        /** Backend preference values, mirroring `SettingsPrefs.smoothMotionBackend`. */
        const val BACKEND_GPU = 0
        const val BACKEND_CPU = 1

        fun fromMode(mode: Int): MotionTuning = when (mode) {
            SMOOTHER -> MotionTuning(
                fineW = 240,
                fineH = 135,
                maskStrength = 0.58f,
                blendCurve = 1f,
            )
            SMOOTHEST -> MotionTuning(
                fineW = 320,
                fineH = 180,
                maskStrength = 0.45f,
                blendCurve = 1f,
            )
            else -> MotionTuning(
                fineW = 160,
                fineH = 90,
                maskStrength = 0.70f,
                blendCurve = 1f,
            )
        }
    }
}