package com.motionpro.model

/**
 * The effects that used to be bundled in EditPro, kept here as readymades.
 *
 * EditPro now ships only the documentary kit; everything else is authored (or just opened)
 * in MotionPro and sent over with the bridge.
 */
object RestoredLibrary {

    private data class Kf(val at: Double, val prop: PropId, val value: Double, val curve: BezierCurve? = null)

    private fun preset(id: String, name: String, anchor: PresetAnchor, span: Double, keys: List<Kf>): Composition {
        val props = keys.groupBy { it.prop }.mapValues { (_, list) ->
            list.sortedBy { it.at }.map { k ->
                PropertyKeyframe(
                    timeSec = k.at * span,
                    value = k.value,
                    outEase = k.curve ?: EasePresets.EASY_EASE.curve
                )
            }
        }
        return Composition(
            id = id,
            name = name,
            category = "Keyframe Presets",
            target = ExportTarget.EDITPRO_PRESET,
            effectKind = EffectKind.ANIMATION,
            presetAnchor = anchor,
            durationSec = span,
            workAreaEndSec = span,
            layers = listOf(
                CompLayer(
                    id = "layer-anim",
                    name = "Animation",
                    role = LayerRole.OUTGOING,
                    endSec = span,
                    properties = props
                )
            )
        )
    }

    private fun fxTransition(id: String, name: String, durationSec: Double, fxJson: String): Composition = Composition(
        id = id,
        name = name,
        category = "FX Transitions",
        target = ExportTarget.EDITPRO_TRANSITION_2D,
        effectKind = EffectKind.TRANSITION,
        transition2D = Transition2DKind.FX,
        durationSec = durationSec,
        workAreaEndSec = durationSec,
        fxJson = fxJson
    )

    private fun simple2D(
        id: String,
        name: String,
        kind: Transition2DKind,
        durationSec: Double,
        params: Map<String, Double>
    ): Composition = Composition(
        id = id,
        name = name,
        category = "2D Transitions",
        target = ExportTarget.EDITPRO_TRANSITION_2D,
        effectKind = EffectKind.TRANSITION,
        transition2D = kind,
        durationSec = durationSec,
        workAreaEndSec = durationSec,
        params = params
    )

    private fun look(
        id: String,
        name: String,
        brightness: Double,
        contrast: Double,
        saturation: Double,
        temperature: Double,
        vignette: Double
    ): Composition = Composition(
        id = id,
        name = name,
        category = "Color Looks",
        target = ExportTarget.EDITPRO_LOOK,
        effectKind = EffectKind.LOOK,
        durationSec = 2.0,
        workAreaEndSec = 2.0,
        grade = GradeValues(brightness, contrast, saturation, temperature, vignette),
        layers = listOf(
            CompLayer(
                id = "layer-look",
                name = "Lumetri Look",
                role = LayerRole.ADJUSTMENT,
                endSec = 2.0,
                baseValues = mapOf(
                    PropId.BRIGHTNESS to brightness,
                    PropId.CONTRAST to contrast,
                    PropId.SATURATION to saturation,
                    PropId.TEMPERATURE to temperature,
                    PropId.VIGNETTE to vignette
                )
            )
        )
    )

    /** Everything here, ready to open or send to EditPro. */
    val ALL: List<Composition> by lazy { FX_TRANSITIONS + TRANSITIONS_2D + LOOKS + PRESETS }

