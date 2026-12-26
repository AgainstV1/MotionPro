package com.motionpro.bridge

import com.motionpro.model.BezierCurve
import com.motionpro.model.CameraKey
import com.motionpro.model.CompEngine
import com.motionpro.model.CompLayer
import com.motionpro.model.CompSerializer
import com.motionpro.model.Composition
import com.motionpro.model.EasePresets
import com.motionpro.model.EffectKind
import com.motionpro.model.ExportTarget
import com.motionpro.model.GradeValues
import com.motionpro.model.KeyframeInterp
import com.motionpro.model.LayerRole
import com.motionpro.model.LayerSwitches
import com.motionpro.model.PresetAnchor
import com.motionpro.model.Primitive
import com.motionpro.model.PropId
import com.motionpro.model.PropertyKeyframe
import com.motionpro.model.Transition2DKind
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compiles MotionPro compositions into validated EditPro JSON formats AND imports any of the
 * 4 JSON formats (`motionpro-comp`, `editpro-preset`, `editpro-effect`, `editpro-transition`)
 * straight into an editable MotionPro [Composition].
 */
object EditProExporter {

    private fun r2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
    private fun r3(v: Double): Double = (v * 1000.0).roundToInt() / 1000.0

    fun export(comp: Composition, overrideTarget: ExportTarget = comp.target): String = when (overrideTarget) {
        ExportTarget.EDITPRO_PRESET -> toPresetJson(comp)
        ExportTarget.EDITPRO_EFFECT_3D -> toEffect3DJson(comp)
        ExportTarget.EDITPRO_TRANSITION_2D -> toTransition2DJson(comp)
        ExportTarget.EDITPRO_LOOK -> toLookJson(comp)
    }

    /**
     * Exports a MotionPro composition as an `editpro-preset` JSON.
     * Densely samples custom cubic-bezier curves so AE-style elastic/expo/overshoot velocity
     * curves play back faithfully inside EditPro immediately!
     */
    fun toPresetJson(comp: Composition, sampleSteps: Int = 24): String {
        val safeId = CompEngine.slugifyId(comp.id)
        val safeLabel = comp.name.trim().ifBlank { "Custom Preset" }.take(40)
        val dur = comp.durationSec.coerceIn(0.1, 10.0)
        val exportProps = PropId.entries.filter { it.exportKey != null }
        val animatedProps = exportProps.filter { p ->
            comp.layers.any { it.properties[p].orEmpty().isNotEmpty() }
        }.ifEmpty { listOf(PropId.SCALE, PropId.OPACITY) }

        val steps = sampleSteps.coerceIn(2, 24)
        val keysArr = JSONArray()
        for (i in 0 until steps) {
            val at = i.toDouble() / (steps - 1)
            val t = at * dur
            // Samples already contain the easing, so EditPro must join them linearly.
            val linear = JSONArray().put(0.333).put(0.333).put(0.667).put(0.667)
            val obj = JSONObject().put("at", r3(at)).put("curve", linear)
            for (p in animatedProps) {
                val keyName = p.exportKey ?: continue
                obj.put(keyName, r2(CompEngine.evalProp(comp, p, t)))
            }
            keysArr.put(obj)
        }

        val root = JSONObject().apply {
            put("format", "editpro-preset")
            put("version", 1)
            put("id", safeId)
            put("label", safeLabel)
            put("anchor", comp.presetAnchor.id)
            put("spanSec", r2(dur))
            put("keys", keysArr)
        }
        return root.toString(2)
    }

