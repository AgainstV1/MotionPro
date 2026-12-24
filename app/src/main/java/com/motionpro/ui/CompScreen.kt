package com.motionpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.motionpro.gpu.CompPreviewView
import com.motionpro.model.EasePresets
import com.motionpro.model.ExportTarget
import com.motionpro.viewmodel.CompViewModel
import com.motionpro.viewmodel.MotionUiState
import kotlinx.coroutines.delay

/**
 * Calm, reference-matched After Effects Composition Studio:
 * - Left vertical tool rail (`V`, `H`, `Z`, `W`, `C`, `Y`, `F`)
 * - Wide (`>= 960dp`): [Project/FX] | [Composition Viewer] | [Inspector & Align Matrix] over [Timeline/Graph]
 * - Draggable vertical & horizontal splitters matching EditPro
 * - Direct on-canvas manipulation (move, corner scale, rotation knob, 3D orbit, motion path)
 */
@Composable
fun CompScreen(
    vm: CompViewModel,
    state: MotionUiState,
    onHome: () -> Unit,
    onImportJson: () -> Unit,
    onExportSaveJson: () -> Unit,
    onImportClipA: () -> Unit,
    onImportClipB: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    var activeTool by remember { mutableStateOf(AeTool.SELECT) }
    var workspace by remember { mutableStateOf(AeWorkspace.STANDARD) }
    var focusedPanel by remember { mutableStateOf(AePanel.VIEWER) }
    var compactTab by remember { mutableIntStateOf(0) }
    var textFocused by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showNewDialog by remember { mutableStateOf(false) }
    var topSplit by remember { mutableFloatStateOf(0.57f) }
    var leftSplit by remember { mutableFloatStateOf(0.22f) }
    var rightSplit by remember { mutableFloatStateOf(0.25f) }

    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    LaunchedEffect(state.isPlaying) {
        while (state.isPlaying) {
            withFrameNanos { nanos -> vm.advanceFrame(nanos) }
        }
    }
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) { delay(2000); vm.clearToast() }
    }

    fun applyWorkspace(ws: AeWorkspace) {
        workspace = ws
        when (ws) {
            AeWorkspace.STANDARD -> if (state.showGraphEditor) vm.toggleGraphEditor()
            AeWorkspace.EFFECTS -> compactTab = 1
            AeWorkspace.GRAPH -> { if (!state.showGraphEditor) vm.toggleGraphEditor(); compactTab = 0 }
            AeWorkspace.BRIDGE -> { compactTab = 2 }
        }
    }

    fun handleCommand(cmd: AeCommand) {
        when (cmd) {
            is AeCommand.SelectTool -> {
                activeTool = cmd.tool
                if (cmd.tool == AeTool.GRAPH) vm.toggleGraphEditor()
            }
            is AeCommand.SelectWorkspace -> applyWorkspace(cmd.workspace)
            AeCommand.TogglePlay -> vm.togglePlay()
            is AeCommand.StepFrames -> vm.stepFrames(cmd.frames)
            AeCommand.GoToStart -> vm.seek(0.0)
            AeCommand.GoToEnd -> vm.seek(state.comp.durationSec)
            AeCommand.PrevKeyframe -> vm.jumpKeyframe(-1)
            AeCommand.NextKeyframe -> vm.jumpKeyframe(1)
            AeCommand.AddKeyframeAtPlayhead -> vm.toggleKeyframeAtPlayhead()
            AeCommand.DeleteSelectedKeyframe -> vm.deleteSelectedKeyframe()
            AeCommand.SetWorkAreaStart -> vm.setWorkAreaStart()
            AeCommand.SetWorkAreaEnd -> vm.setWorkAreaEnd()
            AeCommand.ApplyEasyEase -> vm.applyEasePreset(EasePresets.EASY_EASE)
            AeCommand.ApplyEaseIn -> vm.applyEasePreset(EasePresets.EASE_IN)
            AeCommand.ApplyEaseOut -> vm.applyEasePreset(EasePresets.EASE_OUT)
            AeCommand.ToggleGraphEditor -> vm.toggleGraphEditor()
            AeCommand.ToggleAnimatedOnly -> vm.toggleAnimatedOnly()
            AeCommand.Undo -> vm.undo()
            AeCommand.Redo -> vm.redo()
            AeCommand.SaveComp -> vm.saveComp()
            AeCommand.SendToEditPro -> vm.sendToEditPro()
            AeCommand.DuplicateComp -> vm.duplicateCurrentComp()
            AeCommand.ToggleHelp -> showHelp = !showHelp
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AeTheme.BgWindow)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val cmd = mapAeShortcut(
                    key = keyEventToName(ev),
                    ctrl = ev.isCtrlPressed || ev.isMetaPressed,
                    shift = ev.isShiftPressed,
                    alt = ev.isAltPressed,
                    textFieldFocused = textFocused
                ) ?: return@onPreviewKeyEvent false
                handleCommand(cmd)
                true
            }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 960.dp
            val isMedium = maxWidth in 700.dp..<960.dp
            val isCompact = maxWidth < 700.dp
            val maxWpx = constraints.maxWidth.coerceAtLeast(1).toFloat()
            val maxHpx = constraints.maxHeight.coerceAtLeast(1).toFloat()

            Column(modifier = Modifier.fillMaxSize()) {
                AeTopBar(
                    compName = state.comp.name,
                    workspace = workspace,
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    compact = isCompact,
                    onHome = onHome,
                    onSelectWorkspace = ::applyWorkspace,
                    onUndo = vm::undo,
                    onRedo = vm::redo,
                    onSave = { vm.saveComp() },
                    onHelp = { showHelp = true },
                    onSendToEditPro = { vm.sendToEditPro() }
                )

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    // Left vertical AE tool rail on wide & medium
                    if (!isCompact) {
                        AeToolRail(activeTool = activeTool, onSelectTool = { t ->
                            activeTool = t
                            if (t == AeTool.GRAPH) vm.toggleGraphEditor()
                        })
                        Box(Modifier.width(AeTheme.Hairline).fillMaxHeight().background(AeTheme.BorderSubtle))
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(4.dp)) {
                        when {
                            isWide -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(modifier = Modifier.weight(topSplit.coerceIn(0.35f, 0.72f)).fillMaxWidth()) {
                                        AePanelFrame(
                                            focused = focusedPanel == AePanel.PROJECT,
                                            onFocus = { focusedPanel = AePanel.PROJECT },
                                            tabs = listOf("Project", "Presets"),
                                            selectedTab = 0,
                                            onSelectTab = {},
                                            modifier = Modifier.weight(leftSplit.coerceIn(0.16f, 0.34f)).fillMaxHeight()
                                        ) {
                                            AeProjectPresetsPanel(state, vm, { showNewDialog = true }, onImportJson, { showPasteDialog = true }) { textFocused = it }
                                        }

                                        VerticalSplitter { dx -> leftSplit = (leftSplit + dx / maxWpx).coerceIn(0.16f, 0.34f) }

                                        CompViewerPanel(
                                            state = state,
                                            vm = vm,
                                            activeTool = activeTool,
                                            focused = focusedPanel == AePanel.VIEWER,
                                            onFocus = { focusedPanel = AePanel.VIEWER },
                                            modifier = Modifier.weight((1f - leftSplit - rightSplit).coerceAtLeast(0.30f)).fillMaxHeight()
                                        )

                                        VerticalSplitter { dx -> rightSplit = (rightSplit - dx / maxWpx).coerceIn(0.18f, 0.34f) }

                                        AePanelFrame(
                                            focused = focusedPanel == AePanel.INSPECTOR,
                                            onFocus = { focusedPanel = AePanel.INSPECTOR },
                                            tabs = listOf("Align & FX"),
                                            selectedTab = 0,
                                            onSelectTab = {},
                                            modifier = Modifier.weight(rightSplit.coerceIn(0.18f, 0.34f)).fillMaxHeight()
                                        ) {
                                            AeInspectorPanel(state, vm, onImportClipA, onImportClipB, onExportSaveJson) { textFocused = it }
                                        }
                                    }

                                    HorizontalSplitter { dy -> topSplit = (topSplit + dy / maxHpx).coerceIn(0.35f, 0.72f) }

                                    AeTimelinePanel(
                                        state = state,
                                        vm = vm,
                                        focused = focusedPanel == AePanel.TIMELINE,
                                        onFocus = { focusedPanel = AePanel.TIMELINE },
                                        compact = false,
                                        modifier = Modifier.weight((1f - topSplit).coerceIn(0.28f, 0.65f)).fillMaxWidth()
                                    )
                                }
                            }

                            isMedium -> {
                                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.weight(0.56f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        CompViewerPanel(
                                            state = state,
                                            vm = vm,
                                            activeTool = activeTool,
                                            focused = focusedPanel == AePanel.VIEWER,
                                            onFocus = { focusedPanel = AePanel.VIEWER },
                                            modifier = Modifier.weight(0.60f).fillMaxHeight()
                                        )
                                        AePanelFrame(
                                            focused = focusedPanel == AePanel.INSPECTOR,
                                            onFocus = { focusedPanel = AePanel.INSPECTOR },
                                            tabs = listOf("Project", "Inspector"),
                                            selectedTab = compactTab.coerceIn(0, 1),
                                            onSelectTab = { compactTab = it },
                                            modifier = Modifier.weight(0.40f).fillMaxHeight()
                                        ) {
                                            if (compactTab == 0) AeProjectPresetsPanel(state, vm, { showNewDialog = true }, onImportJson, { showPasteDialog = true }) { textFocused = it }
                                            else AeInspectorPanel(state, vm, onImportClipA, onImportClipB, onExportSaveJson) { textFocused = it }
                                        }
                                    }
                                    AeTimelinePanel(
                                        state = state,
                                        vm = vm,
                                        focused = focusedPanel == AePanel.TIMELINE,
                                        onFocus = { focusedPanel = AePanel.TIMELINE },
                                        compact = false,
                                        modifier = Modifier.weight(0.44f).fillMaxWidth()
                                    )
                                }
                            }

                            else -> {
                                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    CompViewerPanel(
                                        state = state,
                                        vm = vm,
                                        activeTool = activeTool,
                                        focused = true,
                                        onFocus = {},
                                        modifier = Modifier.weight(0.42f).fillMaxWidth()
                                    )
                                    // Compact tool strip
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp)
                                    ) {
                                        AeTool.entries.forEach { t ->
                                            val sel = t == activeTool
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (sel) AeTheme.BlueSoft else AeTheme.BgPanelHeader)
                                                    .clickable {
                                                        activeTool = t
                                                        if (t == AeTool.GRAPH) vm.toggleGraphEditor()
                                                    }
                                            ) {
                                                AeToolGlyph(t, if (sel) AeTheme.BlueBright else AeTheme.TextSecondary, 14.dp)
                                            }
                                        }
                                    }
                                    if (compactTab == 0) {
                                        AeTimelinePanel(
                                            state = state,
                                            vm = vm,
                                            focused = true,
                                            onFocus = {},
                                            compact = true,
                                            modifier = Modifier.weight(0.50f).fillMaxWidth()
                                        )
                                    } else {
                                        AePanelFrame(
                                            focused = true,
                                            onFocus = {},
                                            tabs = listOf("Presets", "Inspector"),
                                            selectedTab = (compactTab - 1).coerceIn(0, 1),
                                            onSelectTab = { compactTab = it + 1 },
                                            modifier = Modifier.weight(0.50f).fillMaxWidth()
                                        ) {
                                            if (compactTab == 1) AeProjectPresetsPanel(state, vm, { showNewDialog = true }, onImportJson, { showPasteDialog = true }) { textFocused = it }
                                            else AeInspectorPanel(state, vm, onImportClipA, onImportClipB, onExportSaveJson) { textFocused = it }
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(5.dp)).background(AeTheme.BgPanelHeader)
                                    ) {
                                        listOf("Timeline", "Presets", "Inspector").forEachIndexed { idx, label ->
                                            AeSmallChip(label, active = compactTab == idx) { compactTab = idx }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        state.toastMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 46.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AeTheme.BgMenuFrosted)
                    .border(AeTheme.Hairline, AeTheme.SilverOutlineSubtle, RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(msg, color = AeTheme.TextPrimary, fontSize = 10.5.sp)
            }
        }
    }

    if (showPasteDialog) {
        PasteJsonDialog(
            onDismiss = { showPasteDialog = false },
            onImport = { if (vm.importJsonText(it)) showPasteDialog = false }
        )
    }
    if (showNewDialog) {
        NewCompDialog(
            onDismiss = { showNewDialog = false },
            onCreate = { name, target -> vm.createNewComp(name, target); showNewDialog = false }
        )
    }
    if (showHelp) ShortcutHelpDialog(onDismiss = { showHelp = false })
}

