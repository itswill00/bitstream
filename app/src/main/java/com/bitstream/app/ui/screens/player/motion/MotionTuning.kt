package com.bitstream.app.ui.screens.player.motion

/**
 * How far the interpolation engine leans toward fluidity or toward clean
 * pixels when motion is hard to follow.
 *
 * The engine draws every output pixel as one formula over the two real frames
 * either side of it. Where a block's match is poor it falls back to a plain
 * blend (or to the nearer real frame), which keeps warping artifacts out but
 * makes fast motion stop advancing for a frame: that is the judder people see
 * in a hard pan. These values decide how eagerly it gives up.
 *
 * - [areaMask] is SVP's `mask.area`: the bad-area mask built from each block's
 *   match score. Upstream renders its references at 100, which SVP itself
 *   warns "can dramatically reduce smoothness". Lower keeps the warped pixel
 *   instead of the fallback, so motion keeps moving at the cost of a little
 *   more warping in the rare block that matched badly.
 * - [coverStrength] is SVP's `mask.cover`: how strongly uncovered samples are
 *   swapped for the other frame. Lower is smoother at object edges, at the
 *   cost of a slight halo.
 * - [uniformTicks] turns off SVP's hard-pair re-timing, so every output tick
 *   is drawn at its own clock phase instead of being pulled toward a real
 *   frame. SVP calls that "uniform (max fluidity)".
 * - [level0LongSide] is the long side of the finest level the motion search
 *   runs at. The search grid is that level divided by 8, so 320 gives 40x23
 *   vectors at any frame size, and 1280 gives 160x90: the density FlowSync's
 *   engine uses, which is what lets a fast small object keep its own vector
 *   instead of being averaged into the background. The cost is quadratic in
 *   the value, so this is the expensive knob.
 * - [forceStandard] uses SVP's "Standard" render (its 13) for every pair
 *   instead of switching to it only when a pair is hard. SVP rates 13 as more
 *   smoothness with more artifacts, and its bad-area fallback is a time blend
 *   rather than a repeated real frame, so a badly matched block ghosts instead
 *   of freezing. It also removes the per-pair 21/13 switch, which flips the
 *   look of a hard pan as its hardness rises and falls.
 *
 * Balanced is upstream unchanged, so the default never regresses the output
 * the engine was measured against.
 */
internal data class MotionTuning(
    val areaMask: Int,
    val coverStrength: Int,
    val uniformTicks: Boolean,
    val level0LongSide: Int,
    val forceStandard: Boolean,
) {
    companion object {
        /** Stored preference values. */
        const val BALANCED = 0
        const val SMOOTHER = 1
        const val SMOOTHEST = 2

        fun fromMode(mode: Int): MotionTuning = when (mode) {
            SMOOTHER -> MotionTuning(
                areaMask = 50,
                coverStrength = 100,
                uniformTicks = true,
                level0LongSide = 640,
                forceStandard = true,
            )
            SMOOTHEST -> MotionTuning(
                areaMask = 20,
                coverStrength = 85,
                uniformTicks = true,
                level0LongSide = 1280,
                forceStandard = true,
            )
            else -> MotionTuning(
                areaMask = 100,
                coverStrength = 100,
                uniformTicks = false,
                level0LongSide = 320,
                forceStandard = false,
            )
        }
    }
}