    fun toEffect3DJson(comp: Composition): String {
        val safeId = CompEngine.slugifyId(comp.id)
        val safeName = comp.name.trim().ifBlank { "3D Transition" }.take(40)
        val dur = comp.durationSec.coerceIn(0.1, 10.0)
        val kind = if (comp.effectKind == EffectKind.ANIMATION) "animation" else "transition"
        val camStart = CompEngine.evalCamera(comp, 0.0)
        val camEnd = CompEngine.evalCamera(comp, 1.0)
        val params = buildExportParams(comp)

        val root = JSONObject().apply {
            put("format", "editpro-effect")
            put("version", 1)
            put("id", safeId)
            put("name", safeName)
            put("kind", kind)
            put("durationSec", r2(dur))
            put("easing", comp.easingName.takeIf { it in setOf("linear", "easeIn", "easeOut", "easeInOut", "spring") } ?: "easeInOut")
            put("primitive", comp.primitive.id)
            if (kind == "transition") {
                put("layers", JSONArray().apply {
                    put(JSONObject().put("source", "outgoing").put("face", "front"))
                    put(JSONObject().put("source", "incoming").put("face", "back"))
                })
            }
            put("camera", JSONObject().apply {
                put("start", JSONObject().apply {
                    put("distance", r2(max(0.25, camStart.distance)))
                    put("yawDeg", r2(camStart.yawDeg.coerceIn(-360.0, 360.0)))
                    put("pitchDeg", r2(camStart.pitchDeg.coerceIn(-180.0, 180.0)))
                })
                put("end", JSONObject().apply {
                    put("distance", r2(max(0.25, camEnd.distance)))
                    put("yawDeg", r2(camEnd.yawDeg.coerceIn(-360.0, 360.0)))
                    put("pitchDeg", r2(camEnd.pitchDeg.coerceIn(-180.0, 180.0)))
                })
            })
            if (params.isNotEmpty()) {
                put("params", JSONObject().apply { params.forEach { (k, v) -> put(k, r3(v)) } })
            }
        }
        return root.toString(2)
    }

    fun toTransition2DJson(comp: Composition): String {
        val safeId = CompEngine.slugifyId(comp.id)
        val safeLabel = comp.name.trim().ifBlank { "2D Transition" }.take(40)
        val dur = comp.durationSec.coerceIn(0.1, 5.0)
        val params = buildExportParams(comp)
        val root = JSONObject().apply {
            put("format", "editpro-transition")
            put("version", 1)
            put("id", safeId)
            put("label", safeLabel)
            put("durationSec", r2(dur))
            put("kind", comp.transition2D.id)
            if (comp.transition2D == Transition2DKind.FX) put("fx", JSONObject(comp.fxJson.ifEmpty { "{}" }))
            if (params.isNotEmpty()) {
                put("params", JSONObject().apply { params.forEach { (k, v) -> put(k, r3(v)) } })
            }
        }
        return root.toString(2)
    }

    fun toLookJson(comp: Composition): String {
        val safeId = CompEngine.slugifyId(comp.id)
        val safeName = comp.name.trim().ifBlank { "Custom Look" }.take(40)
        val g = GradeValues(
            brightness = CompEngine.evalProp(comp, PropId.BRIGHTNESS, 0.0).coerceIn(0.0, 300.0),
            contrast = CompEngine.evalProp(comp, PropId.CONTRAST, 0.0).coerceIn(0.0, 300.0),
            saturation = CompEngine.evalProp(comp, PropId.SATURATION, 0.0).coerceIn(0.0, 300.0),
            temperature = CompEngine.evalProp(comp, PropId.TEMPERATURE, 0.0).coerceIn(-100.0, 100.0),
            vignette = CompEngine.evalProp(comp, PropId.VIGNETTE, 0.0).coerceIn(0.0, 100.0)
        )
        val root = JSONObject().apply {
            put("format", "editpro-effect")
            put("version", 1)
            put("id", safeId)
            put("name", safeName)
            put("kind", "look")
            put("grade", JSONObject().apply {
                put("brightness", r2(g.brightness))
                put("contrast", r2(g.contrast))
                put("saturation", r2(g.saturation))
                put("temperature", r2(g.temperature))
                put("vignette", r2(g.vignette))
            })
        }
        return root.toString(2)
    }

    private fun buildExportParams(comp: Composition): Map<String, Double> {
        val out = comp.params.toMutableMap()
        val midT = comp.durationSec * 0.5
        listOf(PropId.WHIP_BLUR, PropId.ZOOM_BLUR, PropId.RGB_SPLIT, PropId.GLITCH, PropId.FLASH_BLOOM).forEach { p ->
            val peak = max(CompEngine.evalFxUniform(comp, p, midT), CompEngine.evalFxUniform(comp, p, 0.0))
            if (peak > 0.01) out[CompEngine.fxParamKey(p)] = peak
        }
        return out
    }

    /**
     * Imports any JSON file created by a user, an AI agent, or EditPro back into MotionPro.
     * Accepts `motionpro-comp`, `editpro-preset`, `editpro-effect`, and `editpro-transition`.
     */
    sealed interface ImportResult {
        data class Ok(val composition: Composition) : ImportResult
        data class Failed(val errors: List<String>) : ImportResult
    }

