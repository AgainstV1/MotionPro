package com.motionpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motionpro.model.CompEngine
import com.motionpro.model.EasePresets
import com.motionpro.model.ExportTarget
import com.motionpro.model.KeyframeInterp
import com.motionpro.model.PresetAnchor
import com.motionpro.model.Primitive
import com.motionpro.model.PropId
import com.motionpro.model.TemplateLibrary
import com.motionpro.model.Transition2DKind
import com.motionpro.viewmodel.CompViewModel
import com.motionpro.viewmodel.MotionUiState

@Composable
fun AePanelFrame(
    focused: Boolean,
    onFocus: () -> Unit,
    tabs: List<String>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(AeTheme.RadiusPanel)
    val borderColor = if (focused) AeTheme.BorderStrong else AeTheme.Border
    Column(
        modifier = modifier
            .clip(shape)
            .background(AeTheme.BgPanel)
            .border(AeTheme.Hairline, borderColor, shape)
            .clickable(onClick = onFocus)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(AeTheme.BgPanelHeader)
                .padding(horizontal = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
            ) {
                tabs.forEachIndexed { idx, title ->
                    val active = idx == selectedTab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onFocus(); onSelectTab(idx) }.padding(vertical = 3.dp)
                    ) {
                        Text(title, style = if (active) AeTheme.PanelTabActive else AeTheme.PanelTabInactive, maxLines = 1)
                        if (active && focused) {
                            Spacer(Modifier.height(2.dp))
                            Box(Modifier.width(18.dp).height(1.5.dp).background(AeTheme.Blue))
                        }
                    }
                }
            }
            if (trailing != null) trailing()
        }
        Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderSubtle))
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

/** Calm vertical left tool rail modeled directly after the reference AE screenshot. */
@Composable
fun AeToolRail(
    activeTool: AeTool,
    onSelectTool: (AeTool) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .width(36.dp)
            .fillMaxHeight()
            .background(AeTheme.BgWindowChrome)
            .padding(vertical = 8.dp)
    ) {
        AeTool.entries.forEach { tool ->
            val active = tool == activeTool
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (active) AeTheme.BlueSoft else Color.Transparent)
                    .clickable { onSelectTool(tool) }
            ) {
                AeToolGlyph(tool, if (active) AeTheme.BlueBright else AeTheme.TextSecondary, 15.dp)
            }
        }
    }
}

@Composable
fun AeTopBar(
    compName: String,
    workspace: AeWorkspace,
    canUndo: Boolean,
    canRedo: Boolean,
    compact: Boolean,
    onHome: () -> Unit,
    onSelectWorkspace: (AeWorkspace) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onHelp: () -> Unit,
    onSendToEditPro: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(AeTheme.BgWindowChrome)
            .padding(horizontal = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.clickable(onClick = onHome)
        ) {
            MoLogoBadge(size = 20.dp)
            if (!compact) {
                Text("MotionPro", color = AeTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("/", color = AeTheme.TextDim, fontSize = 11.sp)
                Text(compName, color = AeTheme.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.weight(1f))

        if (!compact) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                AeWorkspace.entries.forEach { ws ->
                    val active = ws == workspace
                    Text(
                        ws.label,
                        color = if (active) AeTheme.TextPrimary else AeTheme.TextMuted,
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (active) AeTheme.BgControl else Color.Transparent)
                            .clickable { onSelectWorkspace(ws) }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
            Box(Modifier.width(AeTheme.Hairline).height(16.dp).background(AeTheme.Border))
        }

        TopIcon(AeGlyphKind.UNDO, enabled = canUndo, onClick = onUndo)
        TopIcon(AeGlyphKind.REDO, enabled = canRedo, onClick = onRedo)
        if (!compact) {
            TopIcon(AeGlyphKind.SAVE, enabled = true, onClick = onSave)
            TopIcon(AeGlyphKind.HELP, enabled = true, onClick = onHelp)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(AeTheme.RadiusPill))
                .background(AeTheme.Blue)
                .clickable(onClick = onSendToEditPro)
                .padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
            AeGlyph(AeGlyphKind.SEND, Color.White, 10.dp)
            Text(if (compact) "Send" else "Send to EditPro", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderSubtle))
}

@Composable
private fun TopIcon(kind: AeGlyphKind, enabled: Boolean, onClick: () -> Unit) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).clickable(enabled = enabled, onClick = onClick)) {
        AeGlyph(kind, if (enabled) AeTheme.TextSecondary else AeTheme.TextDim, 13.dp)
    }
}

