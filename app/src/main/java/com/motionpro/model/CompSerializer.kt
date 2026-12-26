package com.motionpro.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-Kotlin serializer for MotionPro `.mcomp.json` compositions.
 * Also supports saving user-created / agent-imported compositions cleanly in `filesDir/comps/`.
 */
object CompSerializer {
    const val FORMAT = "motionpro-comp"
    const val VERSION = 1

    fun toJson(comp: Composition): String {
        val root = JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            put("id", comp.id)
            put("name", comp.name)
            put("category", comp.category)
            put("target", comp.target.name)
            put("effectKind", comp.effectKind.id)
            put("primitive", comp.primitive.id)
            put("transition2D", comp.transition2D.id)
            put("presetAnchor", comp.presetAnchor.id)
            put("durationSec", comp.durationSec)
            put("fps", comp.fps)
            put("width", comp.width)
            put("height", comp.height)
            put("workAreaStartSec", comp.workAreaStartSec)
            put("workAreaEndSec", comp.workAreaEndSec)
            put("easing", comp.easingName)
            put("globalCurve", curveToJson(comp.globalCurve))
            put("cameraStart", cameraToJson(comp.cameraStart))
            put("cameraEnd", cameraToJson(comp.cameraEnd))
            put("grade", JSONObject().apply {
                put("brightness", comp.grade.brightness)
                put("contrast", comp.grade.contrast)
                put("saturation", comp.grade.saturation)
                put("temperature", comp.grade.temperature)
                put("vignette", comp.grade.vignette)
            })
            put("params", JSONObject().apply {
                comp.params.forEach { (k, v) -> put(k, v) }
            })
            if (comp.fxJson.isNotEmpty()) put("fx", JSONObject(comp.fxJson))
            put("isCustom", comp.isCustom)
            put("layers", JSONArray().apply {
                comp.layers.forEach { put(layerToJson(it)) }
            })
        }
        return root.toString(2)
    }

    fun fromJson(json: String): Composition? = runCatching {
        val r = JSONObject(json)
        if (r.optString("format") != FORMAT) return null
        val target = ExportTarget.entries.firstOrNull { it.name == r.optString("target") }
            ?: ExportTarget.EDITPRO_EFFECT_3D
        val effectKind = EffectKind.entries.firstOrNull { it.id.equals(r.optString("effectKind"), true) }
            ?: EffectKind.TRANSITION
        val primitive = Primitive.entries.firstOrNull { it.id.equals(r.optString("primitive"), true) }
            ?: Primitive.CUBE
        val tr2d = Transition2DKind.entries.firstOrNull { it.id.equals(r.optString("transition2D"), true) }
            ?: Transition2DKind.SLIDE
        val anchor = PresetAnchor.entries.firstOrNull { it.id.equals(r.optString("presetAnchor"), true) }
            ?: PresetAnchor.FULL
        val dur = r.optDouble("durationSec", 0.8).coerceIn(0.1, 10.0)
        val params = mutableMapOf<String, Double>()
        r.optJSONObject("params")?.let { o ->
            o.keys().forEach { k ->
                val v = o.optDouble(k, Double.NaN)
                if (v.isFinite()) params[k] = v
            }
        }
        val gradeObj = r.optJSONObject("grade")
        val grade = if (gradeObj != null) GradeValues(
            brightness = gradeObj.optDouble("brightness", 100.0),
            contrast = gradeObj.optDouble("contrast", 100.0),
            saturation = gradeObj.optDouble("saturation", 100.0),
            temperature = gradeObj.optDouble("temperature", 0.0),
            vignette = gradeObj.optDouble("vignette", 0.0)
        ) else GradeValues()

        val layers = mutableListOf<CompLayer>()
        r.optJSONArray("layers")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { layers += layerFromJson(it) }
            }
        }
        Composition(
            id = r.optString("id", "custom-fx").ifBlank { "custom-fx" },
            name = r.optString("name", "Untitled Comp").ifBlank { "Untitled Comp" },
            category = r.optString("category", "Custom"),
            target = target,
            effectKind = effectKind,
            primitive = primitive,
            transition2D = tr2d,
            presetAnchor = anchor,
            durationSec = dur,
            fps = r.optInt("fps", 30).coerceIn(12, 120),
            width = r.optInt("width", 1080).coerceAtLeast(64),
            height = r.optInt("height", 1920).coerceAtLeast(64),
            workAreaStartSec = r.optDouble("workAreaStartSec", 0.0).coerceIn(0.0, dur),
            workAreaEndSec = r.optDouble("workAreaEndSec", dur).coerceIn(0.1, dur),
            easingName = r.optString("easing", "easeInOut"),
            globalCurve = r.optJSONObject("globalCurve")?.let(::curveFromJson) ?: EasePresets.EASY_EASE.curve,
            cameraStart = r.optJSONObject("cameraStart")?.let(::cameraFromJson) ?: CameraKey(),
            cameraEnd = r.optJSONObject("cameraEnd")?.let(::cameraFromJson) ?: CameraKey(3.0, 90.0, 0.0),
            grade = grade,
            params = params,
            fxJson = r.optJSONObject("fx")?.toString().orEmpty(),
            layers = layers,
            isCustom = r.optBoolean("isCustom", true)
        )
    }.getOrNull()

    private fun curveToJson(c: BezierCurve) = JSONObject().apply {
        put("x1", c.x1); put("y1", c.y1); put("x2", c.x2); put("y2", c.y2)
    }

    private fun curveFromJson(o: JSONObject) = BezierCurve(
        o.optDouble("x1", 0.42), o.optDouble("y1", 0.0),
        o.optDouble("x2", 0.58), o.optDouble("y2", 1.0)
    )

    private fun cameraToJson(c: CameraKey) = JSONObject().apply {
        put("distance", c.distance); put("yawDeg", c.yawDeg); put("pitchDeg", c.pitchDeg)
    }

    private fun cameraFromJson(o: JSONObject) = CameraKey(
        o.optDouble("distance", 2.8).coerceAtLeast(0.25),
        o.optDouble("yawDeg", 0.0),
        o.optDouble("pitchDeg", 0.0)
    )

    private fun layerToJson(l: CompLayer) = JSONObject().apply {
        put("id", l.id)
        put("name", l.name)
        put("role", l.role.name)
        put("startSec", l.startSec)
        put("endSec", l.endSec)
        put("expanded", l.expanded)
        put("switches", JSONObject().apply {
            put("visible", l.switches.visible)
            put("solo", l.switches.solo)
            put("locked", l.switches.locked)
            put("is3D", l.switches.is3D)
            put("motionBlur", l.switches.motionBlur)
        })
        put("baseValues", JSONObject().apply {
            l.baseValues.forEach { (p, v) -> put(p.name, v) }
        })
        put("properties", JSONObject().apply {
            l.properties.forEach { (p, keys) ->
                put(p.name, JSONArray().apply {
                    keys.forEach { k ->
                        put(JSONObject().apply {
                            put("id", k.id)
                            put("timeSec", k.timeSec)
                            put("value", k.value)
                            put("interp", k.interp.name)
                            put("outEase", curveToJson(k.outEase))
                        })
                    }
                })
            }
        })
    }

    private fun layerFromJson(o: JSONObject): CompLayer {
        val role = LayerRole.entries.firstOrNull { it.name == o.optString("role") } ?: LayerRole.OUTGOING
        val sw = o.optJSONObject("switches")
        val base = mutableMapOf<PropId, Double>()
        o.optJSONObject("baseValues")?.let { bo ->
            bo.keys().forEach { k ->
                PropId.entries.firstOrNull { it.name == k }?.let { prop ->
                    val v = bo.optDouble(k, Double.NaN)
                    if (v.isFinite()) base[prop] = v
                }
            }
        }
        val props = mutableMapOf<PropId, List<PropertyKeyframe>>()
        o.optJSONObject("properties")?.let { po ->
            po.keys().forEach { k ->
                val prop = PropId.entries.firstOrNull { it.name == k } ?: return@forEach
                val arr = po.optJSONArray(k) ?: return@forEach
                val list = mutableListOf<PropertyKeyframe>()
                for (i in 0 until arr.length()) {
                    val ko = arr.optJSONObject(i) ?: continue
                    val interp = KeyframeInterp.entries.firstOrNull { it.name == ko.optString("interp") }
                        ?: KeyframeInterp.BEZIER
                    list += PropertyKeyframe(
                        id = ko.optString("id", newUid()),
                        timeSec = ko.optDouble("timeSec", 0.0),
                        value = ko.optDouble("value", prop.defaultValue),
                        interp = interp,
                        outEase = ko.optJSONObject("outEase")?.let(::curveFromJson) ?: EasePresets.EASY_EASE.curve
                    )
                }
                if (list.isNotEmpty()) props[prop] = list.sortedBy { it.timeSec }
            }
        }
        return CompLayer(
            id = o.optString("id", newUid()),
            name = o.optString("name", "Layer"),
            role = role,
            startSec = o.optDouble("startSec", 0.0),
            endSec = o.optDouble("endSec", 0.8),
            expanded = o.optBoolean("expanded", true),
            switches = LayerSwitches(
                visible = sw?.optBoolean("visible", true) ?: true,
                solo = sw?.optBoolean("solo", false) ?: false,
                locked = sw?.optBoolean("locked", false) ?: false,
                is3D = sw?.optBoolean("is3D", false) ?: false,
                motionBlur = sw?.optBoolean("motionBlur", false) ?: false
            ),
            baseValues = base,
            properties = props
        )
    }
}
