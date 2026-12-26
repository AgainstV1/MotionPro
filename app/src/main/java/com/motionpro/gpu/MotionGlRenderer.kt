package com.motionpro.gpu

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import com.motionpro.model.CompEngine
import com.motionpro.model.Composition
import com.motionpro.model.ExportTarget
import com.motionpro.model.Primitive
import com.motionpro.model.PropId
import com.motionpro.model.Transition2DKind
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max
import kotlin.math.sin

/**
 * Live OpenGL ES 2.0 renderer matching MotionPro's calm `#1B1B22` viewer surround.
 * Applies direct preview transform offsets (`posX`, `posY`, `scale`, `rotation`, `opacity`)
 * consistently so dragging handles in the preview window updates content immediately in every mode.
 */
class MotionGlRenderer : GLSurfaceView.Renderer {

    @Volatile var comp: Composition? = null
    @Volatile var playheadSec: Double = 0.0
    @Volatile var swapAB: Boolean = false
    @Volatile var customClipA: Bitmap? = null
    @Volatile var customClipB: Bitmap? = null

    private var program: MotionShaderProgram? = null
    private var fx: FxShader? = null
    private var fxKey: String? = null
    private var fxSpec = FxSpec()
    private var texA = 0
    private var texB = 0
    private var lastKeyA = 0L
    private var lastKeyB = 0L
    private var defaultA: Bitmap? = null
    private var defaultB: Bitmap? = null
    private var viewportW = 1
    private var viewportH = 1
    private var vertexBuffer: FloatBuffer? = null

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        fx = null
        program = MotionShaderProgram()
        texA = MotionShaderProgram.createTexture2D()
        texB = MotionShaderProgram.createTexture2D()
        if (defaultA == null) defaultA = SampleMediaGenerator.makeClipA()
        if (defaultB == null) defaultB = SampleMediaGenerator.makeClipB()
        lastKeyA = 0L
        lastKeyB = 0L
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = max(1, width)
        viewportH = max(1, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val prog = program ?: return
        GLES20.glViewport(0, 0, viewportW, viewportH)
        GLES20.glClearColor(0.105f, 0.105f, 0.133f, 1f) // #1B1B22 matte surround
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val c = comp ?: return
        val bmpA = (if (swapAB) customClipB ?: defaultB else customClipA ?: defaultA) ?: return
        val bmpB = (if (swapAB) customClipA ?: defaultA else customClipB ?: defaultB) ?: return

        ensureUploaded(bmpA, isB = false)
        ensureUploaded(bmpB, isB = true)

        val dur = max(0.1, c.durationSec)
        val tSec = playheadSec.coerceIn(0.0, dur)
        val rawP = (tSec / dur).coerceIn(0.0, 1.0)
        val easedP = CompEngine.evalCubicBezier(rawP, c.globalCurve).toFloat()
        val aspect = viewportW.toFloat() / max(1, viewportH).toFloat()

        val layerTx = (CompEngine.evalProp(c, PropId.POS_X, tSec) / 100.0).toFloat()
        val layerTy = (CompEngine.evalProp(c, PropId.POS_Y, tSec) / 100.0).toFloat()
        val layerScale = (CompEngine.evalProp(c, PropId.SCALE, tSec) / 100.0).toFloat().coerceAtLeast(0.05f)
        val layerRot = CompEngine.evalProp(c, PropId.ROTATION, tSec).toFloat()
        val layerOpacity = (CompEngine.evalProp(c, PropId.OPACITY, tSec) / 100.0).toFloat().coerceIn(0f, 1f)

        val baseUniforms = GpuMath.RenderUniforms(
            brightness = (CompEngine.evalProp(c, PropId.BRIGHTNESS, tSec) / 100.0).toFloat().coerceIn(0f, 4f),
            contrast = (CompEngine.evalProp(c, PropId.CONTRAST, tSec) / 100.0).toFloat().coerceIn(0f, 4f),
            saturation = (CompEngine.evalProp(c, PropId.SATURATION, tSec) / 100.0).toFloat().coerceIn(0f, 4f),
            temperature = (CompEngine.evalProp(c, PropId.TEMPERATURE, tSec) / 100.0).toFloat().coerceIn(-1.5f, 1.5f),
            vignette = (CompEngine.evalProp(c, PropId.VIGNETTE, tSec) / 100.0).toFloat().coerceIn(0f, 1f),
            opacity = layerOpacity,
            whipBlur = CompEngine.evalFxUniform(c, PropId.WHIP_BLUR, tSec).toFloat(),
            zoomBlur = CompEngine.evalFxUniform(c, PropId.ZOOM_BLUR, tSec).toFloat(),
            rgbSplit = CompEngine.evalFxUniform(c, PropId.RGB_SPLIT, tSec).toFloat(),
            glitch = CompEngine.evalFxUniform(c, PropId.GLITCH, tSec).toFloat(),
            flashBloom = CompEngine.evalFxUniform(c, PropId.FLASH_BLOOM, tSec).toFloat(),
            timeSec = tSec.toFloat()
        )

        prog.use()
        when (c.target) {
            ExportTarget.EDITPRO_EFFECT_3D -> draw3DTransition(prog, c, aspect, rawP, easedP, baseUniforms, layerTx, layerTy, layerRot, layerScale)
            ExportTarget.EDITPRO_TRANSITION_2D -> if (c.transition2D == Transition2DKind.FX) drawFx(c, rawP.toFloat(), baseUniforms) else draw2DTransition(prog, c, aspect, easedP, baseUniforms, layerTx, layerTy, layerRot, layerScale)
            ExportTarget.EDITPRO_PRESET -> drawPlaneClip(prog, aspect, texA, baseUniforms, layerTx, layerTy, layerRot, layerScale)
            ExportTarget.EDITPRO_LOOK -> drawPlaneClip(prog, aspect, texA, baseUniforms, layerTx, layerTy, layerRot, layerScale)
        }
    }

