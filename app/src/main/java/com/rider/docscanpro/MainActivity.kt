package com.rider.docscanpro

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rider.docscanpro.ads.AdMobConsentBanner
import com.rider.docscanpro.pdf.PdfToolkitScreen
import com.rider.docscanpro.scanner.capture.*
import com.rider.docscanpro.scanner.edge.LocalEdgeAnalyzer
import com.rider.docscanpro.scanner.filters.*
import com.rider.docscanpro.scanner.idcard.IdCardWorkflow
import com.rider.docscanpro.ocr.OcrScript
import com.rider.docscanpro.ocr.OnDeviceOcrEngine
import com.rider.docscanpro.translation.OfflineTranslationEngine
import com.rider.docscanpro.translation.TranslationLanguage
import com.rider.docscanpro.ui.theme.DocScanProTheme
import com.rider.docscanpro.ui.theme.Ink
import com.rider.docscanpro.ui.theme.SurfaceSoft
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DocScanProTheme { Surface(Modifier.fillMaxSize(), color = SurfaceSoft) { DocScanApp() } } }
    }
}

@Composable private fun DocScanApp() {
    var scanning by remember { mutableStateOf(false) }
    var pdfTools by remember { mutableStateOf(false) }
    when {
        scanning -> ScannerScreen { scanning = false }
        pdfTools -> PdfToolkitScreen { pdfTools = false }
        else -> HomeScreen(onScan = { scanning = true }, onPdfTools = { pdfTools = true })
    }
}

@Composable private fun HomeScreen(onScan: () -> Unit, onPdfTools: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Spacer(Modifier.height(12.dp)); Text("DocScanPro", style = MaterialTheme.typography.headlineLarge, color = Ink)
        Text("Your private document workspace", style = MaterialTheme.typography.bodyLarge)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.DocumentScanner, null, tint = androidx.compose.ui.graphics.Color.White)
                Text("Scan documents offline", color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.titleLarge)
                Text("Capture pages, correct perspective and apply local document filters.", color = androidx.compose.ui.graphics.Color.White)
                Button(onClick = onScan) { Text("Open scanner") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToolCard("OCR", "On-device OCR milestone", Icons.Default.Description, Modifier.weight(1f))
            ToolCard("PDF tools", "PDF export milestone", Icons.Default.PictureAsPdf, Modifier.weight(1f))
        }
        ToolCard("My documents", "Local document library", Icons.Default.FolderOpen, Modifier.fillMaxWidth())
        Button(onClick = onPdfTools, modifier = Modifier.fillMaxWidth()) { Text("Open PDF Toolkit") }
        AdMobConsentBanner()
        Spacer(Modifier.weight(1f)); Text("Offline-first • Documents stay on this device", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun ToolCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(20.dp)) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Icon(icon, null); Text(title, style = MaterialTheme.typography.titleMedium); Text(subtitle, style = MaterialTheme.typography.bodySmall) } }
}

