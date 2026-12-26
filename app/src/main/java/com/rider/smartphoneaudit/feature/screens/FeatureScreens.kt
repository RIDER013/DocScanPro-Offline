package com.rider.smartphoneaudit.feature.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.rider.smartphoneaudit.R
import androidx.core.content.FileProvider
import com.rider.smartphoneaudit.core.data.*
import com.rider.smartphoneaudit.core.domain.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
private fun AuditPage(title: String, subtitle: String, navigate: (String) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(auditText(title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(auditText(subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
        Spacer(Modifier.height(68.dp))
    }
}

@Composable
private fun AuditCard(title: String, body: String, trailing: (@Composable () -> Unit)? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(auditText(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(auditText(body), style = MaterialTheme.typography.bodyMedium)
            trailing?.invoke()
        }
    }
}

@Composable
fun DashboardScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    val devices by db.deviceDao().observeAll().collectAsState(initial = emptyList())
    val records by db.auditTestRecordDao().observeAll().collectAsState(initial = emptyList())
    val measured = records.count { it.status == "MEASURED" }
    val guided = records.count { it.status == "GUIDED" }
    val inconclusive = records.count { it.status == "INCONCLUSIVE" }
    val unavailable = records.count { it.status == "UNAVAILABLE" }
    val notTested = records.count { it.status == "NOT_TESTED" }
    val applicable = records.count { it.status != "UNAVAILABLE" }
    val attempted = records.count { it.status != "UNAVAILABLE" && it.status != "NOT_TESTED" }
    val completion = if (applicable == 0) 0 else (attempted * 100 / applicable)
    val incompleteSessions = sessions.count { !it.isCompleted }
    AuditPage(stringResource(R.string.dashboard_title), stringResource(R.string.dashboard_subtitle), navigate) {
        AuditCard(stringResource(R.string.this_device), "${Build.MANUFACTURER} ${Build.MODEL}\nAndroid ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}")
        AuditCard(stringResource(R.string.inspection_history), stringResource(R.string.saved_sessions_profiles, sessions.size, devices.size))
        AuditCard(stringResource(R.string.dashboard_evidence_summary), stringResource(R.string.dashboard_evidence_counts, measured, guided, inconclusive, unavailable, notTested))
        AuditCard(stringResource(R.string.dashboard_recorded_progress), stringResource(R.string.dashboard_completion, attempted, applicable, completion))
        if (incompleteSessions > 0) {
            Text(stringResource(R.string.dashboard_incomplete_sessions, incompleteSessions), color = MaterialTheme.colorScheme.error)
        }
        Button(onClick = { navigate("hardware_inspection") }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_hardware_inspection)) }
        Button(onClick = { navigate("device_passport") }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.open_device_passport)) }
        Button(onClick = { navigate("repair_intelligence") }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.dashboard_compare_sessions)) }
        Text(stringResource(R.string.recent_inspections), style = MaterialTheme.typography.titleLarge)
        sessions.take(5).forEach { session ->
            val state = if (session.isCompleted) stringResource(R.string.completed) else stringResource(R.string.in_progress)
            AuditCard(session.title, stringResource(R.string.session_summary, session.id, DateFormat.getDateTimeInstance().format(Date(session.createdAt)), state))
        }
        Text(stringResource(R.string.diagnostic_limitations), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun CoreEnginesScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    AuditPage(stringResource(R.string.core_engines_title), stringResource(R.string.core_engines_subtitle), navigate) {
        DeviceIntelligencePanel(LocalContext.current)
        listOf(
            stringResource(R.string.core_capability) to stringResource(R.string.core_capability_body),
            stringResource(R.string.core_reliability) to stringResource(R.string.core_reliability_body),
            stringResource(R.string.core_classification) to stringResource(R.string.core_classification_body),
            stringResource(R.string.core_comparison) to stringResource(R.string.core_comparison_body),
            stringResource(R.string.core_integrity) to stringResource(R.string.core_integrity_body),
            stringResource(R.string.core_local_data) to stringResource(R.string.core_local_data_body),
            stringResource(R.string.core_privacy) to stringResource(R.string.core_privacy_body),
            stringResource(R.string.core_offline) to stringResource(R.string.core_offline_body)
        ).forEach { (name, detail) -> AuditCard(name, detail) }
    }
}

