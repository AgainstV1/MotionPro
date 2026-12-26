package com.motionpro.bridge

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FxExampleTest {
    @Test
    fun examplesImportAndExportValidJson() {
        val dir = listOf(File("examples"), File("../examples")).first { it.isDirectory }
        for (file in dir.listFiles().orEmpty()) {
            val result = EditProExporter.importAnyJson(file.readText())
            assertTrue("${file.name}: $result", result is EditProExporter.ImportResult.Ok)
            val out = EditProExporter.export((result as EditProExporter.ImportResult.Ok).composition)
            assertTrue("${file.name} export", EditProValidator.validate(out).isValid)
        }
    }
}