@Composable private fun ScannerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var permission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permission = it }
    val session = remember { MultiPageScanSession() }
    val pages = remember { mutableStateListOf<ScanPage>() }
    val idWorkflow = remember { IdCardWorkflow() }
    val ocrEngine = remember { OnDeviceOcrEngine() }
    val translationEngine = remember { OfflineTranslationEngine() }
    var ocrScript by remember { mutableStateOf(OcrScript.LATIN) }
    var ocrText by remember { mutableStateOf("") }
    var translatedText by remember { mutableStateOf("") }
    DisposableEffect(ocrEngine, translationEngine) {
        onDispose { ocrEngine.close(); translationEngine.close() }
    }
    var idMode by remember { mutableStateOf(false) }
    var side by remember { mutableStateOf(IdCardSide.FRONT) }
    var status by remember { mutableStateOf("Ready to scan") }
    var latest by remember { mutableStateOf<Bitmap?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { OutlinedButton(onClick = onBack) { Text("Back") }; Text("Document scanner", style = MaterialTheme.typography.titleLarge) }
        if (!permission) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("Camera permission is needed."); Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("Allow camera") } } }
        } else {
            CameraPreview(Modifier.fillMaxWidth().weight(1f)) { bitmap ->
                val processed = BitmapDocumentProcessor().autoCrop(bitmap)
                val page = ScanPage(System.nanoTime(), processed.bitmap, isIdCardSide = if (idMode) side else null)
                session.add(page); pages.clear(); pages.addAll(session.pages); latest = processed.bitmap
                status = if (processed.detected) "Document detected • perspective crop applied" else "No clear boundary • original page kept"
                if (idMode) { idWorkflow.add(page, side); status = status + " • ID " + side.name.lowercase() + " saved"; side = if (side == IdCardSide.FRONT) IdCardSide.BACK else IdCardSide.FRONT }
                else status = status + " • Page " + pages.size + " added"
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { idMode = false; status = "Multi-page mode" }, modifier = Modifier.weight(1f)) { Text("Document") }
                OutlinedButton(onClick = { idMode = true; side = IdCardSide.FRONT; idWorkflow.reset(); status = "Capture ID front side" }, modifier = Modifier.weight(1f)) { Text("ID card") }
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall)
        latest?.let { bitmap ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DocumentFilter.values().forEach { filter -> OutlinedButton(onClick = {
                    val pixels = IntArray(bitmap.width * bitmap.height); bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height)
                    val result = DocumentFilters.apply(pixels,bitmap.width,bitmap.height,filter)
                    val edited = Bitmap.createBitmap(bitmap.width,bitmap.height,Bitmap.Config.ARGB_8888); edited.setPixels(result,0,bitmap.width,0,0,bitmap.width,bitmap.height)
                    latest = edited; val old = pages.lastOrNull(); if (old != null) { session.remove(old.id); session.add(old.copy(original=edited,filter=filter)); pages.clear(); pages.addAll(session.pages) }
                }) { Text(filter.name.replace("_"," "), style = MaterialTheme.typography.labelSmall) } }
            }
        }
        latest?.let { bitmap ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { ocrScript = OcrScript.LATIN }) { Text("Latin OCR") }
                OutlinedButton(onClick = { ocrScript = OcrScript.DEVANAGARI }) { Text("Hindi OCR") }
                Button(onClick = {
                    status = "Recognizing text offline…"
                    translatedText = ""
                    ocrEngine.recognize(bitmap, ocrScript,
                        onSuccess = { result -> ocrText = result; status = if (result.isBlank()) "No text found" else "Offline OCR complete" },
                        onFailure = { error -> status = "OCR failed: " + (error.message ?: "Unknown error") }
                    )
                }) { Text("Run OCR") }
            }
        }
        if (ocrText.isNotBlank()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Recognized text", style = MaterialTheme.typography.titleSmall)
                    Text(ocrText.take(1200), style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = {
                            status = "Preparing English → Hindi offline model…"
                            translationEngine.translate(ocrText, TranslationLanguage.ENGLISH, TranslationLanguage.HINDI,
                                onStatus = { status = it },
                                onSuccess = { translatedText = it; status = "English → Hindi translation complete" },
                                onFailure = { error -> status = error.message ?: "Translation failed" }
                            )
                        }, modifier = Modifier.weight(1f)) { Text("EN → HI") }
                        OutlinedButton(onClick = {
                            status = "Preparing Hindi → English offline model…"
                            translationEngine.translate(ocrText, TranslationLanguage.HINDI, TranslationLanguage.ENGLISH,
                                onStatus = { status = it },
                                onSuccess = { translatedText = it; status = "Hindi → English translation complete" },
                                onFailure = { error -> status = error.message ?: "Translation failed" }
                            )
                        }, modifier = Modifier.weight(1f)) { Text("HI → EN") }
                    }
                    if (translatedText.isNotBlank()) {
                        Divider()
                        Text("Translation", style = MaterialTheme.typography.titleSmall)
                        Text(translatedText.take(1200), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Text("Captured pages: " + pages.size, style = MaterialTheme.typography.titleSmall)
        LazyColumn(Modifier.height(92.dp)) { items(pages, key = { it.id }) { page ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("Page " + (pages.indexOfFirst { it.id == page.id } + 1) + " • " + page.filter.name); OutlinedButton(onClick = { session.remove(page.id); pages.clear(); pages.addAll(session.pages) }) { Text("Remove") } }
        } }
        Text("Review detected corners and crop before final export.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun CameraPreview(modifier: Modifier = Modifier, onCaptured: (Bitmap) -> Unit) {
    val context = LocalContext.current; val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember { LocalEdgeAnalyzer() }
    val captureRef = remember { AtomicReference<ImageCapture?>(null) }
    var ready by remember { mutableStateOf(false) }
    Box(modifier.background(androidx.compose.ui.graphics.Color.Black, RoundedCornerShape(24.dp))) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                PreviewView(viewContext).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    val previewView = this
                    val future = ProcessCameraProvider.getInstance(context)
                    future.addListener({
                        val provider = future.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                        val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                        val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                        analysis.setAnalyzer(executor) { image -> try { analyzer.estimateEdgeStrength(image) } finally { image.close() } }
                        try {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis, capture)
                            captureRef.set(capture)
                            ready = true
                        } catch (_: Exception) { ready = false; provider.unbindAll() }
                    }, ContextCompat.getMainExecutor(context))
                }
            }
        )
        Button(onClick = {
            val capture = captureRef.get() ?: return@Button
            val file = File(context.cacheDir, "scan_" + System.nanoTime() + ".jpg")
            capture.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(), ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) { BitmapFactory.decodeFile(file.absolutePath)?.let(onCaptured); file.delete() }
                override fun onError(exception: ImageCaptureException) { file.delete() }
            })
        }, enabled = ready, modifier = Modifier.align(Alignment.BottomCenter).padding(18.dp)) { Text("Capture page") }
    }
    DisposableEffect(Unit) { onDispose { executor.shutdown() } }
}