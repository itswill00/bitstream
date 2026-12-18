package com.bitstream.app.ui.screens.player.motion

import android.opengl.GLES20
import io.github.ivorisnoob.smoothmotion.core.GlFrame
import io.github.ivorisnoob.smoothmotion.core.MotionEngine
import io.github.ivorisnoob.smoothmotion.core.MotionGl
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Software twin of [FlowMotionEngine]: the same estimation shape (a luma grid,
 * a block search per cell, a median pass, a per-pixel occlusion gate) but run
 * on the CPU with plain arrays.
 *
 * It exists for phones whose GPU cannot hold the shader pipeline at the panel
 * rate, or whose driver throttles it: the estimation moves to the CPU cores and
 * the GPU only blits the finished frame. The trade-off is honest: reading two
 * full frames back costs a pipeline stall, so at 1080p the CPU path may not
 * hold 60 fps output. Lower the cap or the video quality if `out` falls below
 * `tgt` on the stats readout.
 *
 * Frames arrive as GL textures; pixels are read back once per pair and kept in
 * row order as read (bottom-up) for both samples and the upload, so the picture
 * is never flipped.
 */
internal class CpuMotionEngine(
    private val tuning: MotionTuning,
) : MotionEngine {

    override val name: String = "cpu block-match (software)"

    private var frameW = 1
    private var frameH = 1

    // Half the GPU grid: the search is the same shape, the budget is not.
    private val gridW = (tuning.fineW / 2).coerceAtLeast(16)
    private val gridH = (tuning.fineH / 2).coerceAtLeast(9)

    private var refPixels: ByteArray? = null
    private var currPixels: ByteArray? = null
    private var outPixels: ByteArray? = null
    private var refLuma: FloatArray? = null
    private var currLuma: FloatArray? = null

    private var flowX = FloatArray(0)
    private var flowY = FloatArray(0)
    private var bestDiff = FloatArray(0)
    private var sceneCut = false

    private var lastRefTex = -1
    private var lastCurrTex = -1

    private var copyProgram = 0
    private var blitTex = 0
    private var quadVbo = 0

    override fun build() {
        copyProgram = program(COPY_VS, COPY_FS)
        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        blitTex = tex[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, blitTex)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        val vbo = IntArray(1)
        GLES20.glGenBuffers(1, vbo, 0)
        quadVbo = vbo[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadVbo)
        val data = ByteBuffer.allocateDirect(QUAD_VERTS.size * 4)
            .order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer()
        data.put(QUAD_VERTS)
        data.position(0)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER, QUAD_VERTS.size * 4, data, GLES20.GL_STATIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        MotionGl.checkGlError()
    }

    override fun configure(width: Int, height: Int) {
        frameW = width.coerceAtLeast(2)
        frameH = height.coerceAtLeast(2)
        val px = frameW * frameH * 4
        refPixels = ByteArray(px)
        currPixels = ByteArray(px)
        outPixels = ByteArray(px)
        refLuma = FloatArray(gridW * gridH)
        currLuma = FloatArray(gridW * gridH)
        flowX = FloatArray(gridW * gridH)
        flowY = FloatArray(gridW * gridH)
        bestDiff = FloatArray(gridW * gridH)
        lastRefTex = -1
        lastCurrTex = -1
        sceneCut = false
        if (blitTex != 0) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, blitTex)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, frameW, frameH, 0,
                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, ByteBuffer.allocate(frameW * frameH * 4)
            )
        }
        MotionGl.checkGlError()
    }

    override fun prepareReference(input: GlFrame) {
        ensurePixels(input)
        readInto(input, refPixels!!)
        lastRefTex = input.texId
        CpuMotionMath.lumaGrid(refPixels!!, frameW, frameH, gridW, gridH, refLuma!!)
        MotionGl.checkGlError()
    }

    override fun estimate(current: GlFrame) {
        ensurePixels(current)
        readInto(current, currPixels!!)
        lastCurrTex = current.texId
        CpuMotionMath.lumaGrid(currPixels!!, frameW, frameH, gridW, gridH, currLuma!!)
        val ref = refLuma ?: return
        val result = CpuMotionMath.estimateFlow(
            refLuma = ref,
            currLuma = currLuma!!,
            gridW = gridW,
            gridH = gridH,
            cellW = frameW.toFloat() / gridW,
            cellH = frameH.toFloat() / gridH,
            radius = SEARCH_RADIUS,
            staticBias = STATIC_BIAS
        )
        flowX = result.flowX
        flowY = result.flowY
        bestDiff = result.bestDiff
        sceneCut = result.meanAbsDiff > CUT_MEAN_THRESHOLD
        MotionGl.checkGlError()
    }

    override fun promoteCurrent() {
        // The next pair's reference arrives through prepareReference; the
        // compose pass re-reads by texture id, so nothing to promote here.
    }

    override fun forgetHistory() {
        lastRefTex = -1
        lastCurrTex = -1
    }

    override fun compose(
        reference: GlFrame,
        current: GlFrame,
        target: GlFrame,
        phase: Float,
        step: Float,
    ) {
        ensurePixels(reference)
        // Re-read either side if the pipeline handed us a frame we have not
        // stored (sequence differs per library version); texture ids are the
        // identity the GPU engine relies on implicitly through its samplers.
        if (reference.texId != lastRefTex) {
            readInto(reference, refPixels!!)
            lastRefTex = reference.texId
            CpuMotionMath.lumaGrid(refPixels!!, frameW, frameH, gridW, gridH, refLuma!!)
        }
        if (current.texId != lastCurrTex) {
            readInto(current, currPixels!!)
            lastCurrTex = current.texId
            CpuMotionMath.lumaGrid(currPixels!!, frameW, frameH, gridW, gridH, currLuma!!)
            val ref = refLuma
            if (ref != null && flowX.isNotEmpty()) {
                val result = CpuMotionMath.estimateFlow(
                    refLuma = ref,
                    currLuma = currLuma!!,
                    gridW = gridW,
                    gridH = gridH,
                    cellW = frameW.toFloat() / gridW,
                    cellH = frameH.toFloat() / gridH,
                    radius = SEARCH_RADIUS,
                    staticBias = STATIC_BIAS
                )
                flowX = result.flowX
                flowY = result.flowY
                bestDiff = result.bestDiff
                sceneCut = result.meanAbsDiff > CUT_MEAN_THRESHOLD
            }
        }
        val t = phase.coerceIn(0f, 1f)
        warp(t)
        blit(target)
        MotionGl.checkGlError()
    }

    override fun requestHardness() {
        // Confidence comes from the per-cell match error inside the warp.
    }

    override fun takeHardness(): Float = -1f

    override fun release() {
        if (copyProgram != 0) {
            GLES20.glDeleteProgram(copyProgram)
            copyProgram = 0
        }
        if (blitTex != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(blitTex), 0)
            blitTex = 0
        }
        if (quadVbo != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(quadVbo), 0)
            quadVbo = 0
        }
        refPixels = null
        currPixels = null
        outPixels = null
    }

    private fun ensurePixels(frame: GlFrame) {
        if (frame.width > 0 && frame.height > 0 &&
            (frame.width != frameW || frame.height != frameH || refPixels == null)
        ) {
            configure(frame.width, frame.height)
        }
    }

    private fun readInto(frame: GlFrame, dest: ByteArray) {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frame.fboId)
        GLES20.glPixelStorei(GLES20.GL_PACK_ALIGNMENT, 4)
        GLES20.glReadPixels(
            0, 0, frameW, frameH,
            GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE,
            ByteBuffer.wrap(dest)
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    }

    private fun warp(t: Float) {
        val ref = refPixels ?: return
        val curr = currPixels ?: return
        val out = outPixels ?: return
        val w = frameW
        val h = frameH
        val cellW = w.toFloat() / gridW
        val cellH = h.toFloat() / gridH
        // Occlusion gate: a worse match than this falls back to the nearest
        // real frame instead of blending a wrong warp into a ghost.
        val gate = (1f - tuning.maskStrength) * 80f
        val blend = tuning.blendCurve.coerceIn(0f, 1f)
        // Linear at blend=1 (all current tunings); below that a smoothstep
        // keeps the blend nearer the real frames at both ends of the pair.
        val easedT = if (blend >= 0.99f) t else t * t * (3f - 2f * t)
        val invT = (1f - easedT).coerceIn(0f, 1f)

        for (y in 0 until h) {
            val cellRow = (y / cellH).toInt().coerceIn(0, gridH - 1)
            val rowBase = y * w
            for (x in 0 until w) {
                val cell = cellRow * gridW + (x / cellW).toInt().coerceIn(0, gridW - 1)
                val at = (rowBase + x) * 4
                if (sceneCut || flowX.isEmpty()) {
                    copyPixel(if (t < 0.5f) ref else curr, x, y, out, at)
                    continue
                }
                val fx = flowX[cell]
                val fy = flowY[cell]
                if (bestDiff.getOrElse(cell) { 0f } > gate) {
                    copyPixel(if (t < 0.5f) ref else curr, x, y, out, at)
                    continue
                }
                val refX = (x - fx * t).roundToInt().coerceIn(0, w - 1)
                val refY = (y - fy * t).roundToInt().coerceIn(0, h - 1)
                val currX = (x + fx * (1f - t)).roundToInt().coerceIn(0, w - 1)
                val currY = (y + fy * (1f - t)).roundToInt().coerceIn(0, h - 1)
                val ri = (refY * w + refX) * 4
                val ci = (currY * w + currX) * 4
                val wr = invT
                val wc = 1f - wr
                out[at] = (ref[ri] * wr + curr[ci] * wc).roundToInt().coerceIn(0, 255).toByte()
                out[at + 1] = (ref[ri + 1] * wr + curr[ci + 1] * wc).roundToInt().coerceIn(0, 255).toByte()
                out[at + 2] = (ref[ri + 2] * wr + curr[ci + 2] * wc).roundToInt().coerceIn(0, 255).toByte()
                out[at + 3] = 255.toByte()
            }
        }
    }

    private fun copyPixel(src: ByteArray, x: Int, y: Int, out: ByteArray, at: Int) {
        val si = (y * frameW + x) * 4
        out[at] = src[si]
        out[at + 1] = src[si + 1]
        out[at + 2] = src[si + 2]
        out[at + 3] = 255.toByte()
    }

    private fun blit(target: GlFrame) {
        val out = outPixels ?: return
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, blitTex)
        GLES20.glTexSubImage2D(
            GLES20.GL_TEXTURE_2D, 0, 0, 0, frameW, frameH,
            GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, ByteBuffer.wrap(out)
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, target.fboId)
        GLES20.glViewport(0, 0, target.width.coerceAtLeast(1), target.height.coerceAtLeast(1))
        GLES20.glUseProgram(copyProgram)
        val texLoc = GLES20.glGetUniformLocation(copyProgram, "uTex")
        if (texLoc >= 0) GLES20.glUniform1i(texLoc, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, blitTex)
        drawQuad()
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    }

    private fun drawQuad() {
        if (quadVbo == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadVbo)
        val posLoc = GLES20.glGetAttribLocation(copyProgram, "aPos")
        if (posLoc >= 0) {
            GLES20.glEnableVertexAttribArray(posLoc)
            GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, 0)
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        if (posLoc >= 0) GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun program(vs: String, fs: String): Int {
        fun compile(type: Int, src: String): Int {
            val id = GLES20.glCreateShader(type)
            GLES20.glShaderSource(id, src)
            GLES20.glCompileShader(id)
            val ok = IntArray(1)
            GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "CPU engine shader failed: ${GLES20.glGetShaderInfoLog(id)}" }
            return id
        }
        val prog = GLES20.glCreateProgram()
        val v = compile(GLES20.GL_VERTEX_SHADER, vs)
        val f = compile(GLES20.GL_FRAGMENT_SHADER, fs)
        GLES20.glAttachShader(prog, v)
        GLES20.glAttachShader(prog, f)
        GLES20.glLinkProgram(prog)
        GLES20.glDeleteShader(v)
        GLES20.glDeleteShader(f)
        val ok = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { "CPU engine program failed: ${GLES20.glGetProgramInfoLog(prog)}" }
        return prog
    }

    internal data class FlowResult(
        val flowX: FloatArray,
        val flowY: FloatArray,
        val bestDiff: FloatArray,
        val meanAbsDiff: Float,
    )

    private companion object {
        const val SEARCH_RADIUS = 4
        const val STATIC_BIAS = 1.5f
        const val CUT_MEAN_THRESHOLD = 26f

        val QUAD_VERTS = floatArrayOf(
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            -1f, 1f, 0f, 1f,
            1f, -1f, 1f, 0f,
            1f, 1f, 1f, 1f
        )

        const val COPY_VS = """
            attribute vec2 aPos;
            varying vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        const val COPY_FS = """
            precision mediump float;
            varying vec2 vUv;
            uniform sampler2D uTex;
            void main() {
                gl_FragColor = texture2D(uTex, vUv);
            }
        """
    }
}

/** Pure estimation maths for [CpuMotionEngine], kept JVM-testable. */
internal object CpuMotionMath {

    /** Luma (0..255) sampled at each grid cell centre of an RGBA frame. */
    fun lumaGrid(
        pixels: ByteArray,
        width: Int,
        height: Int,
        gridW: Int,
        gridH: Int,
        out: FloatArray,
    ) {
        require(out.size == gridW * gridH)
        for (gy in 0 until gridH) {
            val y = ((gy + 0.5f) * height / gridH).toInt().coerceIn(0, height - 1)
            for (gx in 0 until gridW) {
                val x = ((gx + 0.5f) * width / gridW).toInt().coerceIn(0, width - 1)
                val i = (y * width + x) * 4
                out[gy * gridW + gx] = luma(pixels, i)
            }
        }
    }

    fun luma(pixels: ByteArray, i: Int): Float {
        val r = pixels[i].toInt() and 0xFF
        val g = pixels[i + 1].toInt() and 0xFF
        val b = pixels[i + 2].toInt() and 0xFF
        return 0.299f * r + 0.587f * g + 0.114f * b
    }

    /**
     * Dense block search: every reference cell finds its best match in the
     * current grid. The flow is the displacement in pixels, median smoothed;
     * [FlowResult.bestDiff] is the raw luma error of the winning match and
     * [FlowResult.meanAbsDiff] is the same-cell difference used for cut
     * detection.
     */
    fun estimateFlow(
        refLuma: FloatArray,
        currLuma: FloatArray,
        gridW: Int,
        gridH: Int,
        cellW: Float,
        cellH: Float,
        radius: Int,
        staticBias: Float,
    ): CpuMotionEngine.FlowResult {
        val count = gridW * gridH
        val flowX = FloatArray(count)
        val flowY = FloatArray(count)
        val diff = FloatArray(count)
        var meanSum = 0f
        for (gy in 0 until gridH) {
            for (gx in 0 until gridW) {
                val idx = gy * gridW + gx
                val ref = refLuma[idx]
                var bestScore = Float.MAX_VALUE
                var bestRaw = abs(ref - currLuma[idx])
                meanSum += bestRaw
                var bestDx = 0
                var bestDy = 0
                for (dy in -radius..radius) {
                    val cy = gy + dy
                    if (cy !in 0 until gridH) continue
                    for (dx in -radius..radius) {
                        val cx = gx + dx
                        if (cx !in 0 until gridW) continue
                        val raw = abs(ref - currLuma[cy * gridW + cx])
                        val score = raw + staticBias * (abs(dx) + abs(dy))
                        if (score < bestScore) {
                            bestScore = score
                            bestRaw = raw
                            bestDx = dx
                            bestDy = dy
                        }
                    }
                }
                flowX[idx] = bestDx * cellW
                flowY[idx] = bestDy * cellH
                diff[idx] = bestRaw
            }
        }
        medianSmooth(flowX, gridW, gridH)
        medianSmooth(flowY, gridW, gridH)
        return CpuMotionEngine.FlowResult(
            flowX = flowX,
            flowY = flowY,
            bestDiff = diff,
            meanAbsDiff = if (count > 0) meanSum / count else 0f
        )
    }

    /** 3x3 median per component: kills lone outlier vectors without blurring edges. */
    private fun medianSmooth(values: FloatArray, gridW: Int, gridH: Int) {
        val src = values.copyOf()
        val window = FloatArray(9)
        for (gy in 0 until gridH) {
            for (gx in 0 until gridW) {
                var n = 0
                for (dy in -1..1) {
                    val cy = gy + dy
                    if (cy !in 0 until gridH) continue
                    for (dx in -1..1) {
                        val cx = gx + dx
                        if (cx !in 0 until gridW) continue
                        window[n++] = src[cy * gridW + cx]
                    }
                }
                val sorted = window.copyOf(n).sorted()
                values[gy * gridW + gx] = sorted[sorted.size / 2]
            }
        }
    }
}