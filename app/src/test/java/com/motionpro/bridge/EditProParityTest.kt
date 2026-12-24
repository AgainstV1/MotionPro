package com.motionpro.bridge

import com.motionpro.model.CompSerializer
import com.motionpro.model.ExportTarget
import com.motionpro.model.TemplateLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditProParityTest {

    @Test
    fun allStarterTemplatesExportValidEditProJson() {
        for (comp in TemplateLibrary.STARTERS) {
            val json = EditProExporter.export(comp)
            val result = EditProValidator.validate(json)
            assertTrue("Template ${comp.id} failed validation: ${result.errors}", result.isValid)
        }
    }

    @Test
    fun everyTemplateAlsoExportsValidKeyframePreset() {
        for (comp in TemplateLibrary.STARTERS) {
            val json = EditProExporter.export(comp, ExportTarget.EDITPRO_PRESET)
            val result = EditProValidator.validate(json)
            assertTrue("Preset export of ${comp.id} failed: ${result.errors}", result.isValid)
        }
    }

    @Test
    fun importAnyJsonHandlesAllFourFormats() {
        val sampleComp = CompSerializer.toJson(TemplateLibrary.cubeSpin90())
        assertTrue(EditProExporter.importAnyJson(sampleComp) is EditProExporter.ImportResult.Ok)

        val samplePreset = EditProExporter.export(TemplateLibrary.popOvershoot(), ExportTarget.EDITPRO_PRESET)
        val rPreset = EditProExporter.importAnyJson(samplePreset)
        assertTrue(rPreset is EditProExporter.ImportResult.Ok)
        assertEquals("pop-overshoot", (rPreset as EditProExporter.ImportResult.Ok).composition.id)

        val sampleEffect = EditProExporter.export(TemplateLibrary.pageCurlPro(), ExportTarget.EDITPRO_EFFECT_3D)
        assertTrue(EditProExporter.importAnyJson(sampleEffect) is EditProExporter.ImportResult.Ok)

        val sampleTrans = EditProExporter.export(TemplateLibrary.whipPan(), ExportTarget.EDITPRO_TRANSITION_2D)
        assertTrue(EditProExporter.importAnyJson(sampleTrans) is EditProExporter.ImportResult.Ok)
    }

    @Test
    fun validatorRejectsBadJsonAndInvalidFields() {
        assertFalse(EditProValidator.validate("{not json").isValid)
        val bad = """{"format":"editpro-effect","version":1,"id":"Bad ID","name":"","kind":"transition"}"""
        val res = EditProValidator.validate(bad)
        assertFalse(res.isValid)
        assertTrue(res.errors.any { it.contains("id") })
        assertTrue(res.errors.any { it.contains("name") })
        assertTrue(res.errors.any { it.contains("primitive") })
    }
}
