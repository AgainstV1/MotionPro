package com.motionpro.bridge

import com.motionpro.gpu.FxSpec
import org.json.JSONObject

data class ValidationResult(
    val format: String,
    val id: String,
    val errors: List<String>
) {
    val isValid: Boolean get() = errors.isEmpty()
}

/**
 * Pure-Kotlin mirror of EditPro's exact validators (`EffectParser`, `KeyframePresetLibrary`,
 * and `SimpleTransitionLibrary`) so nothing invalid is ever sent to EditPro.
 */
object EditProValidator {

    private val ID_PATTERN = Regex("^[a-z0-9][a-z0-9-]{1,40}$")
    private val EFFECT_KINDS = setOf("transition", "look", "animation")
    private val PRIMITIVES = setOf("plane", "cube", "fold", "page", "shards")
    private val EASINGS = setOf("linear", "easeIn", "easeOut", "easeInOut", "spring")
    private val TRANSITION_2D_KINDS = setOf("dissolve", "dip", "slide", "push", "zoom", "wipe", "shake", "spin", "fx")
    private val ANCHORS = setOf("full", "head", "tail")

    fun validate(json: String): ValidationResult {
        val root = runCatching { JSONObject(json) }.getOrElse {
            return ValidationResult("unknown", "", listOf("not valid JSON"))
        }
        val format = root.optString("format", "")
        val id = root.optString("id", "").trim()
        return when (format) {
            "editpro-preset" -> validatePreset(root, id)
            "editpro-effect" -> validateEffect(root, id)
            "editpro-transition" -> validateTransition(root, id)
            else -> ValidationResult(
                format = format.ifBlank { "unknown" },
                id = id,
                errors = listOf("format must be editpro-preset, editpro-effect, or editpro-transition")
            )
        }
    }