@Composable
private fun VerticalSplitter(onDrag: (Float) -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(6.dp)
            .fillMaxHeight()
            .pointerInput(Unit) { detectDragGestures { ch, d -> ch.consume(); onDrag(d.x) } }
    ) {
        Box(Modifier.width(1.dp).fillMaxHeight(0.25f).background(AeTheme.BorderStrong))
    }
}

@Composable
private fun HorizontalSplitter(onDrag: (Float) -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .pointerInput(Unit) { detectDragGestures { ch, d -> ch.consume(); onDrag(d.y) } }
    ) {
        Box(Modifier.width(42.dp).height(1.5.dp).clip(RoundedCornerShape(1.dp)).background(AeTheme.BorderStrong))
    }
}

@Composable
private fun CompViewerPanel(
    state: MotionUiState,
    vm: CompViewModel,
    activeTool: AeTool,
    focused: Boolean,
    onFocus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val comp = state.comp
    AePanelFrame(
        focused = focused,
        onFocus = onFocus,
        tabs = listOf("Composition ${comp.name}"),
        selectedTab = 0,
        onSelectTab = {},
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize().background(AeTheme.BgMonitorSurround)) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                CompPreviewView(
                    comp = comp,
                    playheadSec = state.playheadSec,
                    activeTool = activeTool,
                    swapAB = state.swapAB,
                    showSafeGuides = state.showSafeGuides,
                    showAxisGizmo = state.showAxisGizmo,
                    showMotionPath = state.showMotionPath,
                    customClipA = state.customClipA,
                    customClipB = state.customClipB,
                    onDragStart = vm::snapshotUndo,
                    onMoveDelta = vm::updatePositionFromPreview,
                    onScaleChange = vm::updateScaleFromPreview,
                    onRotationChange = vm::updateRotationFromPreview,
                    onOrbitDrag = vm::orbitCamera,
                    onPinchZoom = vm::zoomCamera,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Minimal AE viewer footer bar matching reference screenshot
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(AeTheme.BgPanelHeader)
                    .padding(horizontal = 10.dp)
            ) {
                ViewerMeta("${state.previewZoomPct}%", onClick = vm::cyclePreviewZoom)
                ViewerMeta(state.resolutionLabel, onClick = vm::cycleResolution)
                ViewerMeta(if (activeTool == AeTool.CAMERA_ORBIT) "3D Orbit" else "Active Camera") {}
                Spacer(Modifier.weight(1f))
                ViewerToggle("Path", state.showMotionPath, vm::toggleMotionPath)
                ViewerToggle("Safe", state.showSafeGuides, vm::toggleSafeGuides)
                ViewerToggle("Axis", state.showAxisGizmo, vm::toggleAxisGizmo)
                Box(Modifier.clickable(onClick = vm::toggleSwapAB).padding(horizontal = 4.dp)) {
                    AeGlyph(AeGlyphKind.SWAP, AeTheme.TextSecondary, 11.dp)
                }
                Box(Modifier.clickable(onClick = vm::resetActiveTransform).padding(horizontal = 3.dp)) {
                    AeGlyph(AeGlyphKind.RESET, AeTheme.TextSecondary, 11.dp)
                }
            }
        }
    }
}

