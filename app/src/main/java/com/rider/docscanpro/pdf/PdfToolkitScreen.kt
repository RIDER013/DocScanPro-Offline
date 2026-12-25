package com.rider.docscanpro.pdf

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun PdfToolkitScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pdfFiles = remember { mutableStateListOf<File>() }
    val imageFiles = remember { mutableStateListOf<File>() }
    var status by remember { mutableStateOf("Select PDFs or images to get started.") }
    var busy by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<((File) -> Unit)?>(null) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri: Uri? ->
        val action = pendingAction
        if (uri != null && action != null) {
            busy = true
            scope.launch {
                try {
                    val output = withContext(Dispatchers.IO) {
                        PdfToolkitEngine.initialize(context)
                        File(context.cacheDir, "pdf_export_${System.nanoTime()}.tmp").also(action)
                    }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            output.inputStream().use { input -> input.copyTo(stream) }
                        } ?: error("Unable to open destination")
                        output.delete()
                    }
                    status = "Export completed successfully."
                } catch (error: Exception) {
                    status = error.message ?: "PDF operation failed."
                } finally {
                    busy = false
                    pendingAction = null
                }
            }
        }
    }

    fun export(name: String, action: (File) -> Unit) {
        pendingAction = action
        saveLauncher.launch(name)
    }

    fun copyUris(uris: List<Uri>, target: MutableList<File>, prefix: String) {
        scope.launch {
            try {
                val copied = withContext(Dispatchers.IO) {
                    uris.mapIndexedNotNull { index, uri ->
                        val file = File(context.cacheDir, "${prefix}_${System.nanoTime()}_${index}")
                        val copiedOk = context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(file).use { output -> input.copyTo(output) }
                            true
                        } ?: false
                        if (copiedOk) file else null
                    }
                }
                target.addAll(copied)
                status = "${copied.size} file(s) added."
            } catch (error: Exception) {
                status = error.message ?: "Unable to import selected files."
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        copyUris(uris, pdfFiles, "pdf_input")
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        copyUris(uris, imageFiles, "image_input")
    }

    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Back") }
            Text("PDF Toolkit", style = MaterialTheme.typography.headlineSmall)
        }
        Text("Work with files locally on this device.", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, enabled = !busy) { Text("Add PDFs") }
            OutlinedButton(onClick = { imagePicker.launch(arrayOf("image/*")) }, enabled = !busy) { Text("Add images") }
        }
        Text("PDF files: ${pdfFiles.size}  •  Images: ${imageFiles.size}", style = MaterialTheme.typography.labelLarge)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(pdfFiles, key = { it.absolutePath }) { file ->
                Card(Modifier.fillMaxWidth()) { Text(file.name, Modifier.padding(10.dp)) }
            }
            items(imageFiles, key = { it.absolutePath }) { file ->
                Card(Modifier.fillMaxWidth()) { Text(file.name, Modifier.padding(10.dp)) }
            }
        }
        Text("Create & combine", style = MaterialTheme.typography.titleMedium)
        Button(
            onClick = {
                export("DocScanPro-images.pdf") { output ->
                    PdfToolkitEngine.createFromImages(imageFiles.toList(), output)
                }
            },
            enabled = imageFiles.isNotEmpty() && !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Create PDF from images") }
        Button(
            onClick = {
                export("DocScanPro-merged.pdf") { output ->
                    PdfToolkitEngine.merge(pdfFiles.toList(), output)
                }
            },
            enabled = pdfFiles.size >= 2 && !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Merge selected PDFs") }
        Text("Edit first selected PDF", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = {
                    val input = pdfFiles.first()
                    export("DocScanPro-rotated.pdf") { output -> PdfToolkitEngine.rotateAll(input, 90, output) }
                }, enabled = pdfFiles.isNotEmpty() && !busy
            ) { Text("Rotate 90°") }
            OutlinedButton(
                onClick = {
                    val input = pdfFiles.first()
                    export("DocScanPro-compressed.pdf") { output -> PdfToolkitEngine.compress(input, output) }
                }, enabled = pdfFiles.isNotEmpty() && !busy
            ) { Text("Compress") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = {
                    val input = pdfFiles.first()
                    export("DocScanPro-reordered.pdf") { output ->
                        val count = com.tom_roush.pdfbox.pdmodel.PDDocument.load(input).use { it.numberOfPages }
                        PdfToolkitEngine.reorder(input, (count - 1 downTo 0).toList(), output)
                    }
                }, enabled = pdfFiles.isNotEmpty() && !busy
            ) { Text("Reverse pages") }
            OutlinedButton(
                onClick = {
                    val input = pdfFiles.first()
                    export("DocScanPro-split.zip") { output -> PdfToolkitEngine.splitToZip(input, output) }
                }, enabled = pdfFiles.isNotEmpty() && !busy
            ) { Text("Split to ZIP") }
        }
        OutlinedButton(
            onClick = {
                val input = pdfFiles.first()
                export("DocScanPro-page-removed.pdf") { output ->
                    val count = com.tom_roush.pdfbox.pdmodel.PDDocument.load(input).use { it.numberOfPages }
                    PdfToolkitEngine.removePage(input, count - 1, output)
                }
            },
            enabled = pdfFiles.isNotEmpty() && !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Delete last page") }
        Spacer(Modifier.height(2.dp))
        Text(if (busy) "Processing…" else status, style = MaterialTheme.typography.bodySmall)
    }
}
