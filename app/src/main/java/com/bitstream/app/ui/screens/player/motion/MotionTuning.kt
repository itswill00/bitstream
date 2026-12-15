package com.bitstream.app.ui.screens.player.motion

/**
 * How far the FlowSync-derived engine leans toward fluidity or toward clean
 * pixels when motion is hard to follow.
 *
 * The engine never classifies a whole pair as easy or hard, so there is no
 * per-pair switch to tune. Instead every pixel is gated by how well its two
 * warped samples agree, and [maskStrength] scales that gate:
 *
 * - stronger keeps more of the nearest real frame where the warp disagrees, so
 *   fast motion can step instead of tearing;
 * - weaker keeps the warped pixel, so the motion stays fluid but a badly
 *   matched patch ghosts a little instead of freezing.
 *
 * [blendCurve] shapes the temporal blend: 1 is linear (the most fluid), 0 is a
 * smoothstep that eases near the real frames. FlowSync calls the linear end
 * "max fluidity".
 *
 * Balanced is the middle of FlowSync's own masking range, so the default is the
 * behaviour its shader was tuned for.
 */
internal data class MotionTuning(
    val maskStrength: Float,
    val blendCurve: Float,
) {
    companion object {
        /** Stored preference values. */
        const val BALANCED = 0
        const val SMOOTHER = 1
        const val SMOOTHEST = 2

        fun fromMode(mode: Int): MotionTuning = when (mode) {
            SMOOTHER -> MotionTuning(maskStrength = 0.35f, blendCurve = 1f)
            SMOOTHEST -> MotionTuning(maskStrength = 0.18f, blendCurve = 1f)
            else -> MotionTuning(maskStrength = 0.55f, blendCurve = 1f)
        }
    }
}