@Composable
private fun ViewerMeta(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = AeTheme.TextSecondary,
        fontSize = 9.5.sp,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 2.dp)
    )
}

@Composable
private fun ViewerToggle(label: String, active: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (active) AeTheme.BlueTimecode else AeTheme.TextDim,
        fontSize = 9.5.sp,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 3.dp, vertical = 2.dp)
    )
}

@Composable
private fun PasteJsonDialog(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(AeTheme.BgPanel).border(1.dp, AeTheme.BorderStrong, RoundedCornerShape(8.dp)).padding(14.dp)
        ) {
            Text("Import JSON", color = AeTheme.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(4.dp)).background(AeTheme.BgInput).border(AeTheme.Hairline, AeTheme.Border, RoundedCornerShape(4.dp)).padding(8.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = TextStyle(color = AeTheme.TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace),
                    cursorBrush = SolidColor(AeTheme.BlueBright),
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                AeSmallChip("Cancel", active = false, onClick = onDismiss)
                Spacer(Modifier.width(8.dp))
                AeSmallChip("Import", active = true) { onImport(text) }
            }
        }
    }
}

@Composable
private fun NewCompDialog(onDismiss: () -> Unit, onCreate: (String, ExportTarget) -> Unit) {
    var name by remember { mutableStateOf("Untitled") }
    var target by remember { mutableStateOf(ExportTarget.EDITPRO_EFFECT_3D) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(AeTheme.BgPanel).border(1.dp, AeTheme.BorderStrong, RoundedCornerShape(8.dp)).padding(14.dp)
        ) {
            Text("New Composition", color = AeTheme.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AeTheme.BgInput).padding(8.dp)) {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(color = AeTheme.TextPrimary, fontSize = 12.sp),
                    cursorBrush = SolidColor(AeTheme.BlueBright),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ExportTarget.entries.forEach { t -> AeSmallChip(t.shortLabel, active = target == t) { target = t } }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                AeSmallChip("Cancel", active = false, onClick = onDismiss)
                Spacer(Modifier.width(8.dp))
                AeSmallChip("Create", active = true) { onCreate(name, target) }
            }
        }
    }
}

