package com.rider.smartphoneaudit.feature.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rider.smartphoneaudit.R

@Composable
fun auditText(value: String): String = when (value) {
        "Camera diagnostics" -> stringResource(R.string.camera_diagnostics)
        "Microphone diagnostics" -> stringResource(R.string.microphone_diagnostics)
        "Camera permission is required only while running this test." -> stringResource(R.string.camera_permission_required)
        "Allow camera for test" -> stringResource(R.string.allow_camera)
        "Test capture" -> stringResource(R.string.test_capture)
        "No image is retained in inspection history or reports." -> stringResource(R.string.camera_no_image_retained)
        "Record a short sample, then play it back to check microphone input and the active audio output." -> stringResource(R.string.microphone_instructions)
        "Allow microphone for test" -> stringResource(R.string.allow_microphone)
        "Start recording" -> stringResource(R.string.start_recording)
        "Stop" -> stringResource(R.string.stop)
        "Play recording" -> stringResource(R.string.play_recording)
        "Recording stays in temporary app cache and is deleted when this screen is left." -> stringResource(R.string.recording_temporary)
        "Advanced touch diagnostics" -> stringResource(R.string.advanced_touch)
        "Touch coverage grid" -> stringResource(R.string.touch_coverage)
        "Tap each square. Coverage is based on your touch input, not automatic panel certification." -> stringResource(R.string.touch_grid_instructions)
        "Reset grid" -> stringResource(R.string.reset_grid)
        "Multi-touch and gesture pad" -> stringResource(R.string.multitouch_gesture)
        "Use two or more fingers together, then pinch, spread or rotate." -> stringResource(R.string.multitouch_instructions)
        "Touch here" -> stringResource(R.string.touch_here)
        "Reset touch test" -> stringResource(R.string.reset_touch)
        "Local backup & restore" -> stringResource(R.string.backup_title)
        "Export uses Android's file picker. No cloud account or storage permission is required. Backup files include customer contact details; store them securely." -> stringResource(R.string.backup_intro)
        "Restore behaviour" -> stringResource(R.string.restore_behaviour)
        "Merge" -> stringResource(R.string.merge)
        "Add backup records alongside current data; IDs and links are remapped." -> stringResource(R.string.merge_description)
        "Replace" -> stringResource(R.string.replace)
        "Delete current local records and replace them with the selected backup." -> stringResource(R.string.replace_description)
        "Choose backup to restore" -> stringResource(R.string.choose_backup)
        "Replace all local records?" -> stringResource(R.string.replace_confirm_title)
        "This removes the current customers, devices, inspections, results, repair jobs and notes before importing the selected validated backup. Export a backup first if you need to keep the current data." -> stringResource(R.string.replace_confirm_body)
        "Replace records" -> stringResource(R.string.replace_records)
        "Cancel" -> stringResource(R.string.cancel)
    else -> value
}
