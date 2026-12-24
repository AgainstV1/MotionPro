package com.motionpro.ui

/** After Effects top toolbar tools. */
enum class AeTool(val hotkey: String, val label: String, val hint: String) {
    SELECT("V", "Selection", "Select and drag keyframes or layers"),
    HAND("H", "Hand", "Pan timeline horizontally"),
    ROTATE("W", "Rotation", "Adjust rotation property"),
    CAMERA_ORBIT("C", "Unified Camera", "Drag directly on Composition Viewer to orbit 3D camera"),
    ANCHOR("Y", "Pan Behind", "Anchor point & pivot guide"),
    GRAPH("F", "Graph Editor", "Toggle interactive cubic-bezier curve editor")
}

/** After Effects workspace presets. */
enum class AeWorkspace(val label: String, val shortcut: String) {
    STANDARD("Standard", "Alt+1"),
    EFFECTS("Effects", "Alt+2"),
    GRAPH("Graph", "Alt+3"),
    BRIDGE("EditPro", "Ctrl+E")
}

enum class AePanel {
    PRESETS,
    VIEWER,
    PROPERTIES,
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

/**
 * Pure-Kotlin Adobe After Effects keyboard shortcut mapper (100% JVM unit-testable).
 * Blocks single-key hotkeys while a text input has focus so typing never triggers playback or edits.
 */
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
        k == "w" -> AeCommand.SelectTool(AeTool.ROTATE)
        k == "c" -> AeCommand.SelectTool(AeTool.CAMERA_ORBIT)
        k == "y" -> AeCommand.SelectTool(AeTool.ANCHOR)
        k == "f" -> AeCommand.ToggleGraphEditor
        k == "u" -> AeCommand.ToggleAnimatedOnly
        k == "j" -> AeCommand.PrevKeyframe
        k == "k" -> AeCommand.NextKeyframe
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
