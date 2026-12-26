package com.rider.smartphoneaudit.core.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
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
    val createdAt: Long = System.currentTimeMillis()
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
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "technician_notes")
data class TechnicianNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long? = null,
    val deviceId: Long? = null,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface DeviceDao {
    @Insert suspend fun insert(entity: DeviceEntity): Long
    @Query("SELECT * FROM devices ORDER BY createdAt DESC") fun observeAll(): Flow<List<DeviceEntity>>
    @Query("SELECT * FROM devices WHERE id = :id") suspend fun getById(id: Long): DeviceEntity?
}

@Dao
interface CustomerDao {
    @Insert suspend fun insert(entity: CustomerEntity): Long
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<CustomerEntity>>
}

@Dao
interface InspectionDao {
    @Insert suspend fun insert(entity: InspectionSessionEntity): Long
    @Update suspend fun update(entity: InspectionSessionEntity)
    @Query("SELECT * FROM inspection_sessions ORDER BY createdAt DESC") fun observeAll(): Flow<List<InspectionSessionEntity>>
    @Query("SELECT * FROM inspection_sessions WHERE id = :id") suspend fun getById(id: Long): InspectionSessionEntity?
    @Query("SELECT * FROM inspection_sessions WHERE deviceId = :deviceId ORDER BY createdAt DESC") fun observeForDevice(deviceId: Long): Flow<List<InspectionSessionEntity>>
}

@Dao
interface AuditTestRecordDao {
    @Insert suspend fun insert(entity: AuditTestRecordEntity): Long
    @Query("SELECT * FROM audit_test_records WHERE inspectionId = :inspectionId ORDER BY timestamp") fun observeForInspection(inspectionId: Long): Flow<List<AuditTestRecordEntity>>
    @Query("SELECT * FROM audit_test_records WHERE inspectionId = :inspectionId ORDER BY timestamp") suspend fun getForInspection(inspectionId: Long): List<AuditTestRecordEntity>
}

@Dao
interface RepairRecordDao {
    @Insert suspend fun insert(entity: RepairRecordEntity): Long
    @Query("SELECT * FROM repair_records ORDER BY createdAt DESC") fun observeAll(): Flow<List<RepairRecordEntity>>
}

@Dao
interface TechnicianNoteDao {
    @Insert suspend fun insert(entity: TechnicianNoteEntity): Long
    @Query("SELECT * FROM technician_notes ORDER BY createdAt DESC") fun observeAll(): Flow<List<TechnicianNoteEntity>>
}

@Database(
    entities = [CustomerEntity::class, DeviceEntity::class, InspectionSessionEntity::class,
        AuditTestRecordEntity::class, RepairRecordEntity::class, TechnicianNoteEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AuditDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun customerDao(): CustomerDao
    abstract fun inspectionDao(): InspectionDao
    abstract fun auditTestRecordDao(): AuditTestRecordDao
    abstract fun repairRecordDao(): RepairRecordDao
    abstract fun technicianNoteDao(): TechnicianNoteDao

    companion object {
        @Volatile private var INSTANCE: AuditDatabase? = null
        fun getInstance(context: Context): AuditDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, AuditDatabase::class.java, "smartphone_audit.db"
                ).build().also { INSTANCE = it }
            }
    }
}
