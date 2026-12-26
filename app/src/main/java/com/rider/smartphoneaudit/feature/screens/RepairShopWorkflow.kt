package com.rider.smartphoneaudit.feature.screens

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.rider.smartphoneaudit.core.data.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun RepairShopWorkflowScreen(db: AuditDatabase, context: Context, navigate: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val customers by db.customerDao().observeAll().collectAsState(initial = emptyList())
    val allDevices by db.deviceDao().observeAll().collectAsState(initial = emptyList())
    val allSessions by db.inspectionDao().observeAll().collectAsState(initial = emptyList())
    val repairs by db.repairRecordDao().observeAll().collectAsState(initial = emptyList())
    val notes by db.technicianNoteDao().observeAll().collectAsState(initial = emptyList())

    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var editCustomerName by remember { mutableStateOf("") }
    var editCustomerPhone by remember { mutableStateOf("") }
    var customerSearch by remember { mutableStateOf("") }
    var deviceSearch by remember { mutableStateOf("") }
    var sessionStatusFilter by remember { mutableStateOf("ALL") }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var selectedDeviceId by remember { mutableStateOf<Long?>(null) }
    var manufacturer by remember { mutableStateOf(Build.MANUFACTURER.orEmpty()) }
    var model by remember { mutableStateOf("") }
    var deviceLabel by remember { mutableStateOf("") }
    var editDeviceLabel by remember { mutableStateOf("") }
    var jobTitle by remember { mutableStateOf("") }
    var reportedIssue by remember { mutableStateOf("") }
    var technician by remember { mutableStateOf("") }
    var workSummary by remember { mutableStateOf("") }
    var serviceNotes by remember { mutableStateOf("") }
    var linkedSessionId by remember { mutableStateOf<Long?>(null) }
    var sessionMenu by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }
    var jobSearch by remember { mutableStateOf("") }
    var jobStatusFilter by remember { mutableStateOf("ALL") }
    var message by remember { mutableStateOf("Customer and service records stay on this device.") }
    var pendingDeleteCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var pendingDeleteDevice by remember { mutableStateOf<DeviceEntity?>(null) }

    val customerById = remember(customers) { customers.associateBy { it.id } }
    val devicesForCustomer = remember(allDevices, selectedCustomerId) {
        allDevices.filter { it.customerId == selectedCustomerId }
    }
    val sessionsForDevice = remember(allSessions, selectedDeviceId) {
        allSessions.filter { it.deviceId == selectedDeviceId }.sortedByDescending { it.createdAt }
    }
    val visibleDevices = devicesForCustomer.filter {
        deviceSearch.isBlank() || it.model.contains(deviceSearch, true) ||
            it.manufacturer.contains(deviceSearch, true) || it.label.contains(deviceSearch, true)
    }
    val visibleSessions = sessionsForDevice.filter {
        sessionStatusFilter == "ALL" ||
            (sessionStatusFilter == "COMPLETED" && it.isCompleted) ||
            (sessionStatusFilter == "IN_PROGRESS" && !it.isCompleted)
    }
    val visibleCustomers = customers.filter {
        it.name.contains(customerSearch, ignoreCase = true) || it.phone.contains(customerSearch, ignoreCase = true)
    }
    val visibleJobs = repairs.filter { job ->
        val customer = job.customerId?.let { customerById[it] }
        val device = allDevices.firstOrNull { it.id == job.deviceId }
        val matchesSearch = jobSearch.isBlank() ||
            job.title.contains(jobSearch, true) ||
            job.customerReportedIssue.contains(jobSearch, true) ||
            job.technician.contains(jobSearch, true) ||
            customer?.name.orEmpty().contains(jobSearch, true) ||
            device?.model.orEmpty().contains(jobSearch, true)
        val matchesStatus = jobStatusFilter == "ALL" || job.status == jobStatusFilter
        val matchesCustomer = selectedCustomerId == null || job.customerId == selectedCustomerId
        matchesSearch && matchesStatus && matchesCustomer
    }.sortedByDescending { it.updatedAt }

    if (pendingDeleteCustomer != null) AlertDialog(
        onDismissRequest = { pendingDeleteCustomer = null },
        title = { Text(auditText("Delete customer and linked records?")) },
        text = { Text(auditText("This permanently deletes this customer, their devices, inspections, test results, repair jobs and technician notes from this phone.")) },
        confirmButton = {
            TextButton(onClick = {
                val customer = pendingDeleteCustomer
                if (customer != null) scope.launch {
                    try {
                        db.withTransaction {
                            val linkedDevices = db.deviceDao().getForCustomer(customer.id)
                            linkedDevices.forEach { device ->
                                db.inspectionDao().getForDevice(device.id).forEach { session ->
                                    db.auditTestRecordDao().deleteForInspection(session.id)
                                }
                                db.repairRecordDao().deleteForDevice(device.id)
                                db.technicianNoteDao().deleteForDevice(device.id)
                                db.inspectionDao().deleteForDevice(device.id)
                                db.deviceDao().deleteById(device.id)
                            }
                            db.technicianNoteDao().deleteForCustomer(customer.id)
                            db.customerDao().deleteById(customer.id)
                        }
                        if (selectedCustomerId == customer.id) {
                            selectedCustomerId = null
                            selectedDeviceId = null
                        }
                        message = "Customer and linked local records deleted."
                    } catch (error: Exception) {
                        message = "Delete failed: ${error.localizedMessage ?: "database error"}"
                    }
                    pendingDeleteCustomer = null
                }
            }) { Text(auditText("Delete records")) }
        },
        dismissButton = { TextButton(onClick = { pendingDeleteCustomer = null }) { Text(auditText("Cancel")) } }
    )

    if (pendingDeleteDevice != null) AlertDialog(
        onDismissRequest = { pendingDeleteDevice = null },
        title = { Text(auditText("Delete device and linked records?")) },
        text = { Text(auditText("This removes the device, its inspection sessions and test results, repair jobs and linked technician notes.")) },
        confirmButton = {
            TextButton(onClick = {
                val device = pendingDeleteDevice
                if (device != null) scope.launch {
                    try {
                        db.withTransaction {
                            db.inspectionDao().getForDevice(device.id).forEach { session ->
                                db.auditTestRecordDao().deleteForInspection(session.id)
                            }
                            db.repairRecordDao().deleteForDevice(device.id)
                            db.technicianNoteDao().deleteForDevice(device.id)
                            db.inspectionDao().deleteForDevice(device.id)
                            db.deviceDao().deleteById(device.id)
                        }
                        if (selectedDeviceId == device.id) selectedDeviceId = null
                        message = "Device and linked local records deleted."
                    } catch (error: Exception) {
                        message = "Device delete failed: ${error.localizedMessage ?: "database error"}"
                    }
                    pendingDeleteDevice = null
                }
            }) { Text(auditText("Delete device")) }
        },
        dismissButton = { TextButton(onClick = { pendingDeleteDevice = null }) { Text(auditText("Cancel")) } }
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(auditText("SMARTPHONE AUDIT · RIDER"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(auditText("Repair Shop Mode"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(auditText("Offline customer intake, linked devices, service jobs, inspection history and customer-ready reports."))

        Text(auditText("1. Customer records"), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(customerName, { customerName = it }, label = { Text(auditText("Customer name")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(customerPhone, { customerPhone = it }, label = { Text(auditText("Contact (optional)")) }, modifier = Modifier.fillMaxWidth())
        Button(
            enabled = customerName.isNotBlank(),
            onClick = {
                scope.launch {
                    db.customerDao().insert(CustomerEntity(name = customerName.trim(), phone = customerPhone.trim()))
                    customerName = ""; customerPhone = ""
                    message = "Customer saved locally."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(auditText("Create customer")) }
        OutlinedTextField(customerSearch, { customerSearch = it }, label = { Text(auditText("Search customers by name or contact")) }, modifier = Modifier.fillMaxWidth())
        TextButton(onClick = { selectedCustomerId = null; selectedDeviceId = null }) { Text(auditText("Show all customers and jobs")) }
        visibleCustomers.forEach { customer ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(customer.name, style = MaterialTheme.typography.titleMedium)
                    Text(if (customer.phone.isBlank()) "No contact supplied" else customer.phone)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            selectedCustomerId = customer.id
                            selectedDeviceId = null
                            linkedSessionId = null
                            editCustomerName = customer.name
                            editCustomerPhone = customer.phone
                        }) { Text(if (selectedCustomerId == customer.id) "Selected" else "Open customer") }
                        TextButton(onClick = { pendingDeleteCustomer = customer }) { Text(auditText("Delete")) }
                    }
                }
            }
        }

        HorizontalDivider()
        Text(auditText("2. Customer devices"), style = MaterialTheme.typography.titleLarge)
        Text(selectedCustomerId?.let { customerById[it]?.name } ?: "Select a customer before adding or viewing linked devices.")
        if (selectedCustomerId != null) {
            OutlinedTextField(editCustomerName, { editCustomerName = it }, label = { Text(auditText("Edit customer name")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(editCustomerPhone, { editCustomerPhone = it }, label = { Text(auditText("Edit customer contact")) }, modifier = Modifier.fillMaxWidth())
            Button(enabled = editCustomerName.isNotBlank(), onClick = {
                scope.launch {
                    val selected = db.customerDao().getById(selectedCustomerId!!)
                    if (selected != null) db.customerDao().update(selected.copy(name = editCustomerName.trim(), phone = editCustomerPhone.trim()))
                    message = "Customer profile updated."
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(auditText("Save customer profile")) }
            OutlinedTextField(manufacturer, { manufacturer = it }, label = { Text(auditText("Manufacturer")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(model, { model = it }, label = { Text(auditText("Device model")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(deviceLabel, { deviceLabel = it }, label = { Text(auditText("Device label (optional)")) }, modifier = Modifier.fillMaxWidth())
            Button(
                enabled = model.isNotBlank(),
                onClick = {
                    scope.launch {
                        val newId = db.deviceDao().insert(
                            DeviceEntity(
                                manufacturer = manufacturer.trim(), model = model.trim(),
                                deviceName = deviceLabel.ifBlank { model }.trim(),
                                androidVersion = Build.VERSION.RELEASE.orEmpty(), sdkVersion = Build.VERSION.SDK_INT,
                                label = deviceLabel.trim(), customerId = selectedCustomerId
                            )
                        )
                        selectedDeviceId = newId
                        model = ""; deviceLabel = ""
                        message = "Device linked to customer."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(auditText("Add device to customer")) }
            OutlinedTextField(deviceSearch, { deviceSearch = it }, label = { Text(auditText("Search linked devices")) }, modifier = Modifier.fillMaxWidth())
            if (visibleDevices.isEmpty()) Text(auditText("No devices match this customer and search."))
            visibleDevices.forEach { device ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${device.manufacturer} ${device.model}", style = MaterialTheme.typography.titleMedium)
                        Text("Label: ${device.label.ifBlank { device.deviceName }} · Android ${device.androidVersion}")
                        OutlinedButton(onClick = { selectedDeviceId = device.id; linkedSessionId = null; editDeviceLabel = device.label }) {
                            Text(if (selectedDeviceId == device.id) "Selected device" else "Use this device")
                        }
                        if (selectedDeviceId == device.id) {
                            OutlinedTextField(editDeviceLabel, { editDeviceLabel = it }, label = { Text(auditText("Edit device label")) }, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                scope.launch {
                                    db.deviceDao().update(device.copy(label = editDeviceLabel.trim(), deviceName = editDeviceLabel.ifBlank { device.model }.trim()))
                                    message = "Device label updated."
                                }
                            }, modifier = Modifier.fillMaxWidth()) { Text(auditText("Save device details")) }
                            TextButton(onClick = { pendingDeleteDevice = device }) { Text(auditText("Delete this device and its history")) }
                            Text(auditText("Inspection history"), style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("ALL", "COMPLETED", "IN_PROGRESS").forEach { filter ->
                                    FilterChip(selected = sessionStatusFilter == filter, onClick = { sessionStatusFilter = filter }, label = { Text(filter.replace("_", " ")) })
                                }
                            }
                            if (visibleSessions.isEmpty()) Text(auditText("No inspection sessions match this filter."))
                            visibleSessions.forEach { session ->
                                Text("Session #${session.id} · ${session.title} · ${if (session.isCompleted) "Complete" else "In progress"}")
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        Text(auditText("3. Service intake and repair jobs"), style = MaterialTheme.typography.titleLarge)
        Text(selectedDeviceId?.let { id -> allDevices.firstOrNull { it.id == id }?.let { "${it.manufacturer} ${it.model}" } } ?: "Select a customer device to open a service job.")
        if (selectedDeviceId != null) {
            OutlinedTextField(jobTitle, { jobTitle = it }, label = { Text(auditText("Job title")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(reportedIssue, { reportedIssue = it }, label = { Text(auditText("Customer-reported issue")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(technician, { technician = it }, label = { Text(auditText("Technician name / label")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(workSummary, { workSummary = it }, label = { Text(auditText("Initial work summary")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(serviceNotes, { serviceNotes = it }, label = { Text(auditText("Service notes")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Box {
                OutlinedButton(onClick = { sessionMenu = true }) {
                    Text(linkedSessionId?.let { "Link inspection #$it" } ?: "Link inspection session (optional)")
                }
                DropdownMenu(expanded = sessionMenu, onDismissRequest = { sessionMenu = false }) {
                    DropdownMenuItem(text = { Text(auditText("No linked inspection")) }, onClick = { linkedSessionId = null; sessionMenu = false })
                    sessionsForDevice.forEach { session ->
                        DropdownMenuItem(text = { Text("Session #${session.id} · ${session.title}") }, onClick = { linkedSessionId = session.id; sessionMenu = false })
                    }
                }
            }
            Button(
                enabled = jobTitle.isNotBlank() && reportedIssue.isNotBlank(),
                onClick = {
                    scope.launch {
                        db.repairRecordDao().insert(
                            RepairRecordEntity(
                                deviceId = selectedDeviceId!!, inspectionId = linkedSessionId,
                                title = jobTitle.trim(), customerReportedIssue = reportedIssue.trim(), notes = serviceNotes.trim(),
                                technician = technician.trim(), workSummary = workSummary.trim(),
                                customerId = selectedCustomerId, status = "OPEN"
                            )
                        )
                        jobTitle = ""; reportedIssue = ""; workSummary = ""; serviceNotes = ""; linkedSessionId = null
                        message = "Service intake saved. Job status: OPEN."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(auditText("Create service job")) }
        }

        OutlinedTextField(jobSearch, { jobSearch = it }, label = { Text(auditText("Search jobs, customers, devices or technician")) }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL", "OPEN", "IN_PROGRESS", "READY", "CLOSED").forEach { status ->
                FilterChip(selected = jobStatusFilter == status, onClick = { jobStatusFilter = status }, label = { Text(status.replace("_", " ")) })
            }
        }
        if (visibleJobs.isEmpty()) Text(auditText("No jobs match the selected search and filters."))
        visibleJobs.forEach { job ->
            val customer = job.customerId?.let { customerById[it] }
            val device = allDevices.firstOrNull { it.id == job.deviceId }
            var editedSummary by remember(job.id, job.workSummary) { mutableStateOf(job.workSummary) }
            var editedTechnician by remember(job.id, job.technician) { mutableStateOf(job.technician) }
            var editedNotes by remember(job.id, job.notes) { mutableStateOf(job.notes) }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(job.title, style = MaterialTheme.typography.titleMedium)
                    Text("${customer?.name ?: "No customer"} · ${device?.manufacturer.orEmpty()} ${device?.model.orEmpty()}")
                    Text("Issue: ${job.customerReportedIssue}")
                    Text("Status: ${job.status.replace("_", " ")} · Updated ${DateFormat.getDateTimeInstance().format(Date(job.updatedAt))}")
                    Text("Technician: ${job.technician.ifBlank { "Not assigned" }}")
                    Text("Linked inspection: ${job.inspectionId?.let { "#$it" } ?: "None"}")
                    OutlinedTextField(editedTechnician, { editedTechnician = it }, label = { Text(auditText("Assigned technician")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(editedSummary, { editedSummary = it }, label = { Text(auditText("Work summary")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    OutlinedTextField(editedNotes, { editedNotes = it }, label = { Text(auditText("Service / handover notes")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Button(onClick = {
                        scope.launch { db.repairRecordDao().update(job.copy(technician = editedTechnician, workSummary = editedSummary, notes = editedNotes, updatedAt = System.currentTimeMillis())) }
                    }, modifier = Modifier.fillMaxWidth()) { Text(auditText("Save job details")) }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val next = when (job.status) {
                            "OPEN" -> "IN_PROGRESS"
                            "IN_PROGRESS" -> "READY"
                            "READY" -> "CLOSED"
                            else -> "CLOSED"
                        }
                        OutlinedButton(enabled = job.status != "CLOSED", onClick = {
                            scope.launch { db.repairRecordDao().update(job.copy(status = next, updatedAt = System.currentTimeMillis())) }
                        }) { Text(if (job.status == "CLOSED") "Closed" else "Move to ${next.replace("_", " ")}") }
                        OutlinedButton(onClick = {
                            scope.launch {
                                try {
                                    shareRepairJobReport(context, db, job)
                                    message = "Customer report opened in Android share sheet."
                                } catch (error: Exception) {
                                    message = "Report export failed: ${error.localizedMessage ?: "unknown error"}"
                                }
                            }
                        }) { Text(auditText("Share report")) }
                    }
                    if (job.acknowledgementAt == null) {
                        TextButton(onClick = {
                            scope.launch {
                                db.repairRecordDao().update(job.copy(acknowledgementAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
                            }
                        }) { Text(auditText("Record customer acknowledgement")) }
                    } else {
                        Text("Customer acknowledgement recorded: ${DateFormat.getDateTimeInstance().format(Date(job.acknowledgementAt))}")
                    }
                    Text(auditText("Acknowledgement records receipt/confirmation only; it is not a legal certification."), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { scope.launch { db.repairRecordDao().deleteById(job.id) } }) { Text(auditText("Delete job record")) }
                }
            }
        }

        HorizontalDivider()
        Text(auditText("4. Technician notes"), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(noteText, { noteText = it }, label = { Text(auditText("Service / handover note")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Button(
            enabled = noteText.isNotBlank() && selectedCustomerId != null,
            onClick = {
                scope.launch {
                    db.technicianNoteDao().insert(TechnicianNoteEntity(customerId = selectedCustomerId, deviceId = selectedDeviceId, note = noteText.trim()))
                    noteText = ""
                    message = "Technician note saved and linked to the selected customer/device."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(auditText("Save linked technician note")) }
        notes.filter { selectedCustomerId == null || it.customerId == selectedCustomerId }.forEach { note ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(note.note)
                    Text("Customer #${note.customerId ?: "—"} · Device #${note.deviceId ?: "—"} · ${DateFormat.getDateTimeInstance().format(Date(note.createdAt))}", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { scope.launch { db.technicianNoteDao().deleteById(note.id) } }) { Text(auditText("Delete note")) }
                }
            }
        }

        Text(auditText(message), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        Text(auditText("All shop records remain local. Customer/device deletion removes linked inspection and service history."), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(60.dp))
    }
}

private suspend fun shareRepairJobReport(context: Context, db: AuditDatabase, job: RepairRecordEntity) {
    val customer = job.customerId?.let { db.customerDao().getById(it) }
    val device = db.deviceDao().getById(job.deviceId)
    val session = job.inspectionId?.let { db.inspectionDao().getById(it) }
    val results = session?.let { db.auditTestRecordDao().getForInspection(it.id) }.orEmpty()
    val lines = buildList {
        add("SMARTPHONE AUDIT by RIDER")
        add("CUSTOMER SERVICE REPORT · Job #${job.id}")
        add("Customer: ${customer?.name ?: "Not linked"}")
        add("Contact: ${customer?.phone?.ifBlank { "Not supplied" } ?: "Not supplied"}")
        add("Device: ${device?.manufacturer.orEmpty()} ${device?.model.orEmpty()}")
        add("Device label: ${device?.label.orEmpty()}")
        add("Job: ${job.title}")
        add("Customer-reported issue: ${job.customerReportedIssue}")
        add("Status: ${job.status}")
        add("Technician: ${job.technician.ifBlank { "Not assigned" }}")
        add("Work summary: ${job.workSummary.ifBlank { "Not supplied" }}")
        add("Service notes: ${job.notes.ifBlank { "None" }}")
        add("Customer acknowledgement: ${job.acknowledgementAt?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: "Not recorded"}")
        add("Linked inspection: ${session?.let { "Session #${it.id} · ${it.title}" } ?: "None"}")
        if (results.isNotEmpty()) {
            add("INSPECTION RESULTS")
            results.forEach { add("${it.testName}: ${it.status} · ${it.measuredValue ?: "—"} ${it.unit.orEmpty()}") }
        }
        add("")
        add("Acknowledgement records receipt/confirmation only; it is not a legal certification.")
        add("This report records checks and service details at a specific time. It is not a manufacturer certificate or guarantee.")
        add("Generated: ${DateFormat.getDateTimeInstance().format(Date())}")
    }
    val pdf = PdfDocument()
    val paint = Paint().apply { textSize = 11f }
    var pageNumber = 1
    var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
    var y = 44f
    lines.flatMap { line -> if (line.isBlank()) listOf("") else line.chunked(86) }.forEach { line ->
        if (y > 800f) {
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            y = 44f
        }
        page.canvas.drawText(line, 36f, y, paint)
        y += 17f
    }
    pdf.finishPage(page)
    val file = File(context.cacheDir, "repair-job-${job.id}.pdf")
    file.outputStream().use { pdf.writeTo(it) }
    pdf.close()
    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(send, "Share customer service report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