    private val FX_TRANSITIONS: List<Composition> = listOf(
        fxTransition("burn-reveal", "Burn Reveal", 1.0, """{"shape":"noise","scale":5,"jagged":0.1,"edge":{"width":0.07,"color":"#FF7A18"},"flash":0.2}"""),
        fxTransition("clock-wipe", "Clock Wipe", 0.8, """{"shape":"clock","softness":0.01}"""),
        fxTransition("glitch-cut", "Glitch Cut", 0.5, """{"shape":"grid","count":6,"distort":{"type":"glitch","amount":1},"rgb":1}"""),
        fxTransition("hard-zoom-cut", "Hard Zoom Cut", 0.8, """{"shape":"fade","softness":0.1,"out":{"scale":2.2},"in":{"scale":1.8},"blur":1,"curve":[0.05,0.85,0.2,1]}"""),
        fxTransition("ink-spread", "Ink Spread", 1.2, """{"shape":"noise","scale":3,"softness":0.03,"edge":{"width":0.05,"color":"#101018"}}"""),
        fxTransition("iris-open", "Iris Open", 0.8, """{"shape":"circle","edge":{"width":0.015}}"""),
        fxTransition("paper-tear", "Paper Tear", 0.9, """{"shape":"tear","angle":12,"jagged":0.07,"scale":6,"edge":{"width":0.018,"color":"#FFF8EC","shadow":0.45},"curve":[0.5,0,0.75,0.6]}"""),
        fxTransition("pixel-blocks", "Pixel Blocks", 0.8, """{"shape":"fade","distort":{"type":"pixelate","amount":1}}"""),
        fxTransition("swirl-blend", "Swirl Blend", 1.0, """{"shape":"fade","distort":{"type":"swirl","amount":0.8}}"""),
        fxTransition("water-droplets", "Water Droplets", 1.4, """{"shape":"droplets","count":7,"distort":{"type":"ripple","amount":0.25},"curve":[0.3,0,0.7,1]}"""),
        fxTransition("whip-pan-fx", "Whip Pan (FX)", 0.5, """{"shape":"linear","softness":0.2,"out":{"x":-1},"in":{"x":1},"whip":1,"curve":[0.8,0,0.2,1]}"""),
    )

    private val TRANSITIONS_2D: List<Composition> = listOf(
        simple2D("dip-sepia", "Dip to Sepia", Transition2DKind.DIP, 0.7, mapOf("r" to 0.44, "g" to 0.32, "b" to 0.18)),
        simple2D("dip-slate", "Dip to Slate", Transition2DKind.DIP, 0.65, mapOf("r" to 0.1, "g" to 0.14, "b" to 0.2)),
        simple2D("flash-white", "Flash White", Transition2DKind.DIP, 0.25, mapOf("r" to 1.0, "g" to 1.0, "b" to 1.0)),
        simple2D("long-fade-black", "Long Dip Black", Transition2DKind.DIP, 1.2, mapOf("r" to 0.0, "g" to 0.0, "b" to 0.0)),
        simple2D("punch-zoom", "Punch Zoom", Transition2DKind.ZOOM, 0.28, mapOf("fromScale" to 0.85, "toScale" to 1.65)),
        simple2D("push-down", "Push Down", Transition2DKind.PUSH, 0.5, mapOf("dx" to 0.0, "dy" to 1.0)),
        simple2D("push-left", "Push Left", Transition2DKind.PUSH, 0.5, mapOf("dx" to -1.0, "dy" to 0.0)),
        simple2D("push-right", "Push Right", Transition2DKind.PUSH, 0.5, mapOf("dx" to 1.0, "dy" to 0.0)),
        simple2D("shake-heavy", "Impact Shake", Transition2DKind.SHAKE, 0.38, mapOf("amplitude" to 0.06, "frequency" to 11.0)),
        simple2D("shake", "Shake", Transition2DKind.SHAKE, 0.5, mapOf("amplitude" to 0.035, "frequency" to 7.0)),
        simple2D("spin-fast", "Spin Fast", Transition2DKind.SPIN, 0.35, mapOf("turns" to 0.5)),
        simple2D("spin", "Spin", Transition2DKind.SPIN, 0.6, mapOf("turns" to 0.25)),
        simple2D("whip-left", "Whip Left", Transition2DKind.SLIDE, 0.22, mapOf("dx" to -1.0, "dy" to 0.0)),
        simple2D("whip-right", "Whip Right", Transition2DKind.SLIDE, 0.22, mapOf("dx" to 1.0, "dy" to 0.0)),
        simple2D("whip-up", "Whip Up", Transition2DKind.SLIDE, 0.22, mapOf("dx" to 0.0, "dy" to -1.0)),
        simple2D("wipe-up", "Soft Wipe Up", Transition2DKind.WIPE, 0.45, mapOf("dx" to 0.0, "dy" to -1.0)),
    )

