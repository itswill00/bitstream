package com.bitstream.app.ui.screens.player.motion

/**
 * Optional picture and diagnostics controls understood by both Bitstream
 * engines. The Media3 [io.github.ivorisnoob.smoothmotion.core.MotionEngine]
 * contract only carries estimation and compose calls, so these are plain
 * mutable properties read on the GL thread when the next frame is composed.
 */
internal interface MotionEngineOptions {
    /** Native source on the left, interpolated output on the right. */
    var splitCompare: Boolean

    /** Divider position, 0.1 .. 0.9 of the frame width. */
    var splitPosition: Float

    var showVectors: Boolean

    /** Vector overlay cells across the frame width. */
    var vectorGrid: Int

    /** 180-degree shutter blend strength; 0 is off. */
    var shutterBlend: Float

    var pictureContrast: Float
    var pictureSaturation: Float
    var pictureWarmth: Float
    var pictureSharpness: Float
}
