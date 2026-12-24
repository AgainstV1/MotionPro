package com.motionpro.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompEngineTest {

    @Test
    fun cubicBezierEndpointsAndOvershoot() {
        assertEquals(0.0, CompEngine.evalCubicBezier(0.0, EasePresets.EASY_EASE.curve), 1e-4)
        assertEquals(1.0, CompEngine.evalCubicBezier(1.0, EasePresets.EASY_EASE.curve), 1e-4)
        val linearMid = CompEngine.evalCubicBezier(0.5, EasePresets.LINEAR.curve)
        assertEquals(0.5, linearMid, 1e-3)
        // Overshoot curve exceeds 1.0 before settling back to 1.0
        val peak = (0..20).maxOf { CompEngine.evalCubicBezier(it / 20.0, EasePresets.PUNCH_BACK.curve) }
        assertTrue("Expected overshoot > 1.0, got $peak", peak > 1.02)
    }

    @Test
    fun stopwatchAndKeyframeLifecycle() {
        var c = TemplateLibrary.cubeSpin90()
        val lid = c.layers.first().id
        val startCount = c.layers.first().properties[PropId.ROTATION].orEmpty().size
        assertEquals(0, startCount)

        c = CompEngine.toggleStopwatch(c, lid, PropId.ROTATION, 0.0)
        assertEquals(1, c.layers.first().properties[PropId.ROTATION].orEmpty().size)

        c = CompEngine.setPropertyValue(c, lid, PropId.ROTATION, 0.5, 45.0, addKeyIfUnanimated = true)
        val keys = c.layers.first().properties[PropId.ROTATION].orEmpty()
        assertEquals(2, keys.size)
        assertEquals(45.0, CompEngine.evalTrack(keys, 0.0, 0.5), 1e-2)

        val moved = CompEngine.moveKeyframe(c, lid, PropId.ROTATION, keys.last().id, 0.7)
        assertEquals(0.7, moved.layers.first().properties[PropId.ROTATION]!!.last().timeSec, 0.04)

        val deleted = CompEngine.deleteKeyframe(moved, lid, PropId.ROTATION, keys.last().id)
        assertEquals(1, deleted.layers.first().properties[PropId.ROTATION].orEmpty().size)
    }

    @Test
    fun smpteAndSlugFormatting() {
        assertEquals("00:00:00:00", CompEngine.formatSmpte(0.0, 30))
        assertEquals("00:00:01:15", CompEngine.formatSmpte(1.5, 30))
        assertEquals("whip-zoom-in-90", CompEngine.slugifyId("Whip Zoom In 90!!"))
        assertTrue(Regex("^[a-z0-9][a-z0-9-]{1,40}$").matches(CompEngine.slugifyId("A")))
    }

    @Test
    fun keyframeNavigationJumpsCorrectly() {
        val c = TemplateLibrary.impactShake()
        val next = CompEngine.jumpNextKeyframe(c, 0.0)
        assertTrue(next > 0.0)
        val prev = CompEngine.jumpPrevKeyframe(c, c.durationSec)
        assertTrue(prev < c.durationSec)
    }

    @Test
    fun compSerializerRoundTrip() {
        val orig = TemplateLibrary.cardFlip3D()
        val json = CompSerializer.toJson(orig)
        val decoded = CompSerializer.fromJson(json)
        assertEquals(orig.id, decoded?.id)
        assertEquals(orig.name, decoded?.name)
        assertEquals(orig.primitive, decoded?.primitive)
        assertEquals(orig.layers.size, decoded?.layers?.size)
    }

    @Test
    fun toggleKeyframeReverseInterpAndMotionPath() {
        var c = TemplateLibrary.whipPan()
        val layerId = c.layers.first().id
        assertTrue(CompEngine.sampleMotionPath(c).size >= 5)
        assertTrue(CompEngine.motionPathKnots(c).size >= 2)

        c = CompEngine.toggleKeyframeAt(c, layerId, PropId.SCALE, 0.2)
        val k1 = c.layers.first().properties[PropId.SCALE]!!.first()
        c = CompEngine.setKeyframeInterp(c, layerId, PropId.SCALE, k1.id, KeyframeInterp.HOLD)
        assertEquals(KeyframeInterp.HOLD, c.layers.first().properties[PropId.SCALE]!!.first().interp)

        // Toggling again at the exact same timestamp removes the keyframe
        c = CompEngine.toggleKeyframeAt(c, layerId, PropId.SCALE, 0.2)
        assertTrue(c.layers.first().properties[PropId.SCALE].orEmpty().isEmpty())

        val rev = CompEngine.reverseKeyframes(c, layerId, PropId.POS_X)
        val revKeys = rev.layers.first().properties[PropId.POS_X]!!
        assertEquals(-100.0, revKeys.first().value, 1e-2)
    }
}
