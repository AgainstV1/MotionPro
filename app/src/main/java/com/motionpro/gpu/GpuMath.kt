package com.motionpro.gpu

import com.motionpro.model.CameraKey
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure-Kotlin 4x4 matrix, camera, grading, and FX uniform helpers matching EditPro's `GpuMath`.
 */
object GpuMath {

    data class RenderUniforms(
        val brightness: Float = 1f,
        val contrast: Float = 1f,
        val saturation: Float = 1f,
        val temperature: Float = 0f,
        val vignette: Float = 0f,
        val opacity: Float = 1f,
        val whipBlur: Float = 0f,
        val zoomBlur: Float = 0f,
        val rgbSplit: Float = 0f,
        val glitch: Float = 0f,
        val flashBloom: Float = 0f,
        val timeSec: Float = 0f
    )

    fun multiply(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(16)
        for (col in 0..3) {
            for (row in 0..3) {
                var sum = 0f
                for (k in 0..3) sum += a[k * 4 + row] * b[col * 4 + k]
                out[col * 4 + row] = sum
            }
        }
        return out
    }

    fun perspective(fovYDeg: Float, aspect: Float, near: Float, far: Float): FloatArray {
        val f = (1.0 / tan(Math.toRadians(fovYDeg.toDouble()) * 0.5)).toFloat()
        val nf = 1f / (near - far)
        val out = FloatArray(16)
        out[0] = f / max(0.01f, aspect)
        out[5] = f
        out[10] = (far + near) * nf
        out[11] = -1f
        out[14] = (2f * far * near) * nf
        return out
    }

    fun viewFromCamera(camera: CameraKey): FloatArray {
        val yawRad = Math.toRadians(camera.yawDeg)
        val pitchRad = Math.toRadians(camera.pitchDeg)
        val d = max(0.35, camera.distance)
        val eyeX = (d * cos(pitchRad) * sin(yawRad)).toFloat()
        val eyeY = (d * sin(pitchRad)).toFloat()
        val eyeZ = (d * cos(pitchRad) * cos(yawRad)).toFloat()
        return lookAt(eyeX, eyeY, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)
    }

    fun lookAt(
        eyeX: Float, eyeY: Float, eyeZ: Float,
        centerX: Float, centerY: Float, centerZ: Float,
        upX: Float, upY: Float, upZ: Float
    ): FloatArray {
        var fx = centerX - eyeX
        var fy = centerY - eyeY
        var fz = centerZ - eyeZ
        val rlf = 1f / max(1e-6f, sqrt(fx * fx + fy * fy + fz * fz))
        fx *= rlf; fy *= rlf; fz *= rlf

        var sx = fy * upZ - fz * upY
        var sy = fz * upX - fx * upZ
        var sz = fx * upY - fy * upX
        val rls = 1f / max(1e-6f, sqrt(sx * sx + sy * sy + sz * sz))
        sx *= rls; sy *= rls; sz *= rls

        val ux = sy * fz - sz * fy
        val uy = sz * fx - sx * fz
        val uz = sx * fy - sy * fx

        return floatArrayOf(
            sx, ux, -fx, 0f,
            sy, uy, -fy, 0f,
            sz, uz, -fz, 0f,
            -(sx * eyeX + sy * eyeY + sz * eyeZ),
            -(ux * eyeX + uy * eyeY + uz * eyeZ),
            (fx * eyeX + fy * eyeY + fz * eyeZ),
            1f
        )
    }

    fun modelTransform(
        tx: Float = 0f,
        ty: Float = 0f,
        rotZDeg: Float = 0f,
        scaleX: Float = 1f,
        scaleY: Float = 1f
    ): FloatArray {
        val rad = Math.toRadians(rotZDeg.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return floatArrayOf(
            c * scaleX, s * scaleX, 0f, 0f,
            -s * scaleY, c * scaleY, 0f, 0f,
            0f, 0f, 1f, 0f,
            tx, ty, 0f, 1f
        )
    }
}