@Composable
fun HardwareInspectionScreen(db: AuditDatabase, context: Context, navigate: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf(context.getString(R.string.inspection_not_started)) }
    var running by remember { mutableStateOf(false) }
    AuditPage(stringResource(R.string.hardware_title), stringResource(R.string.hardware_subtitle), navigate) {
        AdditionalHardwareDiagnostics(context)
        AuditCard(stringResource(R.string.automated_checks), stringResource(R.string.automated_checks_body))
        AuditCard(stringResource(R.string.guided_checks), stringResource(R.string.guided_checks_body))
        CameraMicrophoneDiagnostics(context)
        AdvancedTouchDiagnostics()
        Button(
            enabled = !running,
            onClick = {
                scope.launch {
                    running = true
                    try {
                        val deviceId = db.deviceDao().insert(
                            DeviceEntity(
                                manufacturer = Build.MANUFACTURER.orEmpty(),
                                model = Build.MODEL.orEmpty(),
                                deviceName = Build.DEVICE.orEmpty(),
                                androidVersion = Build.VERSION.RELEASE.orEmpty(),
                                sdkVersion = Build.VERSION.SDK_INT
                            )
                        )
                        val inspectionId = db.inspectionDao().insert(
                            InspectionSessionEntity(deviceId = deviceId, title = context.getString(R.string.device_inspection_title, DateFormat.getDateTimeInstance().format(Date())))
                        )
                        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                        val percent = if (level >= 0 && scale > 0) level * 100.0 / scale else null
                        db.auditTestRecordDao().insert(AuditTestRecordEntity(
                            inspectionId = inspectionId, testId = "battery.charge", testName = context.getString(R.string.test_battery_charge),
                            category = "BATTERY", status = if (percent != null) "MEASURED" else "UNAVAILABLE",
                            measuredValue = percent, unit = if (percent != null) "%" else null,
                            details = context.getString(R.string.battery_charge_details),
                            limitation = context.getString(R.string.battery_charge_limitation), evidenceSource = "ACTION_BATTERY_CHANGED"
                        ))
                        val stat = StatFs(Environment.getDataDirectory().path)
                        val free = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
                        val total = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
                        db.auditTestRecordDao().insert(AuditTestRecordEntity(
                            inspectionId = inspectionId, testId = "storage.internal", testName = context.getString(R.string.test_internal_storage),
                            category = "STORAGE", status = "MEASURED", measuredValue = free, unit = "GB free",
                            details = context.getString(R.string.storage_available_of, "%.2f".format(total)), evidenceSource = "StatFs"
                        ))
                        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
                        val sensorTypes = listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE, Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_PROXIMITY, Sensor.TYPE_LIGHT)
                        sensorTypes.forEach { type ->
                            val sensor = sm.getDefaultSensor(type)
                            val name = when (type) {
                                Sensor.TYPE_ACCELEROMETER -> context.getString(R.string.sensor_accelerometer)
                                Sensor.TYPE_GYROSCOPE -> context.getString(R.string.sensor_gyroscope)
                                Sensor.TYPE_MAGNETIC_FIELD -> context.getString(R.string.sensor_magnetometer)
                                Sensor.TYPE_PROXIMITY -> context.getString(R.string.sensor_proximity)
                                else -> context.getString(R.string.sensor_ambient_light)
                            }
                            db.auditTestRecordDao().insert(AuditTestRecordEntity(
                                inspectionId = inspectionId, testId = "sensor.$type", testName = name,
                                category = "SENSORS", status = if (sensor != null) "MEASURED" else "UNAVAILABLE",
                                details = context.getString(if (sensor != null) R.string.sensor_present_not_functionally_tested else R.string.sensor_not_exposed),
                                limitation = context.getString(R.string.sensor_presence_limitation),
                                evidenceSource = "SensorManager"
                            ))
                        }
                        db.inspectionDao().update(db.inspectionDao().getById(inspectionId)!!.copy(isCompleted = true, completedAt = System.currentTimeMillis()))
                        message = context.getString(R.string.inspection_saved_summary, inspectionId, percent?.let { "%.0f%%".format(it) } ?: context.getString(R.string.value_unavailable), "%.2f".format(free))
                    } catch (error: Exception) {
                        message = context.getString(R.string.inspection_failed, error.localizedMessage ?: context.getString(R.string.unknown_error))
                    } finally { running = false }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (running) stringResource(R.string.running_checks) else stringResource(R.string.run_available_checks)) }
        AuditCard(stringResource(R.string.latest_result), message)
        Button(onClick = { navigate("smart_intelligence") }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.view_smart_intelligence)) }
    }
}

