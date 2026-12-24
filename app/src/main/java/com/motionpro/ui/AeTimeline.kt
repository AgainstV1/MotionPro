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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motionpro.model.CompEngine
import com.motionpro.model.CompLayer
import com.motionpro.model.EasePresets
import com.motionpro.model.PropId
import com.motionpro.viewmodel.CompViewModel
import com.motionpro.viewmodel.MotionUiState
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Authentic After Effects Composition Timeline with:
 * - Layer stack with twirly chevrons, Eye/Lock/3D Cube switches & AE square label chips
 * - Animated property sub-rows with Stopwatch toggles (`⏱`) & `< ◆ >` keyframe nav
 * - Green RAM Preview cache bar & Work Area (`B`/`N`) shading
 * - Interactive keyframe diamonds / Easy Ease hourglasses (drag horizontally to retime!)
 * - Toggle directly into the interactive Graph Editor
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
    val leftHeaderWidth = if (compact) 154.dp else 248.dp

    AePanelFrame(
        focused = focused,
        onFocus = onFocus,
        tabs = listOf("Comp: ${comp.name}", "Render Queue"),
        selectedTab = 0,
        onSelectTab = {},
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    CompEngine.formatSmpte(state.playheadSec, comp.fps),
                    style = AeTheme.TimecodeSmall
                )
                AeSmallChip("F9 Ease", active = false) { vm.applyEasePreset(EasePresets.EASY_EASE) }
                AeSmallChip("U Keys", active = state.animatedPropsOnly) { vm.toggleAnimatedOnly() }
                AeSmallChip(
                    label = if (state.showGraphEditor) "Timeline" else "Graph",
                    active = state.showGraphEditor,
                    accent = AeTheme.Violet
                ) { vm.toggleGraphEditor() }
            }
        },
        modifier = modifier
    ) {
        if (state.showGraphEditor) {
            val activeLayer = comp.layers.firstOrNull { it.id == state.selectedLayerId }
            val activeKeys = activeLayer?.properties?.get(state.selectedProp).orEmpty()
            val activeKey = activeKeys.firstOrNull { it.id == state.selectedKeyId } ?: activeKeys.firstOrNull()
            val activeCurve = activeKey?.outEase ?: comp.globalCurve
            AeGraphEditor(
                curve = activeCurve,
                speedMode = state.speedGraphMode,
                activeProp = state.selectedProp,
                playheadNorm = (state.playheadSec / dur).toFloat().coerceIn(0f, 1f),
                onSpeedModeChange = vm::setSpeedGraphMode,
                onCurveChange = vm::updateActiveBezier,
                onPresetSelected = vm::applyEasePreset
            )
        } else {
            var trackWidthPx by remember { mutableFloatStateOf(400f) }

            Column(modifier = Modifier.fillMaxSize()) {
                // Header Row: Layer column headers | Ruler + Work Area + RAM green bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(AeTheme.BgRuler)
                ) {
                    // Left column header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .width(leftHeaderWidth)
                            .fillMaxHeight()
                            .background(AeTheme.BgTrackHeader)
                            .padding(horizontal = 8.dp)
                    ) {
                        Text("#", color = AeTheme.TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        AeGlyph(AeGlyphKind.EYE, AeTheme.TextMuted, 11.dp)
                        AeGlyph(AeGlyphKind.LOCK, AeTheme.TextMuted, 10.dp)
                        AeGlyph(AeGlyphKind.CUBE_3D, AeTheme.TextMuted, 10.dp)
                        Text("Layer Name", color = AeTheme.TextMuted, fontSize = 9.5.sp, modifier = Modifier.weight(1f))
                        Text("Source", color = AeTheme.TextDim, fontSize = 8.5.sp)
                    }

                    Box(Modifier.width(AeTheme.Hairline).fillMaxHeight().background(AeTheme.Border))

                    // Time Ruler + Work Area + Green RAM Cache bar
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                            .pointerInput(dur) {
                                detectTapGestures { offset ->
                                    val t = (offset.x / trackWidthPx) * dur
                                    vm.seek(t.toDouble())
                                }
                            }
                            .pointerInput(dur) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val t = (change.position.x / trackWidthPx).coerceIn(0f, 1f) * dur
                                    vm.seek(t.toDouble())
                                }
                            }
                    ) {
                        // Classic AE green RAM preview cache bar
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(AeTheme.RamGreen)
                        )

                        // Ruler tick marks, Work Area highlight & playhead
                        val waStartF = (comp.workAreaStartSec / dur).toFloat().coerceIn(0f, 1f)
                        val waEndF = (comp.workAreaEndSec / dur).toFloat().coerceIn(waStartF, 1f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            drawRect(
                                color = AeTheme.WorkAreaBg,
                                topLeft = Offset(waStartF * w, h * 0.56f),
                                size = androidx.compose.ui.geometry.Size(((waEndF - waStartF) * w).coerceAtLeast(2f), h * 0.30f)
                            )
                            drawLine(AeTheme.BlueTimecode, Offset(waStartF * w, h * 0.56f), Offset(waStartF * w, h * 0.86f), strokeWidth = 2.5f)
                            drawLine(AeTheme.BlueTimecode, Offset(waEndF * w, h * 0.56f), Offset(waEndF * w, h * 0.86f), strokeWidth = 2.5f)
                            val ticks = 8
                            for (i in 0..ticks) {
                                val x = (i.toFloat() / ticks) * w
                                drawLine(AeTheme.BorderStrong, Offset(x, h * 0.45f), Offset(x, h - 4f), strokeWidth = 1f)
                            }
                            val phX = ((state.playheadSec / dur).toFloat().coerceIn(0f, 1f)) * w
                            drawLine(AeTheme.BlueTimecode, Offset(phX, 0f), Offset(phX, h), strokeWidth = 2f)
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

                // Scrollable Layer Rows + Keyframe Tracks
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    comp.layers.forEachIndexed { idx, layer ->
                        val bg = if (idx % 2 == 0) AeTheme.BgTimelineLane else AeTheme.BgTimelineLaneAlt
                        val selected = layer.id == state.selectedLayerId
                        AeLayerRow(
                            index = idx + 1,
                            layer = layer,
                            selected = selected,
                            leftWidth = leftHeaderWidth,
                            rowBg = bg,
                            durationSec = dur,
                            playheadSec = state.playheadSec,
                            onSelect = { vm.selectLayer(layer.id) },
                            onToggleExpand = { vm.toggleLayerExpanded(layer.id) },
                            onToggleVisible = { vm.updateLayerSwitches(layer.id) { it.copy(visible = !it.visible) } },
                            onToggleLock = { vm.updateLayerSwitches(layer.id) { it.copy(locked = !it.locked) } },
                            onToggle3D = { vm.updateLayerSwitches(layer.id) { it.copy(is3D = !it.is3D) } }
                        )

                        if (layer.expanded) {
                            val propsToShow = if (state.animatedPropsOnly) {
                                layer.properties.keys.toList()
                            } else {
                                (layer.properties.keys + layer.baseValues.keys).distinct()
                            }
                            propsToShow.forEach { prop ->
                                val keys = layer.properties[prop].orEmpty()
                                val value = CompEngine.evalTrack(keys, layer.baseValues[prop] ?: prop.defaultValue, state.playheadSec)
                                AePropertyRow(
                                    layer = layer,
                                    prop = prop,
                                    value = value,
                                    keys = keys,
                                    selected = selected && state.selectedProp == prop,
                                    selectedKeyId = state.selectedKeyId,
                                    leftWidth = leftHeaderWidth,
                                    durationSec = dur,
                                    playheadSec = state.playheadSec,
                                    onSelectProp = { vm.selectProperty(layer.id, prop) },
                                    onToggleStopwatch = { vm.toggleStopwatch(layer.id, prop) },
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

                    if (comp.layers.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                            Text("No layers in composition", color = AeTheme.TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AeLayerRow(
    index: Int,
    layer: CompLayer,
    selected: Boolean,
    leftWidth: androidx.compose.ui.unit.Dp,
    rowBg: Color,
    durationSec: Double,
    playheadSec: Double,
    onSelect: () -> Unit,
    onToggleExpand: () -> Unit,
    onToggleVisible: () -> Unit,
    onToggleLock: () -> Unit,
    onToggle3D: () -> Unit
) {
    val labelColor = Color(layer.role.colorHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(if (selected) AeTheme.BlueSoft.copy(alpha = 0.25f) else rowBg)
            .clickable(onClick = onSelect)
    ) {
        // Left header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.width(leftWidth).fillMaxHeight().padding(horizontal = 6.dp)
        ) {
            Text("$index", color = AeTheme.TextDim, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(12.dp))
            Box(Modifier.clickable(onClick = onToggleVisible).padding(2.dp)) {
                AeGlyph(AeGlyphKind.EYE, if (layer.switches.visible) AeTheme.TextPrimary else AeTheme.TextDim, 11.dp)
            }
            Box(Modifier.clickable(onClick = onToggleLock).padding(2.dp)) {
                AeGlyph(if (layer.switches.locked) AeGlyphKind.LOCK else AeGlyphKind.UNLOCK, if (layer.switches.locked) AeTheme.Warning else AeTheme.TextDim, 10.dp)
            }
            Box(Modifier.clickable(onClick = onToggle3D).padding(2.dp)) {
                AeGlyph(AeGlyphKind.CUBE_3D, if (layer.switches.is3D) AeTheme.Violet else AeTheme.TextDim, 10.dp)
            }
            // AE square label swatch
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(1.5.dp)).background(labelColor))
            Box(Modifier.clickable(onClick = onToggleExpand).padding(2.dp)) {
                AeGlyph(if (layer.expanded) AeGlyphKind.CHEVRON_DOWN else AeGlyphKind.CHEVRON_RIGHT, AeTheme.TextSecondary, 10.dp)
            }
            Text(
                layer.name,
                color = if (selected) Color.White else AeTheme.TextPrimary,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Box(Modifier.width(AeTheme.Hairline).fillMaxHeight().background(AeTheme.BorderSubtle))

        // Right layer bar
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            val s = (layer.startSec / durationSec).toFloat().coerceIn(0f, 1f)
            val e = (layer.endSec / durationSec).toFloat().coerceIn(s + 0.02f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(e - s)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp, horizontal = 2.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(labelColor.copy(alpha = if (selected) 0.58f else 0.34f))
                    .border(0.75.dp, labelColor.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
            )
            // Playhead vertical line
            Canvas(Modifier.fillMaxSize()) {
                val phX = (playheadSec / durationSec).toFloat().coerceIn(0f, 1f) * size.width
                drawLine(AeTheme.BlueTimecode.copy(alpha = 0.5f), Offset(phX, 0f), Offset(phX, size.height), strokeWidth = 1.2f)
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderSubtle))
}

@Composable
private fun AePropertyRow(
    layer: CompLayer,
    prop: PropId,
    value: Double,
    keys: List<com.motionpro.model.PropertyKeyframe>,
    selected: Boolean,
    selectedKeyId: String?,
    leftWidth: androidx.compose.ui.unit.Dp,
    durationSec: Double,
    playheadSec: Double,
    onSelectProp: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onSelectKey: (String) -> Unit,
    onMoveKey: (String, Double) -> Unit
) {
    var laneWidthPx by remember { mutableFloatStateOf(320f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(23.dp)
            .background(if (selected) AeTheme.VioletSoft.copy(alpha = 0.45f) else AeTheme.BgPanelDeep)
            .clickable(onClick = onSelectProp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.width(leftWidth).fillMaxHeight().padding(start = 26.dp, end = 6.dp)
        ) {
            Box(Modifier.clickable(onClick = onToggleStopwatch).padding(2.dp)) {
                AeGlyph(AeGlyphKind.STOPWATCH, if (keys.isNotEmpty()) AeTheme.StopwatchActive else AeTheme.TextDim, 11.dp)
            }
            Text(
                prop.label,
                color = if (selected) AeTheme.TextPrimary else AeTheme.TextSecondary,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "%.1f%s".format(value, prop.unit),
                style = AeTheme.HotText
            )
        }

        Box(Modifier.width(AeTheme.Hairline).fillMaxHeight().background(AeTheme.BorderSubtle))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .onSizeChanged { laneWidthPx = it.width.toFloat().coerceAtLeast(1f) }
        ) {
            // Connecting subtle line between first & last keyframe
            Canvas(Modifier.fillMaxSize()) {
                if (keys.size >= 2) {
                    val x0 = (keys.first().timeSec / durationSec).toFloat().coerceIn(0f, 1f) * size.width
                    val x1 = (keys.last().timeSec / durationSec).toFloat().coerceIn(0f, 1f) * size.width
                    drawLine(AeTheme.Violet.copy(alpha = 0.25f), Offset(x0, size.height * 0.5f), Offset(x1, size.height * 0.5f), strokeWidth = 1.5f)
                }
                val phX = (playheadSec / durationSec).toFloat().coerceIn(0f, 1f) * size.width
                drawLine(AeTheme.BlueTimecode.copy(alpha = 0.45f), Offset(phX, 0f), Offset(phX, size.height), strokeWidth = 1.2f)
            }

            keys.forEach { kf ->
                val frac = (kf.timeSec / durationSec).toFloat().coerceIn(0f, 1f)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset {
                            IntOffset((frac * laneWidthPx - 10f).roundToInt(), 3)
                        }
                        .size(18.dp)
                        .clickable { onSelectKey(kf.id) }
                        .pointerInput(kf.id, durationSec, laneWidthPx) {
                            detectHorizontalDragGestures { change, dragPx ->
                                change.consume()
                                val deltaSec = (dragPx / laneWidthPx) * durationSec
                                onMoveKey(kf.id, kf.timeSec + deltaSec)
                            }
                        }
                ) {
                    AeKeyframeIcon(interp = kf.interp, selected = kf.id == selectedKeyId, size = 10.dp)
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(Color(0x14FFFFFF)))
}
