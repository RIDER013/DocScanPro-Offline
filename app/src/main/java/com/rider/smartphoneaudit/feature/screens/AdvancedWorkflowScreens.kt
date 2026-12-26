package com.rider.smartphoneaudit.feature.screens

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.hardware.usb.UsbManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.rider.smartphoneaudit.R
import com.rider.smartphoneaudit.core.data.*
import com.rider.smartphoneaudit.core.domain.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.UUID

@Composable
private fun WorkflowPage(title: String, subtitle: String, navigate: (String) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
        Spacer(Modifier.height(68.dp))
    }
}

@Composable
private fun WorkflowCard(title: String, body: String, actions: (@Composable ColumnScope.() -> Unit)? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            actions?.invoke(this)
        }
    }
}

@Composable
fun DevicePassportWorkflowScreen(db: AuditDatabase, context: Context, navigate: (String) -> Unit) {
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    val devices by db.deviceDao().observeAll().collectAsState(initial = emptyList())
    val history by db.reportRecordDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var selectedId by remember { mutableLongStateOf(0L) }
    var includeIds by remember { mutableStateOf(false) }
    var includeNotes by remember { mutableStateOf(false) }
    var includeMeasurements by remember { mutableStateOf(true) }
    var reference by remember { mutableStateOf("") }
    var qrPayload by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var preview by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf(context.getString(R.string.passport_choose_session)) }
    val session = sessions.firstOrNull { it.id == selectedId }
    val device = devices.firstOrNull { it.id == session?.deviceId }
    val records by db.auditTestRecordDao().observeForInspection(selectedId).collectAsState(initial = emptyList())

    WorkflowPage(stringResource(R.string.passport_title), stringResource(R.string.passport_subtitle), navigate) {
        Text(stringResource(R.string.passport_choose_session))
        sessions.forEach { item ->
            FilterChip(selectedId == item.id, onClick = { selectedId = item.id; preview = false; qrBitmap = null },
                label = { Text(stringResource(R.string.passport_preview_session, item.id, item.title)) })
        }
        if (session != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(includeIds, { includeIds = it }); Text(stringResource(R.string.passport_include_identifiers))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(includeNotes, { includeNotes = it }); Text(stringResource(R.string.passport_include_notes))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(includeMeasurements, { includeMeasurements = it }); Text(stringResource(R.string.passport_include_measurements))
            }
            Button(onClick = {
                reference = UUID.randomUUID().toString()
                qrPayload = ReportIntegrityEngine.qrPayload(reference)
                qrBitmap = makePassportQr(qrPayload)
                preview = qrBitmap != null
                message = context.getString(if (preview) R.string.passport_preview_title else R.string.passport_qr_generation_failed)
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.passport_preview)) }
        }
        if (preview && session != null) {
            val label = ReportRedactionPolicy.deviceLabel(includeIds, device?.manufacturer.orEmpty(), device?.model.orEmpty())
            WorkflowCard(stringResource(R.string.passport_preview_title), context.getString(R.string.pdf_report_session, session.id, session.title))
            WorkflowCard(context.getString(R.string.pdf_report_device, label), context.getString(R.string.pdf_report_date, DateFormat.getDateTimeInstance().format(Date(session.createdAt))))
            Text(stringResource(R.string.pdf_report_included_checks, records.size))
            records.forEach { record ->
                val measurement = if (includeMeasurements && record.measuredValue != null) record.measuredValue.toString() + " " + record.unit.orEmpty() else context.getString(R.string.pdf_report_no_measurement)
                WorkflowCard(passportTestName(context, record), context.getString(R.string.pdf_report_test, passportTestName(context, record), passportStatus(context, record.status)) + "\n" + measurement)
                if (includeNotes) {
                    val notes = listOf(record.details, record.limitation).filter { it.isNotBlank() }.joinToString(" · ")
                    if (notes.isNotBlank()) Text(context.getString(R.string.pdf_report_notes, notes))
                }
            }
            if (includeNotes && session.notes.isNotBlank()) Text(context.getString(R.string.pdf_report_notes, session.notes))
            qrBitmap?.let { Image(it.asImageBitmap(), contentDescription = stringResource(R.string.passport_qr_description), modifier = Modifier.size(160.dp)) }
            Text(stringResource(R.string.passport_qr_note), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.report_disclaimer_body), style = MaterialTheme.typography.bodySmall)
            Button(onClick = {
                scope.launch {
                    var pdf: PdfDocument? = null
                    try {
                        @Suppress("DEPRECATION")
                        val appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
                        val fileName = "smartphone-audit-" + session.id + "-" + System.currentTimeMillis() + ".pdf"
                        val directory = File(context.filesDir, "reports").apply { mkdirs() }
                        val file = File(directory, fileName)
                        val document = PdfDocument()
                        pdf = document
                        renderPassportPdf(context, document, file, session, device, records, reference, qrPayload, appVersion, includeIds, includeNotes, includeMeasurements, qrBitmap)
                        db.reportRecordDao().insert(ReportRecordEntity(inspectionId = session.id, reportReference = reference, fileName = fileName, appVersion = appVersion, includeIdentifiers = includeIds, includeNotes = includeNotes, includeMeasurements = includeMeasurements, qrPayload = qrPayload))
                        sharePassport(context, file)
                        message = context.getString(R.string.passport_report_ready)
                    } catch (error: Exception) {
                        message = context.getString(R.string.passport_report_failed, error.localizedMessage ?: context.getString(R.string.unknown_error))
                    } finally { pdf?.close() }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.passport_share_report)) }
        }
        Text(message, style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.passport_history), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (history.isEmpty()) Text(stringResource(R.string.passport_history_empty))
        history.forEach { report ->
            WorkflowCard(stringResource(R.string.passport_history_item, report.id, report.inspectionId, DateFormat.getDateTimeInstance().format(Date(report.generatedAt))), stringResource(R.string.pdf_report_reference, report.reportReference)) {
                Button(onClick = {
                    val file = File(File(context.filesDir, "reports"), report.fileName)
                    if (file.exists()) sharePassport(context, file) else message = context.getString(R.string.passport_file_missing)
                }) { Text(stringResource(R.string.passport_share_history)) }
            }
        }
        WorkflowCard(stringResource(R.string.report_disclaimer), ReportIntegrityEngine.disclaimer())
    }
}


