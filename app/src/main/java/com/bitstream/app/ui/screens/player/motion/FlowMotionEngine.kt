package com.bitstream.app.ui.screens.player.motion

import android.opengl.GLES20
import io.github.ivorisnoob.smoothmotion.core.GlFrame
import io.github.ivorisnoob.smoothmotion.core.MotionEngine
import io.github.ivorisnoob.smoothmotion.core.MotionGl
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Frame interpolation rebuilt on FlowSync's engine
 * (https://github.com/askairt/flowsync, GPL-3.0), whose shaders are reused here
 * verbatim: a two-level dense block matcher that seeds a fine local refinement,
 * a 3x3 median with a divergence signal, a 1x1 cut probe, and a single-pass
 * motion-compensated warp with per-pixel confidence and occlusion gates.
 *
 * Why not the old SVP port: that one classified each pair as easy or hard and
 * switched between two renderers, and its bad-area fallback repeated the
 * nearest real frame. On a fast object the block matched the background, the
 * pair was judged hard, and that patch froze for a tick while the rest of the
 * picture moved. FlowSync never makes a per-pair decision: every pixel is
 * gated by how well the two warped samples agree, so a badly matched patch
 * blends or falls back on its own without stopping the whole region.
 *
 * The engine sits behind the library's [MotionEngine], so Media3 still owns the
 * clock, the output pool and the frame timing; only the estimation and the
 * warp are FlowSync's.
 */
internal class FlowMotionEngine(
    private val tuning: MotionTuning,
) : MotionEngine, MotionEngineOptions {

    override val name: String = "flowsync (GLES 2.0 passes)"

    @Volatile override var splitCompare: Boolean = false
    @Volatile override var splitPosition: Float = 0.5f
    @Volatile override var showVectors: Boolean = false
    @Volatile override var vectorGrid: Int = 16
    @Volatile override var shutterBlend: Float = 0f
    @Volatile override var pictureContrast: Float = 1f
    @Volatile override var pictureSaturation: Float = 1f
    @Volatile override var pictureWarmth: Float = 0f
    @Volatile override var pictureSharpness: Float = 0f

    private class Tex(val id: Int, val fbo: Int, val w: Int, val h: Int)

    private var frameW = 1
    private var frameH = 1

    // The estimation grid is the mode's detail level. A finer grid gives a
    // textured patch its own vector instead of averaging it with a neighbour,
    // which is what stops two warps from disagreeing and mixing.
    private val fineW = tuning.fineW
    private val fineH = tuning.fineH
    private val coarseW = (fineW / 2).coerceAtLeast(1)
    private val coarseH = (fineH / 2).coerceAtLeast(1)
    private val maxFlowU = 16f / fineW
    private val maxFlowV = 16f / fineH

    private var lumaRefProgram = 0
    private var lumaPairProgram = 0
    private var blockMatchProgram = 0
    private var medianProgram = 0
    private var refineProgram = 0
    private var cutProgram = 0
    private var presentProgram = 0

    private val uniforms = HashMap<Int, HashMap<String, Int>>()

    private var refLumaCoarse: Tex? = null
    private var refLumaFine: Tex? = null
    private var pairCoarse: Tex? = null
    private var pairFine: Tex? = null
    private var flowCoarse: Tex? = null
    private var coarseMedian: Tex? = null
    private var flowFine: Tex? = null
    private var fineMedian: Tex? = null
    private var cutMean: Tex? = null

    private val quad: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply { put(QUAD); position(0) }

    override fun build() {
        uniforms.clear()
        lumaRefProgram = program(SIMPLE_QUAD_VS, LUMA_REF_FS)
        lumaPairProgram = program(SIMPLE_QUAD_VS, LUMA_PAIR_FS)
        blockMatchProgram = program(SIMPLE_QUAD_VS, BLOCK_MATCH_FS)
        medianProgram = program(SIMPLE_QUAD_VS, FLOW_MEDIAN_FS)
        refineProgram = program(SIMPLE_QUAD_VS, BLOCK_MATCH_REFINE_FS)
        cutProgram = program(SIMPLE_QUAD_VS, CUT_MEAN_FS)
        presentProgram = program(SIMPLE_QUAD_VS, MCFI_WARP_PRESENT_FS)
        MotionGl.checkGlError()
    }

    override fun configure(width: Int, height: Int) {
        frameW = width.coerceAtLeast(2)
        frameH = height.coerceAtLeast(2)
        releaseTextures()
        refLumaCoarse = texture(coarseW, coarseH)
        refLumaFine = texture(fineW, fineH)
        pairCoarse = texture(coarseW, coarseH)
        pairFine = texture(fineW, fineH)
        flowCoarse = texture(coarseW, coarseH)
        coarseMedian = texture(coarseW, coarseH)
        flowFine = texture(fineW, fineH)
        fineMedian = texture(fineW, fineH)
        cutMean = texture(1, 1)
        MotionGl.checkGlError()
    }

    override fun prepareReference(input: GlFrame) {
        drawLuma(input.texId, refLumaCoarse!!)
        drawLuma(input.texId, refLumaFine!!)
        MotionGl.checkGlError()
    }

    override fun estimate(current: GlFrame) {
        val coarse = pairCoarse!!
        val fine = pairFine!!
        drawLumaPair(refLumaCoarse!!, current.texId, coarse)
        drawLumaPair(refLumaFine!!, current.texId, fine)
        drawBlockMatch(coarse, flowCoarse!!)
        drawMedian(flowCoarse!!, coarseMedian!!)
        drawRefine(fine, coarseMedian!!, flowFine!!)
        drawMedian(flowFine!!, fineMedian!!)
        drawCut(fine)
        // The current frame becomes the next pair's reference. This runs after
        // the flow passes, so it cannot disturb the pair just estimated; the
        // present pass reads the caller's own reference and current textures.
        drawLuma(current.texId, refLumaCoarse!!)
        drawLuma(current.texId, refLumaFine!!)
        MotionGl.checkGlError()
    }

    override fun promoteCurrent() {
        // estimate() already kept the current frame as the next reference.
    }

    override fun forgetHistory() {
        // Every pair is estimated from the reference luma, so there is no
        // temporal chain to drop.
    }

    override fun compose(
        reference: GlFrame,
        current: GlFrame,
        target: GlFrame,
        phase: Float,
        step: Float,
    ) {
        drawPresent(reference.texId, current.texId, target, phase)
        MotionGl.checkGlError()
    }

    override fun requestHardness() {
        // Match quality comes from the per-pixel confidence inside the warp.
    }

    override fun takeHardness(): Float = -1f

    override fun release() {
        listOf(
            lumaRefProgram, lumaPairProgram, blockMatchProgram, medianProgram,
            refineProgram, cutProgram, presentProgram,
        ).forEach { if (it != 0) GLES20.glDeleteProgram(it) }
        lumaRefProgram = 0
        lumaPairProgram = 0
        blockMatchProgram = 0
        medianProgram = 0
        refineProgram = 0
        cutProgram = 0
        presentProgram = 0
        uniforms.clear()
        releaseTextures()
    }

    // ------------------------------------------------------------------ passes

    private fun drawLuma(sourceTex: Int, dst: Tex) {
        bindTarget(dst)
        GLES20.glUseProgram(lumaRefProgram)
        bindSampler(lumaRefProgram, "uSource", 0, sourceTex)
        drawQuad(lumaRefProgram)
    }

    private fun drawLumaPair(refLuma: Tex, currentTex: Int, dst: Tex) {
        bindTarget(dst)
        GLES20.glUseProgram(lumaPairProgram)
        bindSampler(lumaPairProgram, "uRefLuma", 0, refLuma.id)
        bindSampler(lumaPairProgram, "uCurrFrame", 1, currentTex)
        drawQuad(lumaPairProgram)
    }

    private fun drawBlockMatch(luma: Tex, dst: Tex) {
        bindTarget(dst)
        GLES20.glUseProgram(blockMatchProgram)
        bindSampler(blockMatchProgram, "uLuma", 0, luma.id)
        GLES20.glUniform2f(loc(blockMatchProgram, "uTexel"), 1f / dst.w, 1f / dst.h)
        GLES20.glUniform1f(loc(blockMatchProgram, "uRadius"), COARSE_RADIUS)
        GLES20.glUniform1f(loc(blockMatchProgram, "uStaticBias"), STATIC_BIAS)
        GLES20.glUniform2f(loc(blockMatchProgram, "uMaxFlowUv"), maxFlowU, maxFlowV)
        GLES20.glUniform1f(loc(blockMatchProgram, "uFlowBias"), 0.5f)
        GLES20.glUniform1f(loc(blockMatchProgram, "uFlowScale"), 0.5f)
        drawQuad(blockMatchProgram)
    }

    private fun drawMedian(src: Tex, dst: Tex) {
        bindTarget(dst)
        GLES20.glUseProgram(medianProgram)
        bindSampler(medianProgram, "uFlowTex", 0, src.id)
        GLES20.glUniform2f(loc(medianProgram, "uTexelSize"), 1f / dst.w, 1f / dst.h)
        GLES20.glUniform1f(loc(medianProgram, "uFlowBias"), 0.5f)
        GLES20.glUniform1f(loc(medianProgram, "uFlowScale"), 0.5f)
        GLES20.glUniform2f(loc(medianProgram, "uMaxFlowUv"), maxFlowU, maxFlowV)
        drawQuad(medianProgram)
    }

    private fun drawRefine(luma: Tex, coarse: Tex, dst: Tex) {
        bindTarget(dst)
        GLES20.glUseProgram(refineProgram)
        bindSampler(refineProgram, "uLuma", 0, luma.id)
        bindSampler(refineProgram, "uCoarseFlow", 1, coarse.id)
        GLES20.glUniform2f(loc(refineProgram, "uTexel"), 1f / dst.w, 1f / dst.h)
        GLES20.glUniform1f(loc(refineProgram, "uRadius"), REFINE_RADIUS)
        GLES20.glUniform1f(loc(refineProgram, "uStaticBias"), STATIC_BIAS)
        GLES20.glUniform2f(loc(refineProgram, "uMaxFlowUv"), maxFlowU, maxFlowV)
        GLES20.glUniform1f(loc(refineProgram, "uFlowBias"), 0.5f)
        GLES20.glUniform1f(loc(refineProgram, "uFlowScale"), 0.5f)
        GLES20.glUniform1f(loc(refineProgram, "uCoarseBias"), 0.5f)
        GLES20.glUniform1f(loc(refineProgram, "uCoarseScale"), 0.5f)
        drawQuad(refineProgram)
    }

    private fun drawCut(luma: Tex) {
        val dst = cutMean ?: return
        bindTarget(dst)
        GLES20.glUseProgram(cutProgram)
        bindSampler(cutProgram, "uLuma", 0, luma.id)
        drawQuad(cutProgram)
    }

    private fun drawPresent(prevTex: Int, currTex: Int, target: GlFrame, alpha: Float) {
        prepareGlState()
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, target.fboId)
        GLES20.glViewport(0, 0, target.width, target.height)
        val p = presentProgram
        GLES20.glUseProgram(p)
        bindSampler(p, "uPrevTex", 0, prevTex)
        bindSampler(p, "uCurrTex", 1, currTex)
        bindSampler(p, "uFlowTex", 2, fineMedian!!.id)
        bindSampler(p, "uCutTex", 3, cutMean!!.id)
        GLES20.glUniform1f(loc(p, "uCutThreshold"), CUT_THRESHOLD)
        GLES20.glUniform1f(loc(p, "uAlpha"), alpha.coerceIn(0f, 1f))
        GLES20.glUniform2f(loc(p, "uMaxFlowUv"), maxFlowU, maxFlowV)
        GLES20.glUniform1f(loc(p, "uFlowBias"), 0.5f)
        GLES20.glUniform1f(loc(p, "uFlowScale"), 0.5f)
        GLES20.glUniform1f(loc(p, "uIsBidirGpuFlow"), 0f)
        GLES20.glUniform1f(loc(p, "uArtifactMaskStrength"), tuning.maskStrength)
        GLES20.glUniform1f(loc(p, "uBlendCurve"), tuning.blendCurve)
        GLES20.glUniform1f(loc(p, "uShutterBlur"), shutterBlend.coerceIn(0f, 1f))
        GLES20.glUniform1f(loc(p, "uInterpolationEnabled"), 1f)
        GLES20.glUniform1f(loc(p, "uSceneCut"), 0f)
        GLES20.glUniform1f(loc(p, "uSplitCompare"), if (splitCompare) 1f else 0f)
        GLES20.glUniform1f(loc(p, "uSplitPos"), splitPosition.coerceIn(0.1f, 0.9f))
        GLES20.glUniform1f(loc(p, "uShowVectors"), if (showVectors) 1f else 0f)
        GLES20.glUniform1f(loc(p, "uVectorGridCount"), vectorGrid.coerceIn(8, 32).toFloat())
        GLES20.glUniform1f(loc(p, "uPictureContrast"), pictureContrast.coerceIn(0.7f, 1.4f))
        GLES20.glUniform1f(loc(p, "uPictureSaturation"), pictureSaturation.coerceIn(0f, 1.6f))
        GLES20.glUniform1f(loc(p, "uPictureWarmth"), pictureWarmth.coerceIn(-1f, 1f))
        GLES20.glUniform1f(loc(p, "uPictureSharpness"), pictureSharpness.coerceIn(0f, 1f))
        GLES20.glUniform2f(loc(p, "uVideoTexelSize"), 1f / frameW, 1f / frameH)
        drawQuad(p)
        // Leave the pipeline's own framebuffer current for whatever copies or
        // composites the frame next.
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    }

    // -------------------------------------------------------------------- gl

    /**
     * Media3 shares one GL context between the input stage, every effect and
     * the final compositor, and its focus helper only binds the FBO and sets
     * the viewport. Reset the rest of the draw state per pass so a scissor or
     * blend left behind elsewhere can never clip or wash out an intermediate.
     */
    private fun prepareGlState() {
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glColorMask(true, true, true, true)
    }

    private fun bindTarget(tex: Tex) {
        prepareGlState()
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, tex.fbo)
        GLES20.glViewport(0, 0, tex.w, tex.h)
    }

    private fun loc(program: Int, name: String): Int =
        uniforms.getOrPut(program) { HashMap() }
            .getOrPut(name) { GLES20.glGetUniformLocation(program, name) }

    private fun bindSampler(program: Int, name: String, unit: Int, texture: Int) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLES20.glUniform1i(loc(program, name), unit)
    }

    private fun drawQuad(program: Int) {
        val pos = GLES20.glGetAttribLocation(program, "aPosition")
        val uv = GLES20.glGetAttribLocation(program, "aTexCoord")
        if (pos >= 0) {
            quad.position(0)
            GLES20.glEnableVertexAttribArray(pos)
            GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, 16, quad)
        }
        if (uv >= 0) {
            quad.position(2)
            GLES20.glEnableVertexAttribArray(uv)
            GLES20.glVertexAttribPointer(uv, 2, GLES20.GL_FLOAT, false, 16, quad)
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        if (pos >= 0) GLES20.glDisableVertexAttribArray(pos)
        if (uv >= 0) GLES20.glDisableVertexAttribArray(uv)
    }

    private fun texture(w: Int, h: Int): Tex {
        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0,
            GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null,
        )
        val fbo = IntArray(1)
        GLES20.glGenFramebuffers(1, fbo, 0)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo[0])
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0,
            GLES20.GL_TEXTURE_2D, tex[0], 0,
        )
        val status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
        check(status == GLES20.GL_FRAMEBUFFER_COMPLETE) {
            "Interpolation framebuffer incomplete ($status) at ${w}x$h"
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        return Tex(tex[0], fbo[0], w, h)
    }

    private fun releaseTextures() {
        listOf(
            refLumaCoarse, refLumaFine, pairCoarse, pairFine, flowCoarse,
            coarseMedian, flowFine, fineMedian, cutMean,
        ).forEach { tex ->
            if (tex != null) {
                GLES20.glDeleteFramebuffers(1, intArrayOf(tex.fbo), 0)
                GLES20.glDeleteTextures(1, intArrayOf(tex.id), 0)
            }
        }
        refLumaCoarse = null
        refLumaFine = null
        pairCoarse = null
        pairFine = null
        flowCoarse = null
        coarseMedian = null
        flowFine = null
        fineMedian = null
        cutMean = null
    }

    private fun program(vertex: String, fragment: String): Int {
        fun compile(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            val ok = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, ok, 0)
            if (ok[0] == 0) {
                val log = GLES20.glGetShaderInfoLog(shader)
                GLES20.glDeleteShader(shader)
                error("Interpolation shader failed: $log")
            }
            return shader
        }

        val vs = compile(GLES20.GL_VERTEX_SHADER, vertex)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragment)
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, vs)
        GLES20.glAttachShader(p, fs)
        GLES20.glLinkProgram(p)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        val ok = IntArray(1)
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(p)
            GLES20.glDeleteProgram(p)
            error("Interpolation program failed: $log")
        }
        return p
    }

    private companion object {
        /** Half the fine radius on the half-resolution grid. */
        const val COARSE_RADIUS = 8f
        /**
         * FlowSync clamps the fine search to 3 px, but its seed comes from the
         * coarse pass and can be 16 px, so that clamp truncated every fast pan
         * to the refine radius. The full fine range is the correct limit; the
         * diamond steps still refine locally around the seed.
         */
        const val REFINE_RADIUS = 16f
        const val STATIC_BIAS = 0.12f
        const val CUT_THRESHOLD = 0.25f

        val QUAD = floatArrayOf(
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            1f, 1f, 1f, 1f,
        )

        const val SIMPLE_QUAD_VS = """
        attribute vec2 aPosition;
        attribute vec2 aTexCoord;
        varying highp vec2 vTexCoord;
        void main() {
            vTexCoord = aTexCoord;
            gl_Position = vec4(aPosition, 0.0, 1.0);
        }
    """

        const val LUMA_REF_FS = """
precision mediump float;
uniform sampler2D uSource;
varying highp vec2 vTexCoord;
void main() {
    vec3 c = texture2D(uSource, vTexCoord).rgb;
    gl_FragColor = vec4(dot(c, vec3(0.2126, 0.7152, 0.0722)), 0.0, 0.0, 1.0);
}
"""

        const val LUMA_PAIR_FS = """
precision mediump float;
uniform sampler2D uRefLuma;
uniform sampler2D uCurrFrame;
varying highp vec2 vTexCoord;
void main() {
    vec3 c = texture2D(uCurrFrame, vTexCoord).rgb;
    gl_FragColor = vec4(
        texture2D(uRefLuma, vTexCoord).r,
        dot(c, vec3(0.2126, 0.7152, 0.0722)),
        0.0,
        1.0
    );
}
"""

        const val BLOCK_MATCH_FS = """
        precision highp float;
        uniform sampler2D uLuma;
        uniform highp vec2 uTexel;
        uniform highp float uRadius;
        uniform highp float uStaticBias;
        // Per-axis encoded range: (16/160, 16/90) on the 160x90 grid
        uniform highp vec2 uMaxFlowUv;
        uniform highp float uFlowBias;
        uniform highp float uFlowScale;
        varying highp vec2 vTexCoord;

        mediump float sadAt(highp vec2 uv, highp vec2 offsetPx) {
            highp vec2 off = offsetPx * uTexel;
            mediump float e = 0.0;
            for (int j = 0; j < 4; j++) {
                for (int i = 0; i < 4; i++) {
                    highp vec2 o = vec2(float(i) - 1.5, float(j) - 1.5) * uTexel;
                    highp vec2 t = clamp(uv + off + o, vec2(0.004), vec2(0.996));
                    e += abs(texture2D(uLuma, uv + o).r - texture2D(uLuma, t).g);
                }
            }
            return e;
        }

        void tryCand(highp vec2 uv, highp vec2 candPx, inout highp vec2 bestVec, inout mediump float bestErr) {
            highp vec2 c = clamp(candPx, vec2(-uRadius), vec2(uRadius));
            mediump float e = sadAt(uv, c);
            if (e < bestErr) { bestErr = e; bestVec = c; }
        }

        void main() {
            highp vec2 uv = vTexCoord;
            highp vec2 best = vec2(0.0);
            // Zero-motion baseline with a small static bias (matches the CPU estimator).
            mediump float bestErr = sadAt(uv, vec2(0.0)) - uStaticBias;

            // Coarse Large Diamond Search (LDSP), radius-2 steps covering the full search radius.
            for (int iter = 0; iter < 9; iter++) {
                highp vec2 c = best;
                tryCand(uv, c + vec2( 0.0, -2.0), best, bestErr);
                tryCand(uv, c + vec2( 2.0,  0.0), best, bestErr);
                tryCand(uv, c + vec2( 1.0, -1.0), best, bestErr);
                tryCand(uv, c + vec2( 0.0,  2.0), best, bestErr);
                tryCand(uv, c + vec2(-1.0,  1.0), best, bestErr);
                tryCand(uv, c + vec2(-2.0,  0.0), best, bestErr);
                tryCand(uv, c + vec2(-1.0, -1.0), best, bestErr);
                tryCand(uv, c + vec2( 1.0,  1.0), best, bestErr);
                if (abs(best.x - c.x) < 0.001 && abs(best.y - c.y) < 0.001) break;
            }

            // Fine Small Diamond Search (SDSP).
            highp vec2 c2 = best;
            tryCand(uv, c2 + vec2( 0.0, -1.0), best, bestErr);
            tryCand(uv, c2 + vec2( 1.0,  0.0), best, bestErr);
            tryCand(uv, c2 + vec2( 0.0,  1.0), best, bestErr);
            tryCand(uv, c2 + vec2(-1.0,  0.0), best, bestErr);

            // Parabolic sub-pixel refinement along X and Y.
            mediump float sL = sadAt(uv, best + vec2(-1.0, 0.0));
            mediump float sR = sadAt(uv, best + vec2( 1.0, 0.0));
            mediump float sU = sadAt(uv, best + vec2(0.0, -1.0));
            mediump float sD = sadAt(uv, best + vec2(0.0,  1.0));
            highp vec2 sub = vec2(0.0);
            mediump float denomX = sL - 2.0 * bestErr + sR;
            mediump float denomY = sU - 2.0 * bestErr + sD;
            if (abs(denomX) > 0.0001) sub.x = clamp(0.5 * (sL - sR) / denomX, -0.5, 0.5);
            if (abs(denomY) > 0.0001) sub.y = clamp(0.5 * (sU - sD) / denomY, -0.5, 0.5);
            highp vec2 bestSub = best + sub;

            // Second, half-pixel parabolic pass for finer sub-pixel alignment (kills the residual
            // faint double-edge that reads as a "frame delay").
            mediump float eC = sadAt(uv, bestSub);
            mediump float eL = sadAt(uv, bestSub + vec2(-0.5, 0.0));
            mediump float eR = sadAt(uv, bestSub + vec2( 0.5, 0.0));
            mediump float eU = sadAt(uv, bestSub + vec2(0.0, -0.5));
            mediump float eD = sadAt(uv, bestSub + vec2(0.0, 0.5));
            highp vec2 sub2 = vec2(0.0);
            mediump float denom2X = eL - 2.0 * eC + eR;
            mediump float denom2Y = eU - 2.0 * eC + eD;
            if (abs(denom2X) > 0.0001) sub2.x = clamp(0.5 * (eL - eR) / denom2X, -0.5, 0.5) * 0.5;
            if (abs(denom2Y) > 0.0001) sub2.y = clamp(0.5 * (eU - eD) / denom2Y, -0.5, 0.5) * 0.5;
            highp vec2 bestRefined = bestSub + sub2;

            highp vec2 mvUv = bestRefined * uTexel;
            highp vec2 normRaw = mvUv / max(uMaxFlowUv, vec2(0.0001));
            // The flow texture can only carry +/-uMaxFlowUv per axis. A vector that needs more gets
            // truncated by the clamp below, and warping with that truncated length is exactly what
            // produces the sliding double-image on fast pans. Check each axis against its own
            // limit and drop the confidence so the present pass falls back to a real frame.
            mediump vec2 over = step(vec2(1.0), abs(normRaw));
            mediump float clipped = max(over.x, over.y);
            highp vec2 normMv = clamp(normRaw, vec2(-1.0), vec2(1.0));
            mediump float normErr = max(0.0, bestErr) / 16.0;
            mediump float conf = clamp(1.0 - normErr * 3.5, 0.0, 1.0);
            conf *= (1.0 - clipped);
            // uFlowBias/uFlowScale select the storage format: 0.5/0.5 for RGBA8, 0.0/1.0 for RGBA16F.
            gl_FragColor = vec4(normMv * uFlowScale + uFlowBias, conf, 0.5);
        }
    """

        const val FLOW_MEDIAN_FS = """
        precision highp float;
        uniform sampler2D uFlowTex;
        uniform highp vec2 uTexelSize;
        uniform highp float uFlowBias;
        uniform highp float uFlowScale;
        uniform highp vec2 uMaxFlowUv;
        varying highp vec2 vTexCoord;

        highp vec2 decodeFlow(highp vec2 raw) {
            return ((raw - uFlowBias) / uFlowScale) * uMaxFlowUv;
        }

        void main() {
            highp vec2 t = uTexelSize;
            vec4 p0 = texture2D(uFlowTex, vTexCoord + vec2(-t.x, -t.y));
            vec4 p1 = texture2D(uFlowTex, vTexCoord + vec2( 0.0, -t.y));
            vec4 p2 = texture2D(uFlowTex, vTexCoord + vec2( t.x, -t.y));
            vec4 p3 = texture2D(uFlowTex, vTexCoord + vec2(-t.x,  0.0));
            vec4 p4 = texture2D(uFlowTex, vTexCoord);
            vec4 p5 = texture2D(uFlowTex, vTexCoord + vec2( t.x,  0.0));
            vec4 p6 = texture2D(uFlowTex, vTexCoord + vec2(-t.x,  t.y));
            vec4 p7 = texture2D(uFlowTex, vTexCoord + vec2( 0.0,  t.y));
            vec4 p8 = texture2D(uFlowTex, vTexCoord + vec2( t.x,  t.y));

            // Divergence / field-smoothness measure from the raw neighbourhood, computed before the
            // median reorders the samples. Written to .a so the present pass gets the same occlusion
            // signal the CPU estimator provides (this is what removes thin edge halos / lag).
            highp vec2 c = decodeFlow(p4.rg);
            highp vec2 l = decodeFlow(p3.rg);
            highp vec2 r = decodeFlow(p5.rg);
            highp vec2 u = decodeFlow(p7.rg);
            highp vec2 d = decodeFlow(p1.rg);
            // Normalize per axis so the divergence keeps the same meaning as before the split
            // (a fraction of each axis' own search range) instead of quietly rescaling.
            highp vec2 axisRange = max(uMaxFlowUv, vec2(0.0001));
            highp vec2 dHoriz = (l - r) / axisRange;
            highp vec2 dVert = (u - d) / axisRange;
            mediump float diverg = clamp(
                (length(dHoriz) + length(dVert)) / 0.25, 0.0, 1.0);

            vec4 tmp;
            tmp = min(p1, p2); p2 = max(p1, p2); p1 = tmp;
            tmp = min(p4, p5); p5 = max(p4, p5); p4 = tmp;
            tmp = min(p7, p8); p8 = max(p7, p8); p7 = tmp;
            tmp = min(p0, p1); p1 = max(p0, p1); p0 = tmp;
            tmp = min(p3, p4); p4 = max(p3, p4); p3 = tmp;
            tmp = min(p6, p7); p7 = max(p6, p7); p6 = tmp;
            tmp = min(p1, p2); p2 = max(p1, p2); p1 = tmp;
            tmp = min(p4, p5); p5 = max(p4, p5); p4 = tmp;
            tmp = min(p7, p8); p8 = max(p7, p8); p7 = tmp;
            tmp = min(p0, p3); p3 = max(p0, p3); p0 = tmp;
            tmp = min(p5, p8); p8 = max(p5, p8); p5 = tmp;
            tmp = min(p4, p7); p7 = max(p4, p7); p4 = tmp;
            tmp = min(p3, p6); p6 = max(p3, p6); p3 = tmp;
            tmp = min(p1, p4); p4 = max(p1, p4); p1 = tmp;
            tmp = min(p2, p5); p5 = max(p2, p5); p2 = tmp;
            tmp = min(p4, p7); p7 = max(p4, p7); p4 = tmp;
            tmp = min(p4, p2); p2 = max(p4, p2); p4 = tmp;
            tmp = min(p6, p4); p4 = max(p6, p4); p6 = tmp;
            tmp = min(p4, p2); p2 = max(p4, p2); p4 = tmp;

            gl_FragColor = vec4(p4.rgb, diverg);
        }
    """

        const val BLOCK_MATCH_REFINE_FS = """
        precision highp float;
        uniform sampler2D uLuma;
        uniform sampler2D uCoarseFlow;
        uniform highp vec2 uTexel;
        uniform highp float uRadius;
        uniform highp float uStaticBias;
        uniform highp vec2 uMaxFlowUv;
        uniform highp float uFlowBias;
        uniform highp float uFlowScale;
        uniform highp float uCoarseBias;
        uniform highp float uCoarseScale;
        varying highp vec2 vTexCoord;

        mediump float sadAt(highp vec2 uv, highp vec2 offsetPx) {
            highp vec2 off = offsetPx * uTexel;
            mediump float e = 0.0;
            for (int j = 0; j < 4; j++) {
                for (int i = 0; i < 4; i++) {
                    highp vec2 o = vec2(float(i) - 1.5, float(j) - 1.5) * uTexel;
                    highp vec2 t = clamp(uv + off + o, vec2(0.004), vec2(0.996));
                    e += abs(texture2D(uLuma, uv + o).r - texture2D(uLuma, t).g);
                }
            }
            return e;
        }

        void tryCand(highp vec2 uv, highp vec2 candPx, inout highp vec2 bestVec, inout mediump float bestErr) {
            highp vec2 c = clamp(candPx, vec2(-uRadius), vec2(uRadius));
            mediump float e = sadAt(uv, c);
            if (e < bestErr) { bestErr = e; bestVec = c; }
        }

        void main() {
            highp vec2 uv = vTexCoord;

            // Upsample the coarse median through bilinear sampling, then convert its UV-space vector
            // back into fine-grid pixels. Both levels store flow in UV, so the physical scale is
            // unchanged and one decode works for either storage format.
            highp vec2 coarseRaw = texture2D(uCoarseFlow, uv).rg;
            highp vec2 coarseVecUv = ((coarseRaw - uCoarseBias) / uCoarseScale) * uMaxFlowUv;
            highp vec2 seedPx = clamp(coarseVecUv / uTexel, vec2(-uRadius), vec2(uRadius));

            highp vec2 best = seedPx;
            mediump float bestErr = sadAt(uv, best);
            // Guarantee the refinement can never do worse than not moving at all.
            mediump float zeroErr = sadAt(uv, vec2(0.0)) - uStaticBias;
            if (zeroErr < bestErr) { best = vec2(0.0); bestErr = zeroErr; }

            // Tight Large Diamond Search (radius-2 steps) around the coarse seed.
            for (int iter = 0; iter < 4; iter++) {
                highp vec2 c = best;
                tryCand(uv, c + vec2( 0.0, -2.0), best, bestErr);
                tryCand(uv, c + vec2( 2.0,  0.0), best, bestErr);
                tryCand(uv, c + vec2( 1.0, -1.0), best, bestErr);
                tryCand(uv, c + vec2( 0.0,  2.0), best, bestErr);
                tryCand(uv, c + vec2(-1.0,  1.0), best, bestErr);
                tryCand(uv, c + vec2(-2.0,  0.0), best, bestErr);
                tryCand(uv, c + vec2(-1.0, -1.0), best, bestErr);
                tryCand(uv, c + vec2( 1.0,  1.0), best, bestErr);
                if (abs(best.x - c.x) < 0.001 && abs(best.y - c.y) < 0.001) break;
            }

            // Wrong-basin escape: on fast pans the half-resolution seed can land on a periodic
            // structure or an occluder, and a local refinement can never leave that basin. If the
            // seeded result is not clearly better than standing still, redo the wide diamond search
            // from zero on this pixel only (rare, so the cost is negligible).
            if (bestErr > zeroErr * 2.2) {
                best = vec2(0.0);
                bestErr = zeroErr;
                for (int iter = 0; iter < 6; iter++) {
                    highp vec2 c0 = best;
                    tryCand(uv, c0 + vec2( 0.0, -2.0), best, bestErr);
                    tryCand(uv, c0 + vec2( 2.0,  0.0), best, bestErr);
                    tryCand(uv, c0 + vec2( 1.0, -1.0), best, bestErr);
                    tryCand(uv, c0 + vec2( 0.0,  2.0), best, bestErr);
                    tryCand(uv, c0 + vec2(-1.0,  1.0), best, bestErr);
                    tryCand(uv, c0 + vec2(-2.0,  0.0), best, bestErr);
                    tryCand(uv, c0 + vec2(-1.0, -1.0), best, bestErr);
                    tryCand(uv, c0 + vec2( 1.0,  1.0), best, bestErr);
                    if (abs(best.x - c0.x) < 0.001 && abs(best.y - c0.y) < 0.001) break;
                }
            }

            highp vec2 c2 = best;
            tryCand(uv, c2 + vec2( 0.0, -1.0), best, bestErr);
            tryCand(uv, c2 + vec2( 1.0,  0.0), best, bestErr);
            tryCand(uv, c2 + vec2( 0.0,  1.0), best, bestErr);
            tryCand(uv, c2 + vec2(-1.0,  0.0), best, bestErr);

            mediump float sL = sadAt(uv, best + vec2(-1.0, 0.0));
            mediump float sR = sadAt(uv, best + vec2( 1.0, 0.0));
            mediump float sU = sadAt(uv, best + vec2(0.0, -1.0));
            mediump float sD = sadAt(uv, best + vec2(0.0,  1.0));
            highp vec2 sub = vec2(0.0);
            mediump float denomX = sL - 2.0 * bestErr + sR;
            mediump float denomY = sU - 2.0 * bestErr + sD;
            if (abs(denomX) > 0.0001) sub.x = clamp(0.5 * (sL - sR) / denomX, -0.5, 0.5);
            if (abs(denomY) > 0.0001) sub.y = clamp(0.5 * (sU - sD) / denomY, -0.5, 0.5);
            highp vec2 bestSub = best + sub;

            mediump float eC = sadAt(uv, bestSub);
            mediump float eL = sadAt(uv, bestSub + vec2(-0.5, 0.0));
            mediump float eR = sadAt(uv, bestSub + vec2( 0.5, 0.0));
            mediump float eU = sadAt(uv, bestSub + vec2(0.0, -0.5));
            mediump float eD = sadAt(uv, bestSub + vec2(0.0, 0.5));
            highp vec2 sub2 = vec2(0.0);
            mediump float denom2X = eL - 2.0 * eC + eR;
            mediump float denom2Y = eU - 2.0 * eC + eD;
            if (abs(denom2X) > 0.0001) sub2.x = clamp(0.5 * (eL - eR) / denom2X, -0.5, 0.5) * 0.5;
            if (abs(denom2Y) > 0.0001) sub2.y = clamp(0.5 * (eU - eD) / denom2Y, -0.5, 0.5) * 0.5;
            highp vec2 bestRefined = bestSub + sub2;

            highp vec2 mvUv = bestRefined * uTexel;
            highp vec2 normRaw = mvUv / max(uMaxFlowUv, vec2(0.0001));
            mediump vec2 over = step(vec2(1.0), abs(normRaw));
            mediump float clipped = max(over.x, over.y);
            highp vec2 normMv = clamp(normRaw, vec2(-1.0), vec2(1.0));
            mediump float normErr = max(0.0, bestErr) / 16.0;
            mediump float conf = clamp(1.0 - normErr * 3.5, 0.0, 1.0);
            conf *= (1.0 - clipped);
            gl_FragColor = vec4(normMv * uFlowScale + uFlowBias, conf, 0.5);
        }
    """

        const val CUT_MEAN_FS = """
        precision highp float;
        uniform sampler2D uLuma;
        varying highp vec2 vTexCoord;
        void main() {
            mediump float acc = 0.0;
            for (int j = 0; j < 4; j++) {
                for (int i = 0; i < 4; i++) {
                    highp vec2 p = (vec2(float(i), float(j)) + 0.5) / 4.0;
                    vec4 s = texture2D(uLuma, p);
                    acc += abs(s.r - s.g);
                }
            }
            mediump float mean = acc / 16.0;
            gl_FragColor = vec4(mean, mean, mean, 1.0);
        }
    """

        const val MCFI_WARP_PRESENT_FS = """
        precision highp float;
        uniform sampler2D uPrevTex;
        uniform sampler2D uCurrTex;
        uniform sampler2D uFlowTex;
        uniform sampler2D uCutTex;

        uniform float uCutThreshold;
        uniform float uAlpha;
        // Per-axis flow range: the 160x90 estimation grid has more vertical than horizontal
        // headroom for the same +/-16 px search radius, so one scalar wasted half of it.
        uniform highp vec2 uMaxFlowUv;
        uniform float uArtifactMaskStrength;
        uniform float uBlendCurve;
        uniform float uShutterBlur;
        uniform float uInterpolationEnabled;
        uniform float uSceneCut;
        uniform float uSplitCompare;
        uniform float uSplitPos;
        uniform float uShowVectors;
        uniform float uVectorGridCount;
        uniform float uFlowBias;
        uniform float uFlowScale;
        uniform float uIsBidirGpuFlow;
        uniform float uPictureContrast;
        uniform float uPictureSaturation;
        uniform float uPictureWarmth;
        uniform float uPictureSharpness;
        uniform highp vec2 uVideoTexelSize;

        varying highp vec2 vTexCoord;

        mediump vec3 applyPictureGrade(mediump vec3 color, highp vec2 uv, bool usePrevForSharp) {
            // Neutral settings must be an exact pass-through. Even the neutral
            // contrast/saturation expression below runs in mediump and can
            // round dark tones or tint interpolated frames relative to the
            // untouched real frames, which shows up as a dull picture that
            // flickers at the output cadence.
            if (uPictureSharpness <= 0.01 &&
                abs(uPictureContrast - 1.0) < 0.0005 &&
                abs(uPictureSaturation - 1.0) < 0.0005 &&
                abs(uPictureWarmth) < 0.0005) {
                return color;
            }
            mediump vec3 c = color;
            if (uPictureSharpness > 0.01) {
                highp vec2 dx = vec2(uVideoTexelSize.x, 0.0);
                highp vec2 dy = vec2(0.0, uVideoTexelSize.y);
                mediump vec3 centerRef;
                mediump vec3 n1;
                mediump vec3 n2;
                mediump vec3 n3;
                mediump vec3 n4;
                if (usePrevForSharp) {
                    centerRef = texture2D(uPrevTex, uv).rgb;
                    n1 = texture2D(uPrevTex, clamp(uv + dx, vec2(0.001), vec2(0.999))).rgb;
                    n2 = texture2D(uPrevTex, clamp(uv - dx, vec2(0.001), vec2(0.999))).rgb;
                    n3 = texture2D(uPrevTex, clamp(uv + dy, vec2(0.001), vec2(0.999))).rgb;
                    n4 = texture2D(uPrevTex, clamp(uv - dy, vec2(0.001), vec2(0.999))).rgb;
                } else {
                    centerRef = texture2D(uCurrTex, uv).rgb;
                    n1 = texture2D(uCurrTex, clamp(uv + dx, vec2(0.001), vec2(0.999))).rgb;
                    n2 = texture2D(uCurrTex, clamp(uv - dx, vec2(0.001), vec2(0.999))).rgb;
                    n3 = texture2D(uCurrTex, clamp(uv + dy, vec2(0.001), vec2(0.999))).rgb;
                    n4 = texture2D(uCurrTex, clamp(uv - dy, vec2(0.001), vec2(0.999))).rgb;
                }
                mediump vec3 blur4 = (n1 + n2 + n3 + n4) * 0.25;
                mediump vec3 detail = clamp(centerRef - blur4, vec3(-0.18), vec3(0.18));
                c += detail * (uPictureSharpness * 1.15);
            }
            c = (c - 0.5) * uPictureContrast + 0.5;
            mediump float lumaVal = dot(c, vec3(0.2126, 0.7152, 0.0722));
            c = mix(vec3(lumaVal), c, uPictureSaturation);
            c.r += uPictureWarmth * 0.085;
            c.g += uPictureWarmth * 0.015;
            c.b -= uPictureWarmth * 0.085;
            return clamp(c, 0.0, 1.0);
        }

        void main() {
            highp vec2 uv = vTexCoord;

            mediump vec3 rawPrev = texture2D(uPrevTex, uv).rgb;
            mediump vec3 rawCurr = texture2D(uCurrTex, uv).rgb;

            // Left side of Split-Screen A/B Compare: authentic un-interpolated source FPS!
            if (uSplitCompare > 0.5) {
                float distToLine = abs(uv.x - uSplitPos);
                if (distToLine < 0.0028) {
                    gl_FragColor = vec4(0.92, 0.31, 0.14, 1.0);
                    return;
                }
                if (uv.x < uSplitPos) {
                    gl_FragColor = vec4(applyPictureGrade(rawPrev, uv, true), 1.0);
                    return;
                }
            }

            vec4 flowSample = texture2D(uFlowTex, uv);
            // Confidence collapses to ~0 on a hard cut (and on very bad matches), which is a reliable
            // per-pixel cue to fall back to real frames for both the GPU block-match and CPU flows.
            bool gpuSceneCut = flowSample.b < 0.02;

            // Frame-level cut test. A per-pixel confidence test alone leaves the well-textured parts
            // of a cut frame warped across the cut (half old / half new content = the classic
            // "shredded" frame), so the GPU path also reads a 1x1 mean |prev-curr| luma probe and
            // bails out for the WHOLE frame when it spikes.
            mediump float frameCutMean = texture2D(uCutTex, vec2(0.5, 0.5)).r;
            bool globalSceneCut = frameCutMean > uCutThreshold;

            // Native passthrough or crisp Scene Cut (prevents morphing smear across hard cuts)
            if (uInterpolationEnabled < 0.5 || uSceneCut > 0.5 || gpuSceneCut || globalSceneCut) {
                bool usePrev = uAlpha < 0.5;
                mediump vec3 cutColor = usePrev ? rawPrev : rawCurr;
                gl_FragColor = vec4(applyPictureGrade(cutColor, uv, usePrev), 1.0);
                return;
            }

            // Shape phase alpha according to SVP Profile
            // Continuous easing: a raw step() blended against uAlpha produced a ~0.1 blend-weight
            // jump at exactly uAlpha == 0.5, which shows up as a mid-interval cadence "pop".
            float shapedAlpha = mix(smoothstep(0.0, 1.0, uAlpha), uAlpha, uBlendCurve);

            // Decode high-precision motion vector (per-axis range, same bias/scale as the encoder)
            highp vec2 mv = ((flowSample.rg - uFlowBias) / uFlowScale) * uMaxFlowUv;
            // A bad tap (NaN/Inf, or an FP16 value outside the encoded range) must never tear the
            // frame: sanitize and re-clamp into the legal per-axis search window.
            if (any(notEqual(mv, mv))) {
                mv = vec2(0.0);
            }
            mv = clamp(mv / uMaxFlowUv, vec2(-1.0), vec2(1.0)) * uMaxFlowUv;
            mediump float confidence = flowSample.b;

            // Sub-pixel dead-zone only for tiny thermal noise (< 0.25 px at 1080p)
            if (length(mv) < 0.00018) {
                mv = vec2(0.0);
            }

            // Bidirectional Motion-Compensated Warping:
            highp vec2 uvPrev = clamp(uv - mv * shapedAlpha, vec2(0.001), vec2(0.999));
            highp vec2 uvCurr = clamp(uv + mv * (1.0 - shapedAlpha), vec2(0.001), vec2(0.999));

            mediump vec3 warpedPrev = texture2D(uPrevTex, uvPrev).rgb;
            mediump vec3 warpedCurr = texture2D(uCurrTex, uvCurr).rgb;

            mediump float warpErr = dot(abs(warpedPrev - warpedCurr), vec3(0.3333));
            mediump float rawErr  = dot(abs(rawPrev - rawCurr), vec3(0.3333));

            // Absolute warped-vs-warped disagreement. At a foreground/background occlusion boundary
            // (a hand crossing a high-contrast sleeve, a collar edge) one endpoint's warp resolves
            // to the occluder and the other to the background, so the two warped colours stay far
            // apart no matter how the temporal blend is weighted. Averaging them is exactly what
            // paints a smear/tear of the wrong garment there, so gate that case hard towards the
            // nearest real frame - independent of the user's artifact-mask strength.
            mediump float occlusionBoundary = smoothstep(0.16, 0.46, warpErr);

            // SVP Single-Sided Occlusion Fill (when GPU bidirectional occlusion balance is available):
            // Instead of dropping back to choppy raw frames at object edges, favor whichever warped frame
            // is un-occluded at this exact sub-frame pixel.
            mediump float blendWeight = shapedAlpha;
            mediump float occlusionMask = 0.0;

            // Speed-aware safety: a wrong vector is both more likely and far more visible on fast
            // motion, and the cheap two-frame fallback blend (rawPrev/rawCurr mix) itself ghosts there.
            // As motion approaches the search limit, push the fallback toward the NEAREST real frame
            // and raise the mask floor, trading a little smoothness for a clean edge.
            mediump float flowMagnitude = clamp(
                length(mv / max(uMaxFlowUv, vec2(0.0001))), 0.0, 1.4);
            // Thin fast limbs (hands, arms, sticks) live in the upper part of this ramp; catching them
            // earlier keeps them on the cleanest real frame instead of a warped tear.
            mediump float fastMotion = smoothstep(0.12, 0.55, flowMagnitude);

            if (uIsBidirGpuFlow > 0.5) {
                mediump float occBalance = flowSample.a; // 0.0 = favor prev, 0.5 = balanced, 1.0 = favor curr
                // Nudge the temporal blend toward the un-occluded frame instead of hard-overriding it.
                // An unconditional 0/1 override flips the result per-pixel between the two warped
                // frames wherever the occlusion estimate is noisy, which reads as patchy tearing.
                mediump float occBias = clamp((occBalance - 0.5) * 2.0, -1.0, 1.0);
                blendWeight = clamp(shapedAlpha + occBias * 0.45, 0.0, 1.0);
                // Artifact gate: combine the *relative* warp improvement with an *absolute* mismatch
                // floor and a low-confidence penalty. Relying only on max(0, warpErr - rawErr*0.95)
                // collapses to ~0 wherever the raw frames also disagree — i.e. exactly at occlusions
                // and motion boundaries — so it never masked the ghosting those pixels produce.
                mediump float absMismatch = max(0.0, warpErr - 0.05);
                mediump float severeErr = max(0.0, warpErr - rawErr * 0.95);
                occlusionMask = clamp(
                    (absMismatch * 1.4 + severeErr * 1.6 + (1.0 - confidence) * 0.5) * uArtifactMaskStrength,
                    0.0,
                    0.85
                );
                // Hard low-confidence gate: an untrustworthy vector must never be warped at full
                // weight, so force a fallback toward the nearest real frame in that case.
                occlusionMask = max(occlusionMask, 1.0 - smoothstep(0.05, 0.16, confidence));
            } else {
                mediump float divergence = flowSample.a;
                occlusionMask = clamp(
                    (warpErr * 2.6 + divergence * 0.80 + (1.0 - confidence) * 0.40) * uArtifactMaskStrength,
                    0.0,
                    0.85
                );
                if (warpErr < rawErr * 0.78) {
                    occlusionMask *= 0.40;
                }
                occlusionMask = max(occlusionMask, fastMotion * 0.55);
                // Occlusion boundaries are the one place a partially-blended pixel is always wrong.
                occlusionMask = max(occlusionMask, occlusionBoundary * 0.95);
            }

            // Hard, flow-agnostic safety gate: when warping the two interval endpoints produces
            // frames that disagree MORE than the raw frames themselves, the motion vector is actively
            // harming the picture — the classic signature of a wrong/aliased flow in repetitive or
            // low-texture regions. Fall back to the real frames there regardless of the user's
            // artifact-mask strength; this is what prevents a handful of catastrophic flow outliers
            // from turning the whole picture into shredded noise.
            mediump float hardRegression = max(0.0, warpErr - rawErr * 0.92);
            occlusionMask = max(occlusionMask, smoothstep(0.0, 0.03, hardRegression));

            mediump vec3 mcfiColor = mix(warpedPrev, warpedCurr, blendWeight);
            mediump vec3 fallbackBlend = mix(rawPrev, rawCurr, shapedAlpha);
            mediump vec3 fallbackNearest = (shapedAlpha < 0.5) ? rawPrev : rawCurr;
            mediump vec3 artifactSafe = mix(
                fallbackBlend,
                fallbackNearest,
                max(
                    max(0.45 * uArtifactMaskStrength, fastMotion * 0.85),
                    occlusionBoundary * 0.90
                )
            );

            mediump vec3 finalColor = mix(mcfiColor, artifactSafe, occlusionMask);

            // Optional 180-degree Film Shutter Blend: directional 5-tap blur strictly along motion vector mv
            if (uShutterBlur > 0.01 && length(mv) > 0.0005) {
                highp vec2 blurSpan = mv * uShutterBlur;
                highp vec2 prevShift = mv * shapedAlpha;
                highp vec2 curShift = mv * (1.0 - shapedAlpha);

                highp vec2 p1 = clamp(uv - prevShift - blurSpan * 0.45, vec2(0.001), vec2(0.999));
                highp vec2 c1 = clamp(uv + curShift - blurSpan * 0.45, vec2(0.001), vec2(0.999));
                highp vec2 p2 = clamp(uv - prevShift + blurSpan * 0.45, vec2(0.001), vec2(0.999));
                highp vec2 c2 = clamp(uv + curShift + blurSpan * 0.45, vec2(0.001), vec2(0.999));
                highp vec2 p3 = clamp(uv - prevShift - blurSpan * 0.90, vec2(0.001), vec2(0.999));
                highp vec2 c3 = clamp(uv + curShift - blurSpan * 0.90, vec2(0.001), vec2(0.999));
                highp vec2 p4 = clamp(uv - prevShift + blurSpan * 0.90, vec2(0.001), vec2(0.999));
                highp vec2 c4 = clamp(uv + curShift + blurSpan * 0.90, vec2(0.001), vec2(0.999));

                mediump vec3 s1 = mix(texture2D(uPrevTex, p1).rgb, texture2D(uCurrTex, c1).rgb, blendWeight);
                mediump vec3 s2 = mix(texture2D(uPrevTex, p2).rgb, texture2D(uCurrTex, c2).rgb, blendWeight);
                mediump vec3 s3 = mix(texture2D(uPrevTex, p3).rgb, texture2D(uCurrTex, c3).rgb, blendWeight);
                mediump vec3 s4 = mix(texture2D(uPrevTex, p4).rgb, texture2D(uCurrTex, c4).rgb, blendWeight);

                mediump vec3 shutterColor = finalColor * 0.32 + (s1 + s2) * 0.22 + (s3 + s4) * 0.12;
                finalColor = mix(finalColor, shutterColor, 1.0 - occlusionMask * 0.5);
            }

            // Lightweight in-shader picture tuning (contrast, saturation, warmth, optional sharpening)
            finalColor = applyPictureGrade(finalColor, uv, shapedAlpha < 0.5);

            // Optional SVP Live Motion Vector Overlay
            if (uShowVectors > 0.5) {
                vec2 gridUv = uv * vec2(uVectorGridCount, uVectorGridCount * 0.5625);
                vec2 cellCenter = (floor(gridUv) + 0.5) / vec2(uVectorGridCount, uVectorGridCount * 0.5625);
                vec2 localPos = fract(gridUv) - 0.5;

                vec4 cellFlow = texture2D(uFlowTex, cellCenter);
                highp vec2 cellMv = ((cellFlow.rg - uFlowBias) / uFlowScale) * uMaxFlowUv;
                vec2 dir = cellMv * 14.0;
                float dirLen = length(dir);

                if (dirLen > 0.03) {
                    vec2 clampedDir = dir / max(1.0, dirLen / 0.45);
                    float proj = clamp(dot(localPos, clampedDir) / max(dot(clampedDir, clampedDir), 0.0001), 0.0, 1.0);
                    float distToSeg = length(localPos - clampedDir * proj);
                    float lineMask = smoothstep(0.055, 0.02, distToSeg);
                    float occHighlight = (uIsBidirGpuFlow > 0.5) ? abs(cellFlow.a - 0.5) * 2.0 : cellFlow.a;
                    vec3 arrowColor = mix(
                        vec3(0.0, 0.90, 1.0),
                        vec3(1.0, 0.70, 0.0),
                        clamp(dirLen * 1.4 + occHighlight * 0.65, 0.0, 1.0)
                    );
                    finalColor = mix(finalColor, arrowColor, lineMask * 0.85);
                } else {
                    float dotMask = smoothstep(0.05, 0.02, length(localPos));
                    finalColor = mix(finalColor, vec3(0.0, 0.85, 1.0), dotMask * 0.25);
                }
            }

            gl_FragColor = vec4(finalColor, 1.0);
        }
    """
    }
}
