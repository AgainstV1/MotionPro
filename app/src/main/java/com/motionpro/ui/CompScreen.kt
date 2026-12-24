package com.motionpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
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
import com.motionpro.model.CompEngine
import com.motionpro.model.EasePresets
import com.motionpro.model.ExportTarget
import com.motionpro.viewmodel.CompViewModel
import com.motionpro.viewmodel.MotionUiState
import kotlinx.coroutines.delay

/**
 * Full responsive **MotionPro** After Effects Composition Studio.
 * - Wide (`>= 960dp`): 4-pane AE layout (Presets | Comp Monitor | Properties/Bridge over Timeline/Graph)
 * - Medium (`700..959dp`): 3-pane split above Timeline/Graph
 * - Compact (`< 700dp`): Stacked Viewer + Tabbed Timeline/Graph/Presets/Properties/Bridge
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
    var activeTool by remember { mutableStateOf(AeTool.CAMERA_ORBIT) }
    var workspace by remember { mutableStateOf(AeWorkspace.STANDARD) }
    var focusedPanel by remember { mutableStateOf(AePanel.VIEWER) }
    var rightTab by remember { mutableIntStateOf(0) } // 0=Properties, 1=EditPro Bridge
    var compactTab by remember { mutableIntStateOf(0) } // 0=Timeline, 1=Presets, 2=Properties, 3=Bridge
    var textFocused by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showNewDialog by remember { mutableStateOf(false) }
    var topSplit by remember { mutableFloatStateOf(0.56f) }

    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    LaunchedEffect(state.isPlaying) {
        while (state.isPlaying) {
            withFrameNanos { nanos -> vm.advanceFrame(nanos) }
        }
    }
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2400)
            vm.clearToast()
        }
    }

    fun applyWorkspace(ws: AeWorkspace) {
        workspace = ws
        when (ws) {
            AeWorkspace.STANDARD -> { rightTab = 0; if (state.showGraphEditor) vm.toggleGraphEditor() }
            AeWorkspace.EFFECTS -> { rightTab = 0; compactTab = 1 }
            AeWorkspace.GRAPH -> { if (!state.showGraphEditor) vm.toggleGraphEditor(); compactTab = 0 }
            AeWorkspace.BRIDGE -> { rightTab = 1; compactTab = 3 }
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
            val maxHpx = constraints.maxHeight.coerceAtLeast(1).toFloat()

            Column(modifier = Modifier.fillMaxSize()) {
                AeTopToolbar(
                    compName = state.comp.name,
                    activeTool = activeTool,
                    workspace = workspace,
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    editProReady = state.editProStatus.supportsDirectImport,
                    compact = isCompact,
                    onHome = onHome,
                    onSelectTool = { t ->
                        activeTool = t
                        if (t == AeTool.GRAPH) vm.toggleGraphEditor()
                    },
                    onSelectWorkspace = ::applyWorkspace,
                    onUndo = vm::undo,
                    onRedo = vm::redo,
                    onSave = { vm.saveComp() },
                    onHelp = { showHelp = true },
                    onSendToEditPro = { vm.sendToEditPro() }
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(3.dp)) {
                    when {
                        isWide -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(modifier = Modifier.weight(topSplit.coerceIn(0.35f, 0.72f)).fillMaxWidth()) {
                                    AePanelFrame(
                                        focused = focusedPanel == AePanel.PRESETS,
                                        onFocus = { focusedPanel = AePanel.PRESETS },
                                        tabs = listOf("Effects & Presets", "Project"),
                                        selectedTab = 0,
                                        onSelectTab = {},
                                        modifier = Modifier.weight(0.23f).fillMaxHeight()
                                    ) {
                                        AePresetsPanel(state, vm, { showNewDialog = true }, onImportJson, { showPasteDialog = true }) { textFocused = it }
                                    }

                                    Spacer(Modifier.width(3.dp))

                                    CompViewerPanel(
                                        state = state,
                                        vm = vm,
                                        orbitEnabled = activeTool == AeTool.CAMERA_ORBIT,
                                        focused = focusedPanel == AePanel.VIEWER,
                                        onFocus = { focusedPanel = AePanel.VIEWER },
                                        modifier = Modifier.weight(0.51f).fillMaxHeight()
                                    )

                                    Spacer(Modifier.width(3.dp))

                                    AePanelFrame(
                                        focused = focusedPanel == AePanel.PROPERTIES,
                                        onFocus = { focusedPanel = AePanel.PROPERTIES },
                                        tabs = listOf("Properties", "EditPro Bridge"),
                                        selectedTab = rightTab,
                                        onSelectTab = { rightTab = it },
                                        modifier = Modifier.weight(0.26f).fillMaxHeight()
                                    ) {
                                        if (rightTab == 0) AePropertiesPanel(state, vm, onImportClipA, onImportClipB) { textFocused = it }
                                        else AeBridgePanel(state, vm, onExportSaveJson, onImportJson)
                                    }
                                }

                                // Draggable horizontal splitter
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, drag ->
                                                change.consume()
                                                topSplit = (topSplit + drag.y / maxHpx).coerceIn(0.35f, 0.72f)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(Modifier.width(44.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(AeTheme.BorderStrong))
                                }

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
                            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.weight(0.56f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    CompViewerPanel(
                                        state = state,
                                        vm = vm,
                                        orbitEnabled = activeTool == AeTool.CAMERA_ORBIT,
                                        focused = focusedPanel == AePanel.VIEWER,
                                        onFocus = { focusedPanel = AePanel.VIEWER },
                                        modifier = Modifier.weight(0.58f).fillMaxHeight()
                                    )
                                    AePanelFrame(
                                        focused = focusedPanel == AePanel.PROPERTIES,
                                        onFocus = { focusedPanel = AePanel.PROPERTIES },
                                        tabs = listOf("Presets", "Properties", "Bridge"),
                                        selectedTab = rightTab.coerceIn(0, 2),
                                        onSelectTab = { rightTab = it },
                                        modifier = Modifier.weight(0.42f).fillMaxHeight()
                                    ) {
                                        when (rightTab.coerceIn(0, 2)) {
                                            0 -> AePresetsPanel(state, vm, { showNewDialog = true }, onImportJson, { showPasteDialog = true }) { textFocused = it }
                                            1 -> AePropertiesPanel(state, vm, onImportClipA, onImportClipB) { textFocused = it }
                                            else -> AeBridgePanel(state, vm, onExportSaveJson, onImportJson)
                                        }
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
                            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                CompViewerPanel(
                                    state = state,
                                    vm = vm,
                                    orbitEnabled = activeTool == AeTool.CAMERA_ORBIT,
                                    focused = focusedPanel == AePanel.VIEWER,
                                    onFocus = { focusedPanel = AePanel.VIEWER },
                                    modifier = Modifier.weight(0.42f).fillMaxWidth()
                                )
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
                                        tabs = listOf("Presets", "Properties", "EditPro Bridge"),
                                        selectedTab = (compactTab - 1).coerceIn(0, 2),
                                        onSelectTab = { compactTab = it + 1 },
                                        modifier = Modifier.weight(0.50f).fillMaxWidth()
                                    ) {
                                        when (compactTab) {
                                            1 -> AePresetsPanel(state, vm, { showNewDialog = true }, onImportJson, { showPasteDialog = true }) { textFocused = it }
                                            2 -> AePropertiesPanel(state, vm, onImportClipA, onImportClipB) { textFocused = it }
                                            else -> AeBridgePanel(state, vm, onExportSaveJson, onImportJson)
                                        }
                                    }
                                }
                                // Compact bottom switcher
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(6.dp)).background(AeTheme.BgPanelHeader)
                                ) {
                                    listOf("Timeline", "Presets", "Props", "Bridge").forEachIndexed { idx, label ->
                                        AeSmallChip(label, active = compactTab == idx, accent = AeTheme.Violet) { compactTab = idx }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Toast pill
        state.toastMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 46.dp)
                    .clip(RoundedCornerShape(AeTheme.RadiusPill))
                    .background(AeTheme.BgMenuFrosted)
                    .border(1.dp, AeTheme.Violet.copy(alpha = 0.65f), RoundedCornerShape(AeTheme.RadiusPill))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    if (showPasteDialog) {
        PasteJsonDialog(
            onDismiss = { showPasteDialog = false },
            onImport = { text ->
                if (vm.importJsonText(text)) showPasteDialog = false
            }
        )
    }
    if (showNewDialog) {
        NewCompDialog(
            onDismiss = { showNewDialog = false },
            onCreate = { name, target ->
                vm.createNewComp(name, target)
                showNewDialog = false
            }
        )
    }
    if (showHelp) {
        ShortcutHelpDialog(onDismiss = { showHelp = false })
    }
}

@Composable
private fun CompViewerPanel(
    state: MotionUiState,
    vm: CompViewModel,
    orbitEnabled: Boolean,
    focused: Boolean,
    onFocus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val comp = state.comp
    AePanelFrame(
        focused = focused,
        onFocus = onFocus,
        tabs = listOf("Composition · ${comp.name}"),
        selectedTab = 0,
        onSelectTab = {},
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                AeSmallChip("Safe", active = state.showSafeGuides) { vm.toggleSafeGuides() }
                AeSmallChip("Axis", active = state.showAxisGizmo, accent = AeTheme.Violet) { vm.toggleAxisGizmo() }
                Box(Modifier.clip(RoundedCornerShape(4.dp)).background(AeTheme.BgControl).clickable { vm.toggleSwapAB() }.padding(horizontal = 6.dp, vertical = 3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        AeGlyph(AeGlyphKind.SWAP, AeTheme.TextSecondary, 10.dp)
                        Text("A/B", color = AeTheme.TextSecondary, fontSize = 9.sp)
                    }
                }
            }
        },
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize().background(AeTheme.BgMonitorSurround)) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(6.dp)) {
                CompPreviewView(
                    comp = comp,
                    playheadSec = state.playheadSec,
                    swapAB = state.swapAB,
                    showSafeGuides = state.showSafeGuides,
                    showAxisGizmo = state.showAxisGizmo,
                    orbitEnabled = orbitEnabled,
                    customClipA = state.customClipA,
                    customClipB = state.customClipB,
                    onOrbitDrag = vm::orbitCamera,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).border(0.75.dp, AeTheme.BorderSubtle, RoundedCornerShape(4.dp))
                )
            }

            // AE Viewer Transport Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(AeTheme.BgPanelHeader)
                    .padding(horizontal = 10.dp)
            ) {
                Text(CompEngine.formatSmpte(state.playheadSec, comp.fps), style = AeTheme.TimecodeLarge)
                Text(CompEngine.formatFrameNumber(state.playheadSec, comp.fps), color = AeTheme.TextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.weight(1f))
                ViewerBtn(AeGlyphKind.SKIP_START) { vm.seek(0.0) }
                ViewerBtn(AeGlyphKind.STEP_BACK) { vm.stepFrames(-1) }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(AeTheme.Blue)
                        .clickable { vm.togglePlay() }
                ) {
                    AeGlyph(if (state.isPlaying) AeGlyphKind.PAUSE else AeGlyphKind.PLAY, Color.White, 12.dp)
                }
                ViewerBtn(AeGlyphKind.STEP_FWD) { vm.stepFrames(1) }
                ViewerBtn(AeGlyphKind.SKIP_END) { vm.seek(comp.durationSec) }
                AeSmallChip("Loop", active = state.loopPlayback, accent = AeTheme.RamGreen) { vm.toggleLoop() }
            }
        }
    }
}

@Composable
private fun ViewerBtn(kind: AeGlyphKind, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(AeTheme.BgControl).clickable(onClick = onClick)
    ) {
        AeGlyph(kind, AeTheme.TextPrimary, 11.dp)
    }
}

@Composable
private fun PasteJsonDialog(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AeTheme.BgPanel).border(1.dp, AeTheme.BorderStrong, RoundedCornerShape(10.dp)).padding(16.dp)
        ) {
            Text("Paste MotionPro / EditPro JSON", color = AeTheme.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Paste JSON created by you or an AI agent (editpro-preset, editpro-effect, editpro-transition, or motionpro-comp).", color = AeTheme.TextMuted, fontSize = 10.sp)
            Box(
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0E0E14)).border(AeTheme.Hairline, AeTheme.Border, RoundedCornerShape(6.dp)).padding(8.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = TextStyle(color = Color(0xFF93C5FD), fontSize = 10.sp, fontFamily = FontFamily.Monospace),
                    cursorBrush = SolidColor(AeTheme.BlueBright),
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                AeSmallChip("Cancel", active = false, onClick = onDismiss)
                Spacer(Modifier.width(8.dp))
                AeSmallChip("Import & Edit", active = true, accent = AeTheme.BlueBright) { onImport(text) }
            }
        }
    }
}

@Composable
private fun NewCompDialog(onDismiss: () -> Unit, onCreate: (String, ExportTarget) -> Unit) {
    var name by remember { mutableStateOf("My Transition") }
    var target by remember { mutableStateOf(ExportTarget.EDITPRO_EFFECT_3D) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AeTheme.BgPanel).border(1.dp, AeTheme.BorderStrong, RoundedCornerShape(10.dp)).padding(16.dp)
        ) {
            Text("New Composition", color = AeTheme.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(AeTheme.BgInput).border(AeTheme.Hairline, AeTheme.Border, RoundedCornerShape(5.dp)).padding(8.dp)
            ) {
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
                ExportTarget.entries.forEach { t ->
                    AeSmallChip(t.shortLabel, active = target == t, accent = AeTheme.Violet) { target = t }
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                AeSmallChip("Cancel", active = false, onClick = onDismiss)
                Spacer(Modifier.width(8.dp))
                AeSmallChip("Create", active = true, accent = AeTheme.BlueBright) { onCreate(name, target) }
            }
        }
    }
}

@Composable
private fun ShortcutHelpDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AeTheme.BgPanel).border(1.dp, AeTheme.BorderStrong, RoundedCornerShape(10.dp)).padding(16.dp)
        ) {
            Text("After Effects Shortcuts", color = AeTheme.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            listOf(
                "Space" to "Play / Pause RAM preview",
                "F" to "Toggle Graph Editor",
                "F9" to "Easy Ease selected property",
                "C" to "3D Camera Orbit tool (drag viewer)",
                "J / K" to "Jump prev / next keyframe",
                "B / N" to "Set Work Area start / end",
                "U" to "Show animated properties only",
                "Ctrl+S" to "Save composition",
                "Ctrl+D" to "Duplicate composition",
                "Ctrl+E" to "Send to EditPro",
                "Ctrl+Z / Ctrl+Shift+Z" to "Undo / Redo"
            ).forEach { (k, d) ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(k, color = AeTheme.BlueTimecode, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(126.dp))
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
