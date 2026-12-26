package com.rider.smartphoneaudit.feature.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rider.smartphoneaudit.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.os.SystemClock
import androidx.compose.runtime.mutableLongStateOf

@Composable
fun AdditionalHardwareDiagnostics(context: Context) {
    val scope = rememberCoroutineScope()
    val cameraManager = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val flashCameraId = remember {
        try {
            cameraManager.cameraIdList.firstOrNull {
                cameraManager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) { null }
    }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    var torchOn by remember { mutableStateOf(false) }
    var torchMessage by remember { mutableStateOf(context.getString(R.string.torch_not_tested)) }

    DisposableEffect(torchOn, flashCameraId, cameraGranted) {
        if (flashCameraId != null && cameraGranted) {
            try {
                cameraManager.setTorchMode(flashCameraId, torchOn)
                torchMessage = context.getString(if (torchOn) R.string.torch_on else R.string.torch_off)
            } catch (error: Exception) {
                torchOn = false
                torchMessage = context.getString(R.string.torch_unavailable)
            }
        }
        onDispose {
            if (torchOn && flashCameraId != null) {
                try { cameraManager.setTorchMode(flashCameraId, false) } catch (_: Exception) { }
            }
        }
    }

    var audioMessage by remember { mutableStateOf(context.getString(R.string.audio_test_not_run)) }
    fun playAudioTone(stream: Int, successText: String) {
        try {
            val tone = ToneGenerator(stream, 85)
            val started = tone.startTone(ToneGenerator.TONE_PROP_BEEP, 650)
            if (!started) {
                tone.release()
                audioMessage = context.getString(R.string.audio_test_unavailable)
            } else {
                audioMessage = successText
                scope.launch {
                    delay(750)
                    tone.stopTone()
                    tone.release()
                }
            }
        } catch (_: Exception) {
            audioMessage = context.getString(R.string.audio_test_unavailable)
        }
    }

    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }
    var vibrationMessage by remember { mutableStateOf(context.getString(R.string.vibration_not_tested)) }

    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val monitoredSensors = remember {
        sensorManager.getSensorList(Sensor.TYPE_ALL).filter {
            it.type == Sensor.TYPE_ACCELEROMETER ||
                it.type == Sensor.TYPE_GYROSCOPE ||
                it.type == Sensor.TYPE_MAGNETIC_FIELD ||
                it.type == Sensor.TYPE_PROXIMITY ||
                it.type == Sensor.TYPE_LIGHT
        }
    }
    var sensorTestRunning by remember { mutableStateOf(false) }
    val sensorSamples = remember { mutableStateMapOf<Int, String>() }
    val lastSensorUiUpdate = remember { mutableLongStateOf(0L) }
    DisposableEffect(sensorTestRunning) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastSensorUiUpdate.longValue >= 250L) {
                    lastSensorUiUpdate.longValue = now
                    sensorSamples[event.sensor.type] = event.values.take(3).joinToString { String.format("%.2f", it) }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensorTestRunning) monitoredSensors.forEach {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val focusRequester = remember { FocusRequester() }
    var volumeMessage by remember { mutableStateOf(context.getString(R.string.volume_test_instructions)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.additional_hardware_tests), style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.flashlight_test), style = MaterialTheme.typography.titleMedium)
                RiderAiTestGuide("Flash / torch", listOf("Phone unlock theva ani flash chya samor kahi adthala nasu de.", "Allow camera permission dabun permission de, jar vicharle tar.", "Turn flashlight on dab. Flash prakash detoy ka te paha.", "Turn flashlight off dabun test sampav."), "Flash lagech on/off hoto ka, flicker kiwa error disto ka.", "Flash LED nasel tar Unavailable; permission deny keli tar test complete hot nahi.")
                if (flashCameraId == null) {
                    Text(stringResource(R.string.flashlight_unavailable))
                } else if (!cameraGranted) {
                    Button(onClick = { cameraPermission.launch(Manifest.permission.CAMERA) }) { Text(stringResource(R.string.allow_camera_for_flash)) }
                } else {
                    Button(onClick = { torchOn = !torchOn }) { Text(if (torchOn) stringResource(R.string.turn_flashlight_off) else stringResource(R.string.turn_flashlight_on)) }
                }
                Text(torchMessage, style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.audio_output_tests), style = MaterialTheme.typography.titleMedium)
                RiderAiTestGuide("Speaker ani earpiece", listOf("Media volume madhyam patalivar theva ani silent mode check kara.", "Test speaker dabun phone cha loudspeaker aika.", "Test earpiece dabun receiver madhun beep yeto ka aika.", "Awaz spashta, crackle, khup kami kiwa bilkul nahi he lakshat theva."), "Donhi audio routes madhun awaz yeto ka; user confirmation avashyak aahe.", "Beep play zala mhanje speaker quality automatically pass hot nahi.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { playAudioTone(AudioManager.STREAM_MUSIC, context.getString(R.string.speaker_tone_played)) }) { Text(stringResource(R.string.test_speaker)) }
                    OutlinedButton(onClick = { playAudioTone(AudioManager.STREAM_VOICE_CALL, context.getString(R.string.earpiece_tone_played)) }) { Text(stringResource(R.string.test_earpiece)) }
                }
                Text(audioMessage, style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.audio_confirmation_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.vibration_test), style = MaterialTheme.typography.titleMedium)
                RiderAiTestGuide("Vibration / haptics", listOf("Phone silent mode madhye asla tari vibration setting on aahe ka paha.", "Play vibration dab.", "Phone haatat dharun vibration janavte ka check kara.", "Vibration nasel tar settings madhil haptics ani device support punha check kara."), "Vibration janavte ka ani anavashyak awaz/garam hone hot nahi na.", "Hardware support nasel tar unavailable; user observation guided result aahe.")
                Button(onClick = {
                    if (!vibrator.hasVibrator()) {
                        vibrationMessage = context.getString(R.string.vibration_unavailable)
                    } else {
                        try {
                            triggerVibration(vibrator)
                            vibrationMessage = context.getString(R.string.vibration_triggered_confirm)
                        } catch (_: Exception) {
                            vibrationMessage = context.getString(R.string.vibration_unavailable)
                        }
                    }
                }) { Text(stringResource(R.string.play_vibration)) }
                Text(vibrationMessage, style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.volume_buttons_test), style = MaterialTheme.typography.titleMedium)
                RiderAiTestGuide("Volume ani power buttons", listOf("Activate volume test dabun ya screen la focus dya.", "Physical Volume Up dab ani detected message paha.", "Physical Volume Down dab ani detected message paha.", "Power/lock button ekda dabun screen lock/wake hotoy ka manually check kara; app tyacha event capture karat nahi."), "Volume Up/Down event detect hotat ka; power button lock/wake karto ka.", "Power button cha test manual aahe. System key events mule kahi devices var volume event detect honar nahi.")
                OutlinedButton(
                    onClick = { focusRequester.requestFocus(); volumeMessage = context.getString(R.string.press_volume_buttons_now) },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            when (event.key) {
                                Key.VolumeUp -> { volumeMessage = context.getString(R.string.volume_up_detected); true }
                                Key.VolumeDown -> { volumeMessage = context.getString(R.string.volume_down_detected); true }
                                else -> false
                            }
                        } else false
                    }.focusable()
                ) { Text(stringResource(R.string.activate_volume_test)) }
                Text(volumeMessage, style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.volume_test_limitation), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.live_sensor_tests), style = MaterialTheme.typography.titleMedium)
                RiderAiTestGuide("Sensors: proximity, light, accelerometer, gyroscope, compass", listOf("Start sensor test dab.", "Phone haluvar tilt kara; accelerometer values badaltat ka paha.", "Phone haluvar firva; gyroscope values badaltat ka paha.", "Compass/magnetometer values badaltat ka paha; metal objects pasun dur raha.", "Proximity sensor javal haat ana ani dur kara; light sensor samor savli kara."), "Pratyek supported sensor sathi live values yetat ka ani halchal/ प्रकाश badalalyavar values badaltat ka.", "Sensor presence mhanje sensor working certification nahi; readings device-specific astat.")
                Button(onClick = { sensorTestRunning = !sensorTestRunning }) {
                    Text(if (sensorTestRunning) stringResource(R.string.stop_sensor_test) else stringResource(R.string.start_sensor_test))
                }
                if (monitoredSensors.isEmpty()) {
                    Text(stringResource(R.string.no_supported_sensors))
                } else {
                    monitoredSensors.forEach { sensor ->
                        Text(sensor.name, style = MaterialTheme.typography.labelLarge)
                        Text(sensorSamples[sensor.type] ?: stringResource(R.string.waiting_for_sensor_data), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(stringResource(R.string.sensor_test_limitation), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun triggerVibration(vibrator: Vibrator) {
    if (Build.VERSION.SDK_INT >= 26) {
        vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        vibrator.vibrate(300L)
    }
}