private fun passportTestName(context: Context, record: AuditTestRecordEntity): String = when (record.testId) {
    "battery.charge" -> context.getString(R.string.test_battery_charge)
    "storage.internal" -> context.getString(R.string.test_internal_storage)
    "sensor.1" -> context.getString(R.string.sensor_accelerometer)
    "sensor.4" -> context.getString(R.string.sensor_gyroscope)
    "sensor.2" -> context.getString(R.string.sensor_magnetometer)
    "sensor.8" -> context.getString(R.string.sensor_proximity)
    "sensor.5" -> context.getString(R.string.sensor_ambient_light)
    else -> record.testName
}

private fun passportStatus(context: Context, status: String) = when (status) {
    "MEASURED" -> context.getString(R.string.pdf_report_measured)
    "GUIDED" -> context.getString(R.string.pdf_report_guided)
    "INCONCLUSIVE" -> context.getString(R.string.pdf_report_inconclusive)
    "UNAVAILABLE" -> context.getString(R.string.pdf_report_unavailable)
    else -> context.getString(R.string.pdf_report_not_tested)
}

private fun makePassportQr(payload: String): Bitmap? = runCatching {
    val matrix = MultiFormatWriter().encode(payload, BarcodeFormat.QR_CODE, 320, 320, mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M))
    Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).also { bitmap ->
        for (x in 0 until matrix.width) for (y in 0 until matrix.height) bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
    }
}.getOrNull()