    private val LOOKS: List<Composition> = listOf(
        look("arctic-steel", "Arctic Steel", 102.0, 115.0, 38.0, -38.0, 22.0),
        look("cold-thriller", "Cold Thriller", 94.0, 122.0, 76.0, -32.0, 30.0),
        look("emerald-mystery", "Emerald Mystery", 90.0, 124.0, 62.0, -22.0, 40.0),
        look("night-blue", "Night Blue", 78.0, 118.0, 72.0, -52.0, 36.0),
        look("retro-vhs-warm", "Retro VHS Warm", 104.0, 96.0, 114.0, 28.0, 34.0),
        look("teal-and-orange", "Teal & Orange", 100.0, 120.0, 118.0, 14.0, 22.0),
        look("warm-sunset", "Warm Sunset", 102.0, 116.0, 124.0, 46.0, 20.0),
    )

    private val PRESETS: List<Composition> = listOf(
        preset("archival-pan-down", "Archival Pan Down", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 112.0), Kf(0.0, PropId.POS_X, 0.0), Kf(0.0, PropId.POS_Y, -4.0), Kf(1.0, PropId.SCALE, 112.0),
            Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.POS_Y, 4.0),
        )),
        preset("archival-pan-up", "Archival Pan Up", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 112.0), Kf(0.0, PropId.POS_X, 0.0), Kf(0.0, PropId.POS_Y, 4.0), Kf(1.0, PropId.SCALE, 112.0),
            Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.POS_Y, -4.0),
        )),
        preset("cold-flash", "Cold Flash", PresetAnchor.HEAD, 0.4, listOf(
            Kf(0.0, PropId.BRIGHTNESS, 186.0), Kf(0.0, PropId.TEMPERATURE, -48.0), Kf(1.0, PropId.BRIGHTNESS, 100.0), Kf(1.0, PropId.TEMPERATURE, 0.0),
        )),
        preset("contrast-punch", "Contrast Punch", PresetAnchor.HEAD, 0.5, listOf(
            Kf(0.0, PropId.CONTRAST, 148.0), Kf(0.0, PropId.BRIGHTNESS, 110.0), Kf(1.0, PropId.CONTRAST, 100.0), Kf(1.0, PropId.BRIGHTNESS, 100.0),
        )),
        preset("crash-zoom-in", "Crash Zoom In", PresetAnchor.HEAD, 0.28, listOf(
            Kf(0.0, PropId.SCALE, 100.0), Kf(0.72, PropId.SCALE, 146.0), Kf(1.0, PropId.SCALE, 135.0),
        )),
        preset("crash-zoom-out", "Crash Zoom Out", PresetAnchor.TAIL, 0.28, listOf(
            Kf(0.0, PropId.SCALE, 140.0), Kf(1.0, PropId.SCALE, 100.0),
        )),
        preset("desaturate-fade", "Desaturate Fade", PresetAnchor.TAIL, 1.2, listOf(
            Kf(0.0, PropId.SATURATION, 100.0), Kf(0.0, PropId.CONTRAST, 100.0), Kf(1.0, PropId.SATURATION, 12.0), Kf(1.0, PropId.CONTRAST, 116.0),
        )),
        preset("dramatic-push", "Dramatic Push", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 100.0), Kf(0.0, PropId.VIGNETTE, 0.0), Kf(1.0, PropId.SCALE, 132.0), Kf(1.0, PropId.VIGNETTE, 28.0),
        )),
        preset("drift-bl-tr", "Drift BL-TR", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 114.0), Kf(0.0, PropId.POS_X, -3.5), Kf(0.0, PropId.POS_Y, 2.5), Kf(1.0, PropId.SCALE, 114.0),
            Kf(1.0, PropId.POS_X, 3.5), Kf(1.0, PropId.POS_Y, -2.5),
        )),
        preset("drift-tr-bl", "Drift TR-BL", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 114.0), Kf(0.0, PropId.POS_X, 3.5), Kf(0.0, PropId.POS_Y, -2.5), Kf(1.0, PropId.SCALE, 114.0),
            Kf(1.0, PropId.POS_X, -3.5), Kf(1.0, PropId.POS_Y, 2.5),
        )),
        preset("elastic-pop", "Elastic Pop", PresetAnchor.HEAD, 0.55, listOf(
            Kf(0.0, PropId.SCALE, 60.0), Kf(0.0, PropId.OPACITY, 0.0), Kf(0.5, PropId.SCALE, 112.0), Kf(0.5, PropId.OPACITY, 100.0),
            Kf(0.72, PropId.SCALE, 96.0), Kf(0.72, PropId.OPACITY, 100.0), Kf(0.88, PropId.SCALE, 102.0), Kf(0.88, PropId.OPACITY, 100.0),
            Kf(1.0, PropId.SCALE, 100.0), Kf(1.0, PropId.OPACITY, 100.0),
        )),
        preset("end-card-drift", "End-Card Drift", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 102.0), Kf(0.0, PropId.POS_Y, 1.5), Kf(1.0, PropId.SCALE, 107.0), Kf(1.0, PropId.POS_Y, -1.5),
        )),
        preset("fade-black", "Fade Black", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.BRIGHTNESS, 0.0), Kf(0.0, PropId.OPACITY, 100.0), Kf(0.18, PropId.BRIGHTNESS, 100.0), Kf(0.18, PropId.OPACITY, 100.0),
            Kf(0.82, PropId.BRIGHTNESS, 100.0), Kf(0.82, PropId.OPACITY, 100.0), Kf(1.0, PropId.BRIGHTNESS, 0.0), Kf(1.0, PropId.OPACITY, 100.0),
        )),
        preset("fade-white", "Fade White", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.BRIGHTNESS, 220.0), Kf(0.0, PropId.CONTRAST, 70.0), Kf(0.18, PropId.BRIGHTNESS, 100.0), Kf(0.18, PropId.CONTRAST, 100.0),
            Kf(0.82, PropId.BRIGHTNESS, 100.0), Kf(0.82, PropId.CONTRAST, 100.0), Kf(1.0, PropId.BRIGHTNESS, 220.0), Kf(1.0, PropId.CONTRAST, 70.0),
        )),
        preset("flash-white", "Flash White", PresetAnchor.HEAD, 0.35, listOf(
            Kf(0.0, PropId.BRIGHTNESS, 240.0), Kf(0.0, PropId.CONTRAST, 80.0), Kf(1.0, PropId.BRIGHTNESS, 100.0), Kf(1.0, PropId.CONTRAST, 100.0),
        )),
        preset("float-up", "Float Up", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.POS_Y, 10.0), Kf(1.0, PropId.POS_Y, -10.0),
        )),
        preset("focus-bright", "Focus Bright", PresetAnchor.HEAD, 0.7, listOf(
            Kf(0.0, PropId.BRIGHTNESS, 65.0), Kf(0.0, PropId.CONTRAST, 92.0), Kf(0.65, PropId.BRIGHTNESS, 106.0), Kf(0.65, PropId.CONTRAST, 108.0),
            Kf(1.0, PropId.BRIGHTNESS, 100.0), Kf(1.0, PropId.CONTRAST, 100.0),
        )),
        preset("focus-dim", "Focus Dim", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.BRIGHTNESS, 100.0), Kf(0.0, PropId.VIGNETTE, 0.0), Kf(0.2, PropId.BRIGHTNESS, 76.0), Kf(0.2, PropId.VIGNETTE, 38.0),
            Kf(0.8, PropId.BRIGHTNESS, 76.0), Kf(0.8, PropId.VIGNETTE, 38.0), Kf(1.0, PropId.BRIGHTNESS, 100.0), Kf(1.0, PropId.VIGNETTE, 0.0),
        )),
        preset("glitch-jitter", "Glitch Jitter", PresetAnchor.HEAD, 0.36, listOf(
            Kf(0.0, PropId.POS_X, 0.0), Kf(0.0, PropId.POS_Y, 0.0), Kf(0.0, PropId.SCALE, 104.0), Kf(0.0, PropId.CONTRAST, 145.0),
            Kf(0.0, PropId.SATURATION, 40.0), Kf(0.18, PropId.POS_X, -4.2), Kf(0.18, PropId.POS_Y, 1.8), Kf(0.18, PropId.SCALE, 109.0),
            Kf(0.18, PropId.CONTRAST, 170.0), Kf(0.18, PropId.SATURATION, 160.0), Kf(0.36, PropId.POS_X, 3.8), Kf(0.36, PropId.POS_Y, -1.4),
            Kf(0.36, PropId.SCALE, 102.0), Kf(0.36, PropId.CONTRAST, 120.0), Kf(0.36, PropId.SATURATION, 30.0), Kf(0.54, PropId.POS_X, -2.5),
            Kf(0.54, PropId.POS_Y, 0.8), Kf(0.54, PropId.SCALE, 106.0), Kf(0.54, PropId.CONTRAST, 160.0), Kf(0.54, PropId.SATURATION, 140.0),
            Kf(0.78, PropId.POS_X, 1.2), Kf(0.78, PropId.POS_Y, -0.4), Kf(0.78, PropId.SCALE, 101.0), Kf(0.78, PropId.CONTRAST, 112.0),
            Kf(0.78, PropId.SATURATION, 90.0), Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.POS_Y, 0.0), Kf(1.0, PropId.SCALE, 100.0),
            Kf(1.0, PropId.CONTRAST, 100.0), Kf(1.0, PropId.SATURATION, 100.0),
        )),
        preset("handheld-heavy", "Handheld Heavy", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 108.0), Kf(0.0, PropId.POS_X, 0.0), Kf(0.0, PropId.POS_Y, 0.0), Kf(0.0, PropId.ROTATION, 0.0),
            Kf(0.16, PropId.SCALE, 108.0), Kf(0.16, PropId.POS_X, 1.8), Kf(0.16, PropId.POS_Y, -1.3), Kf(0.16, PropId.ROTATION, 0.9),
            Kf(0.33, PropId.SCALE, 108.0), Kf(0.33, PropId.POS_X, -1.6), Kf(0.33, PropId.POS_Y, 1.5), Kf(0.33, PropId.ROTATION, -0.85),
            Kf(0.5, PropId.SCALE, 108.0), Kf(0.5, PropId.POS_X, 1.4), Kf(0.5, PropId.POS_Y, 1.1), Kf(0.5, PropId.ROTATION, 0.7),
            Kf(0.66, PropId.SCALE, 108.0), Kf(0.66, PropId.POS_X, -2.0), Kf(0.66, PropId.POS_Y, -1.0), Kf(0.66, PropId.ROTATION, -1.0),
            Kf(0.83, PropId.SCALE, 108.0), Kf(0.83, PropId.POS_X, 1.1), Kf(0.83, PropId.POS_Y, -0.8), Kf(0.83, PropId.ROTATION, 0.55),
            Kf(1.0, PropId.SCALE, 108.0), Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.POS_Y, 0.0), Kf(1.0, PropId.ROTATION, 0.0),
        )),
        preset("handheld-subtle", "Handheld Subtle", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 104.0), Kf(0.0, PropId.POS_X, 0.0), Kf(0.0, PropId.POS_Y, 0.0), Kf(0.0, PropId.ROTATION, 0.0),
            Kf(0.2, PropId.SCALE, 104.0), Kf(0.2, PropId.POS_X, 0.8), Kf(0.2, PropId.POS_Y, -0.5), Kf(0.2, PropId.ROTATION, 0.4),
            Kf(0.4, PropId.SCALE, 104.0), Kf(0.4, PropId.POS_X, -0.6), Kf(0.4, PropId.POS_Y, 0.7), Kf(0.4, PropId.ROTATION, -0.35),
            Kf(0.6, PropId.SCALE, 104.0), Kf(0.6, PropId.POS_X, 0.5), Kf(0.6, PropId.POS_Y, 0.6), Kf(0.6, PropId.ROTATION, 0.3),
            Kf(0.8, PropId.SCALE, 104.0), Kf(0.8, PropId.POS_X, -0.9), Kf(0.8, PropId.POS_Y, -0.4), Kf(0.8, PropId.ROTATION, -0.45),
            Kf(1.0, PropId.SCALE, 104.0), Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.POS_Y, 0.0), Kf(1.0, PropId.ROTATION, 0.0),
        )),
        preset("hard-zoom-in", "Hard Zoom In", PresetAnchor.FULL, 3.0, listOf(
            Kf(0.0, PropId.SCALE, 100.0, BezierCurve(0.05, 0.85, 0.2, 1.0)), Kf(1.0, PropId.SCALE, 155.0),
        )),
        preset("hard-zoom-out", "Hard Zoom Out", PresetAnchor.FULL, 3.0, listOf(
            Kf(0.0, PropId.SCALE, 160.0, BezierCurve(0.05, 0.85, 0.2, 1.0)), Kf(1.0, PropId.SCALE, 100.0),
        )),
        preset("heartbeat-pulse", "Heartbeat Pulse", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 100.0), Kf(0.22, PropId.SCALE, 108.0), Kf(0.34, PropId.SCALE, 102.0), Kf(0.46, PropId.SCALE, 113.0),
            Kf(0.68, PropId.SCALE, 100.0), Kf(1.0, PropId.SCALE, 100.0),
        )),
        preset("noir-dip", "Noir Dip", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SATURATION, 100.0), Kf(0.0, PropId.CONTRAST, 100.0), Kf(0.0, PropId.VIGNETTE, 0.0), Kf(0.22, PropId.SATURATION, 0.0),
            Kf(0.22, PropId.CONTRAST, 136.0), Kf(0.22, PropId.VIGNETTE, 40.0), Kf(0.78, PropId.SATURATION, 0.0), Kf(0.78, PropId.CONTRAST, 136.0),
            Kf(0.78, PropId.VIGNETTE, 40.0), Kf(1.0, PropId.SATURATION, 100.0), Kf(1.0, PropId.CONTRAST, 100.0), Kf(1.0, PropId.VIGNETTE, 0.0),
        )),
        preset("pop-in", "Pop In", PresetAnchor.HEAD, 0.45, listOf(
            Kf(0.0, PropId.SCALE, 72.0), Kf(0.0, PropId.OPACITY, 0.0), Kf(0.65, PropId.SCALE, 107.0), Kf(0.65, PropId.OPACITY, 100.0),
            Kf(1.0, PropId.SCALE, 100.0), Kf(1.0, PropId.OPACITY, 100.0),
        )),
        preset("sepia-fade-in", "Sepia Fade In", PresetAnchor.HEAD, 1.2, listOf(
            Kf(0.0, PropId.SATURATION, 22.0), Kf(0.0, PropId.TEMPERATURE, 38.0), Kf(0.0, PropId.BRIGHTNESS, 75.0), Kf(1.0, PropId.SATURATION, 100.0),
            Kf(1.0, PropId.TEMPERATURE, 0.0), Kf(1.0, PropId.BRIGHTNESS, 100.0),
        )),
        preset("shake", "Shake", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.POS_X, 0.0), Kf(0.0, PropId.POS_Y, 0.0), Kf(0.12, PropId.POS_X, 3.2), Kf(0.12, PropId.POS_Y, -2.4),
            Kf(0.25, PropId.POS_X, -3.2), Kf(0.25, PropId.POS_Y, 2.4), Kf(0.38, PropId.POS_X, 2.6), Kf(0.38, PropId.POS_Y, -2.0),
            Kf(0.5, PropId.POS_X, -2.6), Kf(0.5, PropId.POS_Y, 2.0), Kf(0.63, PropId.POS_X, 1.8), Kf(0.63, PropId.POS_Y, -1.4),
            Kf(0.76, PropId.POS_X, -1.8), Kf(0.76, PropId.POS_Y, 1.4), Kf(0.88, PropId.POS_X, 0.8), Kf(0.88, PropId.POS_Y, -0.6),
            Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.POS_Y, 0.0),
        )),
        preset("slide-in-left", "Slide In Left", PresetAnchor.HEAD, 0.5, listOf(
            Kf(0.0, PropId.POS_X, -35.0), Kf(0.0, PropId.OPACITY, 0.0), Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.OPACITY, 100.0),
        )),
        preset("slide-in-right", "Slide In R", PresetAnchor.HEAD, 0.5, listOf(
            Kf(0.0, PropId.POS_X, 38.0), Kf(0.0, PropId.OPACITY, 0.0), Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.OPACITY, 100.0),
        )),
        preset("slide-out-right", "Slide Out Right", PresetAnchor.TAIL, 0.5, listOf(
            Kf(0.0, PropId.POS_X, 0.0), Kf(0.0, PropId.OPACITY, 100.0), Kf(1.0, PropId.POS_X, 35.0), Kf(1.0, PropId.OPACITY, 0.0),
        )),
        preset("slide-up", "Slide Up", PresetAnchor.HEAD, 0.5, listOf(
            Kf(0.0, PropId.POS_Y, 32.0), Kf(0.0, PropId.OPACITY, 0.0), Kf(1.0, PropId.POS_Y, 0.0), Kf(1.0, PropId.OPACITY, 100.0),
        )),
        preset("spin", "Spin", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.ROTATION, 0.0), Kf(1.0, PropId.ROTATION, 360.0),
        )),
        preset("vignette-breathe", "Vignette Breathe", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.VIGNETTE, 8.0), Kf(0.5, PropId.VIGNETTE, 44.0), Kf(1.0, PropId.VIGNETTE, 8.0),
        )),
        preset("warm-flash", "Warm Flash", PresetAnchor.HEAD, 0.4, listOf(
            Kf(0.0, PropId.BRIGHTNESS, 192.0), Kf(0.0, PropId.TEMPERATURE, 48.0), Kf(1.0, PropId.BRIGHTNESS, 100.0), Kf(1.0, PropId.TEMPERATURE, 0.0),
        )),
        preset("whip-pan-left", "Whip Pan L", PresetAnchor.HEAD, 0.28, listOf(
            Kf(0.0, PropId.POS_X, 48.0), Kf(0.0, PropId.OPACITY, 25.0), Kf(0.72, PropId.POS_X, -3.0), Kf(0.72, PropId.OPACITY, 100.0),
            Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.OPACITY, 100.0),
        )),
        preset("whip-pan-right", "Whip Pan R", PresetAnchor.HEAD, 0.28, listOf(
            Kf(0.0, PropId.POS_X, -48.0), Kf(0.0, PropId.OPACITY, 25.0), Kf(0.72, PropId.POS_X, 3.0), Kf(0.72, PropId.OPACITY, 100.0),
            Kf(1.0, PropId.POS_X, 0.0), Kf(1.0, PropId.OPACITY, 100.0),
        )),
        preset("zoom-pulse", "Zoom Pulse", PresetAnchor.FULL, 1.0, listOf(
            Kf(0.0, PropId.SCALE, 100.0), Kf(0.5, PropId.SCALE, 112.0), Kf(1.0, PropId.SCALE, 100.0),
        )),
    )
}