@Composable
fun SmartIntelligenceScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    var selected by remember { mutableLongStateOf(0L) }
    val results by db.auditTestRecordDao().observeForInspection(selected).collectAsState(initial = emptyList())
    AuditPage(stringResource(R.string.intelligence_title), stringResource(R.string.intelligence_subtitle), navigate) {
        if (sessions.isEmpty()) Text(stringResource(R.string.run_inspection_for_insights))
        sessions.forEach { session ->
            OutlinedButton(onClick = { selected = session.id }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.session_button, session.id, session.title)) }
        }
        results.forEach { record ->
            val statusLabel = when (record.status) {
                "MEASURED" -> stringResource(R.string.status_measured)
                "GUIDED" -> stringResource(R.string.status_guided)
                "INCONCLUSIVE" -> stringResource(R.string.status_inconclusive)
                "UNAVAILABLE" -> stringResource(R.string.status_unavailable)
                else -> stringResource(R.string.status_not_tested)
            }
            val explanation = when (record.status) {
                "MEASURED" -> stringResource(R.string.explain_measured, record.measuredValue?.toString() ?: stringResource(R.string.value_not_supplied), record.unit.orEmpty(), record.limitation)
                "GUIDED" -> stringResource(R.string.explain_guided, record.details)
                "INCONCLUSIVE" -> stringResource(R.string.explain_inconclusive, record.limitation)
                "UNAVAILABLE" -> stringResource(R.string.explain_unavailable)
                else -> stringResource(R.string.explain_not_tested)
            }
            AuditCard(record.testName + " · " + statusLabel, explanation)
        }
        AuditCard(stringResource(R.string.trust_rule), stringResource(R.string.trust_rule_body))
    }
}

@Composable
fun DevicePassportScreen(db: AuditDatabase, context: Context, navigate: (String) -> Unit) {
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("Choose an inspection to create a local PDF report.") }
    AuditPage(stringResource(R.string.passport_title), stringResource(R.string.passport_subtitle), navigate) {
        sessions.forEach { session ->
            AuditCard(stringResource(R.string.inspection_number, session.id), stringResource(R.string.inspection_session_state, session.title, if (session.isCompleted) stringResource(R.string.completed) else stringResource(R.string.in_progress))) {
                Button(onClick = {
                    scope.launch {
                        try {
                            val device = db.deviceDao().getById(session.deviceId)
                            val records = db.auditTestRecordDao().getForInspection(session.id)
                            val pdf = PdfDocument()
                            val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                            val paint = Paint().apply { textSize = 12f }
                            var y = 48f
                            val lines = buildList {
                                add(context.getString(R.string.passport_pdf_brand))
                                add(context.getString(R.string.passport_pdf_title, session.id))
                                add(context.getString(R.string.pdf_device, "${device?.manufacturer} ${device?.model}"))
                                add(context.getString(R.string.pdf_android, device?.androidVersion.orEmpty(), device?.sdkVersion ?: 0))
                                add(context.getString(R.string.pdf_date, DateFormat.getDateTimeInstance().format(Date(session.createdAt))))
                                add("")
                                records.forEach { add("${it.testName}: ${it.status} · ${it.measuredValue ?: "—"} ${it.unit.orEmpty()}") }
                                add("")
                                add(context.getString(R.string.report_disclaimer_body))
                            }
                            lines.forEach { line ->
                                line.chunked(82).forEach { page.canvas.drawText(it, 36f, y, paint); y += 18f }
                            }
                            pdf.finishPage(page)
                            val file = File(context.cacheDir, "passport-${session.id}.pdf")
                            file.outputStream().use { pdf.writeTo(it) }
                            pdf.close()
                            val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_device_passport)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            message = "PDF generated. Review the report before sharing."
                        } catch (e: Exception) { message = "PDF export failed: ${e.localizedMessage ?: "unknown error"}" }
                    }
                }) { Text(stringResource(R.string.export_share_pdf)) }
            }
        }
        Text(message, style = MaterialTheme.typography.bodySmall)
        AuditCard(stringResource(R.string.report_disclaimer), ReportIntegrityEngine.disclaimer())
    }
}

