package com.motionpro.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AeInputTest {

    @Test
    fun mapsCoreAfterEffectsShortcuts() {
        assertEquals(AeCommand.TogglePlay, mapAeShortcut(" "))
        assertEquals(AeCommand.ToggleGraphEditor, mapAeShortcut("f"))
        assertEquals(AeCommand.ApplyEasyEase, mapAeShortcut("f9"))
        assertEquals(AeCommand.SelectTool(AeTool.CAMERA_ORBIT), mapAeShortcut("c"))
        assertEquals(AeCommand.SetWorkAreaStart, mapAeShortcut("b"))
        assertEquals(AeCommand.SetWorkAreaEnd, mapAeShortcut("n"))
        assertEquals(AeCommand.SelectTool(AeTool.ZOOM), mapAeShortcut("z"))
        assertEquals(AeCommand.AddKeyframeAtPlayhead, mapAeShortcut("a"))
        assertEquals(AeCommand.DeleteSelectedKeyframe, mapAeShortcut("delete"))
        assertEquals(AeCommand.SendToEditPro, mapAeShortcut("e", ctrl = true))
        assertEquals(AeCommand.Undo, mapAeShortcut("z", ctrl = true))
        assertEquals(AeCommand.Redo, mapAeShortcut("z", ctrl = true, shift = true))
    }

    @Test
    fun guardsTypingWhileTextFocused() {
        assertNull(mapAeShortcut(" ", textFieldFocused = true))
        assertNull(mapAeShortcut("f", textFieldFocused = true))
        assertEquals(AeCommand.SaveComp, mapAeShortcut("s", ctrl = true, textFieldFocused = true))
    }
}