private fun sharePassport(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_device_passport)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun renderPassportPdf(
    context: Context, pdf: PdfDocument, file: File, session: InspectionSessionEntity, device: DeviceEntity?,
    records: List<AuditTestRecordEntity>, reference: String, qrPayload: String, appVersion: String,
    includeIds: Boolean, includeNotes: Boolean, includeMeasurements: Boolean, qr: Bitmap?
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = android.graphics.Color.BLACK }
    var pageNumber = 1
    var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
    var y = 42f
    fun nextPage() { pdf.finishPage(page); pageNumber++; page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()); y = 42f }
    fun line(raw: String) {
        var current = ""
        raw.split(Regex("\\s+")).forEach { word ->
            val candidate = if (current.isEmpty()) word else current + " " + word
            if (paint.measureText(candidate) > 520f && current.isNotEmpty()) {
                if (y > 790f) nextPage()
                page.canvas.drawText(current, 36f, y, paint); y += 17f; current = word
            } else current = candidate
        }
        if (current.isNotEmpty()) { if (y > 790f) nextPage(); page.canvas.drawText(current, 36f, y, paint); y += 17f }
    }
    val deviceLabel = ReportRedactionPolicy.deviceLabel(includeIds, device?.manufacturer.orEmpty(), device?.model.orEmpty())
    line(context.getString(R.string.pdf_report_heading))
    line(context.getString(R.string.pdf_report_reference, reference))
    line(context.getString(R.string.pdf_report_generated, DateFormat.getDateTimeInstance().format(Date()), appVersion))
    line(context.getString(R.string.pdf_report_session, session.id, session.title))
    line(context.getString(R.string.pdf_report_device, deviceLabel))
    if (!includeIds) line(context.getString(R.string.pdf_report_redacted))
    line(context.getString(R.string.pdf_report_date, DateFormat.getDateTimeInstance().format(Date(session.createdAt))))
    line(context.getString(R.string.pdf_report_completion, if (session.isCompleted) context.getString(R.string.completed) else context.getString(R.string.in_progress)))
    line(context.getString(R.string.pdf_report_included_checks, records.size))
    records.forEach { record ->
        line(context.getString(R.string.pdf_report_test, passportTestName(context, record), passportStatus(context, record.status)))
        line(context.getString(R.string.pdf_report_method, record.evidenceSource))
        if (includeMeasurements) line(context.getString(R.string.pdf_report_measurement, record.measuredValue?.toString() ?: context.getString(R.string.pdf_report_no_measurement), record.unit.orEmpty()))
        if (includeNotes) {
            if (record.details.isNotBlank()) line(context.getString(R.string.pdf_report_notes, record.details))
            if (record.limitation.isNotBlank()) line(context.getString(R.string.pdf_report_limitation, record.limitation))
        }
        line("")
    }
    if (includeNotes && session.notes.isNotBlank()) line(context.getString(R.string.pdf_report_notes, session.notes))
    line(context.getString(R.string.report_disclaimer_body))
    if (qr != null) {
        if (y + 145f > 790f) nextPage()
        page.canvas.drawBitmap(qr, null, RectF(36f, y, 156f, y + 120f), paint); y += 128f
        line(context.getString(R.string.pdf_report_qr)); line(qrPayload)
    }
    pdf.finishPage(page)
    file.outputStream().use { pdf.writeTo(it) }
}

