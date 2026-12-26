package com.rider.smartphoneaudit.core.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class BackupRestoreMode { MERGE, REPLACE }

data class BackupRestoreResult(val customers: Int, val devices: Int, val sessions: Int, val tests: Int, val repairs: Int, val notes: Int)

object LocalBackupManager {
    private const val FORMAT = "com.rider.smartphoneaudit.local-backup"
    private const val VERSION = 2
    private const val MAX_RECORDS_PER_TABLE = 20000

    suspend fun exportJson(database: AuditDatabase): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", VERSION)
            .put("createdAt", System.currentTimeMillis())
            .put("app", "SMARTPHONE AUDIT by RIDER")
        root.put("customers", JSONArray().apply { database.customerDao().getAll().forEach { put(it.toJson()) } })
        root.put("devices", JSONArray().apply { database.deviceDao().getAll().forEach { put(it.toJson()) } })
        root.put("sessions", JSONArray().apply { database.inspectionDao().getAll().forEach { put(it.toJson()) } })
        root.put("tests", JSONArray().apply { database.auditTestRecordDao().getAll().forEach { put(it.toJson()) } })
        root.put("repairs", JSONArray().apply { database.repairRecordDao().getAll().forEach { put(it.toJson()) } })
        root.put("notes", JSONArray().apply { database.technicianNoteDao().getAll().forEach { put(it.toJson()) } })
        root.put("reports", JSONArray().apply { database.reportRecordDao().getAll().forEach { put(it.toJson()) } })
        root.put("comparisons", JSONArray().apply { database.comparisonRecordDao().getAll().forEach { put(it.toJson()) } })
        root.put("reminders", JSONArray().apply { database.retestReminderDao().getAll().forEach { put(it.toJson()) } })
        root.toString(2)
    }

    suspend fun restoreJson(database: AuditDatabase, json: String, mode: BackupRestoreMode): BackupRestoreResult = withContext(Dispatchers.IO) {
        val backup = validateAndParse(json)
        database.withTransaction {
            if (mode == BackupRestoreMode.REPLACE) clearAll(database)
            val customerIds = mutableMapOf<Long, Long>()
            backup.customers.forEach { old ->
                val inserted = database.customerDao().insert(if (mode == BackupRestoreMode.REPLACE) old else old.copy(id = 0))
                customerIds[old.id] = inserted
            }
            val deviceIds = mutableMapOf<Long, Long>()
            backup.devices.forEach { old ->
                val entity = old.copy(
                    id = if (mode == BackupRestoreMode.REPLACE) old.id else 0,
                    customerId = old.customerId?.let { customerIds[it] }
                )
                deviceIds[old.id] = database.deviceDao().insert(entity)
            }
            val sessionIds = mutableMapOf<Long, Long>()
            backup.sessions.forEach { old ->
                sessionIds[old.id] = database.inspectionDao().insert(
                    old.copy(id = if (mode == BackupRestoreMode.REPLACE) old.id else 0, deviceId = deviceIds.getValue(old.deviceId))
                )
            }
            backup.tests.forEach { old ->
                database.auditTestRecordDao().insert(
                    old.copy(id = if (mode == BackupRestoreMode.REPLACE) old.id else 0, inspectionId = sessionIds.getValue(old.inspectionId))
                )
            }
            backup.repairs.forEach { old ->
                database.repairRecordDao().insert(
                    old.copy(
                        id = if (mode == BackupRestoreMode.REPLACE) old.id else 0,
                        deviceId = deviceIds.getValue(old.deviceId),
                        customerId = old.customerId?.let { customerIds[it] },
                        inspectionId = old.inspectionId?.let { sessionIds[it] }
                    )
                )
            }
            backup.notes.forEach { old ->
                database.technicianNoteDao().insert(
                    old.copy(
                        id = if (mode == BackupRestoreMode.REPLACE) old.id else 0,
                        customerId = old.customerId?.let { customerIds[it] },
                        deviceId = old.deviceId?.let { deviceIds[it] }
                    )
                )
            }
            backup.reports.forEach { old ->
                database.reportRecordDao().insert(old.copy(id = if (mode == BackupRestoreMode.REPLACE) old.id else 0, inspectionId = sessionIds.getValue(old.inspectionId)))
            }
            backup.comparisons.forEach { old ->
                database.comparisonRecordDao().insert(old.copy(
                    id = if (mode == BackupRestoreMode.REPLACE) old.id else 0,
                    deviceId = deviceIds.getValue(old.deviceId),
                    beforeInspectionId = sessionIds.getValue(old.beforeInspectionId),
                    afterInspectionId = sessionIds.getValue(old.afterInspectionId)
                ))
            }
            backup.reminders.forEach { old ->
                database.retestReminderDao().insert(old.copy(
                    id = if (mode == BackupRestoreMode.REPLACE) old.id else 0,
                    deviceId = deviceIds.getValue(old.deviceId),
                    inspectionId = sessionIds.getValue(old.inspectionId)
                ))
            }
        }
        BackupRestoreResult(backup.customers.size, backup.devices.size, backup.sessions.size, backup.tests.size, backup.repairs.size, backup.notes.size)
    }

    private suspend fun clearAll(database: AuditDatabase) {
        database.reportRecordDao().deleteAll()
        database.comparisonRecordDao().deleteAll()
        database.retestReminderDao().deleteAll()
        database.auditTestRecordDao().deleteAll()
        database.repairRecordDao().deleteAll()
        database.technicianNoteDao().deleteAll()
        database.inspectionDao().deleteAll()
        database.deviceDao().deleteAll()
        database.customerDao().deleteAll()
    }

    private data class BackupData(
        val customers: List<CustomerEntity>,
        val devices: List<DeviceEntity>,
        val sessions: List<InspectionSessionEntity>,
        val tests: List<AuditTestRecordEntity>,
        val repairs: List<RepairRecordEntity>,
        val notes: List<TechnicianNoteEntity>,
        val reports: List<ReportRecordEntity>,
        val comparisons: List<ComparisonRecordEntity>,
        val reminders: List<RetestReminderEntity>
    )

    private fun validateAndParse(raw: String): BackupData {
        require(raw.length <= 20_000_000) { "Backup file is too large." }
        val root = JSONObject(raw)
        require(root.optString("format") == FORMAT) { "This is not a Smartphone Audit backup." }
        val schemaVersion = root.optInt("schemaVersion", -1)
        require(schemaVersion in 1..VERSION) { "Unsupported backup version." }
        fun array(name: String): JSONArray {
            require(root.has(name) && root.opt(name) is JSONArray) { "Backup is missing the $name table." }
            return root.getJSONArray(name).also { require(it.length() <= MAX_RECORDS_PER_TABLE) { "Too many $name records." } }
        }
        val customers = array("customers").objects().map { CustomerEntity(it.id(), it.requiredString("name"), it.string("phone"), it.long("createdAt")) }
        val devices = array("devices").objects().map {
            DeviceEntity(it.id(), it.requiredString("manufacturer"), it.requiredString("model"), it.requiredString("deviceName"),
                it.requiredString("androidVersion"), it.getInt("sdkVersion"), it.string("label"), it.long("createdAt"), it.nullableLong("customerId"))
        }
        val sessions = array("sessions").objects().map {
            InspectionSessionEntity(it.id(), it.getLong("deviceId"), it.requiredString("title"), it.string("mode"),
                it.string("notes"), it.getBoolean("isCompleted"), it.long("createdAt"), it.nullableLong("completedAt"))
        }
        val tests = array("tests").objects().map {
            AuditTestRecordEntity(it.id(), it.getLong("inspectionId"), it.requiredString("testId"), it.requiredString("testName"),
                it.requiredString("category"), it.requiredString("status"), it.nullableDouble("measuredValue"), it.nullableString("unit"),
                it.string("details"), it.string("limitation"), it.string("evidenceSource"), it.float("confidence"), it.long("timestamp"))
        }
        val repairs = array("repairs").objects().map {
            RepairRecordEntity(it.id(), it.getLong("deviceId"), it.nullableLong("inspectionId"), it.requiredString("title"),
                it.string("notes"), it.string("technician"), it.long("createdAt"), it.nullableLong("customerId"),
                it.string("customerReportedIssue"), it.string("workSummary"), it.string("status"), it.nullableLong("acknowledgementAt"), it.long("updatedAt"))
        }
        val notes = array("notes").objects().map {
            TechnicianNoteEntity(it.id(), it.nullableLong("customerId"), it.nullableLong("deviceId"), it.requiredString("note"), it.long("createdAt"))
        }
        fun optionalArray(name: String): JSONArray = if (root.has(name) && root.opt(name) is JSONArray) root.getJSONArray(name) else JSONArray()
        val reports = optionalArray("reports").objects().map {
            ReportRecordEntity(it.id(), it.getLong("inspectionId"), it.requiredString("reportReference"), it.requiredString("fileName"),
                it.long("generatedAt"), it.requiredString("appVersion"), it.getBoolean("includeIdentifiers"), it.getBoolean("includeNotes"),
                it.getBoolean("includeMeasurements"), it.requiredString("qrPayload"))
        }
        val comparisons = optionalArray("comparisons").objects().map {
            ComparisonRecordEntity(it.id(), it.getLong("deviceId"), it.getLong("beforeInspectionId"), it.getLong("afterInspectionId"),
                it.long("createdAt"), it.string("summary"))
        }
        val reminders = optionalArray("reminders").objects().map {
            RetestReminderEntity(it.id(), it.getLong("deviceId"), it.getLong("inspectionId"), it.getLong("dueAt"),
                it.string("note"), it.long("createdAt"), it.nullableLong("completedAt"))
        }
        fun uniqueIds(ids: List<Long>, table: String) {
            require(ids.all { it > 0 } && ids.distinct().size == ids.size) { "Invalid or duplicate IDs in $table." }
        }
        uniqueIds(customers.map { it.id }, "customers")
        uniqueIds(devices.map { it.id }, "devices")
        uniqueIds(sessions.map { it.id }, "sessions")
        uniqueIds(tests.map { it.id }, "tests")
        uniqueIds(repairs.map { it.id }, "repairs")
        uniqueIds(notes.map { it.id }, "notes")
        uniqueIds(reports.map { it.id }, "reports")
        uniqueIds(comparisons.map { it.id }, "comparisons")
        uniqueIds(reminders.map { it.id }, "reminders")
        val customerIds = customers.map { it.id }.toSet()
        val deviceById = devices.associateBy { it.id }
        val deviceIds = deviceById.keys
        val sessionById = sessions.associateBy { it.id }
        val sessionIds = sessionById.keys
        require(devices.all { it.customerId == null || it.customerId in customerIds }) { "A device references a missing customer." }
        require(sessions.all { it.deviceId in deviceIds }) { "An inspection references a missing device." }
        require(tests.all { it.inspectionId in sessionIds }) { "A test result references a missing inspection." }
        require(repairs.all { it.deviceId in deviceIds && (it.customerId == null || it.customerId in customerIds) &&
            (it.inspectionId == null || (it.inspectionId in sessionIds && sessionById.getValue(it.inspectionId).deviceId == it.deviceId)) }) {
            "A repair record contains an invalid customer, device or inspection reference."
        }
        require(notes.all { (it.customerId == null || it.customerId in customerIds) && (it.deviceId == null || it.deviceId in deviceIds) }) {
            "A technician note references a missing customer or device."
        }
        require(reports.all { it.inspectionId in sessionIds }) { "A report references a missing inspection." }
        require(comparisons.all { it.deviceId in deviceIds && it.beforeInspectionId in sessionIds && it.afterInspectionId in sessionIds &&
            sessionById.getValue(it.beforeInspectionId).deviceId == it.deviceId && sessionById.getValue(it.afterInspectionId).deviceId == it.deviceId }) {
            "A comparison references an invalid device or inspection."
        }
        require(reminders.all { it.deviceId in deviceIds && it.inspectionId in sessionIds && sessionById.getValue(it.inspectionId).deviceId == it.deviceId }) {
            "A retest reminder references an invalid device or inspection."
        }
        require(customers.all { it.name.isNotBlank() } && repairs.all { it.title.isNotBlank() } && notes.all { it.note.isNotBlank() }) {
            "Backup contains an empty required field."
        }
        return BackupData(customers, devices, sessions, tests, repairs, notes, reports, comparisons, reminders)
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.id() = getLong("id").also { require(it > 0) }
    private fun JSONObject.requiredString(key: String) = getString(key).also { require(it.isNotBlank()) }
    private fun JSONObject.string(key: String) = optString(key, "")
    private fun JSONObject.long(key: String) = if (has(key) && !isNull(key)) getLong(key) else 0L
    private fun JSONObject.nullableLong(key: String): Long? = if (!has(key) || isNull(key)) null else getLong(key)
    private fun JSONObject.nullableDouble(key: String): Double? = if (!has(key) || isNull(key)) null else getDouble(key)
    private fun JSONObject.nullableString(key: String): String? = if (!has(key) || isNull(key)) null else getString(key)
    private fun JSONObject.float(key: String) = optDouble(key, 1.0).toFloat()

    private fun CustomerEntity.toJson() = JSONObject().put("id", id).put("name", name).put("phone", phone).put("createdAt", createdAt)
    private fun DeviceEntity.toJson() = JSONObject().put("id", id).put("manufacturer", manufacturer).put("model", model)
        .put("deviceName", deviceName).put("androidVersion", androidVersion).put("sdkVersion", sdkVersion)
        .put("label", label).put("createdAt", createdAt).put("customerId", customerId ?: JSONObject.NULL)
    private fun InspectionSessionEntity.toJson() = JSONObject().put("id", id).put("deviceId", deviceId).put("title", title)
        .put("mode", mode).put("notes", notes).put("isCompleted", isCompleted).put("createdAt", createdAt)
        .put("completedAt", completedAt ?: JSONObject.NULL)
    private fun AuditTestRecordEntity.toJson() = JSONObject().put("id", id).put("inspectionId", inspectionId).put("testId", testId)
        .put("testName", testName).put("category", category).put("status", status)
        .put("measuredValue", measuredValue ?: JSONObject.NULL).put("unit", unit ?: JSONObject.NULL)
        .put("details", details).put("limitation", limitation).put("evidenceSource", evidenceSource)
        .put("confidence", confidence).put("timestamp", timestamp)
    private fun RepairRecordEntity.toJson() = JSONObject().put("id", id).put("deviceId", deviceId)
        .put("inspectionId", inspectionId ?: JSONObject.NULL).put("title", title).put("notes", notes)
        .put("technician", technician).put("createdAt", createdAt).put("customerId", customerId ?: JSONObject.NULL)
        .put("customerReportedIssue", customerReportedIssue).put("workSummary", workSummary).put("status", status)
        .put("acknowledgementAt", acknowledgementAt ?: JSONObject.NULL).put("updatedAt", updatedAt)
    private fun TechnicianNoteEntity.toJson() = JSONObject().put("id", id).put("customerId", customerId ?: JSONObject.NULL)
        .put("deviceId", deviceId ?: JSONObject.NULL).put("note", note).put("createdAt", createdAt)
    private fun ReportRecordEntity.toJson() = JSONObject().put("id", id).put("inspectionId", inspectionId)
        .put("reportReference", reportReference).put("fileName", fileName).put("generatedAt", generatedAt)
        .put("appVersion", appVersion).put("includeIdentifiers", includeIdentifiers).put("includeNotes", includeNotes)
        .put("includeMeasurements", includeMeasurements).put("qrPayload", qrPayload)
    private fun ComparisonRecordEntity.toJson() = JSONObject().put("id", id).put("deviceId", deviceId)
        .put("beforeInspectionId", beforeInspectionId).put("afterInspectionId", afterInspectionId)
        .put("createdAt", createdAt).put("summary", summary)
    private fun RetestReminderEntity.toJson() = JSONObject().put("id", id).put("deviceId", deviceId)
        .put("inspectionId", inspectionId).put("dueAt", dueAt).put("note", note).put("createdAt", createdAt)
        .put("completedAt", completedAt ?: JSONObject.NULL)
}