@Composable
fun AeSmallChip(label: String, active: Boolean, accent: Color = AeTheme.Blue, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) AeTheme.BlueSoft else AeTheme.BgControl)
            .border(0.75.dp, if (active) accent else Color.Transparent, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(label, color = if (active) AeTheme.TextPrimary else AeTheme.TextSecondary, fontSize = 9.5.sp, fontWeight = if (active) FontWeight.Medium else FontWeight.Normal, maxLines = 1)
    }
}

/** Left Project & Effects panel — calm list with matte grey silver-outlined cards and zero commentary. */
@Composable
fun AeProjectPresetsPanel(
    state: MotionUiState,
    vm: CompViewModel,
    onNewComp: () -> Unit,
    onImportJson: () -> Unit,
    onPasteJson: () -> Unit,
    onTextFocusChanged: (Boolean) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val categories = listOf("All", "Popular FX", "3D Transitions", "Keyframe Presets", "Color Looks", "Custom")
    val all = remember(state.savedComps) { state.savedComps + TemplateLibrary.STARTERS }
    val filtered = all.filter { c ->
        (category == "All" || (category == "Custom" && c.isCustom) || c.category == category) &&
            (search.isBlank() || c.name.contains(search, true))
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Active composition mini header (modeled directly on reference screenshot)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(AeTheme.CardGrey)
                    .border(1.dp, AeTheme.SilverOutlineSubtle, RoundedCornerShape(5.dp))
            ) {
                EffectWireframeGlyph(state.comp.target, AeTheme.SilverIcon, 22.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(state.comp.name, color = AeTheme.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${state.comp.width} × ${state.comp.height}", color = AeTheme.TextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                Text("${CompEngine.formatSmpte(state.comp.durationSec, state.comp.fps)}  ${state.comp.fps} fps", color = AeTheme.TextDim, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            }
        }

        // Clean search bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(27.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(AeTheme.BgInput)
                .padding(horizontal = 8.dp)
        ) {
            AeGlyph(AeGlyphKind.SEARCH, AeTheme.TextMuted, 11.dp)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.weight(1f)) {
                if (search.isEmpty()) Text("Search", color = AeTheme.TextDim, fontSize = 10.sp)
                BasicTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    textStyle = TextStyle(color = AeTheme.TextPrimary, fontSize = 10.sp),
                    cursorBrush = SolidColor(AeTheme.BlueBright),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { onTextFocusChanged(it.isFocused) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            NeutralButton("+ New", Modifier.weight(1f), onNewComp)
            NeutralButton("Import", Modifier.weight(1f), onImportJson)
            NeutralButton("Paste", Modifier.weight(1f), onPasteJson)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            categories.forEach { cat ->
                AeSmallChip(cat, active = category == cat) { category = cat }
            }
        }

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            filtered.forEach { item ->
                val active = item.id == state.comp.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (active) AeTheme.BgControl else AeTheme.CardGrey)
                        .border(1.dp, if (active) AeTheme.Blue else AeTheme.SilverOutlineSubtle, RoundedCornerShape(5.dp))
                        .clickable { vm.openComp(item) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    EffectWireframeGlyph(item.target, if (active) Color.White else AeTheme.SilverIcon, 18.dp)
                    Column(Modifier.weight(1f)) {
                        Text(item.name, color = AeTheme.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${item.target.shortLabel} · %.2fs".format(item.durationSec), color = AeTheme.TextMuted, fontSize = 8.5.sp)
                    }
                    if (item.isCustom) {
                        Box(Modifier.clickable { vm.deleteSavedComp(item.id) }.padding(2.dp)) {
                            AeGlyph(AeGlyphKind.TRASH, AeTheme.TextMuted, 11.dp)
                        }
                    }
                }
            }
        }
    }
}

