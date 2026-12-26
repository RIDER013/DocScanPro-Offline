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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
        Text("SMARTPHONE AUDIT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
        Spacer(Modifier.height(68.dp))
    }
}

@Composable
private fun AuditCard(title: String, body: String, trailing: (@Composable () -> Unit)? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            trailing?.invoke()
        }
    }
}

@Composable
fun DashboardScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    val devices by db.deviceDao().observeAll().collectAsState(initial = emptyList())
    AuditPage("Smart Dashboard", "Know your phone. Trust every test.", navigate) {
        AuditCard("This device", "${Build.MANUFACTURER} ${Build.MODEL}\nAndroid ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}")
        AuditCard("Inspection history", "${sessions.size} saved sessions · ${devices.size} device profiles")
        Button(onClick = { navigate("hardware_inspection") }, modifier = Modifier.fillMaxWidth()) { Text("Start hardware inspection") }
        Button(onClick = { navigate("device_passport") }, modifier = Modifier.fillMaxWidth()) { Text("Open Device Passport") }
        Text("Recent inspections", style = MaterialTheme.typography.titleLarge)
        sessions.take(5).forEach { AuditCard(it.title, "Session #${it.id} · ${DateFormat.getDateTimeInstance().format(Date(it.createdAt))} · ${if (it.isCompleted) "Completed" else "In progress"}") }
        Text("A diagnostic app cannot certify every internal component or guarantee future device condition.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun CoreEnginesScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    AuditPage("Core Engines", "Shared rules keep every module honest and consistent.", navigate) {
        listOf(
            "Capability Detection" to "Detects Android-exposed hardware and API support; absent hardware is unavailable, not failed.",
            "Test Reliability" to "Checks evidence source, status and confidence before accepting a result.",
            "Result Classification" to "Keeps measured, guided, inconclusive, unavailable and not-tested outcomes distinct.",
            "Inspection Comparison" to "Compares matching test IDs and compatible measurements without claiming repair causation.",
            "Report Integrity" to "Adds session identity and timestamp metadata; it is not a cryptographic signature.",
            "Local Data" to "Room stores customer, device, inspection, result, repair and note records locally.",
            "Privacy & Permissions" to "No sensitive device identifiers are collected by the current implementation.",
            "Offline Intelligence" to "Explanations are deterministic local rules, not generative AI."
        ).forEach { (name, detail) -> AuditCard(name, detail) }
    }
}

@Composable
fun HardwareInspectionScreen(db: AuditDatabase, context: Context, navigate: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("No inspection started in this session.") }
    var running by remember { mutableStateOf(false) }
    AuditPage("Hardware Inspection", "Run supported device readings and guided observations.", navigate) {
        AuditCard("Automated checks", "Battery charge level, charging state, internal storage and available sensor inventory.")
        AuditCard("Guided checks", "Display visibility, speaker and physical controls require user observation. Camera, microphone and advanced touch diagnostics are available below.")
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
                            InspectionSessionEntity(deviceId = deviceId, title = "Device inspection ${DateFormat.getDateTimeInstance().format(Date())}")
                        )
                        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                        val percent = if (level >= 0 && scale > 0) level * 100.0 / scale else null
                        db.auditTestRecordDao().insert(AuditTestRecordEntity(
                            inspectionId = inspectionId, testId = "battery.charge", testName = "Battery charge level",
                            category = "BATTERY", status = if (percent != null) "MEASURED" else "UNAVAILABLE",
                            measuredValue = percent, unit = if (percent != null) "%" else null,
                            details = "Current charge level only; not battery health or remaining lifespan.",
                            limitation = "Battery health/capacity is not inferred from charge level.", evidenceSource = "ACTION_BATTERY_CHANGED"
                        ))
                        val stat = StatFs(Environment.getDataDirectory().path)
                        val free = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
                        val total = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
                        db.auditTestRecordDao().insert(AuditTestRecordEntity(
                            inspectionId = inspectionId, testId = "storage.internal", testName = "Internal storage",
                            category = "STORAGE", status = "MEASURED", measuredValue = free, unit = "GB free",
                            details = "Available of ${"%.2f".format(total)} GB total.", evidenceSource = "StatFs"
                        ))
                        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
                        val sensorTypes = listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE, Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_PROXIMITY, Sensor.TYPE_LIGHT)
                        sensorTypes.forEach { type ->
                            val sensor = sm.getDefaultSensor(type)
                            val name = when (type) {
                                Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
                                Sensor.TYPE_GYROSCOPE -> "Gyroscope"
                                Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
                                Sensor.TYPE_PROXIMITY -> "Proximity sensor"
                                else -> "Ambient light sensor"
                            }
                            db.auditTestRecordDao().insert(AuditTestRecordEntity(
                                inspectionId = inspectionId, testId = "sensor.$type", testName = name,
                                category = "SENSORS", status = if (sensor != null) "MEASURED" else "UNAVAILABLE",
                                details = if (sensor != null) "Sensor is present; no motion/accuracy test was performed." else "Sensor not exposed by this device.",
                                limitation = "Presence detection is not a functional calibration test.",
                                evidenceSource = "SensorManager"
                            ))
                        }
                        db.inspectionDao().update(db.inspectionDao().getById(inspectionId)!!.copy(isCompleted = true, completedAt = System.currentTimeMillis()))
                        message = "Inspection #${inspectionId} saved. Battery: ${percent?.let { "%.0f%%".format(it) } ?: "unavailable"} · Storage: ${"%.2f".format(free)} GB free."
                    } catch (error: Exception) {
                        message = "Inspection could not be completed: ${error.localizedMessage ?: "unknown error"}"
                    } finally { running = false }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (running) "Running checks…" else "Run available checks") }
        AuditCard("Latest result", message)
        Button(onClick = { navigate("smart_intelligence") }, modifier = Modifier.fillMaxWidth()) { Text("View Smart Intelligence") }
    }
}

