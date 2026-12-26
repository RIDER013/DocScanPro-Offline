package com.rider.smartphoneaudit.feature.screens

import com.rider.smartphoneaudit.R

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rider.smartphoneaudit.core.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LocalBackupControls(database: AuditDatabase, context: Context) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(BackupRestoreMode.MERGE) }
    var pendingReplaceUri by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(context.getString(R.string.backup_status_initial)) }

    fun restore(uri: Uri, restoreMode: BackupRestoreMode) {
        scope.launch {
            busy = true
            try {
                val json = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= 20_000_000) { "Backup file is larger than the 20 MB safety limit." }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    } ?: error("Could not open the selected backup file.")
                    String(bytes, Charsets.UTF_8)
                }
                val result = LocalBackupManager.restoreJson(database, json, restoreMode)
                status = context.getString(R.string.restore_complete, context.getString(if (restoreMode == BackupRestoreMode.MERGE) R.string.merge else R.string.replace), result.customers, result.devices, result.sessions, result.tests, result.repairs, result.notes)
            } catch (error: Exception) {
                status = context.getString(R.string.restore_rejected, error.localizedMessage ?: context.getString(R.string.invalid_backup_file))
            } finally { busy = false }
        }
    }

    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val json = LocalBackupManager.exportJson(database)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "w")?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: error("Could not write to the selected backup location.")
                }
                status = context.getString(R.string.backup_exported)
            } catch (error: Exception) {
                status = context.getString(R.string.backup_export_failed, error.localizedMessage ?: context.getString(R.string.storage_error))
            } finally { busy = false }
        }
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (mode == BackupRestoreMode.REPLACE) pendingReplaceUri = uri
            else restore(uri, mode)
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(auditText("Local backup & restore"), style = MaterialTheme.typography.titleLarge)
            Text(auditText("Export uses Android's file picker. No cloud account or storage permission is required. Backup files include customer contact details; store them securely."))
            Button(enabled = !busy, onClick = { createBackup.launch("smartphone-audit-backup.json") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "Working…" else "Export local backup")
            }
            Text(auditText("Restore behaviour"), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                RadioButton(selected = mode == BackupRestoreMode.MERGE, onClick = { mode = BackupRestoreMode.MERGE }, enabled = !busy)
                Column(Modifier.weight(1f)) {
                    Text(auditText("Merge"))
                    Text(auditText("Add backup records alongside current data; IDs and links are remapped."), style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                RadioButton(selected = mode == BackupRestoreMode.REPLACE, onClick = { mode = BackupRestoreMode.REPLACE }, enabled = !busy)
                Column(Modifier.weight(1f)) {
                    Text(auditText("Replace"))
                    Text(auditText("Delete current local records and replace them with the selected backup."), style = MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedButton(enabled = !busy, onClick = { openBackup.launch(arrayOf("application/json", "text/*")) }, modifier = Modifier.fillMaxWidth()) {
                Text(auditText("Choose backup to restore"))
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (pendingReplaceUri != null) {
        AlertDialog(
            onDismissRequest = { pendingReplaceUri = null },
            title = { Text(auditText("Replace all local records?")) },
            text = { Text(auditText("This removes the current customers, devices, inspections, results, repair jobs and notes before importing the selected validated backup. Export a backup first if you need to keep the current data.")) },
            confirmButton = {
                TextButton(onClick = {
                    val uri = pendingReplaceUri
                    pendingReplaceUri = null
                    if (uri != null) restore(uri, BackupRestoreMode.REPLACE)
                }) { Text(auditText("Replace records")) }
            },
            dismissButton = { TextButton(onClick = { pendingReplaceUri = null }) { Text(auditText("Cancel")) } }
        )
    }
}
