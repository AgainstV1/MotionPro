package com.motionpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motionpro.model.CompEngine
import com.motionpro.model.Composition
import com.motionpro.model.EasePresets
import com.motionpro.model.ExportTarget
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
    val borderColor = if (focused) AeTheme.BlueBright.copy(alpha = 0.72f) else AeTheme.BorderHairline
    Column(
        modifier = modifier
            .clip(shape)
            .background(AeTheme.BgPanel)
            .border(if (focused) 1.25.dp else AeTheme.Hairline, borderColor, shape)
            .clickable(onClick = onFocus)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(27.dp)
                .background(AeTheme.BgPanelHeader)
                .padding(horizontal = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
            ) {
                tabs.forEachIndexed { idx, title ->
                    val active = idx == selectedTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = AeTheme.RadiusControl, topEnd = AeTheme.RadiusControl))
                            .background(if (active) AeTheme.BgPanel else Color.Transparent)
                            .clickable { onFocus(); onSelectTab(idx) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(title, style = if (active) AeTheme.PanelTabActive else AeTheme.PanelTabInactive, maxLines = 1)
                            if (active && focused) {
                                Spacer(Modifier.height(1.dp))
                                Box(Modifier.width(20.dp).height(1.5.dp).clip(RoundedCornerShape(1.dp)).background(AeTheme.BlueBright))
                            }
                        }
                    }
                }
            }
            if (trailing != null) trailing()
        }
        Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderHairline))
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