@Composable
fun RepairIntelligenceScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    val context = LocalContext.current
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    var report by remember { mutableStateOf<List<ComparisonItem>>(emptyList()) }
    var message by remember { mutableStateOf("Select a device with at least two inspection sessions.") }
    val scope = rememberCoroutineScope()
    AuditPage(stringResource(R.string.repair_intelligence_title), stringResource(R.string.repair_intelligence_subtitle), navigate) {
        sessions.map { it.deviceId }.distinct().forEach { deviceId ->
            OutlinedButton(onClick = {
                scope.launch {
                    val pair = sessions.filter { it.deviceId == deviceId }.sortedByDescending { it.createdAt }.take(2)
                    if (pair.size < 2) message = context.getString(R.string.second_inspection_required)
                    else {
                        report = InspectionComparisonEngine.compare(
                            db.auditTestRecordDao().getForInspection(pair[1].id),
                            db.auditTestRecordDao().getForInspection(pair[0].id)
                        )
                        message = context.getString(R.string.comparing_sessions, pair[1].id, pair[0].id)
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.compare_latest_sessions, deviceId)) }
        }
        Text(message)
        report.forEach { AuditCard(it.testId, it.summary) }
    }
}

@Composable
fun RepairShopScreen(db: AuditDatabase, context: Context, navigate: (String) -> Unit) {
    RepairShopWorkflowScreen(db, context, navigate)
}

@Composable
fun SettingsQualityScreen(db: AuditDatabase, repository: SettingsRepository, context: Context, navigate: (String) -> Unit) {
    val settings by repository.settings.collectAsState(initial = AppSettings())
    val scope = rememberCoroutineScope()
    AuditPage(stringResource(R.string.settings_title), stringResource(R.string.settings_subtitle), navigate) {
        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("SYSTEM", "ENGLISH", "HINDI").forEach { value ->
                val label = when (value) {
                    "SYSTEM" -> stringResource(R.string.language_system)
                    "ENGLISH" -> stringResource(R.string.language_english)
                    else -> stringResource(R.string.language_hindi)
                }
                FilterChip(selected = settings.language == value, onClick = { scope.launch { repository.setLanguage(value) } }, label = { Text(label) })
            }
        }
        Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("LIGHT", "DARK", "SYSTEM").forEach { value ->
                val label = when (value) {
                    "LIGHT" -> stringResource(R.string.theme_light)
                    "DARK" -> stringResource(R.string.theme_dark)
                    else -> stringResource(R.string.theme_system)
                }
                FilterChip(selected = settings.theme == value, onClick = { scope.launch { repository.setTheme(value) } }, label = { Text(label) })
            }
        }
        SettingToggle(stringResource(R.string.sound_feedback), settings.soundEnabled) { scope.launch { repository.setSound(it) } }
        SettingToggle(stringResource(R.string.haptic_feedback), settings.hapticsEnabled) { scope.launch { repository.setHaptics(it) } }
        SettingToggle(stringResource(R.string.offline_preference), settings.offlineMode) { scope.launch { repository.setOffline(it) } }
        AuditCard(stringResource(R.string.privacy_title), stringResource(R.string.privacy_body))
        AuditCard(stringResource(R.string.data_management), stringResource(R.string.data_management_body))
        LocalBackupControls(db, context)
        Text(stringResource(R.string.release_checklist), style = MaterialTheme.typography.titleLarge)
        listOf(
            R.string.checklist_functional,
            R.string.checklist_permissions,
            R.string.checklist_backup,
            R.string.checklist_pdf,
            R.string.checklist_accessibility,
            R.string.checklist_api,
            R.string.checklist_privacy
        ).forEach { item -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text("□"); Text(stringResource(item)) } }
        Text(stringResource(R.string.release_not_verified), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
