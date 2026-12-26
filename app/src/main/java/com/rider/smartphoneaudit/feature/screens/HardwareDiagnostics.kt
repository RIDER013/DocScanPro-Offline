package com.rider.smartphoneaudit.feature.screens

import com.rider.smartphoneaudit.R

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.ImageCapture.OutputFileOptions
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import java.util.concurrent.Executor
import kotlin.math.floor

@Composable
fun CameraMicrophoneDiagnostics(context: Context) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(auditText("Camera diagnostics"), style = MaterialTheme.typography.titleLarge)
        CameraDiagnosticCard(context)
        HorizontalDivider()
        Text(auditText("Microphone diagnostics"), style = MaterialTheme.typography.titleLarge)
        MicrophoneDiagnosticCard(context)
    }
}

@Composable
private fun CameraDiagnosticCard(context: Context) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var cameraTestActive by remember { mutableStateOf(false) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var status by remember { mutableStateOf(context.getString(R.string.camera_test_not_run)) }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    DisposableEffect(granted, lensFacing, lifecycleOwner, cameraTestActive) {
        if (granted && cameraTestActive) {
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                try {
                    val provider = future.get()
                    cameraProvider = provider
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                    val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                    imageCapture = capture
                    status = if (lensFacing == CameraSelector.LENS_FACING_FRONT) context.getString(R.string.front_camera_active) else context.getString(R.string.rear_camera_active)
                } catch (error: Exception) {
                    status = context.getString(R.string.camera_unavailable, error.localizedMessage ?: context.getString(R.string.device_permission_restriction))
                    imageCapture = null
                }
            }, ContextCompat.getMainExecutor(context))
        }
        onDispose {
            cameraProvider?.unbindAll()
            imageCapture = null
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RiderAiTestGuide("Front / rear camera", listOf("Camera test start karanyapurvi lens swachh kara.", "Allow camera permission dabun permission dya.", "Start camera preview dabun live image paha.", "Switch to front / rear dabun donhi camera तपासा.", "Test capture dabun temporary capture hotoy ka paha; nantar Stop preview kara."), "Preview stable aahe ka, focus hotoy ka, front/rear lens madhun image yetey ka.", "Capture file tatpurti cache madhye tayar hote ani delete keli jate; photo report madhye save hot nahi.")
            if (!granted) {
                Text(auditText("Camera preview only runs while this test is active."))
                Button(onClick = { permission.launch(Manifest.permission.CAMERA) }) { Text(auditText("Allow camera for test")) }
            }
            if (granted && !cameraTestActive) {
                Button(onClick = { cameraTestActive = true }) { Text(auditText("Start camera preview")) }
            }
            if (granted && cameraTestActive) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxWidth().height(190.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = granted && cameraTestActive, onClick = {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                }) { Text(if (lensFacing == CameraSelector.LENS_FACING_BACK) "Switch to front" else "Switch to rear") }
                Button(enabled = granted && cameraTestActive && imageCapture != null, onClick = {
                    val capture = imageCapture ?: return@Button
                    val temp = File(context.cacheDir, "audit-camera-${System.currentTimeMillis()}.jpg")
                    val options = OutputFileOptions.Builder(temp).build()
                    capture.takePicture(options, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                            val removed = !temp.exists() || temp.delete()
                            status = if (removed) context.getString(R.string.capture_success_deleted) else context.getString(R.string.capture_cleanup_attention)
                        }
                        override fun onError(exception: ImageCaptureException) {
                            temp.delete()
                            status = context.getString(R.string.capture_not_completed, exception.message ?: context.getString(R.string.camera_error))
                        }
                    })
                }) { Text(auditText("Test capture")) }
            }
            if (granted && cameraTestActive) OutlinedButton(onClick = { cameraTestActive = false }) { Text(auditText("Stop preview")) }
            Text(status, style = MaterialTheme.typography.bodySmall)
            Text(auditText("No image is retained in inspection history or reports."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MicrophoneDiagnosticCard(context: Context) {
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var recording by remember { mutableStateOf(false) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var status by remember { mutableStateOf(context.getString(R.string.microphone_test_not_run)) }

    DisposableEffect(Unit) {
        onDispose {
            try { recorder?.release() } catch (_: Exception) { }
            try { player?.release() } catch (_: Exception) { }
            recordingFile?.delete()
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RiderAiTestGuide("Microphone", listOf("Quiet room madhye ja ani phone cha microphone port mokla theva.", "Allow microphone permission dabun permission dya.", "Start recording dabun kahi shabda bola.", "Stop dabun recording purn kara.", "Play recording dabun tumcha awaz spashta aikू yeto ka check kara."), "Playback madhye awaz spashta aahe ka, cut/crackle aahe ka.", "Recording temporary app cache madhye aste ani screen sodlyavar delete hote.")
            Text(auditText("Record a short sample, then play it back to check microphone input and the active audio output."))
            if (!granted) {
                Button(onClick = { permission.launch(Manifest.permission.RECORD_AUDIO) }) { Text(auditText("Allow microphone for test")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = granted && !recording, onClick = {
                    try {
                        val file = File(context.cacheDir, "audit-mic-${System.currentTimeMillis()}.m4a")
                        val newRecorder = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
                        newRecorder.apply {
                            setAudioSource(MediaRecorder.AudioSource.MIC)
                            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                            setOutputFile(file.absolutePath)
                            prepare()
                            start()
                        }
                        recorder = newRecorder
                        recordingFile?.delete()
                        recordingFile = file
                        recording = true
                        status = context.getString(R.string.recording_press_stop)
                    } catch (error: Exception) {
                        recording = false
                        status = context.getString(R.string.recording_unavailable, error.localizedMessage ?: context.getString(R.string.microphone_error))
                    }
                }) { Text(auditText("Start recording")) }
                Button(enabled = recording, onClick = {
                    try {
                        recorder?.stop()
                        status = context.getString(R.string.recording_saved_temporarily)
                    } catch (error: Exception) {
                        status = context.getString(R.string.recording_too_short)
                        recordingFile?.delete()
                        recordingFile = null
                    } finally {
                        try { recorder?.release() } catch (_: Exception) { }
                        recorder = null
                        recording = false
                    }
                }) { Text(auditText("Stop")) }
            }
            Button(enabled = !recording && recordingFile?.exists() == true, onClick = {
                try {
                    player?.release()
                    player = MediaPlayer().apply {
                        val playbackFile = recordingFile?.takeIf { it.isFile }
                            ?: throw IllegalStateException("The temporary recording is no longer available.")
                        setDataSource(playbackFile.absolutePath)
                        setOnCompletionListener { it.release(); player = null; status = context.getString(R.string.playback_finished) }
                        prepare()
                        start()
                    }
                    status = context.getString(R.string.playing_sample)
                } catch (error: Exception) {
                    status = context.getString(R.string.playback_unavailable, error.localizedMessage ?: context.getString(R.string.audio_error))
                }
            }) { Text(auditText("Play recording")) }
            Text(status, style = MaterialTheme.typography.bodySmall)
            Text(auditText("Recording stays in temporary app cache and is deleted when this screen is left."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AdvancedTouchDiagnostics() {
    val context = LocalContext.current
    var visited by remember { mutableStateOf(setOf<Int>()) }
    var maxPointers by remember { mutableIntStateOf(0) }
    var transformSeen by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(auditText("Advanced touch diagnostics"), style = MaterialTheme.typography.titleLarge)
        RiderAiTestGuide("Touchscreen ani multi-touch", listOf("Touch coverage grid madhil pratyek square ekda tap kara.", "Grid madhye kahi square mark hot nahi ka paha.", "Multi-touch pad var don fingers ekatra theva.", "Pinch/spread ani rotate gesture karun response paha."), "Sagle grid cells tap register kartat ka ani don kiwa adhik fingers/gestures detect hotat ka.", "Ha user-guided touch response check aahe; display panel chi complete certification nahi.")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(auditText("Touch coverage grid"), style = MaterialTheme.typography.titleMedium)
                Text(auditText("Tap each square. Coverage is based on your touch input, not automatic panel certification."))
                Box(
                    Modifier.fillMaxWidth().height(230.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val col = (offset.x / (size.width / 5f)).toInt().coerceIn(0, 4)
                                val row = (offset.y / (size.height / 6f)).toInt().coerceIn(0, 5)
                                visited = visited + (row * 5 + col)
                            }
                        }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val cellW = size.width / 5f
                        val cellH = size.height / 6f
                        for (row in 0 until 6) for (col in 0 until 5) {
                            val index = row * 5 + col
                            drawRect(
                                color = if (index in visited) Color(0xFF2E9D68).copy(alpha = 0.35f) else Color.Transparent,
                                topLeft = androidx.compose.ui.geometry.Offset(col * cellW, row * cellH),
                                size = androidx.compose.ui.geometry.Size(cellW, cellH)
                            )
                            drawRect(Color.Gray.copy(alpha = 0.65f), androidx.compose.ui.geometry.Offset(col * cellW, row * cellH), androidx.compose.ui.geometry.Size(cellW, cellH), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                        }
                    }
                }
                Text(stringResource(R.string.grid_coverage, visited.size))
                OutlinedButton(onClick = { visited = emptySet() }) { Text(auditText("Reset grid")) }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(auditText("Multi-touch and gesture pad"), style = MaterialTheme.typography.titleMedium)
                Text(auditText("Use two or more fingers together, then pinch, spread or rotate."))
                Box(
                    Modifier.fillMaxWidth().height(180.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val active = event.changes.count { it.pressed }
                                    if (active > maxPointers) maxPointers = active
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoomChange, rotationChange ->
                                if (zoomChange != 1f || rotationChange != 0f || pan != androidx.compose.ui.geometry.Offset.Zero) {
                                    transformSeen = true
                                    zoom = (zoom * zoomChange).coerceIn(0.5f, 3f)
                                    rotation += rotationChange
                                }
                            }
                        }
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(auditText("Touch here"), style = MaterialTheme.typography.titleMedium)
                        Text(auditText(stringResource(R.string.detected_max_fingers, maxPointers)))
                        Text(stringResource(R.string.zoom_rotation, "%.2f".format(zoom), "%.0f".format(rotation)))
                    }
                }
                Text(if (maxPointers >= 2) stringResource(R.string.multitouch_detected) else stringResource(R.string.multitouch_not_confirmed))
                Text(if (transformSeen) stringResource(R.string.transform_detected) else stringResource(R.string.try_transform_gesture))
                OutlinedButton(onClick = { maxPointers = 0; transformSeen = false; zoom = 1f; rotation = 0f }) { Text(auditText("Reset touch test")) }
            }
        }
    }
}