@Composable
fun RepairIntelligenceWorkflowScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    val context = LocalContext.current
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    val comparisons by db.comparisonRecordDao().observeAll().collectAsState(initial = emptyList())
    val reminders by db.retestReminderDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var beforeId by remember { mutableLongStateOf(0L) }
    var afterId by remember { mutableLongStateOf(0L) }
    var results by remember { mutableStateOf<List<ComparisonItem>>(emptyList()) }
    var message by remember { mutableStateOf(context.getString(R.string.compare_same_device_required)) }
    var daysText by remember { mutableStateOf("7") }
    var note by remember { mutableStateOf("") }
    val before = sessions.firstOrNull { it.id == beforeId }
    val after = sessions.firstOrNull { it.id == afterId }
    val validPair = before != null && after != null && before.id != after.id && before.deviceId == after.deviceId && before.createdAt < after.createdAt

    WorkflowPage(stringResource(R.string.repair_intelligence_title), stringResource(R.string.repair_intelligence_subtitle), navigate) {
        Text(stringResource(R.string.compare_select_before), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        sessions.sortedBy { it.createdAt }.forEach { session ->
            FilterChip(beforeId == session.id, onClick = { beforeId = session.id; results = emptyList() }, label = { Text(stringResource(R.string.session_button, session.id, session.title)) })
        }
        Text(stringResource(R.string.compare_select_after), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        sessions.sortedByDescending { it.createdAt }.forEach { session ->
            FilterChip(afterId == session.id, onClick = { afterId = session.id; results = emptyList() }, label = { Text(stringResource(R.string.session_button, session.id, session.title)) })
        }
        if (!validPair) Text(stringResource(R.string.compare_same_device_required), color = MaterialTheme.colorScheme.error)
        Button(enabled = validPair, onClick = {
            scope.launch {
                val beforeSession = before ?: return@launch
                val afterSession = after ?: return@launch
                if (beforeSession.id == afterSession.id || beforeSession.deviceId != afterSession.deviceId || beforeSession.createdAt >= afterSession.createdAt) {
                    message = context.getString(R.string.compare_same_device_required)
                    return@launch
                }
                val oldRows = db.auditTestRecordDao().getForInspection(beforeSession.id)
                val newRows = db.auditTestRecordDao().getForInspection(afterSession.id)
                results = InspectionComparisonEngine.compare(oldRows, newRows)
                val summary = results.groupingBy { it.outcome.name }.eachCount().entries.joinToString { it.key + ":" + it.value }
                db.comparisonRecordDao().insert(ComparisonRecordEntity(deviceId = beforeSession.deviceId, beforeInspectionId = beforeSession.id, afterInspectionId = afterSession.id, summary = summary))
                message = context.getString(R.string.compare_saved)
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.compare_run_selected)) }
        Text(message)
        results.forEach { item ->
            val label = when (item.outcome) {
                ComparisonOutcome.IMPROVED -> stringResource(R.string.compare_outcome_improved)
                ComparisonOutcome.UNCHANGED -> stringResource(R.string.compare_outcome_unchanged)
                ComparisonOutcome.WORSENED -> stringResource(R.string.compare_outcome_worsened)
                ComparisonOutcome.NEWLY_RECORDED -> stringResource(R.string.compare_outcome_new)
                ComparisonOutcome.NOT_RETESTED -> stringResource(R.string.compare_outcome_not_retested)
                ComparisonOutcome.UNAVAILABLE -> stringResource(R.string.compare_outcome_unavailable)
                ComparisonOutcome.MEASUREMENT_CHANGED -> stringResource(R.string.compare_outcome_measurement)
                ComparisonOutcome.STATUS_CHANGED -> stringResource(R.string.compare_outcome_changed)
            }
            WorkflowCard(item.testId + " · " + label, item.summary)
        }
        Text(stringResource(R.string.compare_history), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        comparisons.forEach { item ->
            WorkflowCard(stringResource(R.string.compare_history_item, item.deviceId, item.beforeInspectionId, item.afterInspectionId, DateFormat.getDateTimeInstance().format(Date(item.createdAt))), item.summary) {
                Button(onClick = {
                    beforeId = item.beforeInspectionId
                    afterId = item.afterInspectionId
                    scope.launch {
                        results = InspectionComparisonEngine.compare(
                            db.auditTestRecordDao().getForInspection(item.beforeInspectionId),
                            db.auditTestRecordDao().getForInspection(item.afterInspectionId)
                        )
                    }
                }) { Text(stringResource(R.string.compare_load_saved)) }
            }
        }
        Divider()
        Text(stringResource(R.string.retest_reminders), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        sessions.forEach { session ->
            FilterChip(beforeId == session.id, onClick = { beforeId = session.id }, label = { Text(stringResource(R.string.session_button, session.id, session.title)) })
        }
        OutlinedTextField(daysText, { value -> if (value.length <= 3 && value.all(Char::isDigit)) daysText = value }, label = { Text(stringResource(R.string.retest_due_in_days)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.retest_note)) }, modifier = Modifier.fillMaxWidth())
        Button(enabled = before != null && (daysText.toIntOrNull() ?: 0) in 1..365, onClick = {
            scope.launch {
                val reminderSession = before ?: return@launch
                val dueDays = daysText.toLongOrNull()?.takeIf { it in 1L..365L } ?: return@launch
                db.retestReminderDao().insert(RetestReminderEntity(deviceId = reminderSession.deviceId, inspectionId = reminderSession.id, dueAt = System.currentTimeMillis() + dueDays * 24L * 60L * 60L * 1000L, note = note.trim()))
                message = context.getString(R.string.retest_created); note = ""
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.retest_create)) }
        if (reminders.isEmpty()) Text(stringResource(R.string.retest_no_reminders))
        reminders.forEach { reminder ->
            val state = when {
                RetestReminderEngine.isCompleted(reminder.completedAt) -> stringResource(R.string.retest_completed)
                RetestReminderEngine.isDue(reminder.dueAt, System.currentTimeMillis()) -> stringResource(R.string.retest_due)
                else -> stringResource(R.string.retest_upcoming)
            }
            WorkflowCard(stringResource(R.string.retest_due_date, DateFormat.getDateTimeInstance().format(Date(reminder.dueAt))), state + " · " + reminder.note) {
                if (reminder.completedAt == null) Button(onClick = { scope.launch { db.retestReminderDao().update(reminder.copy(completedAt = System.currentTimeMillis())) } }) {
                    Text(stringResource(R.string.retest_mark_complete))
                }
            }
        }
    }
}

@Composable
fun ConnectivityDiagnostics(context: Context) {
    var refreshCount by remember { mutableIntStateOf(0) }
    var locationGranted by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        locationGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }
    val pm = context.packageManager
    val wifiSupported = pm.hasSystemFeature(PackageManager.FEATURE_WIFI)
    val bluetoothSupported = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)
    var bluetoothGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) }
    val bluetoothPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { bluetoothGranted = it }
    val gpsSupported = pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)
    val wifiState = runCatching {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        if (wifi.isWifiEnabled) context.getString(R.string.connectivity_enabled) else context.getString(R.string.connectivity_disabled)
    }.getOrElse { context.getString(R.string.connectivity_unknown) }
    val bluetoothState = if (!bluetoothGranted) context.getString(R.string.connectivity_permission_needed) else runCatching {
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        when { adapter == null -> context.getString(R.string.connectivity_not_supported); adapter.isEnabled -> context.getString(R.string.connectivity_enabled); else -> context.getString(R.string.connectivity_disabled) }
    }.getOrElse { context.getString(R.string.connectivity_permission_needed) }
    val network = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = runCatching { network.getNetworkCapabilities(network.activeNetwork) }.getOrNull()
    val mobile = if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) context.getString(R.string.connectivity_connected) else context.getString(R.string.connectivity_disconnected)
    val gpsProviderEnabled = if (locationGranted) runCatching {
        (context.getSystemService(Context.LOCATION_SERVICE) as LocationManager).isProviderEnabled(LocationManager.GPS_PROVIDER)
    }.getOrDefault(false) else false
    val usbCount = runCatching { (context.getSystemService(Context.USB_SERVICE) as UsbManager).deviceList.size }.getOrDefault(0)
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val plug = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val source = when {
        plug and BatteryManager.BATTERY_PLUGGED_AC != 0 -> context.getString(R.string.charge_source_ac)
        plug and BatteryManager.BATTERY_PLUGGED_USB != 0 -> context.getString(R.string.charge_source_usb)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && plug and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> context.getString(R.string.charge_source_wireless)
        else -> context.getString(R.string.charge_source_battery)
    }
    WorkflowCard(stringResource(R.string.connectivity_tests), stringResource(R.string.connectivity_limitation)) {
        RiderAiTestGuide("Wi-Fi, Bluetooth, GPS, mobile network ani USB", listOf("Wi-Fi setting on kara ani app madhye parat yeun current Wi-Fi state paha.", "Bluetooth on kara; nearby trusted device sobat pairing status phone settings madhye check kara.", "Location/GPS on kara ani location permission status paha.", "Mobile network sathi mobile data on karun connected/disconnected state paha.", "USB cable connect kara ani detected USB device count/source paha."), "Wi-Fi/Bluetooth capabilities ani current state, GPS capability/permission, mobile transport ani USB detection.", "He checks radio quality, internet speed, GPS fix accuracy kiwa Bluetooth data transfer certify karat nahit.")
        Text(context.getString(R.string.connectivity_wifi_capability, if (wifiSupported) context.getString(R.string.feature_available) else context.getString(R.string.connectivity_not_supported)))
        Text(context.getString(R.string.connectivity_wifi_state, wifiState))
        Text(context.getString(R.string.connectivity_bluetooth_capability, if (bluetoothSupported) context.getString(R.string.feature_available) else context.getString(R.string.connectivity_not_supported)))
        Text(context.getString(R.string.connectivity_bluetooth_state, bluetoothState))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !bluetoothGranted) Button(onClick = { bluetoothPermission.launch(Manifest.permission.BLUETOOTH_CONNECT) }) { Text("Allow Bluetooth status check") }
        Text(context.getString(R.string.connectivity_mobile, mobile))
        Text(context.getString(R.string.connectivity_gps, if (gpsSupported) context.getString(R.string.feature_available) else context.getString(R.string.connectivity_not_supported)))
        Text(context.getString(R.string.connectivity_location_permission, if (locationGranted) context.getString(R.string.permission_granted) else context.getString(R.string.permission_not_granted)))
        Text("GPS provider: " + when { !gpsSupported -> "Not supported"; !locationGranted -> "Permission required"; gpsProviderEnabled -> "Enabled"; else -> "Disabled" })
        if (!locationGranted) Button(onClick = { locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }) { Text("Allow location for GPS check") }
        Button(onClick = { refreshCount++ }, modifier = Modifier.fillMaxWidth()) { Text("Refresh connectivity status ($refreshCount)") }
        Text(context.getString(R.string.connectivity_usb, usbCount, source))
    }
}
