package com.motionpro.gpu

import com.motionpro.model.Primitive
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin 3D mesh generator matching EditPro's `PrimitiveGeometry` for all 5 primitives:
 * `plane`, `cube`, `fold`, `page`, and `shards`.
 * Interleaved vertex layout: `[x, y, z, u, v, nx, ny, nz]`.
 */
object PrimitiveGeometry {

    const val FLOATS_PER_VERTEX = 8

    data class MeshFace(val face: String, val vertices: FloatArray) {
        val vertexCount: Int get() = vertices.size / FLOATS_PER_VERTEX
    }

    fun build(
        primitive: Primitive,
        aspect: Float,
        progress: Float,
        params: Map<String, Double> = emptyMap()
    ): List<MeshFace> {
        val hw = max(0.25f, aspect.coerceIn(0.4f, 2.5f))
        val hh = 1.0f
        val p = progress.coerceIn(0f, 1f)
        return when (primitive) {
            Primitive.PLANE -> buildPlane(hw, hh)
            Primitive.CUBE -> buildCube(hw, hh)
            Primitive.FOLD -> buildFold(hw, hh, p, params)
            Primitive.PAGE -> buildPage(hw, hh, p, params)
            Primitive.SHARDS -> buildShards(hw, hh, p, params)
        }
    }

    private fun buildPlane(hw: Float, hh: Float): List<MeshFace> {
        val v = mutableListOf<Float>()
        pushQuad(v, -hw, -hh, 0f, 0f, 1f, hw, -hh, 0f, 1f, 1f, hw, hh, 0f, 1f, 0f, -hw, hh, 0f, 0f, 0f, 0f, 0f, 1f)
        return listOf(MeshFace("front", v.toFloatArray()))
    }

    private fun buildCube(hw: Float, hh: Float): List<MeshFace> {
        val depth = hw
        val front = mutableListOf<Float>()
        val back = mutableListOf<Float>()
        val side = mutableListOf<Float>()
        pushQuad(front, -hw, -hh, depth, 0f, 1f, hw, -hh, depth, 1f, 1f, hw, hh, depth, 1f, 0f, -hw, hh, depth, 0f, 0f, 0f, 0f, 1f)
        pushQuad(back, hw, -hh, depth, 0f, 1f, hw, -hh, -depth, 1f, 1f, hw, hh, -depth, 1f, 0f, hw, hh, depth, 0f, 0f, 1f, 0f, 0f)
        pushQuad(back, hw, -hh, -depth, 0f, 1f, -hw, -hh, -depth, 1f, 1f, -hw, hh, -depth, 1f, 0f, hw, hh, -depth, 0f, 0f, 0f, 0f, -1f)
        pushQuad(back, -hw, -hh, -depth, 0f, 1f, -hw, -hh, depth, 1f, 1f, -hw, hh, depth, 1f, 0f, -hw, hh, -depth, 0f, 0f, -1f, 0f, 0f)
        pushQuad(side, -hw, hh, depth, 0f, 1f, hw, hh, depth, 1f, 1f, hw, hh, -depth, 1f, 0f, -hw, hh, -depth, 0f, 0f, 0f, 1f, 0f)
        pushQuad(side, -hw, -hh, -depth, 0f, 1f, hw, -hh, -depth, 1f, 1f, hw, -hh, depth, 1f, 0f, -hw, -hh, depth, 0f, 0f, 0f, -1f, 0f)
        return listOf(MeshFace("front", front.toFloatArray()), MeshFace("back", back.toFloatArray()), MeshFace("side", side.toFloatArray()))
    }

    private fun buildFold(hw: Float, hh: Float, progress: Float, params: Map<String, Double>): List<MeshFace> {
        val maxAngle = (params["angle"] ?: 95.0).coerceIn(20.0, 180.0)
        val angleRad = Math.toRadians(maxAngle * progress)
        val ca = cos(angleRad).toFloat()
        val sa = sin(angleRad).toFloat()
        val front = mutableListOf<Float>()
        pushQuad(front, -hw * ca, -hh, -hw * sa, 0f, 1f, 0f, -hh, 0f, 0.5f, 1f, 0f, hh, 0f, 0.5f, 0f, -hw * ca, hh, -hw * sa, 0f, 0f, -sa, 0f, ca)
        pushQuad(front, 0f, -hh, 0f, 0.5f, 1f, hw * ca, -hh, -hw * sa, 1f, 1f, hw * ca, hh, -hw * sa, 1f, 0f, 0f, hh, 0f, 0.5f, 0f, sa, 0f, ca)
        val back = mutableListOf<Float>()
        pushQuad(back, -hw, -hh, -0.02f, 0f, 1f, hw, -hh, -0.02f, 1f, 1f, hw, hh, -0.02f, 1f, 0f, -hw, hh, -0.02f, 0f, 0f, 0f, 0f, 1f)
        return listOf(MeshFace("back", back.toFloatArray()), MeshFace("front", front.toFloatArray()))
    }

