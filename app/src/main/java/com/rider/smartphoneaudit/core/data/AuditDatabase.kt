package com.rider.smartphoneaudit.core.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val manufacturer: String,
    val model: String,
    val deviceName: String,
    val androidVersion: String,
    val sdkVersion: Int,
    val label: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val customerId: Long? = null
)

@Entity(tableName = "inspection_sessions")
data class InspectionSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val title: String,
    val mode: String = "GENERAL",
    val notes: String = "",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(tableName = "audit_test_records")
data class AuditTestRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inspectionId: Long,
    val testId: String,
    val testName: String,
    val category: String,
    val status: String,
    val measuredValue: Double? = null,
    val unit: String? = null,
    val details: String = "",
    val limitation: String = "",
    val evidenceSource: String = "ANDROID_API",
    val confidence: Float = 1f,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "repair_records")
data class RepairRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val inspectionId: Long? = null,
    val title: String,
    val notes: String = "",
    val technician: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val customerId: Long? = null,
    @ColumnInfo(defaultValue = "''") val customerReportedIssue: String = "",
    @ColumnInfo(defaultValue = "''") val workSummary: String = "",
    @ColumnInfo(defaultValue = "'OPEN'") val status: String = "OPEN",
    val acknowledgementAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "technician_notes")
data class TechnicianNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long? = null,
    val deviceId: Long? = null,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)


@Entity(tableName = "report_records")
data class ReportRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inspectionId: Long,
    val reportReference: String,
    val fileName: String,
    val generatedAt: Long = System.currentTimeMillis(),
    val appVersion: String,
    val includeIdentifiers: Boolean,
    val includeNotes: Boolean,
    val includeMeasurements: Boolean,
    val qrPayload: String
)

@Entity(tableName = "comparison_records")
data class ComparisonRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val beforeInspectionId: Long,
    val afterInspectionId: Long,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val summary: String = ""
)

@Entity(tableName = "retest_reminders")
data class RetestReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val inspectionId: Long,
    val dueAt: Long,
    @ColumnInfo(defaultValue = "''") val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Dao
interface DeviceDao {
    @Insert suspend fun insert(entity: DeviceEntity): Long
    @Update suspend fun update(entity: DeviceEntity)
    @Query("SELECT * FROM devices ORDER BY createdAt DESC") fun observeAll(): Flow<List<DeviceEntity>>
    @Query("SELECT * FROM devices") suspend fun getAll(): List<DeviceEntity>
    @Query("SELECT * FROM devices WHERE id = :id") suspend fun getById(id: Long): DeviceEntity?
    @Query("SELECT * FROM devices WHERE customerId = :customerId ORDER BY createdAt DESC") fun observeForCustomer(customerId: Long): Flow<List<DeviceEntity>>
    @Query("SELECT * FROM devices WHERE customerId = :customerId ORDER BY createdAt DESC") suspend fun getForCustomer(customerId: Long): List<DeviceEntity>
    @Query("DELETE FROM devices WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM devices") suspend fun deleteAll()
}

@Dao
interface CustomerDao {
    @Insert suspend fun insert(entity: CustomerEntity): Long
    @Update suspend fun update(entity: CustomerEntity)
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<CustomerEntity>>
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE") suspend fun getAll(): List<CustomerEntity>
    @Query("SELECT * FROM customers WHERE id = :id") suspend fun getById(id: Long): CustomerEntity?
    @Query("DELETE FROM customers WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM customers") suspend fun deleteAll()
}

@Dao
interface InspectionDao {
    @Insert suspend fun insert(entity: InspectionSessionEntity): Long
    @Update suspend fun update(entity: InspectionSessionEntity)
    @Query("SELECT * FROM inspection_sessions ORDER BY createdAt DESC") fun observeAll(): Flow<List<InspectionSessionEntity>>
    @Query("SELECT * FROM inspection_sessions") suspend fun getAll(): List<InspectionSessionEntity>
    @Query("SELECT * FROM inspection_sessions WHERE id = :id") suspend fun getById(id: Long): InspectionSessionEntity?
    @Query("SELECT * FROM inspection_sessions WHERE deviceId = :deviceId ORDER BY createdAt DESC") fun observeForDevice(deviceId: Long): Flow<List<InspectionSessionEntity>>
    @Query("SELECT * FROM inspection_sessions WHERE deviceId = :deviceId ORDER BY createdAt DESC") suspend fun getForDevice(deviceId: Long): List<InspectionSessionEntity>
    @Query("DELETE FROM inspection_sessions WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM inspection_sessions WHERE deviceId = :deviceId") suspend fun deleteForDevice(deviceId: Long)
    @Query("DELETE FROM inspection_sessions") suspend fun deleteAll()
}

@Dao
interface AuditTestRecordDao {
    @Insert suspend fun insert(entity: AuditTestRecordEntity): Long
    @Query("SELECT * FROM audit_test_records WHERE inspectionId = :inspectionId ORDER BY timestamp") fun observeForInspection(inspectionId: Long): Flow<List<AuditTestRecordEntity>>
    @Query("SELECT * FROM audit_test_records WHERE inspectionId = :inspectionId ORDER BY timestamp") suspend fun getForInspection(inspectionId: Long): List<AuditTestRecordEntity>
    @Query("SELECT * FROM audit_test_records") suspend fun getAll(): List<AuditTestRecordEntity>
    @Query("SELECT * FROM audit_test_records ORDER BY timestamp DESC") fun observeAll(): Flow<List<AuditTestRecordEntity>>
    @Query("DELETE FROM audit_test_records WHERE inspectionId = :inspectionId") suspend fun deleteForInspection(inspectionId: Long)
    @Query("DELETE FROM audit_test_records") suspend fun deleteAll()
}