/** Right Inspector Dock modeled on reference: clean Align & Transform matrix + collapsible AE drawers. */
@Composable
fun AeInspectorPanel(
    state: MotionUiState,
    vm: CompViewModel,
    onImportClipA: () -> Unit,
    onImportClipB: () -> Unit,
    onExportSaveJson: () -> Unit,
    onTextFocusChanged: (Boolean) -> Unit
) {
    val comp = state.comp
    val activeLayer = comp.layers.firstOrNull { it.id == state.selectedLayerId } ?: comp.layers.firstOrNull()
    val posX = CompEngine.evalProp(comp, PropId.POS_X, state.playheadSec)
    val posY = CompEngine.evalProp(comp, PropId.POS_Y, state.playheadSec)
    val scale = CompEngine.evalProp(comp, PropId.SCALE, state.playheadSec)
    val rot = CompEngine.evalProp(comp, PropId.ROTATION, state.playheadSec)

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Top Transform + 3×3 Align Matrix (directly inspired by reference screenshot!)
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HotValueCell("x", "%.1f%%".format(posX), Modifier.weight(1f)) { d ->
                            activeLayer?.let { vm.setPropertyAtPlayhead(it.id, PropId.POS_X, posX + d * 0.4, addKey = false) }
                        }
                        HotValueCell("y", "%.1f%%".format(posY), Modifier.weight(1f)) { d ->
                            activeLayer?.let { vm.setPropertyAtPlayhead(it.id, PropId.POS_Y, posY + d * 0.4, addKey = false) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HotValueCell("scale", "%.0f%%".format(scale), Modifier.weight(1f)) { d ->
                            activeLayer?.let { vm.setPropertyAtPlayhead(it.id, PropId.SCALE, scale + d * 0.6, addKey = false) }
                        }
                        HotValueCell("rot", "%.1f°".format(rot), Modifier.weight(1f)) { d ->
                            activeLayer?.let { vm.setPropertyAtPlayhead(it.id, PropId.ROTATION, rot + d * 0.6, addKey = false) }
                        }
                    }
                }
                // 3×3 Anchor Align Grid
                AnchorAlignGrid(onAlign = vm::alignLayerPosition)
            }

            // Quick Keyframe action strip
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                NeutralButton("+ Key ◆", Modifier.weight(1f)) { vm.toggleKeyframeAtPlayhead() }
                NeutralButton("◇ Lin", Modifier.weight(1f)) { vm.setKeyframeInterp(KeyframeInterp.LINEAR) }
                NeutralButton("⧗ Ease", Modifier.weight(1f)) { vm.setKeyframeInterp(KeyframeInterp.BEZIER) }
                NeutralButton("Reset", Modifier.weight(1f)) { vm.resetActiveTransform() }
            }
        }

        // Collapsible AE-style accordion drawers (clean, zero clutter!)
        AeAccordionDrawer("Composition", defaultOpen = true) {
            BasicTextField(
                value = comp.name,
                onValueChange = vm::renameComp,
                singleLine = true,
                textStyle = TextStyle(color = AeTheme.TextPrimary, fontSize = 11.sp),
                cursorBrush = SolidColor(AeTheme.BlueBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(AeTheme.BgInput)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .onFocusChanged { onTextFocusChanged(it.isFocused) }
            )
            AeSliderRow("Duration", comp.durationSec, 0.15, 5.0, "s") { vm.setDuration(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                ExportTarget.entries.forEach { t ->
                    AeSmallChip(t.shortLabel, active = comp.target == t) { vm.setTarget(t) }
                }
            }
            when (comp.target) {
                ExportTarget.EDITPRO_EFFECT_3D -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Primitive.entries.forEach { p -> AeSmallChip(p.label, active = comp.primitive == p) { vm.setPrimitive(p) } }
                    }
                    if (comp.primitive == Primitive.PAGE) AeSliderRow("Curl", comp.params["curl"] ?: 0.45, 0.05, 1.0, "") { vm.setParam("curl", it) }
                    if (comp.primitive == Primitive.SHARDS) {
                        AeSliderRow("Count", comp.params["count"] ?: 16.0, 4.0, 48.0, "") { vm.setParam("count", it) }
                        AeSliderRow("Spread", comp.params["spread"] ?: 0.65, 0.1, 2.0, "") { vm.setParam("spread", it) }
                    }
                    if (comp.primitive == Primitive.FOLD) AeSliderRow("Angle", comp.params["angle"] ?: 100.0, 20.0, 180.0, "°") { vm.setParam("angle", it) }
                }
                ExportTarget.EDITPRO_TRANSITION_2D -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Transition2DKind.entries.forEach { k -> AeSmallChip(k.label, active = comp.transition2D == k) { vm.setTransition2D(k) } }
                    }
                }
                ExportTarget.EDITPRO_PRESET -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        PresetAnchor.entries.forEach { a -> AeSmallChip(a.label, active = comp.presetAnchor == a) { vm.setPresetAnchor(a) } }
                    }
                }
                ExportTarget.EDITPRO_LOOK -> Unit
            }
        }

        AeAccordionDrawer("Motion FX", defaultOpen = false) {
            if (activeLayer != null) {
                listOf(PropId.WHIP_BLUR, PropId.ZOOM_BLUR, PropId.RGB_SPLIT, PropId.GLITCH, PropId.FLASH_BLOOM).forEach { prop ->
                    val cur = CompEngine.evalLayerProp(activeLayer, prop, state.playheadSec)
                    AeSliderRow(prop.label, cur, prop.min, prop.max, "") { v ->
                        vm.setPropertyAtPlayhead(activeLayer.id, prop, v, addKey = activeLayer.properties[prop].orEmpty().isNotEmpty())
                        vm.setParam(CompEngine.fxParamKey(prop), v)
                    }
                }
            }
        }

        AeAccordionDrawer("Color Grade", defaultOpen = false) {
            if (activeLayer != null) {
                listOf(PropId.BRIGHTNESS, PropId.CONTRAST, PropId.SATURATION, PropId.TEMPERATURE, PropId.VIGNETTE).forEach { prop ->
                    val cur = CompEngine.evalLayerProp(activeLayer, prop, state.playheadSec)
                    AeSliderRow(prop.label, cur, prop.min, prop.max, prop.unit) { v ->
                        vm.setPropertyAtPlayhead(activeLayer.id, prop, v, addKey = activeLayer.properties[prop].orEmpty().isNotEmpty())
                    }
                }
            }
        }

        AeAccordionDrawer("Easing", defaultOpen = false) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                EasePresets.ALL.forEach { preset ->
                    AeSmallChip(preset.label, active = comp.globalCurve == preset.curve) { vm.applyEasePreset(preset) }
                }
            }
        }

        AeAccordionDrawer("Media", defaultOpen = false) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                NeutralButton("Clip A", Modifier.weight(1f), onImportClipA)
                NeutralButton("Clip B", Modifier.weight(1f), onImportClipB)
            }
        }

        AeAccordionDrawer("EditPro Bridge", defaultOpen = false) {
            val valid = state.validation.isValid
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(if (valid) AeTheme.ValidGreen else AeTheme.Danger))
                Text(
                    if (valid) state.validation.format else state.validation.errors.firstOrNull().orEmpty(),
                    color = if (valid) AeTheme.TextSecondary else AeTheme.Danger,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                NeutralButton("Send", Modifier.weight(1f)) { vm.sendToEditPro() }
                NeutralButton("Preset", Modifier.weight(1f)) { vm.sendToEditPro(ExportTarget.EDITPRO_PRESET) }
                NeutralButton("Save", Modifier.weight(1f), onExportSaveJson)
                NeutralButton("Copy", Modifier.weight(1f)) { vm.copyExportJson() }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(AeTheme.BgInput)
                    .padding(7.dp)
            ) {
                Text(state.exportJson, color = AeTheme.SilverIcon, fontSize = 8.sp, fontFamily = FontFamily.Monospace, lineHeight = 11.sp, maxLines = 14)
            }
        }
    }
}

