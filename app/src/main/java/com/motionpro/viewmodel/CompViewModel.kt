package com.motionpro.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.motionpro.bridge.EditProBridge
import com.motionpro.bridge.EditProExporter
import com.motionpro.bridge.EditProValidator
import com.motionpro.bridge.ValidationResult
import com.motionpro.model.BezierCurve
import com.motionpro.model.CameraKey
import com.motionpro.model.CompEngine
import com.motionpro.model.CompLayer
import com.motionpro.model.CompSerializer
import com.motionpro.model.Composition
import com.motionpro.model.EasePreset
import com.motionpro.model.EasePresets
import com.motionpro.model.EffectKind
import com.motionpro.model.ExportTarget
import com.motionpro.model.KeyframeInterp
import com.motionpro.model.LayerRole
import com.motionpro.model.LayerSwitches
import com.motionpro.model.PresetAnchor
import com.motionpro.model.Primitive
import com.motionpro.model.PropId
import com.motionpro.model.PropertyKeyframe
import com.motionpro.model.TemplateLibrary
import com.motionpro.model.Transition2DKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

data class MotionUiState(
    val comp: Composition = TemplateLibrary.cubeSpin90(),
    val savedComps: List<Composition> = emptyList(),
    val playheadSec: Double = 0.28,
    val isPlaying: Boolean = false,
    val loopPlayback: Boolean = true,
    val swapAB: Boolean = false,
    val showSafeGuides: Boolean = false,
    val showAxisGizmo: Boolean = true,
    val showMotionPath: Boolean = true,
    val previewZoomPct: Int = 100,
    val resolutionLabel: String = "Full",
    val showGraphEditor: Boolean = false,
    val speedGraphMode: Boolean = false,
    val animatedPropsOnly: Boolean = false,
    val selectedLayerId: String = "layer-cam",
    val selectedProp: PropId = PropId.CAM_YAW,
    val selectedKeyId: String? = null,
    val customClipA: Bitmap? = null,
    val customClipB: Bitmap? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val exportJson: String = "",
    val validation: ValidationResult = ValidationResult("editpro-effect", "cube-spin-pro", emptyList()),
    val editProStatus: EditProBridge.InstalledStatus = EditProBridge.InstalledStatus(null, false),
    val toastMessage: String? = null
)

class CompViewModel(application: Application) : AndroidViewModel(application) {

    private val _ui = MutableStateFlow(MotionUiState())
    val ui: StateFlow<MotionUiState> = _ui.asStateFlow()

    private val undoStack = ArrayDeque<Composition>()
    private val redoStack = ArrayDeque<Composition>()
    private var lastFrameNanos = 0L

    private val compsDir: File
        get() = File(getApplication<Application>().filesDir, "comps").apply { mkdirs() }

    init {
        val status = EditProBridge.detectEditPro(application)
        val saved = loadSavedComps()
        val initial = saved.firstOrNull() ?: TemplateLibrary.whipPan()
        _ui.value = buildUpdatedState(
            _ui.value.copy(savedComps = saved, editProStatus = status),
            initial,
            resetPlayhead = true
        )
    }

    fun refreshEditProStatus() {
        _ui.value = _ui.value.copy(editProStatus = EditProBridge.detectEditPro(getApplication()))
    }

    fun clearToast() { _ui.value = _ui.value.copy(toastMessage = null) }
    private fun toast(msg: String) { _ui.value = _ui.value.copy(toastMessage = msg) }

    fun snapshotUndo() {
        undoStack.addLast(_ui.value.comp)
        if (undoStack.size > 60) undoStack.removeFirst()
        redoStack.clear()
        _ui.value = _ui.value.copy(canUndo = true, canRedo = false)
    }

    private fun updateComp(next: Composition, recordUndo: Boolean = true, resetPlayhead: Boolean = false) {
        val cur = _ui.value
        if (recordUndo) {
            undoStack.addLast(cur.comp)
            if (undoStack.size > 60) undoStack.removeFirst()
            redoStack.clear()
        }
        _ui.value = buildUpdatedState(cur, next, resetPlayhead)
    }

