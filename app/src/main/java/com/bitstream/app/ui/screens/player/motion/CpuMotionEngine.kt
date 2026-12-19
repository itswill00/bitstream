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
) : MotionEngine, MotionEngineOptions {

    override val name: String = "cpu block-match (software)"

    @Volatile override var splitCompare: Boolean = false
    @Volatile override var splitPosition: Float = 0.5f
    @Volatile override var showVectors: Boolean = false
    @Volatile override var vectorGrid: Int = 16
    @Volatile override var shutterBlend: Float = 0f
    @Volatile override var pictureContrast: Float = 1f
    @Volatile override var pictureSaturation: Float = 1f
    @Volatile override var pictureWarmth: Float = 0f
    @Volatile override var pictureSharpness: Float = 0f

    private var frameW = 1
    private var frameH = 1

    // The fine pass uses the mode's full grid, seeded by a half-resolution
    // coarse pass. That gives each textured patch its own vector at the same
    // detail as the GPU engine without paying a full-radius search at that
    // density.
    private val gridW = tuning.fineW.coerceAtLeast(32)
    private val gridH = tuning.fineH.coerceAtLeast(18)
    private val coarseW = (gridW / 2).coerceAtLeast(16)
    private val coarseH = (gridH / 2).coerceAtLeast(9)
    private val bilinearSamples = tuning.fineW >= 240

    private var refPixels: ByteArray? = null
    private var currPixels: ByteArray? = null
    private var outPixels: ByteArray? = null
    private var refLuma: FloatArray? = null
    private var currLuma: FloatArray? = null
    private var refCoarse: FloatArray? = null
    private var currCoarse: FloatArray? = null

    private var flowX = FloatArray(0)
    private var flowY = FloatArray(0)
    private var bestDiff = FloatArray(0)
    private var sceneCut = false

    private var lastRefTex = -1
    private var lastCurrTex = -1

    private var copyProgram = 0
    private var blitTex = 0
    private var quadVbo = 0
    private var readFbo = 0

    override fun build() {
        copyProgram = program(COPY_VS, COPY_FS)
        val fbo = IntArray(1)
        GLES20.glGenFramebuffers(1, fbo, 0)
        readFbo = fbo[0]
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
        refCoarse = FloatArray(coarseW * coarseH)
        currCoarse = FloatArray(coarseW * coarseH)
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
        CpuMotionMath.lumaGrid(refPixels!!, frameW, frameH, coarseW, coarseH, refCoarse!!)
        MotionGl.checkGlError()
    }

    override fun estimate(current: GlFrame) {
        ensurePixels(current)
        readInto(current, currPixels!!)
        lastCurrTex = current.texId
        CpuMotionMath.lumaGrid(currPixels!!, frameW, frameH, gridW, gridH, currLuma!!)
        CpuMotionMath.lumaGrid(currPixels!!, frameW, frameH, coarseW, coarseH, currCoarse!!)
        estimateAll()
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
            CpuMotionMath.lumaGrid(currPixels!!, frameW, frameH, coarseW, coarseH, currCoarse!!)
            estimateAll()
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
        if (readFbo != 0) {
            GLES20.glDeleteFramebuffers(1, intArrayOf(readFbo), 0)
            readFbo = 0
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
        val targetFbo = if (frame.fboId >= 0) {
            frame.fboId
        } else {
            // Some pipeline versions hand a texture without an FBO; attach it
            // to our own so the readback still targets this frame.
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, readFbo)
            GLES20.glFramebufferTexture2D(
                GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0,
                GLES20.GL_TEXTURE_2D, frame.texId, 0
            )
            readFbo
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, targetFbo)
        GLES20.glPixelStorei(GLES20.GL_PACK_ALIGNMENT, 4)
        GLES20.glReadPixels(
            0, 0, frameW, frameH,
            GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE,
            ByteBuffer.wrap(dest)
        )
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    }

    /** Bilinear flow lookup between grid cells, so vectors do not step per cell. */
    private fun sampleFlow(values: FloatArray, gx: Float, gy: Float): Float {
        val x0 = gx.toInt().coerceIn(0, gridW - 1)
        val y0 = gy.toInt().coerceIn(0, gridH - 1)
        val x1 = (x0 + 1).coerceAtMost(gridW - 1)
        val y1 = (y0 + 1).coerceAtMost(gridH - 1)
        val tx = (gx - x0).coerceIn(0f, 1f)
        val ty = (gy - y0).coerceIn(0f, 1f)
        val top = values[y0 * gridW + x0] * (1f - tx) + values[y0 * gridW + x1] * tx
        val bottom = values[y1 * gridW + x0] * (1f - tx) + values[y1 * gridW + x1] * tx
        return top * (1f - ty) + bottom * ty
    }

    /** Accumulates one bilinearly sampled pixel with [weight] into the output. */
    private fun sampleBilinear(
        src: ByteArray,
        w: Int,
        h: Int,
        fx: Float,
        fy: Float,
        weight: Float,
        out: ByteArray,
        at: Int,
    ) {
        val x0 = fx.toInt().coerceIn(0, w - 1)
        val y0 = fy.toInt().coerceIn(0, h - 1)
        val x1 = (x0 + 1).coerceAtMost(w - 1)
        val y1 = (y0 + 1).coerceAtMost(h - 1)
        val tx = (fx - x0).coerceIn(0f, 1f)
        val ty = (fy - y0).coerceIn(0f, 1f)
        val w00 = (1f - tx) * (1f - ty) * weight
        val w10 = tx * (1f - ty) * weight
        val w01 = (1f - tx) * ty * weight
        val w11 = tx * ty * weight
        val i00 = (y0 * w + x0) * 4
        val i10 = (y0 * w + x1) * 4
        val i01 = (y1 * w + x0) * 4
        val i11 = (y1 * w + x1) * 4
        for (c in 0..2) {
            val value =
                (src[i00 + c].toInt() and 0xFF) * w00 +
                    (src[i10 + c].toInt() and 0xFF) * w10 +
                    (src[i01 + c].toInt() and 0xFF) * w01 +
                    (src[i11 + c].toInt() and 0xFF) * w11
            val existing = out[at + c].toInt() and 0xFF
            out[at + c] = (existing + value).roundToInt().coerceIn(0, 255).toByte()
        }
    }

    private fun estimateAll() {
        val ref = refLuma ?: return
        val refC = refCoarse ?: return
        val result = CpuMotionMath.estimateFlowHierarchical(
            refFine = ref,
            currFine = currLuma!!,
            refCoarse = refC,
            currCoarse = currCoarse!!,
            fineW = gridW,
            fineH = gridH,
            coarseW = coarseW,
            coarseH = coarseH,
            fineCellW = frameW.toFloat() / gridW,
            fineCellH = frameH.toFloat() / gridH,
            coarseCellW = frameW.toFloat() / coarseW,
            coarseCellH = frameH.toFloat() / coarseH,
            coarseRadius = SEARCH_RADIUS,
            refineRadius = REFINE_RADIUS,
            staticBias = STATIC_BIAS
        )
        flowX = result.flowX
        flowY = result.flowY
        bestDiff = result.bestDiff
        sceneCut = result.meanAbsDiff > CUT_MEAN_THRESHOLD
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

        val splitPx = (splitPosition.coerceIn(0.1f, 0.9f) * w).roundToInt()
        for (y in 0 until h) {
            val cellRow = (y / cellH).toInt().coerceIn(0, gridH - 1)
            val rowBase = y * w
            for (x in 0 until w) {
                val cellX = x / cellW
                val cellY = y / cellH
                val cell = cellRow * gridW + cellX.toInt().coerceIn(0, gridW - 1)
                val at = (rowBase + x) * 4
                if (splitCompare) {
                    // Left half stays the real source frame; the right half
                    // falls through to the interpolated warp below. A red
                    // hairline marks the split.
                    if (x < splitPx) {
                        copyPixel(ref, x, y, out, at)
                        applyGrade(out, at)
                        continue
                    }
                    if (x in splitPx until splitPx + 2) {
                        out[at] = 0xE6.toByte()
                        out[at + 1] = 0x3B.toByte()
                        out[at + 2] = 0x2F.toByte()
                        out[at + 3] = 255.toByte()
                        continue
                    }
                }
                if (sceneCut || flowX.isEmpty()) {
                    copyPixel(if (t < 0.5f) ref else curr, x, y, out, at)
                    applyGrade(out, at)
                    continue
                }
                val fx = sampleFlow(flowX, cellX, cellY)
                val fy = sampleFlow(flowY, cellX, cellY)
                if (bestDiff.getOrElse(cell) { 0f } > gate) {
                    copyPixel(if (t < 0.5f) ref else curr, x, y, out, at)
                    applyGrade(out, at)
                    continue
                }
                val refXf = (x - fx * t).coerceIn(0f, (w - 1).toFloat())
                val refYf = (y - fy * t).coerceIn(0f, (h - 1).toFloat())
                val currXf = (x + fx * (1f - t)).coerceIn(0f, (w - 1).toFloat())
                val currYf = (y + fy * (1f - t)).coerceIn(0f, (h - 1).toFloat())
                val wr = invT
                val wc = 1f - wr
                if (bilinearSamples) {
                    out[at] = 0
                    out[at + 1] = 0
                    out[at + 2] = 0
                    sampleBilinear(ref, w, h, refXf, refYf, wr, out, at)
                    sampleBilinear(curr, w, h, currXf, currYf, wc, out, at)
                } else {
                    val ri = (refYf.roundToInt() * w + refXf.roundToInt()) * 4
                    val ci = (currYf.roundToInt() * w + currXf.roundToInt()) * 4
                    // Bytes are signed in Kotlin: mask to 0..255 before weighting,
                    // otherwise bright pixels turn negative and clamp to black.
                    out[at] = ((ref[ri].toInt() and 0xFF) * wr +
                        (curr[ci].toInt() and 0xFF) * wc)
                        .roundToInt().coerceIn(0, 255).toByte()
                    out[at + 1] = ((ref[ri + 1].toInt() and 0xFF) * wr +
                        (curr[ci + 1].toInt() and 0xFF) * wc)
                        .roundToInt().coerceIn(0, 255).toByte()
                    out[at + 2] = ((ref[ri + 2].toInt() and 0xFF) * wr +
                        (curr[ci + 2].toInt() and 0xFF) * wc)
                        .roundToInt().coerceIn(0, 255).toByte()
                }
                out[at + 3] = 255.toByte()
                applyGrade(out, at)
            }
        }
        if (showVectors) overlayVectors(out)
    }

    /** Cheap picture grade shared with the shader path. Sharpness stays GPU-only. */
    private fun applyGrade(out: ByteArray, at: Int) {
        if (pictureContrast == 1f && pictureSaturation == 1f && pictureWarmth == 0f) return
        var r = out[at].toInt() and 0xFF
        var g = out[at + 1].toInt() and 0xFF
        var b = out[at + 2].toInt() and 0xFF
        val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
        r = ((luma + (r - luma) * pictureSaturation - 128f) * pictureContrast + 128f).roundToInt()
        g = ((luma + (g - luma) * pictureSaturation - 128f) * pictureContrast + 128f).roundToInt()
        b = ((luma + (b - luma) * pictureSaturation - 128f) * pictureContrast + 128f).roundToInt()
        r = (r + pictureWarmth * 22f).roundToInt()
        g = (g + pictureWarmth * 4f).roundToInt()
        b = (b - pictureWarmth * 22f).roundToInt()
        out[at] = r.coerceIn(0, 255).toByte()
        out[at + 1] = g.coerceIn(0, 255).toByte()
        out[at + 2] = b.coerceIn(0, 255).toByte()
    }

    /** Debug overlay: short vector strokes from each cell centre. */
    private fun overlayVectors(out: ByteArray) {
        if (flowX.isEmpty()) return
        val cells = vectorGrid.coerceIn(8, 32)
        val stepX = frameW / cells
        val stepY = frameH / cells
        if (stepX <= 0 || stepY <= 0) return
        for (gy in 0 until cells) {
            for (gx in 0 until cells) {
                val cell = (gy * gridH / cells) * gridW + (gx * gridW / cells)
                val fx = flowX.getOrElse(cell) { 0f }
                val fy = flowY.getOrElse(cell) { 0f }
                val len = kotlin.math.sqrt(fx * fx + fy * fy)
                if (len < 0.4f) continue
                val cx = gx * stepX + stepX / 2
                val cy = gy * stepY + stepY / 2
                val scale = (stepX * 0.45f / len).coerceAtMost(1.8f)
                val ex = (cx + fx * scale).roundToInt()
                val ey = (cy + fy * scale).roundToInt()
                val color = if (len > 3f) intArrayOf(255, 179, 71) else intArrayOf(34, 211, 238)
                drawDebugLine(out, cx, cy, ex, ey, color)
            }
        }
    }

    private fun drawDebugLine(
        out: ByteArray,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        color: IntArray,
    ) {
        var x = x0
        var y = y0
        val dx = kotlin.math.abs(x1 - x0)
        val sx = if (x0 < x1) 1 else -1
        val dy = -kotlin.math.abs(y1 - y0)
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        var guard = 0
        while (guard++ < 64) {
            if (x in 0 until frameW && y in 0 until frameH) {
                val at = (y * frameW + x) * 4
                out[at] = color[0].toByte()
                out[at + 1] = color[1].toByte()
                out[at + 2] = color[2].toByte()
            }
            if (x == x1 && y == y1) break
            val e2 = 2 * err
            if (e2 >= dy) {
                err += dy
                x += sx
            }
            if (e2 <= dx) {
                err += dx
                y += sy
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
        // Media3 shares this context with the input stage and final compositor.
        // Reset state that would otherwise blend or clip the blit.
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glColorMask(true, true, true, true)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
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
            // Each vertex stores x, y, u, v (16 bytes); aPos is the first two.
            // Stride 0 read u/v as the next vertex position, which drew two
            // stray triangles and left most of the output texture stale, so
            // the picture flickered and looked washed out.
            GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 16, 0)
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
        // Fine pass only refines around the coarse seed. Two fine cells are the
        // same physical distance as four coarse cells, so this does not shrink
        // the large-motion range the coarse pass already covered.
        const val REFINE_RADIUS = 2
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

    /**
     * Coarse-to-fine estimation on the CPU. A half-resolution pass finds large
     * motion cheaply; each fine cell then refines around that seed with a small
     * diamond search. The result is a full-resolution vector grid (6 px per
     * cell at 1080p on the Smoothest tier) for roughly a third of the cost of a
     * full-radius search at that density.
     */
    fun estimateFlowHierarchical(
        refFine: FloatArray,
        currFine: FloatArray,
        refCoarse: FloatArray,
        currCoarse: FloatArray,
        fineW: Int,
        fineH: Int,
        coarseW: Int,
        coarseH: Int,
        fineCellW: Float,
        fineCellH: Float,
        coarseCellW: Float,
        coarseCellH: Float,
        coarseRadius: Int,
        refineRadius: Int,
        staticBias: Float,
    ): CpuMotionEngine.FlowResult {
        val coarse = estimateFlow(
            refLuma = refCoarse,
            currLuma = currCoarse,
            gridW = coarseW,
            gridH = coarseH,
            cellW = coarseCellW,
            cellH = coarseCellH,
            radius = coarseRadius,
            staticBias = staticBias,
        )
        val count = fineW * fineH
        val flowX = FloatArray(count)
        val flowY = FloatArray(count)
        val diff = FloatArray(count)
        var meanSum = 0f
        for (gy in 0 until fineH) {
            val cgy = (gy * coarseH / fineH).coerceIn(0, coarseH - 1)
            for (gx in 0 until fineW) {
                val cgx = (gx * coarseW / fineW).coerceIn(0, coarseW - 1)
                val cIdx = cgy * coarseW + cgx
                val seedDx = coarse.flowX[cIdx] / fineCellW
                val seedDy = coarse.flowY[cIdx] / fineCellH
                val baseDx = seedDx.roundToInt()
                val baseDy = seedDy.roundToInt()
                val idx = gy * fineW + gx
                val ref = refFine[idx]
                val same = abs(ref - currFine[idx])
                meanSum += same
                var bestScore = same
                var bestRaw = same
                var bestDx = 0
                var bestDy = 0
                for (dy in -refineRadius..refineRadius) {
                    val candDy = baseDy + dy
                    val cy = gy + candDy
                    if (cy !in 0 until fineH) continue
                    for (dx in -refineRadius..refineRadius) {
                        val candDx = baseDx + dx
                        val cx = gx + candDx
                        if (cx !in 0 until fineW) continue
                        val raw = abs(ref - currFine[cy * fineW + cx])
                        val score = raw + staticBias * 0.35f * (abs(dx) + abs(dy))
                        if (score < bestScore || (score == bestScore && raw < bestRaw)) {
                            bestScore = score
                            bestRaw = raw
                            bestDx = candDx
                            bestDy = candDy
                        }
                    }
                }
                flowX[idx] = bestDx * fineCellW
                flowY[idx] = bestDy * fineCellH
                diff[idx] = bestRaw
            }
        }
        medianSmooth(flowX, fineW, fineH)
        medianSmooth(flowY, fineW, fineH)
        return CpuMotionEngine.FlowResult(
            flowX = flowX,
            flowY = flowY,
            bestDiff = diff,
            meanAbsDiff = if (count > 0) meanSum / count else 0f,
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