@Composable
private fun AeAccordionDrawer(title: String, defaultOpen: Boolean, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(defaultOpen) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderSubtle))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(if (open) AeTheme.BgPanelElevated else AeTheme.BgPanel)
                .clickable { open = !open }
                .padding(horizontal = 12.dp)
        ) {
            Text(title, color = if (open) AeTheme.TextPrimary else AeTheme.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            AeGlyph(AeGlyphKind.MENU, AeTheme.TextDim, 10.dp)
        }
        if (open) {
            Column(
                modifier = Modifier.fillMaxWidth().background(AeTheme.BgPanel).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun HotValueCell(label: String, value: String, modifier: Modifier = Modifier, onScrub: (Float) -> Unit) {
    Column(
        modifier = modifier
            .pointerInput(label) {
                detectHorizontalDragGestures { change, drag -> change.consume(); onScrub(drag) }
            }
    ) {
        Text(label, color = AeTheme.TextDim, fontSize = 8.5.sp)
        Text(value, style = AeTheme.HotText, fontSize = 11.sp)
    }
}

@Composable
private fun AnchorAlignGrid(onAlign: (Int, Int) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(AeTheme.BgInput)
            .border(AeTheme.Hairline, AeTheme.BorderStrong, RoundedCornerShape(4.dp))
            .padding(6.dp)
    ) {
        for (row in 0..2) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (col in 0..2) {
                    val isCenter = row == 1 && col == 1
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isCenter) AeTheme.Blue else AeTheme.BorderStrong)
                            .clickable { onAlign(col, row) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NeutralButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(AeTheme.CardGrey)
            .border(0.75.dp, AeTheme.SilverOutlineSubtle, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 6.dp)
    ) {
        Text(label, color = AeTheme.TextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun AeSliderRow(label: String, value: Double, min: Double, max: Double, unit: String, onChange: (Double) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = AeTheme.TextSecondary, fontSize = 9.5.sp, modifier = Modifier.weight(1f))
            Text("%.2f%s".format(value, unit), style = AeTheme.HotText)
        }
        Slider(
            value = value.toFloat().coerceIn(min.toFloat(), max.toFloat()),
            onValueChange = { onChange(it.toDouble()) },
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = AeTheme.SilverIcon,
                activeTrackColor = AeTheme.Blue,
                inactiveTrackColor = AeTheme.BgControl
            ),
            modifier = Modifier.height(18.dp)
        )
    }
}