    private fun validatePreset(root: JSONObject, id: String): ValidationResult {
        val errors = mutableListOf<String>()
        if (root.optInt("version", -1) != 1) errors += "version must be 1"
        if (!ID_PATTERN.matches(id)) errors += "id must be lowercase letters, digits and dashes (2-41 chars)"
        if (root.optString("label", "").trim().isEmpty()) errors += "label is required"
        val anchor = root.optString("anchor", "full").lowercase()
        if (anchor !in ANCHORS) errors += "anchor must be full, head or tail"
        val span = root.optDouble("spanSec", 0.0)
        if (span.isNaN() || span < 0.0) errors += "spanSec must be a positive number"
        val arr = root.optJSONArray("keys")
        if (arr == null || arr.length() < 2) {
            errors += "keys must contain at least two keyframes"
        } else {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i)
                if (o == null) { errors += "keys[$i] must be an object"; continue }
                val at = o.optDouble("at", Double.NaN)
                if (at.isNaN() || at < 0.0 || at > 1.0) errors += "keys[$i].at must be between 0 and 1"
                val numKeys = listOf("scale", "opacity", "rotation", "x", "y", "brightness", "contrast", "saturation", "temperature", "vignette")
                val curve = o.optJSONArray("curve")
                if (o.has("curve") && (curve == null || curve.length() != 4 ||
                        (0 until 4).any { !curve.optDouble(it, Double.NaN).isFinite() })) {
                    errors += "keys[$i].curve must be four numbers"
                }
                for (k in numKeys) {
                    if (o.has(k)) {
                        val v = o.optDouble(k, Double.NaN)
                        if (v.isNaN() || v.isInfinite()) errors += "keys[$i].$k must be a number"
                    }
                }
            }
        }
        return ValidationResult("editpro-preset", id, errors)
    }

    private fun validateEffect(root: JSONObject, id: String): ValidationResult {
        val errors = mutableListOf<String>()
        if (root.optInt("version", -1) != 1) errors += "version must be 1"
        if (!ID_PATTERN.matches(id)) errors += "id must be lowercase letters, digits and dashes (2-41 chars)"
        val name = root.optString("name", "").trim()
        if (name.isEmpty()) errors += "name is required"
        if (name.length > 40) errors += "name must be 40 characters or fewer"
        val kind = root.optString("kind", "").lowercase()
        if (kind !in EFFECT_KINDS) errors += "kind must be one of transition, look, animation"
        val duration = root.optDouble("durationSec", 0.8)
        if (duration.isNaN() || duration < 0.1 || duration > 10.0) errors += "durationSec must be between 0.1 and 10"
        val easing = root.optString("easing", "easeInOut")
        if (easing !in EASINGS) errors += "easing must be one of ${EASINGS.joinToString()}"
        val primitive = root.optString("primitive", "").lowercase()
        if (primitive.isNotEmpty() && primitive !in PRIMITIVES) {
            errors += "primitive must be one of ${PRIMITIVES.joinToString()}"
        }
        root.optJSONObject("camera")?.let { cam ->
            listOf("start", "end").forEach { key ->
                cam.optJSONObject(key)?.let { c ->
                    val d = c.optDouble("distance", Double.NaN)
                    val yaw = c.optDouble("yawDeg", 0.0)
                    val pitch = c.optDouble("pitchDeg", 0.0)
                    if (d.isNaN() || d <= 0.0) errors += "camera.$key.distance must be greater than 0"
                    if (yaw < -360.0 || yaw > 360.0) errors += "camera.$key.yawDeg must be between -360 and 360"
                    if (pitch < -180.0 || pitch > 180.0) errors += "camera.$key.pitchDeg must be between -180 and 180"
                }
            }
        }
        val layers = root.optJSONArray("layers")
        if (layers != null) {
            for (i in 0 until layers.length()) {
                val entry = layers.optJSONObject(i)
                if (entry == null) { errors += "layers[$i] must be an object"; continue }
                val src = entry.optString("source", "").lowercase()
                if (src != "outgoing" && src != "incoming") {
                    errors += "layers[$i].source must be outgoing or incoming"
                }
            }
        }
        root.optJSONObject("params")?.let { o ->
            o.keys().forEach { k ->
                val v = o.optDouble(k, Double.NaN)
                if (v.isNaN() || v.isInfinite()) errors += "params.$k must be a number"
            }
        }
        root.optJSONObject("grade")?.let { g ->
            fun chk(k: String, min: Double, max: Double) {
                if (g.has(k)) {
                    val v = g.optDouble(k, Double.NaN)
                    if (v.isNaN() || v < min || v > max) errors += "grade.$k must be between $min and $max"
                }
            }
            chk("brightness", 0.0, 300.0)
            chk("contrast", 0.0, 300.0)
            chk("saturation", 0.0, 300.0)
            chk("temperature", -100.0, 100.0)
            chk("vignette", 0.0, 100.0)
        }
        when (kind) {
            "transition" -> {
                if (primitive.isEmpty()) errors += "a transition needs a primitive"
                if (layers == null || layers.length() == 0) errors += "a transition needs at least one layer"
            }
            "look" -> if (root.optJSONObject("grade") == null) errors += "a look needs a grade block"
            "animation" -> if (primitive.isEmpty()) errors += "an animation needs a primitive"
        }
        return ValidationResult("editpro-effect", id, errors)
    }

    private fun validateTransition(root: JSONObject, id: String): ValidationResult {
        val errors = mutableListOf<String>()
        if (root.optInt("version", -1) != 1) errors += "version must be 1"
        if (!ID_PATTERN.matches(id)) errors += "id must be lowercase letters, digits and dashes (2-41 chars)"
        if (root.optString("label", "").trim().isEmpty()) errors += "label is required"
        val duration = root.optDouble("durationSec", 0.6)
        if (duration.isNaN() || duration < 0.1 || duration > 5.0) errors += "durationSec must be between 0.1 and 5"
        val kind = root.optString("kind", "").lowercase()
        if (kind !in TRANSITION_2D_KINDS) errors += "kind must be one of ${TRANSITION_2D_KINDS.joinToString()}"
        root.optJSONObject("params")?.let { o ->
            o.keys().forEach { k ->
                val v = o.optDouble(k, Double.NaN)
                if (v.isNaN() || v.isInfinite()) errors += "params.$k must be a number"
            }
        }
        if (kind == "fx") FxSpec.parse(root.optJSONObject("fx"), errors)
        return ValidationResult("editpro-transition", id, errors)
    }
}