@Composable
private fun ShortcutHelpDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(AeTheme.BgPanel).border(1.dp, AeTheme.BorderStrong, RoundedCornerShape(8.dp)).padding(14.dp)
        ) {
            Text("Shortcuts", color = AeTheme.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            listOf(
                "V / W / C" to "Select / Rotate / 3D Orbit",
                "Space" to "Play / Pause",
                "A" to "Add / Remove keyframe",
                "J / K" to "Prev / Next keyframe",
                "F" to "Graph Editor",
                "F9" to "Easy Ease",
                "B / N" to "Work Area In / Out",
                "U" to "Animated properties",
                "Del" to "Delete keyframe",
                "Ctrl+E" to "Send to EditPro",
                "Ctrl+Z / Shift+Z" to "Undo / Redo"
            ).forEach { (k, d) ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(k, color = AeTheme.BlueTimecode, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(116.dp))
                    Text(d, color = AeTheme.TextSecondary, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.align(Alignment.End)) { AeSmallChip("Close", active = true, onClick = onDismiss) }
        }
    }
}

private fun keyEventToName(event: androidx.compose.ui.input.key.KeyEvent): String {
    return when (val k = event.key) {
        Key.Spacebar -> "space"
        Key.Delete -> "delete"
        Key.Backspace -> "backspace"
        Key.DirectionLeft -> "arrowleft"
        Key.DirectionRight -> "arrowright"
        Key.PageUp -> "pageup"
        Key.PageDown -> "pagedown"
        Key.MoveHome -> "home"
        Key.MoveEnd -> "end"
        Key.F9 -> "f9"
        Key.Z -> "z"
        Key.Y -> "y"
        Key.E -> "e"
        Key.D -> "d"
        Key.S -> "s"
        Key.Equals, Key.NumPadEquals -> "="
        Key.Minus, Key.NumPadSubtract -> "-"
        Key.Plus, Key.NumPadAdd -> "+"
        else -> {
            val cp = event.utf16CodePoint
            if (cp in 32..126) cp.toChar().toString()
            else k.toString().substringAfterLast("Key: ").trim().lowercase()
        }
    }
}
