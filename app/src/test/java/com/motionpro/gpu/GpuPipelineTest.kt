package com.motionpro.gpu

import com.motionpro.model.CameraKey
import com.motionpro.model.Primitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GpuPipelineTest {

    @Test
    fun allPrimitivesEmitValidInterleavedMeshes() {
        for (p in Primitive.entries) {
            val faces = PrimitiveGeometry.build(p, aspect = 1.77f, progress = 0.5f, params = mapOf("count" to 16.0, "curl" to 0.5))
            assertTrue("Expected faces for $p", faces.isNotEmpty())
            for (f in faces) {
                assertEquals("Vertex stride mismatch for $p/${f.face}", 0, f.vertices.size % PrimitiveGeometry.FLOATS_PER_VERTEX)
                assertEquals(0, f.vertexCount % 3)
                assertTrue("Vertices must be finite for $p/${f.face}", f.vertices.all { it.isFinite() })
            }
        }
    }

    @Test
    fun perspectiveAndViewMatricesAreFinite() {
        val proj = GpuMath.perspective(42f, 16f / 9f, 0.1f, 30f)
        val view = GpuMath.viewFromCamera(CameraKey(distance = 3.0, yawDeg = 45.0, pitchDeg = -10.0))
        val mvp = GpuMath.multiply(proj, view)
        assertEquals(16, mvp.size)
        assertTrue(mvp.all { it.isFinite() })
    }
}