@Composable
fun SmartIntelligenceScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    var selected by remember { mutableLongStateOf(0L) }
    val results by db.auditTestRecordDao().observeForInspection(selected).collectAsState(initial = emptyList())
    AuditPage("RIDER Smart Intelligence", "Offline, rules-based explanations from recorded evidence.", navigate) {
        if (sessions.isEmpty()) Text("Run an inspection to create evidence-backed insights.")
        sessions.forEach { session ->
            OutlinedButton(onClick = { selected = session.id }, modifier = Modifier.fillMaxWidth()) { Text("Session #${session.id} · ${session.title}") }
        }
        results.forEach { record -> AuditCard(record.testName + " · " + record.status, OfflineIntelligenceEngine.explain(record)) }
        AuditCard("Trust rule", "Unavailable, inconclusive and not-tested checks are never converted into a pass.")
    }
}

@Composable
fun DevicePassportScreen(db: AuditDatabase, context: Context, navigate: (String) -> Unit) {
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("Choose an inspection to create a local PDF report.") }
    AuditPage("RIDER Device Passport", "Preview and share a timestamped record of checks performed.", navigate) {
        sessions.forEach { session ->
            AuditCard("Inspection #${session.id}", "${session.title} · ${if (session.isCompleted) "Complete" else "In progress"}") {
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
                                add("SMARTPHONE AUDIT by RIDER")
                                add("DEVICE PASSPORT · Inspection #${session.id}")
                                add("Device: ${device?.manufacturer} ${device?.model}")
                                add("Android: ${device?.androidVersion} · API ${device?.sdkVersion}")
                                add("Date: ${DateFormat.getDateTimeInstance().format(Date(session.createdAt))}")
                                add("")
                                records.forEach { add("${it.testName}: ${it.status} · ${it.measuredValue ?: "—"} ${it.unit.orEmpty()}") }
                                add("")
                                add(ReportIntegrityEngine.disclaimer())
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
                            context.startActivity(Intent.createChooser(intent, "Share Device Passport").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            message = "PDF generated. Review the report before sharing."
                        } catch (e: Exception) { message = "PDF export failed: ${e.localizedMessage ?: "unknown error"}" }
                    }
                }) { Text("Export & share PDF") }
            }
        }
        Text(message, style = MaterialTheme.typography.bodySmall)
        AuditCard("Report disclaimer", ReportIntegrityEngine.disclaimer())
    }
}

