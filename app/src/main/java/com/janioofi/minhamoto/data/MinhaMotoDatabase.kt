package com.janioofi.minhamoto.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val make: String,
    val model: String,
    val manufactureYear: Int,
    val modelYear: Int,
    val currentOdometerKm: Int? = null,
    val active: Boolean = false,
    val createdAt: String = nowIso(),
    val updatedAt: String = nowIso()
)

@Entity(
    tableName = "records",
    indices = [Index("vehicleId"), Index("occurredAt"), Index("type")],
    foreignKeys = [ForeignKey(
        entity = VehicleEntity::class,
        parentColumns = ["id"],
        childColumns = ["vehicleId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class RecordEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String,
    val type: String,
    val category: String,
    val occurredAt: String,
    val odometerKm: Int,
    val amountCents: Long,
    val description: String,
    val notes: String = "",
    val fuelType: String? = null,
    val liters: Double? = null,
    val stationName: String? = null,
    val fullTank: Boolean? = null,
    val workshop: String? = null,
    val laborAmountCents: Long? = null,
    val warrantyUntil: String? = null,
    val nextDueDate: String? = null,
    val nextDueOdometerKm: Int? = null,
    val dueDate: String? = null,
    val paidAt: String? = null,
    val paymentStatus: String? = null,
    val issuer: String? = null,
    val documentNumber: String? = null,
    val attachmentUri: String? = null,
    val createdAt: String = nowIso(),
    val updatedAt: String = nowIso(),
    val deletedAt: String? = null,
    val syncStatus: String = "LOCAL"
)

@Entity(
    tableName = "maintenance_items",
    indices = [Index("recordId")],
    foreignKeys = [ForeignKey(
        entity = RecordEntity::class,
        parentColumns = ["id"],
        childColumns = ["recordId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class MaintenanceItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val recordId: String,
    val description: String,
    val brand: String = "",
    val reference: String = "",
    val quantity: Double = 1.0,
    val unitCostCents: Long
)

@Entity(
    tableName = "reminders",
    indices = [Index("vehicleId")],
    foreignKeys = [ForeignKey(
        entity = VehicleEntity::class,
        parentColumns = ["id"],
        childColumns = ["vehicleId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class ReminderEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String,
    val title: String,
    val description: String = "",
    val dueDate: String? = null,
    val dueOdometerKm: Int? = null,
    val leadDays: Int = 0,
    val leadKm: Int = 0,
    val status: String = "FUTURE",
    val createdAt: String = nowIso(),
    @ColumnInfo(defaultValue = "''")
    val updatedAt: String = nowIso()
)

@Entity(
    tableName = "attachments",
    indices = [Index("recordId")],
    foreignKeys = [ForeignKey(
        entity = RecordEntity::class,
        parentColumns = ["id"],
        childColumns = ["recordId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class AttachmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val recordId: String,
    val localUri: String,
    val driveFileId: String? = null,
    val fileName: String,
    val mimeType: String,
    val uploadStatus: String = "LOCAL"
)

@Entity(tableName = "sync_operations")
data class SyncOperationEntity(
    @PrimaryKey val operationId: String = UUID.randomUUID().toString(),
    val entity: String,
    val entityId: String,
    val operation: String,
    val payload: String,
    val attempts: Int = 0,
    val nextAttemptAt: String? = null,
    val lastError: String? = null,
    val status: String = "PENDING"
)

@Dao
interface MinhaMotoDao {
    @Query("SELECT * FROM vehicles ORDER BY createdAt")
    fun observeVehicles(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles ORDER BY createdAt")
    suspend fun allVehicles(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles WHERE active = 1 LIMIT 1")
    fun observeActiveVehicle(): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicles WHERE active = 1 LIMIT 1")
    suspend fun activeVehicle(): VehicleEntity?

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun vehicle(id: String): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVehicle(vehicle: VehicleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreVehicle(vehicle: VehicleEntity)

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Query("UPDATE vehicles SET active = 0")
    suspend fun clearActiveVehicle()

    @Query("UPDATE vehicles SET active = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun activateVehicle(id: String, updatedAt: String = nowIso())

    @Query("SELECT * FROM records WHERE vehicleId = :vehicleId AND deletedAt IS NULL ORDER BY occurredAt DESC")
    fun observeRecords(vehicleId: String): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE vehicleId = :vehicleId AND deletedAt IS NULL ORDER BY occurredAt DESC")
    suspend fun records(vehicleId: String): List<RecordEntity>

    @Query("SELECT * FROM records ORDER BY updatedAt")
    suspend fun allRecordsForSync(): List<RecordEntity>

    @Query("SELECT * FROM records WHERE id = :id LIMIT 1")
    suspend fun record(id: String): RecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: RecordEntity)

    @Update
    suspend fun updateRecord(record: RecordEntity)

    @Query("UPDATE records SET deletedAt = :deletedAt, updatedAt = :deletedAt, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDeleteRecord(id: String, deletedAt: String = nowIso())

    @Query("SELECT MAX(odometerKm) FROM records WHERE vehicleId = :vehicleId AND deletedAt IS NULL")
    suspend fun latestRecordOdometer(vehicleId: String): Int?

    @Query("SELECT * FROM maintenance_items WHERE recordId = :recordId")
    suspend fun itemsForRecord(recordId: String): List<MaintenanceItemEntity>

    @Query("SELECT * FROM maintenance_items ORDER BY recordId")
    suspend fun allMaintenanceItems(): List<MaintenanceItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaintenanceItems(items: List<MaintenanceItemEntity>)

    @Query("DELETE FROM maintenance_items WHERE recordId = :recordId")
    suspend fun deleteMaintenanceItems(recordId: String)

    @Query("SELECT * FROM reminders WHERE vehicleId = :vehicleId ORDER BY dueDate, dueOdometerKm")
    fun observeReminders(vehicleId: String): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY createdAt")
    suspend fun allReminders(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity)

    @Query("UPDATE reminders SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateReminderStatus(id: String, status: String, updatedAt: String = nowIso())

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: AttachmentEntity)

    @Query("SELECT * FROM attachments WHERE recordId = :recordId LIMIT 1")
    suspend fun attachmentForRecord(recordId: String): AttachmentEntity?

    @Query("DELETE FROM attachments WHERE recordId = :recordId")
    suspend fun deleteAttachmentsForRecord(recordId: String)

    @androidx.room.Update
    suspend fun updateAttachment(attachment: AttachmentEntity)

    @Query("SELECT * FROM attachments ORDER BY recordId")
    suspend fun allAttachments(): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(operation: SyncOperationEntity)

    @Query("SELECT * FROM sync_operations WHERE status = 'PENDING' ORDER BY nextAttemptAt")
    suspend fun pendingSyncOperations(): List<SyncOperationEntity>

    @Query("UPDATE sync_operations SET status = 'DONE', lastError = NULL WHERE status = 'PENDING'")
    suspend fun completePendingSyncOperations()

    @Query("UPDATE records SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markRecordsSynced()

    @Query("SELECT COUNT(*) FROM records WHERE vehicleId = :vehicleId AND deletedAt IS NULL")
    fun observeRecordCount(vehicleId: String): Flow<Int>
}

@Database(
    entities = [
        VehicleEntity::class,
        RecordEntity::class,
        MaintenanceItemEntity::class,
        ReminderEntity::class,
        AttachmentEntity::class,
        SyncOperationEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MinhaMotoDatabase : RoomDatabase() {
    abstract fun dao(): MinhaMotoDao

    companion object {
        @Volatile private var instance: MinhaMotoDatabase? = null

        fun get(context: Context): MinhaMotoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MinhaMotoDatabase::class.java,
                    "minha-moto.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reminders ADD COLUMN updatedAt TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}

suspend fun MinhaMotoDatabase.selectVehicle(id: String) {
    withTransaction {
        dao().clearActiveVehicle()
        dao().activateVehicle(id)
    }
}

fun nowIso(): String = java.time.Instant.now().toString()