    fun importAnyJson(json: String): ImportResult {
        val root = runCatching { JSONObject(json) }.getOrElse {
            return ImportResult.Failed(listOf("Not valid JSON — check for trailing commas or missing quotes."))
        }
        return when (val format = root.optString("format", "")) {
            CompSerializer.FORMAT -> {
                val c = CompSerializer.fromJson(json)
                if (c != null) ImportResult.Ok(c.copy(isCustom = true))
                else ImportResult.Failed(listOf("Invalid motionpro-comp JSON."))
            }
            "editpro-preset" -> {
                val v = EditProValidator.validate(json)
                if (!v.isValid) return ImportResult.Failed(v.errors)
                val dur = root.optDouble("spanSec", 0.6).takeIf { it > 0.09 } ?: 0.6
                val anchor = PresetAnchor.entries.firstOrNull {
                    it.id.equals(root.optString("anchor", "full"), true)
                } ?: PresetAnchor.FULL
                val propKeys = mutableMapOf<PropId, MutableList<PropertyKeyframe>>()
                val arr = root.getJSONArray("keys")
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val at = o.optDouble("at", 0.0).coerceIn(0.0, 1.0) * dur
                    PropId.entries.filter { it.exportKey != null }.forEach { prop ->
                        val k = prop.exportKey!!
                        if (o.has(k)) {
                            propKeys.getOrPut(prop) { mutableListOf() } += PropertyKeyframe(
                                timeSec = at,
                                value = o.getDouble(k),
                                interp = KeyframeInterp.BEZIER,
                                outEase = o.optJSONArray("curve")
                                    ?.let { BezierCurve(it.getDouble(0), it.getDouble(1), it.getDouble(2), it.getDouble(3)) }
                                    ?: EasePresets.EASY_EASE.curve
                            )
                        }
                    }
                }
                ImportResult.Ok(
                    Composition(
                        id = root.getString("id"),
                        name = root.getString("label"),
                        category = "Imported",
                        target = ExportTarget.EDITPRO_PRESET,
                        effectKind = EffectKind.ANIMATION,
                        presetAnchor = anchor,
                        durationSec = dur,
                        workAreaEndSec = dur,
                        layers = listOf(
                            CompLayer(
                                id = "layer-out",
                                name = "Preset Layer",
                                role = LayerRole.OUTGOING,
                                endSec = dur,
                                properties = propKeys.mapValues { it.value.sortedBy { k -> k.timeSec } }
                            )
                        ),
                        isCustom = true
                    )
                )
            }
            "editpro-effect" -> {
                val v = EditProValidator.validate(json)
                if (!v.isValid) return ImportResult.Failed(v.errors)
                val kindRaw = root.optString("kind", "transition").lowercase()
                val kind = EffectKind.entries.firstOrNull { it.id == kindRaw } ?: EffectKind.TRANSITION
                val dur = root.optDouble("durationSec", 0.8).coerceIn(0.1, 10.0)
                val easing = root.optString("easing", "easeInOut")
                val primitive = Primitive.entries.firstOrNull {
                    it.id.equals(root.optString("primitive", "cube"), true)
                } ?: Primitive.CUBE
                val camObj = root.optJSONObject("camera")
                val cStart = camObj?.optJSONObject("start")?.let {
                    CameraKey(it.optDouble("distance", 3.0), it.optDouble("yawDeg", 0.0), it.optDouble("pitchDeg", 0.0))
                } ?: CameraKey(3.0, 0.0, 0.0)
                val cEnd = camObj?.optJSONObject("end")?.let {
                    CameraKey(it.optDouble("distance", 3.0), it.optDouble("yawDeg", 90.0), it.optDouble("pitchDeg", 0.0))
                } ?: CameraKey(3.0, 90.0, 0.0)
                val params = mutableMapOf<String, Double>()
                root.optJSONObject("params")?.let { o ->
                    o.keys().forEach { k ->
                        val valNum = o.optDouble(k, Double.NaN)
                        if (valNum.isFinite()) params[k] = valNum
                    }
                }
                val gObj = root.optJSONObject("grade")
                val grade = if (gObj != null) GradeValues(
                    brightness = gObj.optDouble("brightness", 100.0),
                    contrast = gObj.optDouble("contrast", 100.0),
                    saturation = gObj.optDouble("saturation", 100.0),
                    temperature = gObj.optDouble("temperature", 0.0),
                    vignette = gObj.optDouble("vignette", 0.0)
                ) else GradeValues()

                val target = if (kind == EffectKind.LOOK) ExportTarget.EDITPRO_LOOK else ExportTarget.EDITPRO_EFFECT_3D
                val layers = if (kind == EffectKind.LOOK) {
                    listOf(
                        CompLayer(
                            id = "layer-fx",
                            name = "Color Look",
                            role = LayerRole.ADJUSTMENT,
                            endSec = dur,
                            baseValues = mapOf(
                                PropId.BRIGHTNESS to grade.brightness,
                                PropId.CONTRAST to grade.contrast,
                                PropId.SATURATION to grade.saturation,
                                PropId.TEMPERATURE to grade.temperature,
                                PropId.VIGNETTE to grade.vignette
                            )
                        )
                    )
                } else {
                    listOf(
                        CompLayer(
                            id = "layer-cam",
                            name = "3D Camera",
                            role = LayerRole.CAMERA,
                            endSec = dur,
                            switches = LayerSwitches(is3D = true),
                            properties = mapOf(
                                PropId.CAM_YAW to listOf(
                                    PropertyKeyframe(timeSec = 0.0, value = cStart.yawDeg),
                                    PropertyKeyframe(timeSec = dur, value = cEnd.yawDeg)
                                ),
                                PropId.CAM_PITCH to listOf(
                                    PropertyKeyframe(timeSec = 0.0, value = cStart.pitchDeg),
                                    PropertyKeyframe(timeSec = dur, value = cEnd.pitchDeg)
                                ),
                                PropId.CAM_DISTANCE to listOf(
                                    PropertyKeyframe(timeSec = 0.0, value = cStart.distance),
                                    PropertyKeyframe(timeSec = dur, value = cEnd.distance)
                                )
                            )
                        ),
                        CompLayer(id = "layer-out", name = "Clip A · Outgoing", role = LayerRole.OUTGOING, endSec = dur, switches = LayerSwitches(is3D = true), expanded = false),
                        CompLayer(id = "layer-in", name = "Clip B · Incoming", role = LayerRole.INCOMING, endSec = dur, switches = LayerSwitches(is3D = true), expanded = false)
                    )
                }
                ImportResult.Ok(
                    Composition(
                        id = root.getString("id"),
                        name = root.getString("name"),
                        category = "Imported",
                        target = target,
                        effectKind = kind,
                        primitive = primitive,
                        durationSec = dur,
                        workAreaEndSec = dur,
                        easingName = easing,
                        globalCurve = EasePresets.byId(easing).curve,
                        cameraStart = cStart,
                        cameraEnd = cEnd,
                        grade = grade,
                        params = params,
                        layers = layers,
                        isCustom = true
                    )
                )
            }
            "editpro-transition" -> {
                val v = EditProValidator.validate(json)
                if (!v.isValid) return ImportResult.Failed(v.errors)
                val dur = root.optDouble("durationSec", 0.6).coerceIn(0.1, 5.0)
                val trKind = Transition2DKind.entries.firstOrNull {
                    it.id.equals(root.optString("kind", "slide"), true)
                } ?: Transition2DKind.SLIDE
                val params = mutableMapOf<String, Double>()
                root.optJSONObject("params")?.let { o ->
                    o.keys().forEach { k ->
                        val valNum = o.optDouble(k, Double.NaN)
                        if (valNum.isFinite()) params[k] = valNum
                    }
                }
                ImportResult.Ok(
                    Composition(
                        id = root.getString("id"),
                        name = root.getString("label"),
                        category = "Imported",
                        target = ExportTarget.EDITPRO_TRANSITION_2D,
                        effectKind = EffectKind.TRANSITION,
                        transition2D = trKind,
                        fxJson = root.optJSONObject("fx")?.toString().orEmpty(),
                        durationSec = dur,
                        workAreaEndSec = dur,
                        params = params,
                        layers = listOf(
                            CompLayer(id = "layer-out", name = "Clip A · Outgoing", role = LayerRole.OUTGOING, endSec = dur),
                            CompLayer(id = "layer-in", name = "Clip B · Incoming", role = LayerRole.INCOMING, endSec = dur, expanded = false)
                        ),
                        isCustom = true
                    )
                )
            }
            else -> ImportResult.Failed(listOf("Unknown format \"$format\". Expected editpro-preset, editpro-effect, editpro-transition, or motionpro-comp."))
        }
    }
}