@Composable
fun RepairIntelligenceScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    val sessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    var report by remember { mutableStateOf<List<ComparisonItem>>(emptyList()) }
    var message by remember { mutableStateOf("Select a device with at least two inspection sessions.") }
    val scope = rememberCoroutineScope()
    AuditPage("Repair Intelligence", "Compare recorded inspection evidence; differences do not prove repair causation.", navigate) {
        sessions.map { it.deviceId }.distinct().forEach { deviceId ->
            OutlinedButton(onClick = {
                scope.launch {
                    val pair = sessions.filter { it.deviceId == deviceId }.sortedByDescending { it.createdAt }.take(2)
                    if (pair.size < 2) message = "A second inspection for this device is required."
                    else {
                        report = InspectionComparisonEngine.compare(
                            db.auditTestRecordDao().getForInspection(pair[1].id),
                            db.auditTestRecordDao().getForInspection(pair[0].id)
                        )
                        message = "Comparing session #${pair[1].id} with #${pair[0].id}."
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Compare latest sessions · device #${deviceId}") }
        }
        Text(message)
        report.forEach { AuditCard(it.testId, it.summary) }
    }
}

@Composable
fun RepairShopScreen(db: AuditDatabase, navigate: (String) -> Unit) {
    val customers by db.customerDao().observeAll().collectAsState(initial = emptyList())
    val repairs by db.repairRecordDao().observeAll().collectAsState(initial = emptyList())
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    AuditPage("Repair Shop Mode", "Local customer records, repair notes and device-linked service history.", navigate) {
        OutlinedTextField(name, { name = it }, label = { Text("Customer name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(phone, { phone = it }, label = { Text("Contact (optional)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            if (name.isNotBlank()) scope.launch { db.customerDao().insert(CustomerEntity(name = name.trim(), phone = phone.trim())); name = ""; phone = "" }
        }, modifier = Modifier.fillMaxWidth()) { Text("Save customer locally") }
        Text("${customers.size} customers")
        customers.forEach { AuditCard(it.name, if (it.phone.isBlank()) "Contact not supplied" else it.phone) }
        HorizontalDivider()
        OutlinedTextField(note, { note = it }, label = { Text("Technician note") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Button(onClick = {
            if (note.isNotBlank()) scope.launch { db.technicianNoteDao().insert(TechnicianNoteEntity(note = note.trim())); note = "" }
        }, modifier = Modifier.fillMaxWidth()) { Text("Save technician note") }
        Text("${repairs.size} repair records · ${customers.size} customer records")
    }
}

@Composable
fun SettingsQualityScreen(repository: SettingsRepository, navigate: (String) -> Unit) {
    val settings by repository.settings.collectAsState(initial = AppSettings())
    val scope = rememberCoroutineScope()
    AuditPage("Settings & Quality Review", "Privacy, offline preferences, accessibility-ready display and release checklist.", navigate) {
        Text("Language", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("SYSTEM", "ENGLISH", "HINDI").forEach { value ->
                FilterChip(selected = settings.language == value, onClick = { scope.launch { repository.setLanguage(value) } }, label = { Text(value) })
            }
        }
        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("LIGHT", "DARK", "SYSTEM").forEach { value ->
                FilterChip(selected = settings.theme == value, onClick = { scope.launch { repository.setTheme(value) } }, label = { Text(value) })
            }
        }
        SettingToggle("Sound feedback", settings.soundEnabled) { scope.launch { repository.setSound(it) } }
        SettingToggle("Haptic feedback", settings.hapticsEnabled) { scope.launch { repository.setHaptics(it) } }
        SettingToggle("Offline preference", settings.offlineMode) { scope.launch { repository.setOffline(it) } }
        AuditCard("Privacy", "Current source declares no INTERNET, CAMERA, RECORD_AUDIO or location permission. No such permissions are required by the current checks.")
        AuditCard("Data management", "Customer, device and inspection records are stored locally in Room. Uninstalling the app removes app-local data. Backup/restore is not yet implemented.")
        Text("Release acceptance checklist", style = MaterialTheme.typography.titleLarge)
        listOf(
            "Functional checks reviewed on physical devices",
            "Permission denial and unsupported hardware paths verified",
            "Database backup/restore and deletion validated",
            "PDF export and sharing reviewed",
            "Accessibility and screen-reader checks completed",
            "API 24+ device matrix tested",
            "Privacy and offline network behaviour independently verified"
        ).forEach { item -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text("□"); Text(item) } }
        Text("Release readiness: NOT VERIFIED. Checklist items require actual device and security testing.", color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
