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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
        Text(auditText(title), modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(auditText(subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
        Spacer(Modifier.height(68.dp))
    }
}

@Composable
private fun AuditCard(title: String, body: String, trailing: (@Composable () -> Unit)? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(auditText(title), modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
    val findings = remember(records) { records.map(SmartIntelligenceEngine::analyze) }
    val attentionCount = findings.count { it.severity == IssueSeverity.ATTENTION }
    val criticalCount = findings.count { it.severity == IssueSeverity.CRITICAL }
    AuditPage(stringResource(R.string.dashboard_title), stringResource(R.string.dashboard_subtitle), navigate) {
        AuditCard(stringResource(R.string.this_device), "${Build.MANUFACTURER} ${Build.MODEL}\nAndroid ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}")
        AuditCard(stringResource(R.string.inspection_history), stringResource(R.string.saved_sessions_profiles, sessions.size, devices.size))
        AuditCard(stringResource(R.string.dashboard_evidence_summary), stringResource(R.string.dashboard_evidence_counts, measured, guided, inconclusive, unavailable, notTested))
        AuditCard(stringResource(R.string.dashboard_recorded_progress), stringResource(R.string.dashboard_completion, attempted, applicable, completion))
        AuditCard(stringResource(R.string.dashboard_component_health), stringResource(R.string.dashboard_component_health_summary, findings.map { it.component }.distinct().size, attentionCount, criticalCount))
        findings.groupBy { it.component }.toSortedMap().forEach { (component, items) ->
            val componentAttention = items.count { it.severity == IssueSeverity.ATTENTION }
            val componentCritical = items.count { it.severity == IssueSeverity.CRITICAL }
            Text(stringResource(R.string.dashboard_component_item, component, items.size, componentAttention, componentCritical), style = MaterialTheme.typography.bodyMedium)
        }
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
        BatteryChargingDiagnostics(context)
        AdditionalHardwareDiagnostics(context)
        ConnectivityDiagnostics(context)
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
                        val completedSession = db.inspectionDao().getById(inspectionId)
                            ?: throw IllegalStateException("Inspection session was removed before completion.")
                        db.inspectionDao().update(completedSession.copy(isCompleted = true, completedAt = System.currentTimeMillis()))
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
        if (results.isNotEmpty()) {
            val findings = results.map(SmartIntelligenceEngine::analyze)
            val attention = findings.count { it.severity == IssueSeverity.ATTENTION }
            val critical = findings.count { it.severity == IssueSeverity.CRITICAL }
            AuditCard(stringResource(R.string.intelligence_summary), stringResource(R.string.intelligence_summary_body, findings.size, attention, critical))
        }
        results.forEach { record ->
            val finding = SmartIntelligenceEngine.analyze(record)
            val severityLabel = when (finding.severity) {
                IssueSeverity.INFORMATIONAL -> stringResource(R.string.intelligence_severity_info)
                IssueSeverity.ATTENTION -> stringResource(R.string.intelligence_severity_attention)
                IssueSeverity.CRITICAL -> stringResource(R.string.intelligence_severity_critical)
            }
            val confidenceLabel = when {
                finding.confidence >= 0.75f -> stringResource(R.string.intelligence_confidence_high)
                finding.confidence >= 0.40f -> stringResource(R.string.intelligence_confidence_moderate)
                else -> stringResource(R.string.intelligence_confidence_low)
            }
            val recommendation = when (finding.recommendation) {
                SmartRecommendation.REVIEW_MEASUREMENT -> stringResource(R.string.intelligence_action_review)
                SmartRecommendation.CONFIRM_GUIDED -> stringResource(R.string.intelligence_action_confirm)
                SmartRecommendation.RETEST -> stringResource(R.string.intelligence_action_retest)
                SmartRecommendation.CHECK_COMPATIBILITY -> stringResource(R.string.intelligence_action_compatibility)
                SmartRecommendation.COMPLETE_TEST -> stringResource(R.string.intelligence_action_complete)
                SmartRecommendation.PROFESSIONAL_REVIEW -> stringResource(R.string.intelligence_action_professional)
            }
            AuditCard(
                record.testName + " · " + severityLabel,
                finding.explanation + "\n" +
                    stringResource(R.string.intelligence_finding_meta, finding.component, confidenceLabel, (finding.confidence * 100).toInt()) + "\n" +
                    stringResource(R.string.intelligence_evidence, finding.evidenceSummary) + "\n" +
                    stringResource(R.string.intelligence_recommendation, recommendation)
            )
        }
        AuditCard(stringResource(R.string.trust_rule), stringResource(R.string.trust_rule_body))
    }
}

@Composable
fun DevicePassportScreen(db: AuditDatabase, context: Context, navigate: (String) -> Unit) = DevicePassportWorkflowScreen(db, context, navigate)

@Composable
fun RepairIntelligenceScreen(db: AuditDatabase, navigate: (String) -> Unit) = RepairIntelligenceWorkflowScreen(db, navigate)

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
            listOf("SYSTEM", "ENGLISH", "HINDI", "MARATHI").forEach { value ->
                val label = when (value) {
                    "SYSTEM" -> stringResource(R.string.language_system)
                    "ENGLISH" -> stringResource(R.string.language_english)
                    "HINDI" -> stringResource(R.string.language_hindi)
                    else -> stringResource(R.string.language_marathi)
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
        AuditCard(stringResource(R.string.accessibility_review), stringResource(R.string.accessibility_review_body))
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
