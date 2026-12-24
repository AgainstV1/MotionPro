package com.motionpro.model

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin evaluation and keyframe editing engine for MotionPro compositions.
 * Zero `android.*` imports so every math and Graph Editor calculation is JVM unit-testable.
 */
object CompEngine {

    /**
     * Exact Newton-Raphson solver for `cubic-bezier(x1, y1, x2, y2)`, matching
     * EditPro's `TimelineEngine.evalCubicBezier` (with overshoot y outside 0..1 preserved).
     */
    fun evalCubicBezier(t: Double, x1: Double, y1: Double, x2: Double, y2: Double): Double {
        val u = t.coerceIn(0.0, 1.0)
        val cx1 = x1.coerceIn(0.0, 1.0)
        val cx2 = x2.coerceIn(0.0, 1.0)
        var s = u
        for (i in 0 until 6) {
            val inv = 1.0 - s
            val x = 3.0 * inv * inv * s * cx1 + 3.0 * inv * s * s * cx2 + s * s * s - u
            val dx = 3.0 * inv * inv * cx1 + 6.0 * inv * s * (cx2 - cx1) + 3.0 * s * s * (1.0 - cx2)
            if (abs(dx) < 1e-5) break
            s = (s - x / dx).coerceIn(0.0, 1.0)
        }
        val inv = 1.0 - s
        return 3.0 * inv * inv * s * y1 + 3.0 * inv * s * s * y2 + s * s * s
    }

    fun evalCubicBezier(t: Double, curve: BezierCurve): Double =
        evalCubicBezier(t, curve.x1, curve.y1, curve.x2, curve.y2)

    fun evalNamedEase(rawT: Double, name: String): Double {
        val t = rawT.coerceIn(0.0, 1.0)
        return when (name) {
            "linear" -> t
            "easeIn" -> t * t * t
            "easeOut" -> {
                val inv = 1.0 - t
                1.0 - inv * inv * inv
            }
            "spring" -> {
                if (t == 0.0 || t == 1.0) t
                else 1.0 - exp(-6.0 * t) * cos(t * Math.PI * 3.0)
            }
            else -> {
                if (t < 0.5) 4.0 * t * t * t
                else {
                    val f = -2.0 * t + 2.0
                    1.0 - (f * f * f) / 2.0
                }
            }
        }
    }

    fun evalTrack(
        keys: List<PropertyKeyframe>,
        baseValue: Double,
        timeSec: Double,
        fallbackCurve: BezierCurve = EasePresets.EASY_EASE.curve
    ): Double {
        if (keys.isEmpty()) return baseValue
        val sorted = keys.sortedBy { it.timeSec }
        if (timeSec <= sorted.first().timeSec) return sorted.first().value
        if (timeSec >= sorted.last().timeSec) return sorted.last().value

        var left = sorted.first()
        var right = sorted.last()
        for (k in sorted) {
            if (k.timeSec <= timeSec) left = k else { right = k; break }
        }
        val span = max(1e-5, right.timeSec - left.timeSec)
        val u = ((timeSec - left.timeSec) / span).coerceIn(0.0, 1.0)
        val eased = when (left.interp) {
            KeyframeInterp.HOLD -> 0.0
            KeyframeInterp.LINEAR -> u
            KeyframeInterp.BEZIER -> evalCubicBezier(u, left.outEase)
        }
        return left.value + (right.value - left.value) * eased
    }

    fun evalProp(comp: Composition, prop: PropId, timeSec: Double): Double {
        val layer = findLayerForProp(comp, prop) ?: return prop.defaultValue
        val base = layer.baseValues[prop] ?: prop.defaultValue
        val keys = layer.properties[prop].orEmpty()
        return evalTrack(keys, base, timeSec, comp.globalCurve)
    }

    fun evalLayerProp(layer: CompLayer, prop: PropId, timeSec: Double): Double {
        val base = layer.baseValues[prop] ?: prop.defaultValue
        return evalTrack(layer.properties[prop].orEmpty(), base, timeSec)
    }

    fun sampleVelocity(
        keys: List<PropertyKeyframe>,
        baseValue: Double,
        timeSec: Double,
        durationSec: Double
    ): Double {
        val eps = (durationSec * 0.005).coerceIn(0.001, 0.02)
        val t0 = (timeSec - eps).coerceAtLeast(0.0)
        val t1 = (timeSec + eps).coerceAtMost(max(0.01, durationSec))
        val dt = max(1e-5, t1 - t0)
        return (evalTrack(keys, baseValue, t1) - evalTrack(keys, baseValue, t0)) / dt
    }

    fun findLayerForProp(comp: Composition, prop: PropId): CompLayer? {
        return comp.layers.firstOrNull { it.properties.containsKey(prop) || it.baseValues.containsKey(prop) }
            ?: comp.layers.firstOrNull()
    }