    private fun buildUpdatedState(base: MotionUiState, next: Composition, resetPlayhead: Boolean): MotionUiState {
        val json = EditProExporter.export(next)
        val valRes = EditProValidator.validate(json)
        val layer = next.layers.firstOrNull { it.id == base.selectedLayerId } ?: next.layers.firstOrNull()
        val prop = if (layer != null && (layer.properties.containsKey(base.selectedProp) || layer.baseValues.containsKey(base.selectedProp))) {
            base.selectedProp
        } else {
            layer?.properties?.keys?.firstOrNull() ?: layer?.baseValues?.keys?.firstOrNull() ?: PropId.SCALE
        }
        val playhead = if (resetPlayhead) (next.durationSec * 0.35).coerceIn(0.0, next.durationSec)
        else base.playheadSec.coerceIn(0.0, max(0.1, next.durationSec))
        return base.copy(
            comp = next,
            playheadSec = playhead,
            selectedLayerId = layer?.id.orEmpty(),
            selectedProp = prop,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            exportJson = json,
            validation = valRes
        )
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_ui.value.comp)
        _ui.value = buildUpdatedState(_ui.value, prev, resetPlayhead = false)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_ui.value.comp)
        _ui.value = buildUpdatedState(_ui.value, next, resetPlayhead = false)
    }

    // ------------------------------------------------------------------ Playback

    fun togglePlay() {
        val playing = !_ui.value.isPlaying
        lastFrameNanos = 0L
        _ui.value = _ui.value.copy(isPlaying = playing)
    }

    fun advanceFrame(nowNanos: Long) {
        val s = _ui.value
        if (!s.isPlaying) return
        if (lastFrameNanos == 0L) { lastFrameNanos = nowNanos; return }
        val dt = ((nowNanos - lastFrameNanos) / 1_000_000_000.0).coerceIn(0.0, 0.08)
        lastFrameNanos = nowNanos
        val waStart = s.comp.workAreaStartSec.coerceIn(0.0, s.comp.durationSec)
        val waEnd = s.comp.workAreaEndSec.coerceIn(waStart + 0.05, s.comp.durationSec)
        var nextT = s.playheadSec + dt
        if (nextT >= waEnd) {
            if (s.loopPlayback) nextT = waStart
            else { _ui.value = s.copy(playheadSec = waEnd, isPlaying = false); return }
        }
        _ui.value = s.copy(playheadSec = nextT)
    }

    fun seek(timeSec: Double) {
        _ui.value = _ui.value.copy(playheadSec = timeSec.coerceIn(0.0, _ui.value.comp.durationSec), isPlaying = false)
    }

    fun stepFrames(delta: Int) {
        val fps = _ui.value.comp.fps.coerceIn(1, 120)
        seek(_ui.value.playheadSec + delta.toDouble() / fps)
    }

    fun jumpKeyframe(dir: Int) {
        val t = if (dir < 0) CompEngine.jumpPrevKeyframe(_ui.value.comp, _ui.value.playheadSec)
        else CompEngine.jumpNextKeyframe(_ui.value.comp, _ui.value.playheadSec)
        seek(t)
    }

    fun setWorkAreaStart() {
        val c = _ui.value.comp
        val start = _ui.value.playheadSec.coerceIn(0.0, (c.workAreaEndSec - 0.05).coerceAtLeast(0.0))
        updateComp(c.copy(workAreaStartSec = start), recordUndo = false)
    }

    fun setWorkAreaEnd() {
        val c = _ui.value.comp
        val end = _ui.value.playheadSec.coerceIn((c.workAreaStartSec + 0.05).coerceAtMost(c.durationSec), c.durationSec)
        updateComp(c.copy(workAreaEndSec = end), recordUndo = false)
    }

    // ------------------------------------------------------------------ Viewer toggles

    fun toggleLoop() { _ui.value = _ui.value.copy(loopPlayback = !_ui.value.loopPlayback) }
    fun toggleSwapAB() { _ui.value = _ui.value.copy(swapAB = !_ui.value.swapAB) }
    fun toggleSafeGuides() { _ui.value = _ui.value.copy(showSafeGuides = !_ui.value.showSafeGuides) }
    fun toggleAxisGizmo() { _ui.value = _ui.value.copy(showAxisGizmo = !_ui.value.showAxisGizmo) }
    fun toggleMotionPath() { _ui.value = _ui.value.copy(showMotionPath = !_ui.value.showMotionPath) }
    fun toggleGraphEditor() { _ui.value = _ui.value.copy(showGraphEditor = !_ui.value.showGraphEditor) }
    fun setSpeedGraphMode(speed: Boolean) { _ui.value = _ui.value.copy(speedGraphMode = speed) }
    fun toggleAnimatedOnly() { _ui.value = _ui.value.copy(animatedPropsOnly = !_ui.value.animatedPropsOnly) }

    fun cyclePreviewZoom() {
        val stops = listOf(50, 75, 100, 150)
        val idx = stops.indexOf(_ui.value.previewZoomPct)
        _ui.value = _ui.value.copy(previewZoomPct = stops[(idx + 1) % stops.size])
    }

    fun cycleResolution() {
        val stops = listOf("Full", "Half", "Qtr")
        val idx = stops.indexOf(_ui.value.resolutionLabel)
        _ui.value = _ui.value.copy(resolutionLabel = stops[(idx + 1) % stops.size])
    }

    // ------------------------------------------------------------------ Layers & Properties

    fun selectLayer(layerId: String) { _ui.value = _ui.value.copy(selectedLayerId = layerId) }
    fun selectProperty(layerId: String, prop: PropId) {
        _ui.value = _ui.value.copy(selectedLayerId = layerId, selectedProp = prop, selectedKeyId = null)
    }
    fun selectKey(keyId: String?) { _ui.value = _ui.value.copy(selectedKeyId = keyId) }

    fun toggleLayerExpanded(layerId: String) {
        val c = _ui.value.comp
        updateComp(c.copy(layers = c.layers.map { if (it.id == layerId) it.copy(expanded = !it.expanded) else it }), recordUndo = false)
    }

    fun updateLayerSwitches(layerId: String, transform: (LayerSwitches) -> LayerSwitches) {
        val c = _ui.value.comp
        updateComp(c.copy(layers = c.layers.map { if (it.id == layerId) it.copy(switches = transform(it.switches)) else it }))
    }

    fun addLayer(role: LayerRole) {
        val c = _ui.value.comp
        val label = when (role) {
            LayerRole.OUTGOING -> "Clip A"
            LayerRole.INCOMING -> "Clip B"
            LayerRole.ADJUSTMENT -> "FX Adjust"
            LayerRole.CAMERA -> "3D Camera"
        }
        val layer = CompLayer(
            name = "$label ${c.layers.size + 1}",
            role = role,
            endSec = c.durationSec,
            switches = LayerSwitches(is3D = role == LayerRole.CAMERA),
            expanded = true,
            baseValues = when (role) {
                LayerRole.ADJUSTMENT -> mapOf(PropId.WHIP_BLUR to 0.0, PropId.RGB_SPLIT to 0.0)
                LayerRole.CAMERA -> mapOf(PropId.CAM_YAW to 0.0, PropId.CAM_PITCH to 0.0, PropId.CAM_DISTANCE to 3.0)
                else -> mapOf(PropId.POS_X to 0.0, PropId.POS_Y to 0.0, PropId.SCALE to 100.0)
            }
        )
        updateComp(c.copy(layers = listOf(layer) + c.layers))
        _ui.value = _ui.value.copy(selectedLayerId = layer.id)
    }

    fun duplicateLayer(layerId: String) {
        val c = _ui.value.comp
        val src = c.layers.firstOrNull { it.id == layerId } ?: return
        val copy = src.copy(id = "layer-${System.nanoTime().toString().takeLast(6)}", name = "${src.name} 2")
        val idx = c.layers.indexOf(src)
        val list = c.layers.toMutableList().apply { add(idx, copy) }
        updateComp(c.copy(layers = list))
        _ui.value = _ui.value.copy(selectedLayerId = copy.id)
    }

    fun deleteLayer(layerId: String) {
        val c = _ui.value.comp
        if (c.layers.size <= 1) return
        updateComp(c.copy(layers = c.layers.filterNot { it.id == layerId }))
    }

    fun addPropertyToLayer(layerId: String, prop: PropId) {
        val c = _ui.value.comp
        val targetId = layerId.ifBlank { c.layers.firstOrNull()?.id ?: return }
        val next = c.copy(layers = c.layers.map { layer ->
            if (layer.id != targetId) return@map layer
            val curVal = layer.baseValues[prop] ?: prop.defaultValue
            val keys = layer.properties[prop].orEmpty()
            layer.copy(
                expanded = true,
                baseValues = layer.baseValues + (prop to curVal),
                properties = if (keys.isEmpty()) {
                    layer.properties + (prop to listOf(
                        PropertyKeyframe(timeSec = CompEngine.snapToFrame(_ui.value.playheadSec, c.fps), value = curVal, outEase = c.globalCurve)
                    ))
                } else layer.properties
            )
        })
        updateComp(next)
        _ui.value = _ui.value.copy(selectedLayerId = targetId, selectedProp = prop)
    }

    fun toggleKeyframeAtPlayhead(layerId: String = _ui.value.selectedLayerId, prop: PropId = _ui.value.selectedProp) {
        val id = layerId.ifBlank { _ui.value.comp.layers.firstOrNull()?.id ?: return }
        updateComp(CompEngine.toggleKeyframeAt(_ui.value.comp, id, prop, _ui.value.playheadSec))
    }

    fun setKeyframeInterp(interp: KeyframeInterp) {
        val s = _ui.value
        val keyId = s.selectedKeyId ?: s.comp.layers.firstOrNull { it.id == s.selectedLayerId }
            ?.properties?.get(s.selectedProp)?.firstOrNull()?.id ?: return
        updateComp(CompEngine.setKeyframeInterp(s.comp, s.selectedLayerId, s.selectedProp, keyId, interp))
    }

    fun reverseActiveKeyframes() {
        val s = _ui.value
        updateComp(CompEngine.reverseKeyframes(s.comp, s.selectedLayerId, s.selectedProp))
    }

    fun resetActiveTransform() {
        val s = _ui.value
        val id = s.selectedLayerId.ifBlank { s.comp.layers.firstOrNull()?.id ?: return }
        var c = s.comp
        listOf(PropId.POS_X, PropId.POS_Y, PropId.SCALE, PropId.ROTATION, PropId.OPACITY).forEach { p ->
            c = CompEngine.setPropertyValue(c, id, p, s.playheadSec, p.defaultValue, addKeyIfUnanimated = false)
        }
        updateComp(c.copy(cameraStart = CameraKey(3.0, 0.0, 0.0), cameraEnd = CameraKey(3.0, 0.0, 0.0)))
    }

    /** Aligns layer X/Y position using the reference 3×3 align matrix. */
    fun alignLayerPosition(ax: Int, ay: Int) {
        val id = _ui.value.selectedLayerId.ifBlank { _ui.value.comp.layers.firstOrNull()?.id ?: return }
        val px = when (ax) { 0 -> -28.0; 2 -> 28.0; else -> 0.0 }
        val py = when (ay) { 0 -> -28.0; 2 -> 28.0; else -> 0.0 }
        var c = CompEngine.setPropertyValue(_ui.value.comp, id, PropId.POS_X, _ui.value.playheadSec, px, addKeyIfUnanimated = false)
        c = CompEngine.setPropertyValue(c, id, PropId.POS_Y, _ui.value.playheadSec, py, addKeyIfUnanimated = false)
        updateComp(c)
    }

    // ------------------------------------------------------------------ Direct Preview Manipulation

    fun updatePositionFromPreview(dxPct: Double, dyPct: Double) {
        val s = _ui.value
        val layer = s.comp.layers.firstOrNull { it.id == s.selectedLayerId } ?: s.comp.layers.firstOrNull() ?: return
        val curX = CompEngine.evalProp(s.comp, PropId.POS_X, s.playheadSec)
        val curY = CompEngine.evalProp(s.comp, PropId.POS_Y, s.playheadSec)
        var next = CompEngine.setPropertyValue(s.comp, layer.id, PropId.POS_X, s.playheadSec, curX + dxPct)
        next = CompEngine.setPropertyValue(next, layer.id, PropId.POS_Y, s.playheadSec, curY + dyPct)
        updateComp(next, recordUndo = false)
    }

    fun updateScaleFromPreview(scalePct: Double) {
        val s = _ui.value
        val layer = s.comp.layers.firstOrNull { it.id == s.selectedLayerId } ?: s.comp.layers.firstOrNull() ?: return
        updateComp(CompEngine.setPropertyValue(s.comp, layer.id, PropId.SCALE, s.playheadSec, scalePct), recordUndo = false)
    }

    fun updateRotationFromPreview(rotDeg: Double) {
        val s = _ui.value
        val layer = s.comp.layers.firstOrNull { it.id == s.selectedLayerId } ?: s.comp.layers.firstOrNull() ?: return
        updateComp(CompEngine.setPropertyValue(s.comp, layer.id, PropId.ROTATION, s.playheadSec, rotDeg), recordUndo = false)
    }

    fun orbitCamera(dxDeg: Double, dyDeg: Double) {
        val c = _ui.value.comp
        val p = (_ui.value.playheadSec / max(0.1, c.durationSec)).coerceIn(0.0, 1.0)
        if (p < 0.5) {
            val s = c.cameraStart
            updateComp(c.copy(cameraStart = s.copy(yawDeg = (s.yawDeg + dxDeg).coerceIn(-360.0, 360.0), pitchDeg = (s.pitchDeg + dyDeg).coerceIn(-180.0, 180.0))), recordUndo = false)
        } else {
            val e = c.cameraEnd
            updateComp(c.copy(cameraEnd = e.copy(yawDeg = (e.yawDeg + dxDeg).coerceIn(-360.0, 360.0), pitchDeg = (e.pitchDeg + dyDeg).coerceIn(-180.0, 180.0))), recordUndo = false)
        }
    }

    fun zoomCamera(factor: Float) {
        val c = _ui.value.comp
        val p = (_ui.value.playheadSec / max(0.1, c.durationSec)).coerceIn(0.0, 1.0)
        if (p < 0.5) {
            updateComp(c.copy(cameraStart = c.cameraStart.copy(distance = (c.cameraStart.distance / factor).coerceIn(0.8, 8.0))), recordUndo = false)
        } else {
            updateComp(c.copy(cameraEnd = c.cameraEnd.copy(distance = (c.cameraEnd.distance / factor).coerceIn(0.8, 8.0))), recordUndo = false)
        }
    }

    // ------------------------------------------------------------------ Comp / Template ops

    fun openComp(comp: Composition) {
        undoStack.clear(); redoStack.clear()
        _ui.value = buildUpdatedState(_ui.value.copy(isPlaying = false), comp, resetPlayhead = true)
    }

    fun createNewComp(name: String, target: ExportTarget) {
        val id = CompEngine.slugifyId(name)
        val dur = if (target == ExportTarget.EDITPRO_LOOK) 2.0 else 0.75
        val base = when (target) {
            ExportTarget.EDITPRO_EFFECT_3D -> TemplateLibrary.cubeSpin90()
            ExportTarget.EDITPRO_TRANSITION_2D -> TemplateLibrary.whipPan()
            ExportTarget.EDITPRO_PRESET -> TemplateLibrary.popOvershoot()
            ExportTarget.EDITPRO_LOOK -> TemplateLibrary.goldenFilmLook()
        }
        val fresh = base.copy(id = id, name = name.ifBlank { "Untitled" }, category = "Custom", durationSec = dur, workAreaEndSec = dur, isCustom = true)
        saveComp(fresh)
        openComp(fresh)
    }

    fun duplicateCurrentComp() {
        val c = _ui.value.comp
        val copy = c.copy(id = CompEngine.slugifyId("${c.id}-copy"), name = "${c.name} Copy".take(40), category = "Custom", isCustom = true)
        saveComp(copy)
        openComp(copy)
        toast("Duplicated")
    }

    fun renameComp(newName: String) {
        val safe = newName.trim().take(40).ifBlank { return }
        val c = _ui.value.comp
        updateComp(c.copy(name = safe, id = CompEngine.slugifyId(safe)), recordUndo = false)
    }

    fun setTarget(target: ExportTarget) {
        val c = _ui.value.comp
        val kind = when (target) {
            ExportTarget.EDITPRO_LOOK -> EffectKind.LOOK
            ExportTarget.EDITPRO_PRESET -> EffectKind.ANIMATION
            else -> EffectKind.TRANSITION
        }
        updateComp(c.copy(target = target, effectKind = kind))
    }

    fun setPrimitive(primitive: Primitive) {
        updateComp(_ui.value.comp.copy(primitive = primitive, target = ExportTarget.EDITPRO_EFFECT_3D, effectKind = EffectKind.TRANSITION))
    }

    fun setTransition2D(kind: Transition2DKind) {
        updateComp(_ui.value.comp.copy(transition2D = kind, target = ExportTarget.EDITPRO_TRANSITION_2D, effectKind = EffectKind.TRANSITION))
    }

    fun setPresetAnchor(anchor: PresetAnchor) {
        updateComp(_ui.value.comp.copy(presetAnchor = anchor))
    }

    fun setDuration(sec: Double) {
        val d = sec.coerceIn(0.15, 6.0)
        val c = _ui.value.comp
        updateComp(c.copy(durationSec = d, workAreaEndSec = c.workAreaEndSec.coerceAtMost(d).coerceAtLeast(0.1)), recordUndo = false)
    }

    fun setParam(key: String, value: Double) {
        updateComp(_ui.value.comp.copy(params = _ui.value.comp.params + (key to value)), recordUndo = false)
    }

    fun setPropertyAtPlayhead(layerId: String, prop: PropId, value: Double, addKey: Boolean = false) {
        updateComp(CompEngine.setPropertyValue(_ui.value.comp, layerId, prop, _ui.value.playheadSec, value, addKey), recordUndo = false)
    }

    fun toggleStopwatch(layerId: String, prop: PropId) {
        updateComp(CompEngine.toggleStopwatch(_ui.value.comp, layerId, prop, _ui.value.playheadSec))
    }

    fun moveKeyframe(layerId: String, prop: PropId, keyId: String, newTimeSec: Double) {
        updateComp(CompEngine.moveKeyframe(_ui.value.comp, layerId, prop, keyId, newTimeSec), recordUndo = false)
    }

    fun deleteSelectedKeyframe() {
        val s = _ui.value
        val keyId = s.selectedKeyId ?: return
        updateComp(CompEngine.deleteKeyframe(s.comp, s.selectedLayerId, s.selectedProp, keyId))
        _ui.value = _ui.value.copy(selectedKeyId = null)
    }

    fun applyEasePreset(preset: EasePreset) {
        val s = _ui.value
        updateComp(CompEngine.applyCurveToProperty(s.comp, s.selectedLayerId, s.selectedProp, preset))
    }

    fun updateActiveBezier(curve: BezierCurve) {
        val s = _ui.value
        val layer = s.comp.layers.firstOrNull { it.id == s.selectedLayerId }
        val keys = layer?.properties?.get(s.selectedProp).orEmpty()
        val keyId = s.selectedKeyId ?: keys.firstOrNull()?.id
        val next = if (layer != null && keyId != null) {
            CompEngine.updateKeyframeBezier(s.comp, layer.id, s.selectedProp, keyId, curve)
        } else s.comp.copy(globalCurve = curve)
        updateComp(next, recordUndo = false)
    }

    // ------------------------------------------------------------------ Persistence & Import

    fun saveComp(target: Composition = _ui.value.comp) {
        val custom = target.copy(isCustom = true)
        runCatching {
            File(compsDir, "${CompEngine.slugifyId(custom.id)}.mcomp.json").writeText(CompSerializer.toJson(custom))
        }.onSuccess {
            _ui.value = _ui.value.copy(savedComps = loadSavedComps(), comp = if (_ui.value.comp.id == custom.id) custom else _ui.value.comp)
            toast("Saved")
        }
    }

    fun deleteSavedComp(id: String) {
        File(compsDir, "${CompEngine.slugifyId(id)}.mcomp.json").delete()
        _ui.value = _ui.value.copy(savedComps = loadSavedComps())
    }

    private fun loadSavedComps(): List<Composition> {
        return compsDir.listFiles { f -> f.isFile && f.name.endsWith(".mcomp.json") }
            ?.sortedByDescending { it.lastModified() }
            ?.mapNotNull { runCatching { CompSerializer.fromJson(it.readText()) }.getOrNull() }
            .orEmpty()
    }

    fun importJsonText(jsonText: String): Boolean {
        return when (val r = EditProExporter.importAnyJson(jsonText)) {
            is EditProExporter.ImportResult.Ok -> {
                saveComp(r.composition)
                openComp(r.composition)
                toast("Imported ${r.composition.name}")
                true
            }
            is EditProExporter.ImportResult.Failed -> {
                toast(r.errors.firstOrNull() ?: "Invalid JSON")
                false
            }
        }
    }

    fun importJsonUri(uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            }
            if (text.isNullOrBlank()) toast("Unreadable file") else importJsonText(text)
        }
    }

    fun importPreviewImage(uri: Uri, slotB: Boolean) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        val raw = BitmapFactory.decodeStream(stream) ?: return@use null
                        val maxDim = 960
                        val s = minOf(1f, maxDim.toFloat() / max(raw.width, raw.height).coerceAtLeast(1))
                        if (s < 1f) Bitmap.createScaledBitmap(raw, (raw.width * s).toInt(), (raw.height * s).toInt(), true) else raw
                    }
                }.getOrNull()
            }
            if (bmp != null) {
                _ui.value = if (slotB) _ui.value.copy(customClipB = bmp) else _ui.value.copy(customClipA = bmp)
            }
        }
    }

    fun sendToEditPro(overrideTarget: ExportTarget = _ui.value.comp.target) {
        when (val res = EditProBridge.sendToEditPro(getApplication(), _ui.value.comp, overrideTarget)) {
            is EditProBridge.SendResult.SentDirectly -> toast("Sent to ${res.pkg}")
            is EditProBridge.SendResult.OpenedShareSheet -> toast("Shared JSON")
            is EditProBridge.SendResult.Invalid -> toast(res.errors.firstOrNull() ?: "Invalid")
        }
    }

    fun copyExportJson() {
        EditProBridge.copyToClipboard(getApplication(), _ui.value.comp.name, _ui.value.exportJson)
        toast("Copied JSON")
    }
}
