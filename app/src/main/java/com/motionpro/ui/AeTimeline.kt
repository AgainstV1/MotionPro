package com.motionpro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motionpro.model.CompEngine
import com.motionpro.model.CompLayer
import com.motionpro.model.EasePresets
import com.motionpro.model.KeyframeInterp
import com.motionpro.model.LayerRole
import com.motionpro.model.PropId
import com.motionpro.model.PropertyKeyframe
import com.motionpro.viewmodel.CompViewModel
import com.motionpro.viewmodel.MotionUiState
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Clean After Effects timeline modeled directly after the reference screenshot:
 * - Minimal header bar with Comp tab, SMPTE blue timecode, compact transport & Graph toggle
 * - Dedicated `< ◆ >` add/remove/navigate keyframe controls on every property row
 * - `+ Prop` & `+ Layer` menus so any property can be added & animated
 * - Soft matte rounded layer bars (lavender/peach/mint/sky) with clean ruler & playhead
 */
@Composable
fun AeTimelinePanel(
    state: MotionUiState,
    vm: CompViewModel,
    focused: Boolean,
    onFocus: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val comp = state.comp
    val dur = max(0.1, comp.durationSec)
    val leftWidth = if (compact) 186.dp else 318.dp
    var showAddPropMenu by remember { mutableStateOf(false) }
    var showAddLayerMenu by remember { mutableStateOf(false) }

    val activeLayer = comp.layers.firstOrNull { it.id == state.selectedLayerId } ?: comp.layers.firstOrNull()

    AePanelFrame(
        focused = focused,
        onFocus = onFocus,
        tabs = listOf(comp.name),
        selectedTab = 0,
        onSelectTab = {},
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(CompEngine.formatSmpte(state.playheadSec, comp.fps), style = AeTheme.TimecodeSmall)
                Spacer(Modifier.width(2.dp))
                TimelineMiniIcon(AeGlyphKind.SKIP_START) { vm.seek(0.0) }
                TimelineMiniIcon(if (state.isPlaying) AeGlyphKind.PAUSE else AeGlyphKind.PLAY, tint = AeTheme.TextPrimary) { vm.togglePlay() }
                TimelineMiniIcon(AeGlyphKind.SKIP_END) { vm.seek(dur) }
                Box(Modifier.width(AeTheme.Hairline).height(14.dp).background(AeTheme.Border))

                // + Layer menu
                Box {
                    AeTextAction("+ Layer") { showAddLayerMenu = true }
                    DropdownMenu(
                        expanded = showAddLayerMenu,
                        onDismissRequest = { showAddLayerMenu = false },
                        modifier = Modifier.background(AeTheme.BgMenuFrosted)
                    ) {
                        LayerRole.entries.forEach { role ->
                            DropdownMenuItem(
                                text = { Text(role.label, color = AeTheme.TextPrimary, fontSize = 11.sp) },
                                onClick = { vm.addLayer(role); showAddLayerMenu = false }
                            )
                        }
                    }
                }

                // + Property menu
                Box {
                    AeTextAction("+ Prop") { showAddPropMenu = true }
                    DropdownMenu(
                        expanded = showAddPropMenu,
                        onDismissRequest = { showAddPropMenu = false },
                        modifier = Modifier.background(AeTheme.BgMenuFrosted)
                    ) {
                        PropId.entries.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.group} · ${p.label}", color = AeTheme.TextPrimary, fontSize = 11.sp) },
                                onClick = {
                                    activeLayer?.let { vm.addPropertyToLayer(it.id, p) }
                                    showAddPropMenu = false
                                }
                            )
                        }
                    }
                }

                if (!compact) {
                    AeTextAction("Ease") { vm.applyEasePreset(EasePresets.EASY_EASE) }
                    if (state.selectedKeyId != null) {
                        AeTextAction("Rev") { vm.reverseActiveKeyframes() }
                        TimelineMiniIcon(AeGlyphKind.TRASH, tint = AeTheme.Danger) { vm.deleteSelectedKeyframe() }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (state.showGraphEditor) AeTheme.BlueSoft else Color.Transparent)
                        .clickable { vm.toggleGraphEditor() }
                ) {
                    AeGlyph(AeGlyphKind.GRAPH, if (state.showGraphEditor) AeTheme.BlueTimecode else AeTheme.TextSecondary, 13.dp)
                }
            }
        },
        modifier = modifier
    ) {
        if (state.showGraphEditor) {
            val activeKeys = activeLayer?.properties?.get(state.selectedProp).orEmpty()
            val activeKey = activeKeys.firstOrNull { it.id == state.selectedKeyId } ?: activeKeys.firstOrNull()
            AeGraphEditor(
                curve = activeKey?.outEase ?: comp.globalCurve,
                speedMode = state.speedGraphMode,
                activeProp = state.selectedProp,
                playheadNorm = (state.playheadSec / dur).toFloat().coerceIn(0f, 1f),
                onSpeedModeChange = vm::setSpeedGraphMode,
                onCurveChange = vm::updateActiveBezier,
                onPresetSelected = vm::applyEasePreset
            )
        } else {
            var trackWidthPx by remember { mutableFloatStateOf(420f) }

            Column(modifier = Modifier.fillMaxSize()) {
                // Ruler row
                Row(modifier = Modifier.fillMaxWidth().height(26.dp).background(AeTheme.BgRuler)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.width(leftWidth).fillMaxHeight().background(AeTheme.BgTrackHeader).padding(horizontal = 10.dp)
                    ) {
                        AeGlyph(AeGlyphKind.EYE, AeTheme.TextMuted, 11.dp)
                        AeGlyph(AeGlyphKind.LOCK, AeTheme.TextMuted, 10.dp)
                        AeGlyph(AeGlyphKind.CUBE_3D, AeTheme.TextMuted, 10.dp)
                        Text("Layer", color = AeTheme.TextMuted, fontSize = 9.5.sp, modifier = Modifier.weight(1f))
                        if (!compact) Text("Keys", color = AeTheme.TextDim, fontSize = 9.sp)
                    }

                    Box(Modifier.width(AeTheme.Hairline).fillMaxHeight().background(AeTheme.Border))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                            .pointerInput(dur) {
                                detectTapGestures { offset -> vm.seek((offset.x / trackWidthPx).coerceIn(0f, 1f) * dur) }
                            }
                            .pointerInput(dur) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    vm.seek((change.position.x / trackWidthPx).coerceIn(0f, 1f) * dur)
                                }
                            }
                    ) {
                        val waStartF = (comp.workAreaStartSec / dur).toFloat().coerceIn(0f, 1f)
                        val waEndF = (comp.workAreaEndSec / dur).toFloat().coerceIn(waStartF, 1f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            // Subtle work area line
                            drawRect(AeTheme.WorkAreaBg, Offset(waStartF * w, h - 5f), Size(((waEndF - waStartF) * w).coerceAtLeast(2f), 5f))
                            drawLine(AeTheme.RamGreen, Offset(0f, h - 1.5f), Offset(w, h - 1.5f), strokeWidth = 2f)
                            val ticks = 4
                            for (i in 0..ticks) {
                                val x = (i.toFloat() / ticks) * w
                                drawLine(AeTheme.BorderStrong, Offset(x, h * 0.55f), Offset(x, h - 3f), strokeWidth = 1f)
                            }
                            val phX = (state.playheadSec / dur).toFloat().coerceIn(0f, 1f) * w
                            drawLine(AeTheme.BlueTimecode, Offset(phX, 0f), Offset(phX, h), strokeWidth = 1.6f)
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(CompEngine.formatRulerTick(0.0, comp.fps), color = AeTheme.TextMuted, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(CompEngine.formatRulerTick(dur * 0.5, comp.fps), color = AeTheme.TextMuted, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(CompEngine.formatRulerTick(dur, comp.fps), color = AeTheme.TextMuted, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.Border))

                // Layer stack
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    comp.layers.forEachIndexed { idx, layer ->
                        val bg = if (idx % 2 == 0) AeTheme.BgTimelineLane else AeTheme.BgTimelineLaneAlt
                        val selected = layer.id == state.selectedLayerId
                        AeLayerRow(
                            layer = layer,
                            selected = selected,
                            leftWidth = leftWidth,
                            rowBg = bg,
                            durationSec = dur,
                            playheadSec = state.playheadSec,
                            compact = compact,
                            onSelect = { vm.selectLayer(layer.id) },
                            onToggleExpand = { vm.toggleLayerExpanded(layer.id) },
                            onToggleVisible = { vm.updateLayerSwitches(layer.id) { it.copy(visible = !it.visible) } },
                            onToggleLock = { vm.updateLayerSwitches(layer.id) { it.copy(locked = !it.locked) } },
                            onToggle3D = { vm.updateLayerSwitches(layer.id) { it.copy(is3D = !it.is3D) } },
                            onToggleBlur = { vm.updateLayerSwitches(layer.id) { it.copy(motionBlur = !it.motionBlur) } }
                        )

                        if (layer.expanded) {
                            val propsToShow = if (state.animatedPropsOnly) {
                                layer.properties.keys.toList()
                            } else {
                                (layer.properties.keys + layer.baseValues.keys).distinct()
                            }
                            propsToShow.forEach { prop ->
                                val keys = layer.properties[prop].orEmpty()
                                val value = CompEngine.evalLayerProp(layer, prop, state.playheadSec)
                                val hasKeyNow = CompEngine.hasKeyframeAt(layer, prop, state.playheadSec, comp.fps)
                                AePropertyRow(
                                    prop = prop,
                                    value = value,
                                    keys = keys,
                                    hasKeyAtPlayhead = hasKeyNow,
                                    selected = selected && state.selectedProp == prop,
                                    selectedKeyId = state.selectedKeyId,
                                    leftWidth = leftWidth,
                                    durationSec = dur,
                                    playheadSec = state.playheadSec,
                                    compact = compact,
                                    onSelectProp = { vm.selectProperty(layer.id, prop) },
                                    onToggleStopwatch = { vm.toggleStopwatch(layer.id, prop) },
                                    onPrevKey = { vm.jumpKeyframe(-1) },
                                    onToggleKey = { vm.toggleKeyframeAtPlayhead(layer.id, prop) },
                                    onNextKey = { vm.jumpKeyframe(1) },
                                    onScrubValue = { delta ->
                                        vm.setPropertyAtPlayhead(layer.id, prop, value + delta, addKey = keys.isNotEmpty())
                                    },
                                    onSelectKey = { keyId ->
                                        vm.selectProperty(layer.id, prop)
                                        vm.selectKey(keyId)
                                    },
                                    onMoveKey = { keyId, newT ->
                                        vm.moveKeyframe(layer.id, prop, keyId, newT)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun softBarColor(role: LayerRole): Color = when (role) {
    LayerRole.OUTGOING -> AeTheme.LayerLavender
    LayerRole.INCOMING -> AeTheme.LayerPeach
    LayerRole.ADJUSTMENT -> AeTheme.LayerSky
    LayerRole.CAMERA -> AeTheme.LayerMint
}

@Composable
private fun AeLayerRow(
    layer: CompLayer,
    selected: Boolean,
    leftWidth: Dp,
    rowBg: Color,
    durationSec: Double,
    playheadSec: Double,
    compact: Boolean,
    onSelect: () -> Unit,
    onToggleExpand: () -> Unit,
    onToggleVisible: () -> Unit,
    onToggleLock: () -> Unit,
    onToggle3D: () -> Unit,
    onToggleBlur: () -> Unit
) {
    val barColor = softBarColor(layer.role)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(27.dp)
            .background(if (selected) Color(0xFF282834) else rowBg)
            .clickable(onClick = onSelect)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.width(leftWidth).fillMaxHeight().padding(horizontal = 8.dp)
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(barColor))
            Box(Modifier.clickable(onClick = onToggleVisible).padding(2.dp)) {
                AeGlyph(AeGlyphKind.EYE, if (layer.switches.visible) AeTheme.TextSecondary else AeTheme.TextDim, 11.dp)
            }
            Box(Modifier.clickable(onClick = onToggleLock).padding(2.dp)) {
                AeGlyph(if (layer.switches.locked) AeGlyphKind.LOCK else AeGlyphKind.UNLOCK, if (layer.switches.locked) AeTheme.Warning else AeTheme.TextDim, 10.dp)
            }
            Box(Modifier.clickable(onClick = onToggle3D).padding(2.dp)) {
                AeGlyph(AeGlyphKind.CUBE_3D, if (layer.switches.is3D) AeTheme.BlueTimecode else AeTheme.TextDim, 10.dp)
            }
            Box(Modifier.clickable(onClick = onToggleExpand).padding(2.dp)) {
                AeGlyph(if (layer.expanded) AeGlyphKind.CHEVRON_DOWN else AeGlyphKind.CHEVRON_RIGHT, AeTheme.TextSecondary, 10.dp)
            }
            Text(
                layer.name,
                color = if (selected) Color.White else AeTheme.TextPrimary,
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!compact) {
                Box(Modifier.clickable(onClick = onToggleBlur).padding(2.dp)) {
                    AeGlyph(AeGlyphKind.MOTION_BLUR, if (layer.switches.motionBlur) AeTheme.BlueTimecode else AeTheme.TextDim, 12.dp)
                }
            }
        }

        Box(Modifier.width(AeTheme.Hairline).fillMaxHeight().background(AeTheme.BorderSubtle))

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            val s = (layer.startSec / durationSec).toFloat().coerceIn(0f, 1f)
            val e = (layer.endSec / durationSec).toFloat().coerceIn(s + 0.03f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(e - s)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp, horizontal = 2.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor.copy(alpha = if (selected) 0.90f else 0.72f))
            )
            Canvas(Modifier.fillMaxSize()) {
                val phX = (playheadSec / durationSec).toFloat().coerceIn(0f, 1f) * size.width
                drawLine(AeTheme.BlueTimecode.copy(alpha = 0.65f), Offset(phX, 0f), Offset(phX, size.height), strokeWidth = 1.4f)
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderSubtle))
}

@Composable
private fun AePropertyRow(
    prop: PropId,
    value: Double,
    keys: List<PropertyKeyframe>,
    hasKeyAtPlayhead: Boolean,
    selected: Boolean,
    selectedKeyId: String?,
    leftWidth: Dp,
    durationSec: Double,
    playheadSec: Double,
    compact: Boolean,
    onSelectProp: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onPrevKey: () -> Unit,
    onToggleKey: () -> Unit,
    onNextKey: () -> Unit,
    onScrubValue: (Double) -> Unit,
    onSelectKey: (String) -> Unit,
    onMoveKey: (String, Double) -> Unit
) {
    var laneWidthPx by remember { mutableFloatStateOf(360f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(25.dp)
            .background(if (selected) Color(0xFF232533) else AeTheme.BgPanelDeep)
            .clickable(onClick = onSelectProp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.width(leftWidth).fillMaxHeight().padding(start = 24.dp, end = 6.dp)
        ) {
            // Stopwatch
            Box(Modifier.clickable(onClick = onToggleStopwatch).padding(2.dp)) {
                AeGlyph(AeGlyphKind.STOPWATCH, if (keys.isNotEmpty()) AeTheme.StopwatchActive else AeTheme.TextDim, 11.dp)
            }
            Text(
                prop.label,
                color = if (selected) AeTheme.TextPrimary else AeTheme.TextSecondary,
                fontSize = 9.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            // Scrubbable AE blue hot-text numeric value
            Text(
                "%.1f%s".format(value, prop.unit),
                style = AeTheme.HotText,
                modifier = Modifier
                    .pointerInput(prop) {
                        detectHorizontalDragGestures { change, dragPx ->
                            change.consume()
                            onScrubValue(dragPx * prop.step * 0.25)
                        }
                    }
                    .padding(horizontal = 3.dp)
            )
            // Dedicated AE Keyframe Navigator & Add/Remove Diamond (< ◆ >)
            if (!compact) {
                Box(Modifier.clickable(onClick = onPrevKey).padding(2.dp)) {
                    Text("‹", color = AeTheme.TextMuted, fontSize = 11.sp)
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(16.dp).clickable(onClick = onToggleKey)
            ) {
                AeKeyframeIcon(
                    interp = KeyframeInterp.LINEAR,
                    selected = hasKeyAtPlayhead,
                    filled = hasKeyAtPlayhead,
                    size = 9.dp
                )
            }
            if (!compact) {
                Box(Modifier.clickable(onClick = onNextKey).padding(2.dp)) {
                    Text("›", color = AeTheme.TextMuted, fontSize = 11.sp)
                }
            }
        }

        Box(Modifier.width(AeTheme.Hairline).fillMaxHeight().background(AeTheme.BorderSubtle))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .onSizeChanged { laneWidthPx = it.width.toFloat().coerceAtLeast(1f) }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (keys.size >= 2) {
                    val x0 = (keys.first().timeSec / durationSec).toFloat().coerceIn(0f, 1f) * size.width
                    val x1 = (keys.last().timeSec / durationSec).toFloat().coerceIn(0f, 1f) * size.width
                    drawLine(AeTheme.BlueTimecode.copy(alpha = 0.65f), Offset(x0, size.height * 0.5f), Offset(x1, size.height * 0.5f), strokeWidth = 1.6f)
                }
                val phX = (playheadSec / durationSec).toFloat().coerceIn(0f, 1f) * size.width
                drawLine(AeTheme.BlueTimecode.copy(alpha = 0.5f), Offset(phX, 0f), Offset(phX, size.height), strokeWidth = 1.2f)
            }

            keys.forEach { kf ->
                val frac = (kf.timeSec / durationSec).toFloat().coerceIn(0f, 1f)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset((frac * laneWidthPx - 10f).roundToInt(), 3) }
                        .size(18.dp)
                        .clickable { onSelectKey(kf.id) }
                        .pointerInput(kf.id, durationSec, laneWidthPx) {
                            detectHorizontalDragGestures { change, dragPx ->
                                change.consume()
                                onMoveKey(kf.id, kf.timeSec + (dragPx / laneWidthPx) * durationSec)
                            }
                        }
                ) {
                    AeKeyframeIcon(interp = kf.interp, selected = kf.id == selectedKeyId, size = 9.5.dp)
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(Color(0x12FFFFFF)))
}

@Composable
private fun TimelineMiniIcon(kind: AeGlyphKind, tint: Color = AeTheme.TextSecondary, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(20.dp).clip(RoundedCornerShape(3.dp)).clickable(onClick = onClick)
    ) {
        AeGlyph(kind, tint, 11.dp)
    }
}

@Composable
private fun AeTextAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = AeTheme.TextSecondary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    )
}
