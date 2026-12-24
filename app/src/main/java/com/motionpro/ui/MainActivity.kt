package com.motionpro.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.motionpro.model.CompEngine
import com.motionpro.viewmodel.CompViewModel

class MainActivity : ComponentActivity() {

    private var pendingIncomingJson by mutableStateOf<String?>(null)
    private var pendingIncomingUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
        captureIncomingIntent(intent)

        setContent {
            val vm: CompViewModel = viewModel()
            val state by vm.ui.collectAsState()
            var inStudio by remember { mutableStateOf(false) }

            val importJsonPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    vm.importJsonUri(uri)
                    inStudio = true
                }
            }

            val saveJsonPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    runCatching {
                        contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                            it.write(state.exportJson)
                        }
                    }
                }
            }

            val pickClipA = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) vm.importPreviewImage(uri, slotB = false)
            }
            val pickClipB = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) vm.importPreviewImage(uri, slotB = true)
            }

            LaunchedEffect(pendingIncomingJson, pendingIncomingUri) {
                pendingIncomingJson?.let { raw ->
                    if (vm.importJsonText(raw)) inStudio = true
                    pendingIncomingJson = null
                }
                pendingIncomingUri?.let { uri ->
                    vm.importJsonUri(uri)
                    inStudio = true
                    pendingIncomingUri = null
                }
            }

            if (inStudio) {
                CompScreen(
                    vm = vm,
                    state = state,
                    onHome = {
                        vm.saveComp()
                        inStudio = false
                    },
                    onImportJson = { importJsonPicker.launch(arrayOf("application/json", "*/*")) },
                    onExportSaveJson = { saveJsonPicker.launch("${CompEngine.slugifyId(state.comp.id)}.json") },
                    onImportClipA = { pickClipA.launch(arrayOf("image/*")) },
                    onImportClipB = { pickClipB.launch(arrayOf("image/*")) }
                )
            } else {
                HomeScreen(
                    savedComps = state.savedComps,
                    editProReady = state.editProStatus.supportsDirectImport,
                    editProPackage = state.editProStatus.installedPackage,
                    onOpenComp = { comp ->
                        vm.openComp(comp)
                        inStudio = true
                    },
                    onCreateComp = { target ->
                        vm.createNewComp("Custom ${target.shortLabel}", target)
                        inStudio = true
                    },
                    onImportJson = { importJsonPicker.launch(arrayOf("application/json", "*/*")) },
                    onDeleteComp = { id -> vm.deleteSavedComp(id) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureIncomingIntent(intent)
    }

    private fun captureIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.let { pendingIncomingUri = it }
            Intent.ACTION_SEND -> {
                val extraStream = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (extraStream != null) pendingIncomingUri = extraStream
                else if (!text.isNullOrBlank()) pendingIncomingJson = text
            }
        }
    }

    private fun enableHighRefreshRate() {
        window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display
            else @Suppress("DEPRECATION") windowManager.defaultDisplay
            val mode = activeDisplay?.mode ?: return
            val best = activeDisplay.supportedModes
                .filter { it.physicalWidth == mode.physicalWidth && it.physicalHeight == mode.physicalHeight }
                .maxByOrNull { it.refreshRate } ?: return
            if (best.refreshRate > mode.refreshRate) {
                window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
            }
        }
    }
}