    private fun draw3DTransition(
        prog: MotionShaderProgram,
        c: Composition,
        aspect: Float,
        rawP: Double,
        easedP: Float,
        u: GpuMath.RenderUniforms,
        tx: Float,
        ty: Float,
        rotZ: Float,
        scale: Float
    ) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)

        val faces = PrimitiveGeometry.build(c.primitive, aspect, easedP.coerceIn(0f, 1f), c.params)
        val proj = GpuMath.perspective(42f, aspect, 0.1f, 30f)
        val cam = CompEngine.evalCamera(c, rawP)
        val view = GpuMath.viewFromCamera(cam)
        val model = GpuMath.modelTransform(tx * aspect * 2f, -ty * 2f, -rotZ, scale * 0.85f, scale * 0.85f)
        val mvp = GpuMath.multiply(proj, GpuMath.multiply(view, model))

        GLES20.glUniformMatrix4fv(prog.uMvpMatrix, 1, false, mvp, 0)
        prog.applyUniforms(u)
        GLES20.glUniform1f(prog.uUseLighting, 1f)

        for (face in faces) {
            if (face.face == "side") {
                GLES20.glUniform1f(prog.uUseFlatColor, 1f)
                GLES20.glUniform4f(prog.uFlatColor, 0.10f, 0.11f, 0.14f, 1f)
            } else {
                GLES20.glUniform1f(prog.uUseFlatColor, 0f)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (face.face == "back") texB else texA)
                GLES20.glUniform1i(prog.uTexture, 0)
            }
            drawMesh(prog, face.vertices, face.vertexCount)
        }
    }

    private fun draw2DTransition(
        prog: MotionShaderProgram,
        c: Composition,
        aspect: Float,
        p: Float,
        u: GpuMath.RenderUniforms,
        offX: Float,
        offY: Float,
        offRot: Float,
        offScale: Float
    ) {
        val cp = p.coerceIn(0f, 1f)
        when (c.transition2D) {
            Transition2DKind.FX -> Unit // drawn by drawFx
            Transition2DKind.DISSOLVE -> {
                drawPlaneClip(prog, aspect, texA, u.copy(opacity = u.opacity), offX, offY, offRot, offScale)
                drawPlaneClip(prog, aspect, texB, u.copy(opacity = cp * u.opacity), offX, offY, offRot, offScale)
            }
            Transition2DKind.DIP -> {
                if (cp < 0.5f) drawPlaneClip(prog, aspect, texA, u.copy(opacity = (1f - cp * 2f) * u.opacity), offX, offY, offRot, offScale)
                else drawPlaneClip(prog, aspect, texB, u.copy(opacity = ((cp - 0.5f) * 2f) * u.opacity), offX, offY, offRot, offScale)
            }
            Transition2DKind.SLIDE, Transition2DKind.PUSH -> {
                val dx = (c.params["dx"] ?: -1.0).toFloat()
                val dy = (c.params["dy"] ?: 0.0).toFloat()
                drawPlaneClip(prog, aspect, texA, u, tx = dx * p + offX, ty = dy * p + offY, rotZ = offRot, scale = offScale)
                drawPlaneClip(prog, aspect, texB, u, tx = -dx * (1f - p) + offX, ty = -dy * (1f - p) + offY, rotZ = offRot, scale = offScale)
            }
            Transition2DKind.ZOOM -> {
                val from = (c.params["fromScale"] ?: 0.72).toFloat()
                val to = (c.params["toScale"] ?: 1.50).toFloat()
                drawPlaneClip(prog, aspect, texA, u.copy(opacity = (1f - cp) * u.opacity), tx = offX, ty = offY, rotZ = offRot, scale = (1f + (to - 1f) * p) * offScale)
                drawPlaneClip(prog, aspect, texB, u.copy(opacity = cp * u.opacity), tx = offX, ty = offY, rotZ = offRot, scale = (from + (1f - from) * p) * offScale)
            }
            Transition2DKind.WIPE -> {
                val dx = (c.params["dx"] ?: -1.0).toFloat()
                drawPlaneClip(prog, aspect, texA, u.copy(opacity = (1f - cp) * u.opacity), tx = dx * cp * 0.25f + offX, ty = offY, rotZ = offRot, scale = offScale)
                drawPlaneClip(prog, aspect, texB, u.copy(opacity = cp * u.opacity), tx = -dx * (1f - cp) * 0.25f + offX, ty = offY, rotZ = offRot, scale = offScale)
            }
            Transition2DKind.SHAKE -> {
                val amp = (c.params["amplitude"] ?: 0.04).toFloat()
                val freq = (c.params["frequency"] ?: 8.0).toFloat()
                val osc = sin(cp * freq * 6.2831853f) * amp * (1f - cp)
                drawPlaneClip(prog, aspect, texA, u.copy(opacity = (1f - cp) * u.opacity), tx = osc + offX, ty = osc * 0.6f + offY, rotZ = offRot, scale = offScale)
                drawPlaneClip(prog, aspect, texB, u.copy(opacity = cp * u.opacity), tx = -osc + offX, ty = -osc * 0.6f + offY, rotZ = offRot, scale = offScale)
            }
            Transition2DKind.SPIN -> {
                val turns = (c.params["turns"] ?: 0.25).toFloat()
                val rot = cp * 360f * turns
                drawPlaneClip(prog, aspect, texA, u.copy(opacity = (1f - cp) * u.opacity), tx = offX, ty = offY, rotZ = rot + offRot, scale = (1f - cp * 0.25f) * offScale)
                drawPlaneClip(prog, aspect, texB, u.copy(opacity = cp * u.opacity), tx = offX, ty = offY, rotZ = rot - 360f * turns + offRot, scale = (0.75f + cp * 0.25f) * offScale)
            }
        }
    }

    private fun drawFx(c: Composition, progress: Float, u: GpuMath.RenderUniforms) {
        if (c.fxJson != fxKey) {
            fxKey = c.fxJson
            val json = runCatching { org.json.JSONObject(c.fxJson.ifEmpty { "{}" }) }.getOrNull()
            fxSpec = FxSpec.parse(json, mutableListOf()) ?: FxSpec()
        }
        // Same 85% inset the other preview modes use.
        val w = (viewportW * 0.85f).toInt()
        val h = (viewportH * 0.85f).toInt()
        GLES20.glViewport((viewportW - w) / 2, (viewportH - h) / 2, w, h)
        fun v(x: Float) = floatArrayOf(x)
        val shader = fx ?: FxShader().also { fx = it }
        shader.draw(
            fxSpec, progress, w.toFloat() / max(1, h), texA, texB,
            mapOf(
                "uBrightness" to v(u.brightness), "uContrast" to v(u.contrast), "uSaturation" to v(u.saturation),
                "uTemperature" to v(u.temperature), "uVignette" to v(u.vignette), "uOpacity" to v(u.opacity)
            )
        )
        GLES20.glViewport(0, 0, viewportW, viewportH)
    }

    private fun drawPlaneClip(
        prog: MotionShaderProgram,
        aspect: Float,
        texId: Int,
        u: GpuMath.RenderUniforms,
        tx: Float = 0f,
        ty: Float = 0f,
        rotZ: Float = 0f,
        scale: Float = 1f
    ) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        val faces = PrimitiveGeometry.build(Primitive.PLANE, aspect, 0f)
        val proj = GpuMath.perspective(42f, aspect, 0.1f, 30f)
        val view = GpuMath.lookAt(0f, 0f, 2.60f, 0f, 0f, 0f, 0f, 1f, 0f)
        val model = GpuMath.modelTransform(tx * aspect * 2f, -ty * 2f, -rotZ, scale * 0.85f, scale * 0.85f)
        val mvp = GpuMath.multiply(proj, GpuMath.multiply(view, model))
        GLES20.glUniformMatrix4fv(prog.uMvpMatrix, 1, false, mvp, 0)
        prog.applyUniforms(u)
        GLES20.glUniform1f(prog.uUseLighting, 0f)
        GLES20.glUniform1f(prog.uUseFlatColor, 0f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(prog.uTexture, 0)
        for (face in faces) drawMesh(prog, face.vertices, face.vertexCount)
    }

    private fun ensureUploaded(bmp: Bitmap, isB: Boolean) {
        val key = (System.identityHashCode(bmp).toLong() shl 32) or (bmp.generationId.toLong() and 0xFFFF_FFFFL)
        if (isB) {
            if (key != lastKeyB) { MotionShaderProgram.uploadBitmap(texB, bmp); lastKeyB = key }
        } else {
            if (key != lastKeyA) { MotionShaderProgram.uploadBitmap(texA, bmp); lastKeyA = key }
        }
    }

    private fun drawMesh(prog: MotionShaderProgram, vertices: FloatArray, vertexCount: Int) {
        if (vertexCount <= 0) return
        val stride = PrimitiveGeometry.FLOATS_PER_VERTEX * 4
        val buf = vertexBuffer?.takeIf { it.capacity() >= vertices.size }
            ?: ByteBuffer.allocateDirect(max(vertices.size, 1024) * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .also { vertexBuffer = it }
        buf.clear(); buf.put(vertices); buf.flip()
        buf.position(0)
        GLES20.glEnableVertexAttribArray(prog.aPosition)
        GLES20.glVertexAttribPointer(prog.aPosition, 3, GLES20.GL_FLOAT, false, stride, buf)
        buf.position(3)
        GLES20.glEnableVertexAttribArray(prog.aTexCoord)
        GLES20.glVertexAttribPointer(prog.aTexCoord, 2, GLES20.GL_FLOAT, false, stride, buf)
        buf.position(5)
        GLES20.glEnableVertexAttribArray(prog.aNormal)
        GLES20.glVertexAttribPointer(prog.aNormal, 3, GLES20.GL_FLOAT, false, stride, buf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        GLES20.glDisableVertexAttribArray(prog.aPosition)
        GLES20.glDisableVertexAttribArray(prog.aTexCoord)
        GLES20.glDisableVertexAttribArray(prog.aNormal)
    }
}