    private fun buildPage(hw: Float, hh: Float, progress: Float, params: Map<String, Double>): List<MeshFace> {
        val curl = (params["curl"] ?: 0.4).coerceIn(0.05, 1.0).toFloat()
        val strips = 20
        val front = mutableListOf<Float>()
        val turnAngle = (progress * Math.PI).toFloat()
        for (i in 0 until strips) {
            val u0 = i.toFloat() / strips
            val u1 = (i + 1).toFloat() / strips
            fun pt(u: Float): Triple<Float, Float, Float> {
                val baseX = -hw + u * 2f * hw
                val theta = turnAngle * u
                val bend = sin(u * Math.PI).toFloat() * curl * sin(progress * Math.PI).toFloat()
                return Triple(-hw + (baseX + hw) * cos(theta) * (1f - 0.15f * bend), sin(theta) * hw * 0.55f + bend * 0.45f, theta)
            }
            val (x0, z0, t0) = pt(u0)
            val (x1, z1, _) = pt(u1)
            val nx = sin(t0)
            val nz = cos(t0).coerceAtLeast(0.15f)
            val invLen = 1f / max(1e-5f, sqrt(nx * nx + nz * nz))
            pushQuad(front, x0, -hh, z0, u0, 1f, x1, -hh, z1, u1, 1f, x1, hh, z1, u1, 0f, x0, hh, z0, u0, 0f, nx * invLen, 0f, nz * invLen)
        }
        val back = mutableListOf<Float>()
        pushQuad(back, -hw, -hh, -0.02f, 0f, 1f, hw, -hh, -0.02f, 1f, 1f, hw, hh, -0.02f, 1f, 0f, -hw, hh, -0.02f, 0f, 0f, 0f, 0f, 1f)
        return listOf(MeshFace("back", back.toFloatArray()), MeshFace("front", front.toFloatArray()))
    }

    private fun buildShards(hw: Float, hh: Float, progress: Float, params: Map<String, Double>): List<MeshFace> {
        val count = (params["count"] ?: 16.0).toInt().coerceIn(4, 64)
        val spread = (params["spread"] ?: 0.6).toFloat().coerceIn(0.1f, 2.5f)
        val cols = max(2, ceil(sqrt(count.toDouble() * 1.4)).toInt())
        val rows = max(2, ceil(count.toDouble() / cols).toInt())
        val cellW = (2f * hw) / cols
        val cellH = (2f * hh) / rows
        val front = mutableListOf<Float>()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val u0 = c.toFloat() / cols
                val u1 = (c + 1).toFloat() / cols
                val v0 = 1f - (r + 1).toFloat() / rows
                val v1 = 1f - r.toFloat() / rows
                val cx = -hw + (c + 0.5f) * cellW
                val cy = -hh + (r + 0.5f) * cellH
                val seed = (r * 73 + c * 31 + 17) % 97
                val rand = (seed / 97f) - 0.5f
                val ox = cx * (1f + progress * spread * (0.9f + rand * 0.6f))
                val oy = cy * (1f + progress * spread * (0.7f - rand * 0.5f)) + progress * progress * spread * 0.45f * rand
                val oz = progress * (0.5f + abs(rand) * 1.4f) * (if (seed % 2 == 0) 1f else -1f)
                val rot = progress * (1.2f + rand * 2.4f)
                val cr = cos(rot)
                val sr = sin(rot)
                val shrink = max(0.05f, 1f - progress * 0.65f)
                val sx = (cellW * 0.5f) * shrink
                val sy = (cellH * 0.5f) * shrink
                fun pt(lx: Float, ly: Float) = Triple(ox + lx * cr, oy + ly, oz + lx * sr)
                val p0 = pt(-sx, -sy); val p1 = pt(sx, -sy); val p2 = pt(sx, sy); val p3 = pt(-sx, sy)
                pushQuad(front, p0.first, p0.second, p0.third, u0, v1, p1.first, p1.second, p1.third, u1, v1, p2.first, p2.second, p2.third, u1, v0, p3.first, p3.second, p3.third, u0, v0, -sr, 0f, cr)
            }
        }
        val back = mutableListOf<Float>()
        pushQuad(back, -hw, -hh, -0.05f, 0f, 1f, hw, -hh, -0.05f, 1f, 1f, hw, hh, -0.05f, 1f, 0f, -hw, hh, -0.05f, 0f, 0f, 0f, 0f, 1f)
        return listOf(MeshFace("back", back.toFloatArray()), MeshFace("front", front.toFloatArray()))
    }

    private fun pushQuad(
        out: MutableList<Float>,
        x0: Float, y0: Float, z0: Float, u0: Float, v0: Float,
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        fun add(x: Float, y: Float, z: Float, u: Float, v: Float) {
            out += x; out += y; out += z; out += u; out += v; out += nx; out += ny; out += nz
        }
        add(x0, y0, z0, u0, v0); add(x1, y1, z1, u1, v1); add(x2, y2, z2, u2, v2)
        add(x0, y0, z0, u0, v0); add(x2, y2, z2, u2, v2); add(x3, y3, z3, u3, v3)
    }
}