    fun hasKeyframeAt(layer: CompLayer, prop: PropId, timeSec: Double, fps: Int): Boolean {
        val tol = 0.55 / fps.coerceIn(1, 120)
        return layer.properties[prop].orEmpty().any { abs(it.timeSec - timeSec) <= tol }
    }

    /** Exact AE diamond toggle: adds keyframe at playhead if absent, removes it if already present. */
    fun toggleKeyframeAt(comp: Composition, layerId: String, prop: PropId, timeSec: Double): Composition {
        val snapped = snapToFrame(timeSec.coerceIn(0.0, comp.durationSec), comp.fps)
        val tol = 0.55 / comp.fps.coerceIn(1, 120)
        return comp.copy(
            layers = comp.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val keys = layer.properties[prop].orEmpty()
                val existingIdx = keys.indexOfFirst { abs(it.timeSec - snapped) <= tol }
                val updated = if (existingIdx >= 0) {
                    keys.toMutableList().apply { removeAt(existingIdx) }
                } else {
                    val curVal = evalLayerProp(layer, prop, snapped)
                    (keys + PropertyKeyframe(
                        timeSec = snapped,
                        value = curVal,
                        interp = KeyframeInterp.BEZIER,
                        outEase = comp.globalCurve
                    )).sortedBy { it.timeSec }
                }
                if (updated.isEmpty()) {
                    val curVal = evalLayerProp(layer, prop, snapped)
                    layer.copy(properties = layer.properties - prop, baseValues = layer.baseValues + (prop to curVal))
                } else {
                    layer.copy(properties = layer.properties + (prop to updated))
                }
            }
        )
    }

    fun setPropertyValue(
        comp: Composition,
        layerId: String,
        prop: PropId,
        timeSec: Double,
        value: Double,
        addKeyIfUnanimated: Boolean = false
    ): Composition {
        val clamped = value.coerceIn(prop.min, prop.max)
        val snapped = snapToFrame(timeSec.coerceIn(0.0, comp.durationSec), comp.fps)
        val tol = 0.55 / comp.fps.coerceIn(1, 120)
        return comp.copy(
            layers = comp.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val existingKeys = layer.properties[prop].orEmpty()
                if (existingKeys.isEmpty() && !addKeyIfUnanimated) {
                    layer.copy(baseValues = layer.baseValues + (prop to clamped))
                } else {
                    val idx = existingKeys.indexOfFirst { abs(it.timeSec - snapped) <= tol }
                    val updated = if (idx >= 0) {
                        existingKeys.toMutableList().apply {
                            this[idx] = this[idx].copy(value = clamped)
                        }
                    } else {
                        (existingKeys + PropertyKeyframe(
                            timeSec = snapped,
                            value = clamped,
                            interp = KeyframeInterp.BEZIER,
                            outEase = comp.globalCurve
                        )).sortedBy { it.timeSec }
                    }
                    layer.copy(
                        properties = layer.properties + (prop to updated),
                        baseValues = layer.baseValues + (prop to clamped)
                    )
                }
            }
        )
    }

    fun toggleStopwatch(comp: Composition, layerId: String, prop: PropId, timeSec: Double): Composition {
        val snapped = snapToFrame(timeSec.coerceIn(0.0, comp.durationSec), comp.fps)
        return comp.copy(
            layers = comp.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val existing = layer.properties[prop].orEmpty()
                if (existing.isEmpty()) {
                    val base = layer.baseValues[prop] ?: prop.defaultValue
                    layer.copy(
                        properties = layer.properties + (prop to listOf(
                            PropertyKeyframe(
                                timeSec = snapped,
                                value = base,
                                interp = KeyframeInterp.BEZIER,
                                outEase = comp.globalCurve
                            )
                        ))
                    )
                } else {
                    val cur = evalTrack(existing, layer.baseValues[prop] ?: prop.defaultValue, timeSec)
                    layer.copy(
                        properties = layer.properties - prop,
                        baseValues = layer.baseValues + (prop to cur)
                    )
                }
            }
        )
    }

    fun moveKeyframe(
        comp: Composition,
        layerId: String,
        prop: PropId,
        keyId: String,
        newTimeSec: Double
    ): Composition {
        val snapped = snapToFrame(newTimeSec.coerceIn(0.0, comp.durationSec), comp.fps)
        return comp.copy(
            layers = comp.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val keys = layer.properties[prop].orEmpty()
                if (keys.isEmpty()) return@map layer
                val updated = keys.map {
                    if (it.id == keyId) it.copy(timeSec = snapped) else it
                }.sortedBy { it.timeSec }
                layer.copy(properties = layer.properties + (prop to updated))
            }
        )
    }

    fun deleteKeyframe(comp: Composition, layerId: String, prop: PropId, keyId: String): Composition {
        return comp.copy(
            layers = comp.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val keys = layer.properties[prop].orEmpty().filterNot { it.id == keyId }
                if (keys.isEmpty()) layer.copy(properties = layer.properties - prop)
                else layer.copy(properties = layer.properties + (prop to keys))
            }
        )
    }

    fun setKeyframeInterp(
        comp: Composition,
        layerId: String,
        prop: PropId,
        keyId: String,
        interp: KeyframeInterp
    ): Composition {
        return comp.copy(
            layers = comp.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val keys = layer.properties[prop].orEmpty().map { k ->
                    if (k.id == keyId) k.copy(interp = interp) else k
                }
                layer.copy(properties = layer.properties + (prop to keys))
            }
        )
    }

    /** Reverses all keyframe times for [prop] symmetrically across the comp duration. */
    fun reverseKeyframes(comp: Composition, layerId: String, prop: PropId): Composition {
        return comp.copy(
            layers = comp.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val keys = layer.properties[prop].orEmpty()
                if (keys.size < 2) return@map layer
                val minT = keys.first().timeSec
                val maxT = keys.last().timeSec
                val reversed = keys.map { it.copy(timeSec = snapToFrame(minT + (maxT - it.timeSec), comp.fps)) }
                    .sortedBy { it.timeSec }
                layer.copy(properties = layer.properties + (prop to reversed))
            }
        )
    }

    fun applyCurveToProperty(
        comp: Composition,
        layerId: String,
        prop: PropId,
        preset: EasePreset,
        interp: KeyframeInterp = if (preset.id == "linear") KeyframeInterp.LINEAR else KeyframeInterp.BEZIER
    ): Composition {
        return comp.copy(
            easingName = preset.editProEasing,
            globalCurve = preset.curve,
            layers = comp.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val keys = layer.properties[prop].orEmpty()
                if (keys.isEmpty()) return@map layer
                layer.copy(
                    properties = layer.properties + (prop to keys.map {
                        it.copy(interp = interp, outEase = preset.curve)
                    })
                )
            }
        )
    }

    fun updateKeyframeBezier(
        comp: Composition,
        layerId: String,
        prop: PropId,
        keyId: String,
        curve: BezierCurve
    ): Composition {
        val safe = BezierCurve(
            x1 = curve.x1.coerceIn(0.0, 1.0),
            y1 = curve.y1.coerceIn(-0.8, 1.8),
            x2 = curve.x2.coerceIn(0.0, 1.0),
            y2 = curve.y2.coerceIn(-0.8, 1.8)
        )
        return comp.copy(
            globalCurve = safe,
            layers = comp.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val keys = layer.properties[prop].orEmpty().map { k ->
                    if (k.id == keyId) k.copy(interp = KeyframeInterp.BEZIER, outEase = safe) else k
                }
                layer.copy(properties = layer.properties + (prop to keys))
            }
        )
    }

    /** Samples normalized (posX%, posY%) motion path points for the AE preview overlay. */
    fun sampleMotionPath(comp: Composition, samples: Int = 28): List<Pair<Double, Double>> {
        val hasX = comp.layers.any { it.properties[PropId.POS_X].orEmpty().size >= 2 }
        val hasY = comp.layers.any { it.properties[PropId.POS_Y].orEmpty().size >= 2 }
        if (!hasX && !hasY) return emptyList()
        val n = samples.coerceAtLeast(4)
        return (0..n).map { i ->
            val t = (i.toDouble() / n) * comp.durationSec
            evalProp(comp, PropId.POS_X, t) to evalProp(comp, PropId.POS_Y, t)
        }
    }

    /** Returns keyframe knot positions (posX%, posY%) for drawing blue square AE path nodes. */
    fun motionPathKnots(comp: Composition): List<Pair<Double, Double>> {
        val times = sortedSetOf<Double>()
        comp.layers.forEach { layer ->
            layer.properties[PropId.POS_X].orEmpty().forEach { times += it.timeSec }
            layer.properties[PropId.POS_Y].orEmpty().forEach { times += it.timeSec }
        }
        if (times.size < 2) return emptyList()
        return times.map { t -> evalProp(comp, PropId.POS_X, t) to evalProp(comp, PropId.POS_Y, t) }
    }

    fun allKeyframeTimes(comp: Composition): List<Double> {
        val times = sortedSetOf<Double>()
        comp.layers.forEach { layer ->
            layer.properties.values.forEach { list ->
                list.forEach { times += (it.timeSec * 1000.0).roundToInt() / 1000.0 }
            }
        }
        return times.toList()
    }

    fun jumpPrevKeyframe(comp: Composition, timeSec: Double): Double {
        val times = allKeyframeTimes(comp)
        return times.lastOrNull { it < timeSec - 0.005 } ?: 0.0
    }

    fun jumpNextKeyframe(comp: Composition, timeSec: Double): Double {
        val times = allKeyframeTimes(comp)
        return times.firstOrNull { it > timeSec + 0.005 } ?: comp.durationSec
    }

    fun snapToFrame(timeSec: Double, fps: Int): Double {
        val safeFps = fps.coerceIn(1, 120)
        return (timeSec * safeFps).roundToInt().toDouble() / safeFps
    }

    fun formatSmpte(seconds: Double, fps: Int = 30): String {
        val safeFps = fps.coerceIn(1, 120)
        val t = max(0.0, if (seconds.isFinite()) seconds else 0.0)
        val totalFrames = (t * safeFps).roundToInt()
        val ff = totalFrames % safeFps
        val totalSec = totalFrames / safeFps
        val ss = totalSec % 60
        val mm = (totalSec / 60) % 60
        val hh = totalSec / 3600
        return "%02d:%02d:%02d:%02d".format(hh, mm, ss, ff)
    }

    fun formatFrameNumber(seconds: Double, fps: Int = 30): String {
        val safeFps = fps.coerceIn(1, 120)
        val f = (max(0.0, seconds) * safeFps).roundToInt()
        return "%05df".format(f)
    }

    fun formatRulerTick(seconds: Double, fps: Int = 30): String {
        val t = max(0.0, seconds)
        val s = floor(t % 60.0).toInt()
        val m = floor(t / 60.0).toInt()
        val ff = ((t - floor(t)) * fps.coerceIn(1, 120)).roundToInt() % fps.coerceIn(1, 120)
        return if (m > 0) "%d:%02d:%02d".format(m, s, ff) else if (ff == 0) "%02ds".format(s) else "%02d:%02d".format(s, ff)
    }

    fun slugifyId(name: String): String {
        val cleaned = name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(40)
        return when {
            cleaned.length >= 2 -> cleaned
            cleaned.length == 1 -> "$cleaned-fx"
            else -> "custom-fx"
        }
    }

    fun evalCamera(comp: Composition, rawProgress: Double): CameraKey {
        val layer = comp.layers.firstOrNull { it.role == LayerRole.CAMERA }
        if (layer != null && (layer.properties.containsKey(PropId.CAM_DISTANCE) ||
                layer.properties.containsKey(PropId.CAM_YAW) ||
                layer.properties.containsKey(PropId.CAM_PITCH))
        ) {
            val t = rawProgress.coerceIn(0.0, 1.0) * comp.durationSec
            return CameraKey(
                distance = evalTrack(layer.properties[PropId.CAM_DISTANCE].orEmpty(), comp.cameraStart.distance, t).coerceAtLeast(0.35),
                yawDeg = evalTrack(layer.properties[PropId.CAM_YAW].orEmpty(), comp.cameraStart.yawDeg, t),
                pitchDeg = evalTrack(layer.properties[PropId.CAM_PITCH].orEmpty(), comp.cameraStart.pitchDeg, t)
            )
        }
        val p = evalCubicBezier(rawProgress, comp.globalCurve)
        return CameraKey(
            distance = max(0.35, comp.cameraStart.distance + (comp.cameraEnd.distance - comp.cameraStart.distance) * p),
            yawDeg = comp.cameraStart.yawDeg + (comp.cameraEnd.yawDeg - comp.cameraStart.yawDeg) * p,
            pitchDeg = comp.cameraStart.pitchDeg + (comp.cameraEnd.pitchDeg - comp.cameraStart.pitchDeg) * p
        )
    }

    fun evalFxUniform(comp: Composition, prop: PropId, timeSec: Double): Double {
        val layer = comp.layers.firstOrNull { it.properties.containsKey(prop) }
            ?: return comp.params[fxParamKey(prop)] ?: 0.0
        val base = layer.baseValues[prop] ?: (comp.params[fxParamKey(prop)] ?: 0.0)
        return evalTrack(layer.properties[prop].orEmpty(), base, timeSec).coerceIn(0.0, 1.0)
    }

    fun fxParamKey(prop: PropId): String = when (prop) {
        PropId.WHIP_BLUR -> "whipBlur"
        PropId.ZOOM_BLUR -> "zoomBlur"
        PropId.RGB_SPLIT -> "rgbSplit"
        PropId.GLITCH -> "glitch"
        PropId.FLASH_BLOOM -> "flashBloom"
        else -> prop.name.lowercase()
    }

    fun valueRange(keys: List<PropertyKeyframe>, prop: PropId): Pair<Double, Double> {
        if (keys.isEmpty()) return prop.min to prop.max
        val lo = min(keys.minOf { it.value }, prop.defaultValue)
        val hi = max(keys.maxOf { it.value }, prop.defaultValue)
        val pad = max(1.0, (hi - lo) * 0.2)
        return (lo - pad) to (hi + pad)
    }
}
