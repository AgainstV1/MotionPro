package com.motionpro.ui

/** After Effects left vertical tool rail. */
enum class AeTool(val hotkey: String, val label: String) {
    SELECT("V", "Selection"),
    HAND("H", "Hand"),
    ZOOM("Z", "Zoom"),
    ROTATE("W", "Rotation"),
    CAMERA_ORBIT("C", "Camera"),
    ANCHOR("Y", "Anchor"),
    GRAPH("F", "Graph")
}

enum class AeWorkspace(val label: String, val shortcut: String) {
    STANDARD("Edit", "Alt+1"),
    EFFECTS("FX", "Alt+2"),
    GRAPH("Graph", "Alt+3"),
    BRIDGE("Export", "Ctrl+E")
}

enum class AePanel {
    PROJECT,
    VIEWER,
    INSPECTOR,
    TIMELINE
}

sealed interface AeCommand {
    data class SelectTool(val tool: AeTool) : AeCommand
    data class SelectWorkspace(val workspace: AeWorkspace) : AeCommand
    data object TogglePlay : AeCommand
    data class StepFrames(val frames: Int) : AeCommand
    data object GoToStart : AeCommand
    data object GoToEnd : AeCommand
    data object PrevKeyframe : AeCommand
    data object NextKeyframe : AeCommand
    data object AddKeyframeAtPlayhead : AeCommand
    data object DeleteSelectedKeyframe : AeCommand
    data object SetWorkAreaStart : AeCommand
    data object SetWorkAreaEnd : AeCommand
    data object ApplyEasyEase : AeCommand
    data object ApplyEaseIn : AeCommand
    data object ApplyEaseOut : AeCommand
    data object ToggleGraphEditor : AeCommand
    data object ToggleAnimatedOnly : AeCommand
    data object Undo : AeCommand
    data object Redo : AeCommand
    data object SaveComp : AeCommand
    data object SendToEditPro : AeCommand
    data object DuplicateComp : AeCommand
    data object ToggleHelp : AeCommand
    data object ZoomIn : AeCommand
    data object ZoomOut : AeCommand
}

/** Pure-Kotlin After Effects shortcut mapper. */
fun mapAeShortcut(
    key: String,
    ctrl: Boolean = false,
    shift: Boolean = false,
    alt: Boolean = false,
    textFieldFocused: Boolean = false
): AeCommand? {
    val k = key.lowercase()
    if (ctrl && !alt && !shift && k == "s") return AeCommand.SaveComp
    if (textFieldFocused) return null

    if (ctrl && !alt) {
        return when {
            !shift && k == "z" -> AeCommand.Undo
            shift && k == "z" -> AeCommand.Redo
            !shift && k == "y" -> AeCommand.Redo
            !shift && k == "e" -> AeCommand.SendToEditPro
            !shift && k == "d" -> AeCommand.DuplicateComp
            shift && k == "f9" -> AeCommand.ApplyEaseOut
            else -> null
        }
    }

    if (alt && !ctrl) {
        return when (k) {
            "1" -> AeCommand.SelectWorkspace(AeWorkspace.STANDARD)
            "2" -> AeCommand.SelectWorkspace(AeWorkspace.EFFECTS)
            "3" -> AeCommand.SelectWorkspace(AeWorkspace.GRAPH)
            "4" -> AeCommand.SelectWorkspace(AeWorkspace.BRIDGE)
            else -> null
        }
    }

    return when {
        k == " " || k == "space" -> AeCommand.TogglePlay
        k == "v" -> AeCommand.SelectTool(AeTool.SELECT)
        k == "h" -> AeCommand.SelectTool(AeTool.HAND)
        k == "z" -> AeCommand.SelectTool(AeTool.ZOOM)
        k == "w" -> AeCommand.SelectTool(AeTool.ROTATE)
        k == "c" -> AeCommand.SelectTool(AeTool.CAMERA_ORBIT)
        k == "y" -> AeCommand.SelectTool(AeTool.ANCHOR)
        k == "f" -> AeCommand.ToggleGraphEditor
        k == "u" -> AeCommand.ToggleAnimatedOnly
        k == "j" -> AeCommand.PrevKeyframe
        k == "k" -> AeCommand.NextKeyframe
        k == "a" -> AeCommand.AddKeyframeAtPlayhead
        k == "delete" || k == "backspace" -> AeCommand.DeleteSelectedKeyframe
        k == "b" -> AeCommand.SetWorkAreaStart
        k == "n" -> AeCommand.SetWorkAreaEnd
        k == "home" -> AeCommand.GoToStart
        k == "end" -> AeCommand.GoToEnd
        k == "pageup" || k == "arrowleft" -> AeCommand.StepFrames(if (shift) -10 else -1)
        k == "pagedown" || k == "arrowright" -> AeCommand.StepFrames(if (shift) 10 else 1)
        k == "f9" && shift -> AeCommand.ApplyEaseIn
        k == "f9" -> AeCommand.ApplyEasyEase
        k == "?" || (shift && k == "/") -> AeCommand.ToggleHelp
        k == "=" || k == "+" -> AeCommand.ZoomIn
        k == "-" -> AeCommand.ZoomOut
        else -> null
    }
}
