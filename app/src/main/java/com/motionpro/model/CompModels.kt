package com.motionpro.model

import java.util.UUID

/** Which EditPro format a MotionPro composition exports to. */
enum class ExportTarget(val label: String, val shortLabel: String, val format: String) {
    EDITPRO_PRESET("Keyframe Preset", "Preset", "editpro-preset"),
    EDITPRO_EFFECT_3D("3D Effect / Transition", "3D FX", "editpro-effect"),
    EDITPRO_TRANSITION_2D("2D Transition", "2D Trans", "editpro-transition"),
    EDITPRO_LOOK("Color Look", "Look", "editpro-effect")
}

/** Matches EditPro's EffectKind. */
enum class EffectKind(val id: String) {
    TRANSITION("transition"),
    LOOK("look"),
    ANIMATION("animation")
}

/** Matches EditPro's 5 validated 3D primitives. */
enum class Primitive(val id: String, val label: String) {
    PLANE("plane", "Plane"),
    CUBE("cube", "Cube 3D"),
    FOLD("fold", "Fold"),
    PAGE("page", "Page Curl"),
    SHARDS("shards", "Shards")
}

/** Matches EditPro's 8 validated 2D transition kinds. */
enum class Transition2DKind(val id: String, val label: String) {
    DISSOLVE("dissolve", "Dissolve"),
    DIP("dip", "Dip to Color"),
    SLIDE("slide", "Slide"),
    PUSH("push", "Push"),
    ZOOM("zoom", "Zoom"),
    WIPE("wipe", "Wipe"),
    SHAKE("shake", "Shake"),
    SPIN("spin", "Spin"),
    FX("fx", "FX")
}

/** Where a Keyframe Preset anchors on an EditPro clip. */
enum class PresetAnchor(val id: String, val label: String) {
    FULL("full", "Full Clip"),
    HEAD("head", "Intro (Head)"),
    TAIL("tail", "Outro (Tail)")
}

enum class KeyframeInterp { LINEAR, BEZIER, HOLD }

/** AE-style cubic-bezier handle pair controlling segment interpolation. */
data class BezierCurve(
    val x1: Double = 0.33,
    val y1: Double = 0.0,
    val x2: Double = 0.67,
    val y2: Double = 1.0
)

/** Preset velocity curves exposed in the Graph Editor & Easing panel. */
data class EasePreset(
    val id: String,
    val label: String,
    val editProEasing: String,
    val curve: BezierCurve
)

object EasePresets {
    val LINEAR = EasePreset("linear", "Linear", "linear", BezierCurve(0.0, 0.0, 1.0, 1.0))
    val EASY_EASE = EasePreset("easeInOut", "Easy Ease", "easeInOut", BezierCurve(0.42, 0.0, 0.58, 1.0))
    val EASE_IN = EasePreset("easeIn", "Ease In", "easeIn", BezierCurve(0.55, 0.0, 1.0, 0.45))
    val EASE_OUT = EasePreset("easeOut", "Ease Out", "easeOut", BezierCurve(0.0, 0.55, 0.45, 1.0))
    val SNAPPY_EXPO = EasePreset("easeOut", "Snappy Expo", "easeOut", BezierCurve(0.16, 1.0, 0.30, 1.0))
    val PUNCH_BACK = EasePreset("spring", "Overshoot", "spring", BezierCurve(0.34, 1.56, 0.64, 1.0))
    val DRAMATIC = EasePreset("easeInOut", "Dramatic S", "easeInOut", BezierCurve(0.85, 0.0, 0.15, 1.0))
    val SPRING = EasePreset("spring", "Spring", "spring", BezierCurve(0.22, 1.38, 0.36, 1.0))

    val ALL = listOf(LINEAR, EASY_EASE, EASE_IN, EASE_OUT, SNAPPY_EXPO, PUNCH_BACK, DRAMATIC, SPRING)

    fun byId(id: String): EasePreset = ALL.firstOrNull { it.id == id } ?: EASY_EASE
}

/** A single property keyframe on an After Effects layer track. */
data class PropertyKeyframe(
    val id: String = newUid(),
    val timeSec: Double,
    val value: Double,
    val interp: KeyframeInterp = KeyframeInterp.BEZIER,
    val outEase: BezierCurve = EasePresets.EASY_EASE.curve
)