@Composable
fun AeSmallChip(
    label: String,
    active: Boolean,
    accent: Color = AeTheme.BlueBright,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else AeTheme.BgControl)
            .border(0.75.dp, if (active) accent else AeTheme.BorderSubtle, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(label, color = if (active) Color.White else AeTheme.TextSecondary, fontSize = 9.5.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}

@Composable
fun AeTopToolbar(
    compName: String,
    activeTool: AeTool,
    workspace: AeWorkspace,
    canUndo: Boolean,
    canRedo: Boolean,
    editProReady: Boolean,
    compact: Boolean,
    onHome: () -> Unit,
    onSelectTool: (AeTool) -> Unit,
    onSelectWorkspace: (AeWorkspace) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onHelp: () -> Unit,
    onSendToEditPro: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(AeTheme.BgWindowChrome)
            .padding(horizontal = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.clickable(onClick = onHome)
        ) {
            MoLogoBadge(size = 22.dp)
            if (!compact) {
                Text("MotionPro", color = AeTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("·", color = AeTheme.TextDim, fontSize = 12.sp)
                Text(compName, color = AeTheme.Violet, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (!compact) {
            Box(Modifier.width(AeTheme.Hairline).height(18.dp).background(AeTheme.Border))
            // Classic AE horizontal tool strip
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                AeTool.entries.forEach { tool ->
                    val sel = tool == activeTool
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(25.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) AeTheme.Blue else Color.Transparent)
                            .clickable { onSelectTool(tool) }
                    ) {
                        AeToolGlyph(tool, if (sel) Color.White else AeTheme.TextSecondary, 13.dp)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            // Workspace pills
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AeWorkspace.entries.forEach { ws ->
                    val active = ws == workspace
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (active) AeTheme.VioletSoft else Color.Transparent)
                            .clickable { onSelectWorkspace(ws) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            ws.label,
                            color = if (active) AeTheme.VioletBright else AeTheme.TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        // Undo / Redo / Save / Help
        AeIconBtn(AeGlyphKind.UNDO, enabled = canUndo, onClick = onUndo)
        AeIconBtn(AeGlyphKind.REDO, enabled = canRedo, onClick = onRedo)
        if (!compact) {
            AeIconBtn(AeGlyphKind.SAVE, enabled = true, onClick = onSave)
            AeIconBtn(AeGlyphKind.HELP, enabled = true, onClick = onHelp)
        }

        // One-tap Send to EditPro pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(AeTheme.RadiusPill))
                .background(if (editProReady) AeTheme.Blue else AeTheme.VioletDeep)
                .clickable(onClick = onSendToEditPro)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            AeGlyph(AeGlyphKind.SEND, Color.White, 11.dp)
            Text(
                if (compact) "EditPro" else "Send to EditPro",
                color = Color.White,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
    Box(Modifier.fillMaxWidth().height(AeTheme.Hairline).background(AeTheme.BorderHairline))
}

@Composable
private fun AeIconBtn(kind: AeGlyphKind, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        AeGlyph(kind, if (enabled) AeTheme.TextSecondary else AeTheme.TextDim, 13.dp)
    }
}

@Composable
fun AePresetsPanel(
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
        val catOk = category == "All" || (category == "Custom" && c.isCustom) || c.category == category
        val searchOk = search.isBlank() || c.name.contains(search, true) || c.category.contains(search, true)
        catOk && searchOk
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Search box
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(AeTheme.RadiusControl))
                .background(AeTheme.BgInput)
                .border(AeTheme.Hairline, AeTheme.Border, RoundedCornerShape(AeTheme.RadiusControl))
                .padding(horizontal = 7.dp)
        ) {
            AeGlyph(AeGlyphKind.SEARCH, AeTheme.TextMuted, 10.dp)
            Spacer(Modifier.width(5.dp))
            Box(Modifier.weight(1f)) {
                if (search.isEmpty()) Text("Search Effects & Presets…", color = AeTheme.TextDim, fontSize = 10.sp)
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

        // Quick Create / Import JSON action row (makes clear user & agents can create new FX!)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            AeActionMini("+ New", AeTheme.Violet, Modifier.weight(1f), onNewComp)
            AeActionMini("Import JSON", AeTheme.BlueBright, Modifier.weight(1f), onImportJson)
            AeActionMini("Paste JSON", AeTheme.TextSecondary, Modifier.weight(1f), onPasteJson)
        }

        // Category pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            categories.forEach { cat ->
                AeSmallChip(cat, active = category == cat, accent = AeTheme.Violet) { category = cat }
            }
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            filtered.forEach { item ->
                val active = item.id == state.comp.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (active) AeTheme.VioletSoft else AeTheme.BgPanelElevated)
                        .border(0.75.dp, if (active) AeTheme.Violet else Color.Transparent, RoundedCornerShape(4.dp))
                        .clickable { vm.openComp(item) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Box(
                        Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(
                            when (item.target) {
                                ExportTarget.EDITPRO_EFFECT_3D -> AeTheme.Violet
                                ExportTarget.EDITPRO_TRANSITION_2D -> AeTheme.BlueTimecode
                                ExportTarget.EDITPRO_PRESET -> AeTheme.RamGreen
                                ExportTarget.EDITPRO_LOOK -> AeTheme.Warning
                            }
                        )
                    )
                    Column(Modifier.weight(1f)) {
                        Text(item.name, color = AeTheme.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${item.target.shortLabel} · %.2fs".format(item.durationSec), color = AeTheme.TextMuted, fontSize = 8.5.sp)
                    }
                    if (item.isCustom) {
                        Box(Modifier.clickable { vm.deleteSavedComp(item.id) }.padding(3.dp)) {
                            AeGlyph(AeGlyphKind.TRASH, AeTheme.TextMuted, 11.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AeActionMini(label: String, tint: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(AeTheme.BgControl)
            .border(0.75.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Text(label, color = tint, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun AePropertiesPanel(
    state: MotionUiState,
    vm: CompViewModel,
    onImportClipA: () -> Unit,
    onImportClipB: () -> Unit,
    onTextFocusChanged: (Boolean) -> Unit
) {
    val comp = state.comp
    val activeLayer = comp.layers.firstOrNull { it.id == state.selectedLayerId } ?: comp.layers.firstOrNull()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Comp Name
        SectionHeader("COMPOSITION")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AeTheme.BgInput).border(AeTheme.Hairline, AeTheme.Border, RoundedCornerShape(4.dp)).padding(horizontal = 7.dp, vertical = 5.dp)
        ) {
            BasicTextField(
                value = comp.name,
                onValueChange = vm::renameComp,
                singleLine = true,
                textStyle = TextStyle(color = AeTheme.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(AeTheme.BlueBright),
                modifier = Modifier.fillMaxWidth().onFocusChanged { onTextFocusChanged(it.isFocused) }
            )
        }

        AeSliderRow("Duration", comp.durationSec, 0.15, 5.0, "s") { vm.setDuration(it) }

        // Target Format selector
        SectionHeader("EXPORT MODE")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            ExportTarget.entries.forEach { t ->
                AeSmallChip(t.shortLabel, active = comp.target == t, accent = AeTheme.Violet) { vm.setTarget(t) }
            }
        }

        when (comp.target) {
            ExportTarget.EDITPRO_EFFECT_3D -> {
                SectionHeader("3D PRIMITIVE")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    Primitive.entries.forEach { p ->
                        AeSmallChip(p.label, active = comp.primitive == p) { vm.setPrimitive(p) }
                    }
                }
                AeSliderRow("Start Yaw", comp.cameraStart.yawDeg, -180.0, 180.0, "°") {
                    vm.orbitCamera(it - comp.cameraStart.yawDeg, 0.0)
                }
                if (comp.primitive == Primitive.PAGE) {
                    AeSliderRow("Page Curl", comp.params["curl"] ?: 0.45, 0.05, 1.0, "") { vm.setParam("curl", it) }
                }
                if (comp.primitive == Primitive.SHARDS) {
                    AeSliderRow("Shard Count", comp.params["count"] ?: 16.0, 4.0, 48.0, "") { vm.setParam("count", it) }
                    AeSliderRow("Spread", comp.params["spread"] ?: 0.65, 0.1, 2.0, "") { vm.setParam("spread", it) }
                }
                if (comp.primitive == Primitive.FOLD) {
                    AeSliderRow("Fold Angle", comp.params["angle"] ?: 100.0, 20.0, 180.0, "°") { vm.setParam("angle", it) }
                }
            }
            ExportTarget.EDITPRO_TRANSITION_2D -> {
                SectionHeader("2D MOTION KIND")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    Transition2DKind.entries.forEach { k ->
                        AeSmallChip(k.label, active = comp.transition2D == k) { vm.setTransition2D(k) }
                    }
                }
            }
            ExportTarget.EDITPRO_PRESET -> {
                SectionHeader("CLIP ANCHOR")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PresetAnchor.entries.forEach { a ->
                        AeSmallChip(a.label, active = comp.presetAnchor == a) { vm.setPresetAnchor(a) }
                    }
                }
            }
            ExportTarget.EDITPRO_LOOK -> Unit
        }

        // Popular Motion FX Shaders (live OpenGL ES!)
        SectionHeader("MOTION FX SHADERS")
        if (activeLayer != null) {
            val fxProps = listOf(PropId.WHIP_BLUR, PropId.ZOOM_BLUR, PropId.RGB_SPLIT, PropId.GLITCH, PropId.FLASH_BLOOM)
            fxProps.forEach { prop ->
                val cur = CompEngine.evalProp(comp, prop, state.playheadSec)
                AeSliderRow(prop.label, cur, prop.min, prop.max, "") { v ->
                    vm.setPropertyAtPlayhead(activeLayer.id, prop, v, addKey = false)
                    vm.setParam(CompEngine.fxParamKey(prop), v)
                }
            }
        }

        // Color Grade Controls
        SectionHeader("COLOR GRADE")
        if (activeLayer != null) {
            listOf(PropId.BRIGHTNESS, PropId.CONTRAST, PropId.SATURATION, PropId.TEMPERATURE, PropId.VIGNETTE).forEach { prop ->
                val cur = CompEngine.evalProp(comp, prop, state.playheadSec)
                AeSliderRow(prop.label, cur, prop.min, prop.max, prop.unit) { v ->
                    vm.setPropertyAtPlayhead(activeLayer.id, prop, v, addKey = false)
                }
            }
        }

        // Easing Quick Picks
        SectionHeader("EASING CURVE")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            EasePresets.ALL.forEach { preset ->
                AeSmallChip(preset.label, active = comp.globalCurve == preset.curve, accent = AeTheme.Violet) {
                    vm.applyEasePreset(preset)
                }
            }
        }

        // Custom Preview Source Photos
        SectionHeader("PREVIEW FOOTAGE")
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            AeActionMini("Load Clip A", AeTheme.BlueTimecode, Modifier.weight(1f), onImportClipA)
            AeActionMini("Load Clip B", AeTheme.Violet, Modifier.weight(1f), onImportClipB)
        }
    }
}

@Composable
fun AeBridgePanel(
    state: MotionUiState,
    vm: CompViewModel,
    onExportSaveJson: () -> Unit,
    onImportJson: () -> Unit
) {
    val valid = state.validation.isValid
    val editPro = state.editProStatus

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionHeader("EDITPRO SEAMLESS BRIDGE")

        // Connection status card
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(AeTheme.BgPanelDeep)
                .border(0.75.dp, if (editPro.supportsDirectImport) AeTheme.ValidGreen.copy(0.6f) else AeTheme.Warning.copy(0.5f), RoundedCornerShape(6.dp))
                .padding(8.dp)
        ) {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(if (editPro.supportsDirectImport) AeTheme.ValidGreen else AeTheme.Warning))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        editPro.supportsDirectImport -> "Connected to ${editPro.installedPackage}"
                        editPro.installedPackage != null -> "${editPro.installedPackage} found (Share/Import fallback)"
                        else -> "EditPro not detected (Share / Save JSON ready)"
                    },
                    color = AeTheme.TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (valid) "Schema valid: ${state.validation.format}" else "${state.validation.errors.size} validation issue(s)",
                    color = if (valid) AeTheme.ValidGreen else AeTheme.Danger,
                    fontSize = 9.sp
                )
            }
        }

        // Primary Send CTA
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(AeTheme.RadiusPill))
                .background(if (valid) AeTheme.Blue else AeTheme.BgControl)
                .clickable(enabled = valid) { vm.sendToEditPro() }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AeGlyph(AeGlyphKind.SEND, Color.White, 12.dp)
                Text("Send to EditPro", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Fallback & Agent Helpers
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            AeActionMini("Send as Preset", AeTheme.RamGreen, Modifier.weight(1f)) { vm.sendToEditPro(ExportTarget.EDITPRO_PRESET) }
            AeActionMini("Save .json", AeTheme.BlueTimecode, Modifier.weight(1f), onExportSaveJson)
            AeActionMini("Copy JSON", AeTheme.Violet, Modifier.weight(1f)) { vm.copyExportJson() }
        }

        // Validation errors if any
        if (!valid) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(Color(0x33EF4444)).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                state.validation.errors.forEach { err ->
                    Text("• $err", color = Color(0xFFFCA5A5), fontSize = 9.5.sp)
                }
            }
        }

        // Live JSON Preview
        SectionHeader("GENERATED EDITPRO JSON")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF0E0E14))
                .border(AeTheme.Hairline, AeTheme.Border, RoundedCornerShape(5.dp))
                .padding(8.dp)
        ) {
            Text(
                state.exportJson,
                color = Color(0xFF93C5FD),
                fontSize = 8.8.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 12.sp
            )
        }

        // Clear notice for user + AI agents
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(AeTheme.VioletSoft.copy(alpha = 0.25f))
                .border(0.75.dp, AeTheme.Violet.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("CUSTOM FX · YOU OR ANY AI AGENT", color = AeTheme.VioletBright, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            Text(
                "Ask any AI agent to generate a MotionPro or EditPro JSON following AGENTS.md, then tap Import JSON to edit it visually in the Timeline & Graph Editor and send it to EditPro.",
                color = AeTheme.TextSecondary,
                fontSize = 9.2.sp,
                lineHeight = 13.sp
            )
            AeActionMini("+ Import Custom JSON", AeTheme.VioletBright, Modifier.fillMaxWidth(), onImportJson)
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        color = AeTheme.TextMuted,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.7.sp
    )
}

@Composable
private fun AeSliderRow(
    label: String,
    value: Double,
    min: Double,
    max: Double,
    unit: String,
    onChange: (Double) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = AeTheme.TextSecondary, fontSize = 10.sp, modifier = Modifier.weight(1f))
            Text("%.2f%s".format(value, unit), style = AeTheme.HotText)
        }
        Slider(
            value = value.toFloat().coerceIn(min.toFloat(), max.toFloat()),
            onValueChange = { onChange(it.toDouble()) },
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = AeTheme.BlueBright,
                activeTrackColor = AeTheme.Violet,
                inactiveTrackColor = AeTheme.BgControl
            ),
            modifier = Modifier.height(20.dp)
        )
    }
}
