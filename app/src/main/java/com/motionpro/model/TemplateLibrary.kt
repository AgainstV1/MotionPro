package com.motionpro.model

/**
 * Curated library of popular After Effects-style transitions, 3D rigs, keyframe presets, and looks.
 * Every template compiles cleanly to EditPro's validated JSON formats AND can be edited, duplicated,
 * or customized directly in MotionPro's Timeline & Graph Editor.
 */
object TemplateLibrary {

    val STARTERS: List<Composition> by lazy {
        listOf(
            whipPan(),
            zoomBlur(),
            rgbSplit(),
            glitchSlice(),
            flashBloom(),
            cardFlip3D(),
            cubeSpin90(),
            pageCurlPro(),
            prismShards(),
            cinematicFold(),
            impactShake(),
            popOvershoot(),
            goldenFilmLook(),
            cyberTealLook()
        ) + RestoredLibrary.ALL
    }

    fun byId(id: String): Composition = STARTERS.firstOrNull { it.id == id } ?: cubeSpin90()

    fun whipPan(): Composition = Composition(
        id = "whip-pan",
        name = "Whip Pan",
        category = "Popular FX",
        target = ExportTarget.EDITPRO_TRANSITION_2D,
        effectKind = EffectKind.TRANSITION,
        transition2D = Transition2DKind.SLIDE,
        durationSec = 0.50,
        workAreaEndSec = 0.50,
        easingName = "easeInOut",
        globalCurve = EasePresets.DRAMATIC.curve,
        params = mapOf("dx" to -1.0, "dy" to 0.0, "whipBlur" to 0.85, "rgbSplit" to 0.25),
        layers = listOf(
            CompLayer(
                id = "layer-out",
                name = "Clip A · Outgoing",
                role = LayerRole.OUTGOING,
                endSec = 0.50,
                properties = mapOf(
                    PropId.POS_X to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0, outEase = EasePresets.DRAMATIC.curve),
                        PropertyKeyframe(timeSec = 0.50, value = -100.0)
                    )
                )
            ),
            CompLayer(
                id = "layer-fx",
                name = "Whip Blur + RGB",
                role = LayerRole.ADJUSTMENT,
                endSec = 0.50,
                properties = mapOf(
                    PropId.WHIP_BLUR to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0),
                        PropertyKeyframe(timeSec = 0.25, value = 0.90),
                        PropertyKeyframe(timeSec = 0.50, value = 0.0)
                    ),
                    PropId.RGB_SPLIT to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0),
                        PropertyKeyframe(timeSec = 0.25, value = 0.45),
                        PropertyKeyframe(timeSec = 0.50, value = 0.0)
                    )
                )
            ),
            CompLayer(id = "layer-in", name = "Clip B · Incoming", role = LayerRole.INCOMING, endSec = 0.50, expanded = false)
        )
    )

    fun zoomBlur(): Composition = Composition(
        id = "zoom-blur",
        name = "Zoom Blur",
        category = "Popular FX",
        target = ExportTarget.EDITPRO_TRANSITION_2D,
        effectKind = EffectKind.TRANSITION,
        transition2D = Transition2DKind.ZOOM,
        durationSec = 0.60,
        workAreaEndSec = 0.60,
        easingName = "easeInOut",
        globalCurve = EasePresets.SNAPPY_EXPO.curve,
        params = mapOf("fromScale" to 0.65, "toScale" to 1.65, "zoomBlur" to 0.9, "flashBloom" to 0.25),
        layers = listOf(
            CompLayer(
                id = "layer-out",
                name = "Clip A · Outgoing",
                role = LayerRole.OUTGOING,
                endSec = 0.60,
                properties = mapOf(
                    PropId.SCALE to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 100.0, outEase = EasePresets.SNAPPY_EXPO.curve),
                        PropertyKeyframe(timeSec = 0.30, value = 165.0),
                        PropertyKeyframe(timeSec = 0.60, value = 100.0)
                    )
                )
            ),
            CompLayer(
                id = "layer-fx",
                name = "Radial Zoom Blur",
                role = LayerRole.ADJUSTMENT,
                endSec = 0.60,
                properties = mapOf(
                    PropId.ZOOM_BLUR to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0),
                        PropertyKeyframe(timeSec = 0.30, value = 0.95),
                        PropertyKeyframe(timeSec = 0.60, value = 0.0)
                    ),
                    PropId.FLASH_BLOOM to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0),
                        PropertyKeyframe(timeSec = 0.30, value = 0.35),
                        PropertyKeyframe(timeSec = 0.60, value = 0.0)
                    )
                )
            ),
            CompLayer(id = "layer-in", name = "Clip B · Incoming", role = LayerRole.INCOMING, endSec = 0.60, expanded = false)
        )
    )

    fun rgbSplit(): Composition = Composition(
        id = "rgb-split",
        name = "RGB Split",
        category = "Popular FX",
        target = ExportTarget.EDITPRO_TRANSITION_2D,
        effectKind = EffectKind.TRANSITION,
        transition2D = Transition2DKind.SHAKE,
        durationSec = 0.45,
        workAreaEndSec = 0.45,
        easingName = "easeOut",
        globalCurve = EasePresets.SNAPPY_EXPO.curve,
        params = mapOf("amplitude" to 0.04, "frequency" to 8.0, "rgbSplit" to 0.95),
        layers = listOf(
            CompLayer(
                id = "layer-fx",
                name = "Chromatic Aberration",
                role = LayerRole.ADJUSTMENT,
                endSec = 0.45,
                properties = mapOf(
                    PropId.RGB_SPLIT to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0),
                        PropertyKeyframe(timeSec = 0.22, value = 1.0, outEase = EasePresets.EASE_OUT.curve),
                        PropertyKeyframe(timeSec = 0.45, value = 0.0)
                    )
                )
            ),
            CompLayer(id = "layer-out", name = "Clip A · Outgoing", role = LayerRole.OUTGOING, endSec = 0.45, expanded = false),
            CompLayer(id = "layer-in", name = "Clip B · Incoming", role = LayerRole.INCOMING, endSec = 0.45, expanded = false)
        )
    )

    fun glitchSlice(): Composition = Composition(
        id = "glitch-slice",
        name = "Glitch Slice",
        category = "Popular FX",
        target = ExportTarget.EDITPRO_TRANSITION_2D,
        effectKind = EffectKind.TRANSITION,
        transition2D = Transition2DKind.SHAKE,
        durationSec = 0.45,
        workAreaEndSec = 0.45,
        easingName = "linear",
        globalCurve = EasePresets.LINEAR.curve,
        params = mapOf("amplitude" to 0.055, "frequency" to 11.0, "glitch" to 0.95, "rgbSplit" to 0.65),
        layers = listOf(
            CompLayer(
                id = "layer-fx",
                name = "Digital Glitch",
                role = LayerRole.ADJUSTMENT,
                endSec = 0.45,
                properties = mapOf(
                    PropId.GLITCH to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0, interp = KeyframeInterp.LINEAR),
                        PropertyKeyframe(timeSec = 0.20, value = 1.0, interp = KeyframeInterp.LINEAR),
                        PropertyKeyframe(timeSec = 0.45, value = 0.0, interp = KeyframeInterp.LINEAR)
                    ),
                    PropId.RGB_SPLIT to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0),
                        PropertyKeyframe(timeSec = 0.22, value = 0.70),
                        PropertyKeyframe(timeSec = 0.45, value = 0.0)
                    )
                )
            ),
            CompLayer(id = "layer-out", name = "Clip A · Outgoing", role = LayerRole.OUTGOING, endSec = 0.45, expanded = false),
            CompLayer(id = "layer-in", name = "Clip B · Incoming", role = LayerRole.INCOMING, endSec = 0.45, expanded = false)
        )
    )

    fun flashBloom(): Composition = Composition(
        id = "flash-bloom",
        name = "Flash Bloom",
        category = "Popular FX",
        target = ExportTarget.EDITPRO_PRESET,
        effectKind = EffectKind.TRANSITION,
        presetAnchor = PresetAnchor.HEAD,
        durationSec = 0.60,
        workAreaEndSec = 0.60,
        easingName = "easeOut",
        globalCurve = EasePresets.SNAPPY_EXPO.curve,
        params = mapOf("flashBloom" to 0.95),
        layers = listOf(
            CompLayer(
                id = "layer-out",
                name = "Flash Exposure",
                role = LayerRole.ADJUSTMENT,
                endSec = 0.60,
                properties = mapOf(
                    PropId.BRIGHTNESS to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 220.0, outEase = EasePresets.SNAPPY_EXPO.curve),
                        PropertyKeyframe(timeSec = 0.22, value = 140.0, outEase = EasePresets.EASE_OUT.curve),
                        PropertyKeyframe(timeSec = 0.60, value = 100.0)
                    ),
                    PropId.SCALE to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 114.0, outEase = EasePresets.SNAPPY_EXPO.curve),
                        PropertyKeyframe(timeSec = 0.60, value = 100.0)
                    ),
                    PropId.FLASH_BLOOM to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.95, outEase = EasePresets.EASE_OUT.curve),
                        PropertyKeyframe(timeSec = 0.60, value = 0.0)
                    )
                )
            )
        )
    )

    fun cardFlip3D(): Composition = Composition(
        id = "card-flip-3d",
        name = "3D Card Flip",
        category = "3D Transitions",
        target = ExportTarget.EDITPRO_EFFECT_3D,
        effectKind = EffectKind.TRANSITION,
        primitive = Primitive.CUBE,
        durationSec = 0.75,
        workAreaEndSec = 0.75,
        easingName = "spring",
        globalCurve = EasePresets.PUNCH_BACK.curve,
        cameraStart = CameraKey(distance = 3.2, yawDeg = 0.0, pitchDeg = 0.0),
        cameraEnd = CameraKey(distance = 3.2, yawDeg = 180.0, pitchDeg = 0.0),
        params = mapOf("segments" to 1.0, "zoomBlur" to 0.15),
        layers = listOf(
            CompLayer(
                id = "layer-cam",
                name = "3D Orbit Camera",
                role = LayerRole.CAMERA,
                endSec = 0.75,
                switches = LayerSwitches(is3D = true),
                properties = mapOf(
                    PropId.CAM_YAW to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0, outEase = EasePresets.PUNCH_BACK.curve),
                        PropertyKeyframe(timeSec = 0.75, value = 180.0)
                    ),
                    PropId.CAM_DISTANCE to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 3.2),
                        PropertyKeyframe(timeSec = 0.37, value = 4.1),
                        PropertyKeyframe(timeSec = 0.75, value = 3.2)
                    )
                )
            ),
            CompLayer(id = "layer-out", name = "Front Face · Clip A", role = LayerRole.OUTGOING, endSec = 0.75, switches = LayerSwitches(is3D = true), expanded = false),
            CompLayer(id = "layer-in", name = "Back Face · Clip B", role = LayerRole.INCOMING, endSec = 0.75, switches = LayerSwitches(is3D = true), expanded = false)
        )
    )

    fun cubeSpin90(): Composition = Composition(
        id = "cube-spin-pro",
        name = "Cube Spin 90",
        category = "3D Transitions",
        target = ExportTarget.EDITPRO_EFFECT_3D,
        effectKind = EffectKind.TRANSITION,
        primitive = Primitive.CUBE,
        durationSec = 0.80,
        workAreaEndSec = 0.80,
        easingName = "easeInOut",
        globalCurve = EasePresets.DRAMATIC.curve,
        cameraStart = CameraKey(distance = 3.0, yawDeg = 0.0, pitchDeg = -6.0),
        cameraEnd = CameraKey(distance = 3.0, yawDeg = 90.0, pitchDeg = 6.0),
        params = mapOf("segments" to 1.0),
        layers = listOf(
            CompLayer(
                id = "layer-cam",
                name = "3D Orbit Camera",
                role = LayerRole.CAMERA,
                endSec = 0.80,
                switches = LayerSwitches(is3D = true),
                properties = mapOf(
                    PropId.CAM_YAW to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0, outEase = EasePresets.DRAMATIC.curve),
                        PropertyKeyframe(timeSec = 0.80, value = 90.0)
                    ),
                    PropId.CAM_PITCH to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = -6.0, outEase = EasePresets.EASY_EASE.curve),
                        PropertyKeyframe(timeSec = 0.80, value = 6.0)
                    ),
                    PropId.CAM_DISTANCE to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 3.0),
                        PropertyKeyframe(timeSec = 0.40, value = 3.65),
                        PropertyKeyframe(timeSec = 0.80, value = 3.0)
                    )
                )
            ),
            CompLayer(id = "layer-out", name = "Front Face · Clip A", role = LayerRole.OUTGOING, endSec = 0.80, switches = LayerSwitches(is3D = true), expanded = false),
            CompLayer(id = "layer-in", name = "Side Face · Clip B", role = LayerRole.INCOMING, endSec = 0.80, switches = LayerSwitches(is3D = true), expanded = false)
        )
    )

    fun pageCurlPro(): Composition = Composition(
        id = "page-curl-pro",
        name = "Page Curl Pro",
        category = "3D Transitions",
        target = ExportTarget.EDITPRO_EFFECT_3D,
        effectKind = EffectKind.TRANSITION,
        primitive = Primitive.PAGE,
        durationSec = 0.90,
        workAreaEndSec = 0.90,
        easingName = "easeInOut",
        globalCurve = EasePresets.EASY_EASE.curve,
        cameraStart = CameraKey(distance = 2.9, yawDeg = -6.0, pitchDeg = 4.0),
        cameraEnd = CameraKey(distance = 2.75, yawDeg = 4.0, pitchDeg = 0.0),
        params = mapOf("curl" to 0.55),
        layers = listOf(
            CompLayer(
                id = "layer-cam",
                name = "3D Camera",
                role = LayerRole.CAMERA,
                endSec = 0.90,
                switches = LayerSwitches(is3D = true),
                properties = mapOf(
                    PropId.CAM_YAW to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = -6.0),
                        PropertyKeyframe(timeSec = 0.90, value = 4.0)
                    )
                )
            ),
            CompLayer(id = "layer-out", name = "Curled Page · A", role = LayerRole.OUTGOING, endSec = 0.90, switches = LayerSwitches(is3D = true), expanded = false),
            CompLayer(id = "layer-in", name = "Base Page · B", role = LayerRole.INCOMING, endSec = 0.90, switches = LayerSwitches(is3D = true), expanded = false)
        )
    )

    fun prismShards(): Composition = Composition(
        id = "prism-shards",
        name = "Prism Shards",
        category = "3D Transitions",
        target = ExportTarget.EDITPRO_EFFECT_3D,
        effectKind = EffectKind.TRANSITION,
        primitive = Primitive.SHARDS,
        durationSec = 0.70,
        workAreaEndSec = 0.70,
        easingName = "easeIn",
        globalCurve = EasePresets.EASE_IN.curve,
        cameraStart = CameraKey(distance = 2.65, yawDeg = 0.0, pitchDeg = 0.0),
        cameraEnd = CameraKey(distance = 3.1, yawDeg = 14.0, pitchDeg = -8.0),
        params = mapOf("count" to 24.0, "spread" to 0.85, "rgbSplit" to 0.35),
        layers = listOf(
            CompLayer(
                id = "layer-fx",
                name = "Prism Aberration",
                role = LayerRole.ADJUSTMENT,
                endSec = 0.70,
                properties = mapOf(
                    PropId.RGB_SPLIT to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0),
                        PropertyKeyframe(timeSec = 0.45, value = 0.6),
                        PropertyKeyframe(timeSec = 0.70, value = 0.0)
                    )
                )
            ),
            CompLayer(id = "layer-out", name = "Shards · Clip A", role = LayerRole.OUTGOING, endSec = 0.70, switches = LayerSwitches(is3D = true), expanded = false),
            CompLayer(id = "layer-in", name = "Reveal · Clip B", role = LayerRole.INCOMING, endSec = 0.70, switches = LayerSwitches(is3D = true), expanded = false)
        )
    )

    fun cinematicFold(): Composition = Composition(
        id = "cinematic-fold",
        name = "Cinematic Fold",
        category = "3D Transitions",
        target = ExportTarget.EDITPRO_EFFECT_3D,
        effectKind = EffectKind.TRANSITION,
        primitive = Primitive.FOLD,
        durationSec = 0.85,
        workAreaEndSec = 0.85,
        easingName = "easeInOut",
        globalCurve = EasePresets.DRAMATIC.curve,
        cameraStart = CameraKey(distance = 2.9, yawDeg = 0.0, pitchDeg = 0.0),
        cameraEnd = CameraKey(distance = 2.6, yawDeg = 0.0, pitchDeg = 8.0),
        params = mapOf("angle" to 110.0),
        layers = listOf(
            CompLayer(id = "layer-out", name = "Door Fold · A", role = LayerRole.OUTGOING, endSec = 0.85, switches = LayerSwitches(is3D = true), expanded = false),
            CompLayer(id = "layer-in", name = "Reveal · B", role = LayerRole.INCOMING, endSec = 0.85, switches = LayerSwitches(is3D = true), expanded = false)
        )
    )

    fun impactShake(): Composition = Composition(
        id = "impact-shake",
        name = "Impact Shake",
        category = "Keyframe Presets",
        target = ExportTarget.EDITPRO_PRESET,
        effectKind = EffectKind.ANIMATION,
        presetAnchor = PresetAnchor.HEAD,
        durationSec = 0.50,
        workAreaEndSec = 0.50,
        easingName = "easeOut",
        globalCurve = EasePresets.SNAPPY_EXPO.curve,
        layers = listOf(
            CompLayer(
                id = "layer-out",
                name = "Shake Rig",
                role = LayerRole.OUTGOING,
                endSec = 0.50,
                properties = mapOf(
                    PropId.POS_X to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 5.5),
                        PropertyKeyframe(timeSec = 0.08, value = -4.2),
                        PropertyKeyframe(timeSec = 0.16, value = 3.0),
                        PropertyKeyframe(timeSec = 0.28, value = -1.5),
                        PropertyKeyframe(timeSec = 0.50, value = 0.0)
                    ),
                    PropId.POS_Y to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = -3.0),
                        PropertyKeyframe(timeSec = 0.10, value = 2.5),
                        PropertyKeyframe(timeSec = 0.22, value = -1.2),
                        PropertyKeyframe(timeSec = 0.50, value = 0.0)
                    ),
                    PropId.SCALE to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 112.0, outEase = EasePresets.SNAPPY_EXPO.curve),
                        PropertyKeyframe(timeSec = 0.50, value = 100.0)
                    )
                )
            )
        )
    )

    fun popOvershoot(): Composition = Composition(
        id = "pop-overshoot",
        name = "Pop Overshoot",
        category = "Keyframe Presets",
        target = ExportTarget.EDITPRO_PRESET,
        effectKind = EffectKind.ANIMATION,
        presetAnchor = PresetAnchor.HEAD,
        durationSec = 0.60,
        workAreaEndSec = 0.60,
        easingName = "spring",
        globalCurve = EasePresets.PUNCH_BACK.curve,
        layers = listOf(
            CompLayer(
                id = "layer-out",
                name = "Pop Scale Rig",
                role = LayerRole.OUTGOING,
                endSec = 0.60,
                properties = mapOf(
                    PropId.SCALE to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 65.0, outEase = EasePresets.PUNCH_BACK.curve),
                        PropertyKeyframe(timeSec = 0.60, value = 100.0)
                    ),
                    PropId.OPACITY to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = 0.0, outEase = EasePresets.EASE_OUT.curve),
                        PropertyKeyframe(timeSec = 0.22, value = 100.0)
                    ),
                    PropId.ROTATION to listOf(
                        PropertyKeyframe(timeSec = 0.0, value = -4.0, outEase = EasePresets.PUNCH_BACK.curve),
                        PropertyKeyframe(timeSec = 0.60, value = 0.0)
                    )
                )
            )
        )
    )

    fun goldenFilmLook(): Composition = Composition(
        id = "golden-film",
        name = "Golden Film",
        category = "Color Looks",
        target = ExportTarget.EDITPRO_LOOK,
        effectKind = EffectKind.LOOK,
        durationSec = 2.0,
        workAreaEndSec = 2.0,
        grade = GradeValues(brightness = 104.0, contrast = 114.0, saturation = 95.0, temperature = 22.0, vignette = 28.0),
        layers = listOf(
            CompLayer(
                id = "layer-fx",
                name = "Lumetri Look",
                role = LayerRole.ADJUSTMENT,
                endSec = 2.0,
                baseValues = mapOf(
                    PropId.BRIGHTNESS to 104.0,
                    PropId.CONTRAST to 114.0,
                    PropId.SATURATION to 95.0,
                    PropId.TEMPERATURE to 22.0,
                    PropId.VIGNETTE to 28.0
                )
            )
        )
    )

    fun cyberTealLook(): Composition = Composition(
        id = "cyber-teal",
        name = "Cyber Teal",
        category = "Color Looks",
        target = ExportTarget.EDITPRO_LOOK,
        effectKind = EffectKind.LOOK,
        durationSec = 2.0,
        workAreaEndSec = 2.0,
        grade = GradeValues(brightness = 96.0, contrast = 122.0, saturation = 118.0, temperature = -28.0, vignette = 36.0),
        layers = listOf(
            CompLayer(
                id = "layer-fx",
                name = "Teal Grade",
                role = LayerRole.ADJUSTMENT,
                endSec = 2.0,
                baseValues = mapOf(
                    PropId.BRIGHTNESS to 96.0,
                    PropId.CONTRAST to 122.0,
                    PropId.SATURATION to 118.0,
                    PropId.TEMPERATURE to -28.0,
                    PropId.VIGNETTE to 36.0
                )
            )
        )
    )
}