/** Animated property lanes matching AE Transform, Camera, Grade, and MotionFX. */
enum class PropId(
    val label: String,
    val shortHotkey: String,
    val group: String,
    val unit: String,
    val defaultValue: Double,
    val min: Double,
    val max: Double,
    val step: Double,
    val exportKey: String? = null
) {
    SCALE("Scale", "S", "Transform", "%", 100.0, 10.0, 350.0, 1.0, "scale"),
    OPACITY("Opacity", "T", "Transform", "%", 100.0, 0.0, 100.0, 1.0, "opacity"),
    ROTATION("Rotation", "R", "Transform", "°", 0.0, -720.0, 720.0, 1.0, "rotation"),
    POS_X("Position X", "P", "Transform", "%", 0.0, -150.0, 150.0, 0.5, "x"),
    POS_Y("Position Y", "P", "Transform", "%", 0.0, -150.0, 150.0, 0.5, "y"),
    CAM_DISTANCE("Camera Distance", "C", "3D Camera", "m", 2.8, 0.4, 9.0, 0.05),
    CAM_YAW("Camera Yaw", "C", "3D Camera", "°", 0.0, -360.0, 360.0, 1.0),
    CAM_PITCH("Camera Pitch", "C", "3D Camera", "°", 0.0, -180.0, 180.0, 1.0),
    BRIGHTNESS("Brightness", "", "Color Grade", "%", 100.0, 0.0, 300.0, 1.0, "brightness"),
    CONTRAST("Contrast", "", "Color Grade", "%", 100.0, 0.0, 300.0, 1.0, "contrast"),
    SATURATION("Saturation", "", "Color Grade", "%", 100.0, 0.0, 300.0, 1.0, "saturation"),
    TEMPERATURE("Temperature", "", "Color Grade", "", 0.0, -100.0, 100.0, 1.0, "temperature"),
    VIGNETTE("Vignette", "", "Color Grade", "%", 0.0, 0.0, 100.0, 1.0, "vignette"),
    WHIP_BLUR("Whip Blur", "", "Motion FX", "", 0.0, 0.0, 1.0, 0.02),
    ZOOM_BLUR("Zoom Blur", "", "Motion FX", "", 0.0, 0.0, 1.0, 0.02),
    RGB_SPLIT("RGB Split", "", "Motion FX", "", 0.0, 0.0, 1.0, 0.02),
    GLITCH("Glitch Slice", "", "Motion FX", "", 0.0, 0.0, 1.0, 0.02),
    FLASH_BLOOM("Flash Bloom", "", "Motion FX", "", 0.0, 0.0, 1.0, 0.02)
}

enum class LayerRole(val label: String, val colorHex: Long) {
    OUTGOING("Outgoing Clip A", 0xFF38BDF8),
    INCOMING("Incoming Clip B", 0xFFA78BFA),
    ADJUSTMENT("FX Adjustment", 0xFFF59E0B),
    CAMERA("3D Camera Rig", 0xFF34D399)
}

data class LayerSwitches(
    val visible: Boolean = true,
    val solo: Boolean = false,
    val locked: Boolean = false,
    val is3D: Boolean = false,
    val motionBlur: Boolean = false
)

/** A single AE-style timeline layer with expandable twirly state and animated properties. */
data class CompLayer(
    val id: String = newUid(),
    val name: String,
    val role: LayerRole,
    val startSec: Double = 0.0,
    val endSec: Double = 0.8,
    val switches: LayerSwitches = LayerSwitches(),
    val expanded: Boolean = true,
    val properties: Map<PropId, List<PropertyKeyframe>> = emptyMap(),
    val baseValues: Map<PropId, Double> = emptyMap()
)

data class CameraKey(
    val distance: Double = 2.8,
    val yawDeg: Double = 0.0,
    val pitchDeg: Double = 0.0
)

data class GradeValues(
    val brightness: Double = 100.0,
    val contrast: Double = 100.0,
    val saturation: Double = 100.0,
    val temperature: Double = 0.0,
    val vignette: Double = 0.0
)

/** Full MotionPro composition — the single source of truth for preview, Graph Editor, and EditPro export. */
data class Composition(
    val id: String,
    val name: String,
    val category: String = "Transitions",
    val target: ExportTarget = ExportTarget.EDITPRO_EFFECT_3D,
    val effectKind: EffectKind = EffectKind.TRANSITION,
    val primitive: Primitive = Primitive.CUBE,
    val transition2D: Transition2DKind = Transition2DKind.SLIDE,
    val presetAnchor: PresetAnchor = PresetAnchor.FULL,
    val durationSec: Double = 0.8,
    val fps: Int = 30,
    val width: Int = 1080,
    val height: Int = 1920,
    val workAreaStartSec: Double = 0.0,
    val workAreaEndSec: Double = 0.8,
    val easingName: String = "easeInOut",
    val globalCurve: BezierCurve = EasePresets.EASY_EASE.curve,
    val cameraStart: CameraKey = CameraKey(3.0, 0.0, 0.0),
    val cameraEnd: CameraKey = CameraKey(3.0, 90.0, 0.0),
    val grade: GradeValues = GradeValues(),
    val params: Map<String, Double> = emptyMap(),
    /** Raw `fx` recipe for [Transition2DKind.FX]. */
    val fxJson: String = "",
    val layers: List<CompLayer> = emptyList(),
    val isCustom: Boolean = false
)

fun newUid(): String = UUID.randomUUID().toString().take(10)