@Dao
interface RepairRecordDao {
    @Insert suspend fun insert(entity: RepairRecordEntity): Long
    @Update suspend fun update(entity: RepairRecordEntity)
    @Query("SELECT * FROM repair_records ORDER BY updatedAt DESC, createdAt DESC") fun observeAll(): Flow<List<RepairRecordEntity>>
    @Query("SELECT * FROM repair_records") suspend fun getAll(): List<RepairRecordEntity>
    @Query("SELECT * FROM repair_records WHERE id = :id") suspend fun getById(id: Long): RepairRecordEntity?
    @Query("DELETE FROM repair_records WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM repair_records WHERE deviceId = :deviceId") suspend fun deleteForDevice(deviceId: Long)
    @Query("DELETE FROM repair_records") suspend fun deleteAll()
}

@Dao
interface TechnicianNoteDao {
    @Insert suspend fun insert(entity: TechnicianNoteEntity): Long
    @Query("SELECT * FROM technician_notes ORDER BY createdAt DESC") fun observeAll(): Flow<List<TechnicianNoteEntity>>
    @Query("SELECT * FROM technician_notes") suspend fun getAll(): List<TechnicianNoteEntity>
    @Query("DELETE FROM technician_notes WHERE customerId = :customerId") suspend fun deleteForCustomer(customerId: Long)
    @Query("DELETE FROM technician_notes WHERE deviceId = :deviceId") suspend fun deleteForDevice(deviceId: Long)
    @Query("DELETE FROM technician_notes WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM technician_notes") suspend fun deleteAll()
}


@Dao
interface ReportRecordDao {
    @Insert suspend fun insert(entity: ReportRecordEntity): Long
    @Query("SELECT * FROM report_records ORDER BY generatedAt DESC") fun observeAll(): Flow<List<ReportRecordEntity>>
    @Query("SELECT * FROM report_records") suspend fun getAll(): List<ReportRecordEntity>
    @Query("DELETE FROM report_records") suspend fun deleteAll()
}

@Dao
interface ComparisonRecordDao {
    @Insert suspend fun insert(entity: ComparisonRecordEntity): Long
    @Query("SELECT * FROM comparison_records ORDER BY createdAt DESC") fun observeAll(): Flow<List<ComparisonRecordEntity>>
    @Query("SELECT * FROM comparison_records") suspend fun getAll(): List<ComparisonRecordEntity>
    @Query("DELETE FROM comparison_records") suspend fun deleteAll()
}

@Dao
interface RetestReminderDao {
    @Insert suspend fun insert(entity: RetestReminderEntity): Long
    @Update suspend fun update(entity: RetestReminderEntity)
    @Query("SELECT * FROM retest_reminders ORDER BY dueAt ASC") fun observeAll(): Flow<List<RetestReminderEntity>>
    @Query("SELECT * FROM retest_reminders") suspend fun getAll(): List<RetestReminderEntity>
    @Query("DELETE FROM retest_reminders") suspend fun deleteAll()
}

@Database(
    entities = [CustomerEntity::class, DeviceEntity::class, InspectionSessionEntity::class,
        AuditTestRecordEntity::class, RepairRecordEntity::class, TechnicianNoteEntity::class,
        ReportRecordEntity::class, ComparisonRecordEntity::class, RetestReminderEntity::class],
    version = 3,
    exportSchema = true
)
abstract class AuditDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun customerDao(): CustomerDao
    abstract fun inspectionDao(): InspectionDao
    abstract fun auditTestRecordDao(): AuditTestRecordDao
    abstract fun repairRecordDao(): RepairRecordDao
    abstract fun technicianNoteDao(): TechnicianNoteDao
    abstract fun reportRecordDao(): ReportRecordDao
    abstract fun comparisonRecordDao(): ComparisonRecordDao
    abstract fun retestReminderDao(): RetestReminderDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE devices ADD COLUMN customerId INTEGER")
                database.execSQL("ALTER TABLE repair_records ADD COLUMN customerId INTEGER")
                database.execSQL("ALTER TABLE repair_records ADD COLUMN customerReportedIssue TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE repair_records ADD COLUMN workSummary TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE repair_records ADD COLUMN status TEXT NOT NULL DEFAULT 'OPEN'")
                database.execSQL("ALTER TABLE repair_records ADD COLUMN acknowledgementAt INTEGER")
                database.execSQL("ALTER TABLE repair_records ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                database.execSQL("UPDATE repair_records SET updatedAt = createdAt WHERE updatedAt = 0")
            }
        }


        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS report_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, inspectionId INTEGER NOT NULL, reportReference TEXT NOT NULL, fileName TEXT NOT NULL, generatedAt INTEGER NOT NULL, appVersion TEXT NOT NULL, includeIdentifiers INTEGER NOT NULL, includeNotes INTEGER NOT NULL, includeMeasurements INTEGER NOT NULL, qrPayload TEXT NOT NULL)")
                database.execSQL("CREATE TABLE IF NOT EXISTS comparison_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deviceId INTEGER NOT NULL, beforeInspectionId INTEGER NOT NULL, afterInspectionId INTEGER NOT NULL, createdAt INTEGER NOT NULL, summary TEXT NOT NULL DEFAULT '')")
                database.execSQL("CREATE TABLE IF NOT EXISTS retest_reminders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deviceId INTEGER NOT NULL, inspectionId INTEGER NOT NULL, dueAt INTEGER NOT NULL, note TEXT NOT NULL DEFAULT '', createdAt INTEGER NOT NULL, completedAt INTEGER)")
            }
        }

        @Volatile private var INSTANCE: AuditDatabase? = null
        fun getInstance(context: Context): AuditDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, AuditDatabase::class.java, "smartphone_audit.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
    }
}
