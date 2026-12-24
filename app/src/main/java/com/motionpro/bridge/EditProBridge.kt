package com.motionpro.bridge

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.motionpro.model.CompEngine
import com.motionpro.model.Composition
import com.motionpro.model.ExportTarget
import java.io.File

/**
 * Seamless two-app bridge delivering validated MotionPro exports straight to EditPro
 * (`com.editpro` or `com.editpro.fast`) via Android `Intent` + `FileProvider`, with
 * automatic Share Sheet and Clipboard fallbacks.
 */
object EditProBridge {

    const val ACTION_IMPORT_ASSET = "com.editpro.action.IMPORT_ASSET"
    const val EXTRA_FORMAT = "editpro_format"
    const val EXTRA_ID = "editpro_id"
    const val EXTRA_NAME = "editpro_name"
    private val EDITPRO_PACKAGES = listOf("com.editpro.fast", "com.editpro")

    data class InstalledStatus(
        val installedPackage: String?,
        val supportsDirectImport: Boolean
    )

    sealed interface SendResult {
        data class SentDirectly(val pkg: String) : SendResult
        data object OpenedShareSheet : SendResult
        data class Invalid(val errors: List<String>) : SendResult
    }

    fun detectEditPro(context: Context): InstalledStatus {
        val pm = context.packageManager
        for (pkg in EDITPRO_PACKAGES) {
            val installed = runCatching {
                pm.getPackageInfo(pkg, 0)
            }.isSuccess
            if (installed) {
                val probe = Intent(ACTION_IMPORT_ASSET).apply {
                    setPackage(pkg)
                    type = "application/json"
                }
                val canDirect = pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
                return InstalledStatus(installedPackage = pkg, supportsDirectImport = canDirect)
            }
        }
        return InstalledStatus(installedPackage = null, supportsDirectImport = false)
    }

    private fun writeExportFile(context: Context, id: String, json: String): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "${CompEngine.slugifyId(id)}.json")
        file.writeText(json)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /** Sends [comp] directly into EditPro if installed with the bridge receiver, else opens Share Sheet. */
    fun sendToEditPro(
        context: Context,
        comp: Composition,
        target: ExportTarget = comp.target
    ): SendResult {
        val json = EditProExporter.export(comp, target)
        val check = EditProValidator.validate(json)
        if (!check.isValid) return SendResult.Invalid(check.errors)

        val uri = writeExportFile(context, check.id, json)
        val status = detectEditPro(context)

        if (status.installedPackage != null && status.supportsDirectImport) {
            val intent = Intent(ACTION_IMPORT_ASSET).apply {
                setPackage(status.installedPackage)
                setDataAndType(uri, "application/json")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(EXTRA_FORMAT, check.format)
                putExtra(EXTRA_ID, check.id)
                putExtra(EXTRA_NAME, comp.name)
            }
            val started = runCatching { context.startActivity(intent) }.isSuccess
            if (started) return SendResult.SentDirectly(status.installedPackage)
        }

        // Graceful fallback: Android Share Sheet (works with EditPro's Effects -> + Import)
        shareJsonFile(context, check.id, comp.name, uri)
        return SendResult.OpenedShareSheet
    }

    fun shareJsonFile(context: Context, id: String, name: String, uri: Uri) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "EditPro FX: $name ($id)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Send $name to EditPro").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun copyToClipboard(context: Context, label: String, json: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, json))
    }
}
