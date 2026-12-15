package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_users")
data class LocalUserEntity(
    @PrimaryKey val id: String,
    val loginId: String,
    val name: String,
    val phone: String,
    val designation: String,
    val photoUrl: String,
    val role: String, // ADMIN or EMPLOYEE
    val isActive: Boolean,
    val passwordHash: String,
    val passwordSalt: String,
    val joinedDate: String
)

@Entity(tableName = "local_targets")
data class LocalTargetEntity(
    @PrimaryKey val employeeId: String,
    val dailyVisitTarget: Int,
    val dailyOrderTarget: Int,
    val weeklyVisitTarget: Int,
    val weeklyOrderTarget: Int,
    val monthlyVisitTarget: Int,
    val monthlyOrderTarget: Int
)

@Entity(tableName = "local_leaves")
data class LocalLeaveEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val fromDate: String,
    val toDate: String,
    val reason: String,
    val status: String
)

@Entity(tableName = "local_services")
data class LocalServiceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val isActive: Boolean
)

@Entity(tableName = "local_notifications")
data class LocalNotificationEntity(
    @PrimaryKey val id: String,
    val targetEmployeeId: String,
    val title: String,
    val message: String,
    val category: String,
    val timestamp: String,
    val isRead: Boolean
)

@Entity(tableName = "local_audit_logs")
data class LocalAuditLogEntity(
    @PrimaryKey val id: String,
    val actorName: String,
    val action: String,
    val details: String,
    val timestamp: String
)

@Entity(tableName = "local_live_locations")
data class LocalLiveLocationEntity(
    @PrimaryKey val employeeId: String,
    val employeeName: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val updatedAt: String,
    val isTrackingActive: Boolean
)

@Entity(tableName = "pending_submissions")
data class PendingSubmissionEntity(
    @PrimaryKey val idempotencyKey: String,
    val recordType: String, // VISIT, ORDER, CLOCK_IN, CLOCK_OUT
    val employeeId: String,
    val employeeName: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timestampIso: String,
    val remark: String,
    val localPhotoPath: String,
    val syncStatus: String, // PENDING_SYNC, SYNCING, FAILED, SYNCED
    val retryCount: Int = 0,
    val lastError: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_visits")
data class CachedVisitEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timestampIso: String,
    val remark: String,
    val photoUrl: String,
    val localPhotoPath: String,
    val syncStatus: String
)

@Entity(tableName = "cached_orders")
data class CachedOrderEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timestampIso: String,
    val remark: String,
    val photoUrl: String,
    val localPhotoPath: String,
    val syncStatus: String
)

@Entity(tableName = "cached_attendance")
data class CachedAttendanceEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val date: String,
    val clockInTime: String,
    val clockOutTime: String,
    val workingHours: String,
    val status: String,
    val clockInLat: Double?,
    val clockInLng: Double?,
    val clockOutLat: Double?,
    val clockOutLng: Double?,
    val selfieUrl: String,
    val localSelfiePath: String,
    val syncStatus: String
)

@Entity(tableName = "cached_tasks")
data class CachedTaskEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val title: String,
    val description: String,
    val assignedDate: String,
    val dueDate: String,
    val priority: String,
    val status: String
)

@Entity(tableName = "cached_offers")
data class CachedOfferEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val imageUrl: String,
    val startDate: String,
    val expiryDate: String,
    val isActive: Boolean
)

@Dao
interface SarvXDao {
    // --- Users & Auth ---
    @Query("SELECT COUNT(*) FROM local_users WHERE role = 'ADMIN'")
    fun observeAdminCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM local_users WHERE role = 'ADMIN'")
    suspend fun getAdminCountOnce(): Int

    @Query("SELECT * FROM local_users WHERE LOWER(loginId) = LOWER(:loginId) OR LOWER(id) = LOWER(:loginId) LIMIT 1")
    suspend fun findUserByLoginOrId(loginId: String): LocalUserEntity?

    @Query("SELECT * FROM local_users WHERE id = :id LIMIT 1")
    suspend fun findUserById(id: String): LocalUserEntity?

    @Query("SELECT * FROM local_users ORDER BY role ASC, name ASC")
    suspend fun getAllUsersOnce(): List<LocalUserEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: LocalUserEntity)

    @Query("UPDATE local_users SET isActive = :isActive WHERE id = :id")
    suspend fun setUserActive(id: String, isActive: Boolean)

    @Query("UPDATE local_users SET passwordHash = :hash, passwordSalt = :salt WHERE id = :id")
    suspend fun updateUserPassword(id: String, hash: String, salt: String)

    @Query("UPDATE local_users SET name = :name, phone = :phone, designation = :designation, photoUrl = :photoUrl WHERE id = :id")
    suspend fun updateUserProfile(id: String, name: String, phone: String, designation: String, photoUrl: String)

    // --- Pending Sync Queue ---
    @Query("SELECT * FROM pending_submissions WHERE syncStatus != 'SYNCED' ORDER BY createdAtMillis DESC")
    fun observePendingSubmissions(): Flow<List<PendingSubmissionEntity>>

    @Query("SELECT * FROM pending_submissions WHERE syncStatus != 'SYNCED' ORDER BY createdAtMillis ASC")
    suspend fun getPendingSubmissionsOnce(): List<PendingSubmissionEntity>

    @Query("SELECT COUNT(*) FROM pending_submissions WHERE syncStatus != 'SYNCED'")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingSubmission(item: PendingSubmissionEntity)

    @Query("UPDATE pending_submissions SET syncStatus = :status, retryCount = :retryCount, lastError = :error WHERE idempotencyKey = :key")
    suspend fun updatePendingStatus(key: String, status: String, retryCount: Int, error: String?)

    @Query("DELETE FROM pending_submissions WHERE idempotencyKey = :key")
    suspend fun deletePendingSubmission(key: String)

    // --- Visits ---
    @Query("SELECT * FROM cached_visits ORDER BY timestampIso DESC")
    suspend fun getAllVisitsOnce(): List<CachedVisitEntity>

    @Query("SELECT * FROM cached_visits WHERE employeeId = :employeeId ORDER BY timestampIso DESC")
    suspend fun getVisitsForEmployeeOnce(employeeId: String): List<CachedVisitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVisits(items: List<CachedVisitEntity>)

    // --- Orders ---
    @Query("SELECT * FROM cached_orders ORDER BY timestampIso DESC")
    suspend fun getAllOrdersOnce(): List<CachedOrderEntity>

    @Query("SELECT * FROM cached_orders WHERE employeeId = :employeeId ORDER BY timestampIso DESC")
    suspend fun getOrdersForEmployeeOnce(employeeId: String): List<CachedOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrders(items: List<CachedOrderEntity>)

    // --- Attendance ---
    @Query("SELECT * FROM cached_attendance ORDER BY date DESC")
    suspend fun getAllAttendanceOnce(): List<CachedAttendanceEntity>

    @Query("SELECT * FROM cached_attendance WHERE employeeId = :employeeId ORDER BY date DESC")
    suspend fun getAttendanceForEmployeeOnce(employeeId: String): List<CachedAttendanceEntity>

    @Query("SELECT * FROM cached_attendance WHERE employeeId = :employeeId AND date = :date LIMIT 1")
    suspend fun getAttendanceForEmployeeDate(employeeId: String, date: String): CachedAttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(items: List<CachedAttendanceEntity>)

    // --- Tasks ---
    @Query("SELECT * FROM cached_tasks ORDER BY dueDate ASC")
    suspend fun getAllTasksOnce(): List<CachedTaskEntity>

    @Query("SELECT * FROM cached_tasks WHERE employeeId = :employeeId ORDER BY dueDate ASC")
    suspend fun getTasksForEmployeeOnce(employeeId: String): List<CachedTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(items: List<CachedTaskEntity>)

    @Query("UPDATE cached_tasks SET status = :status WHERE id = :taskId")
    suspend fun updateTaskStatusLocal(taskId: String, status: String)

    // --- Targets ---
    @Query("SELECT * FROM local_targets")
    suspend fun getAllTargetsOnce(): List<LocalTargetEntity>

    @Query("SELECT * FROM local_targets WHERE employeeId = :employeeId LIMIT 1")
    suspend fun getTargetForEmployee(employeeId: String): LocalTargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTarget(target: LocalTargetEntity)

    // --- Offers ---
    @Query("SELECT * FROM cached_offers")
    suspend fun getAllOffersOnce(): List<CachedOfferEntity>

    @Query("SELECT * FROM cached_offers WHERE isActive = 1")
    suspend fun getActiveOffersOnce(): List<CachedOfferEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOffers(items: List<CachedOfferEntity>)

    @Query("DELETE FROM cached_offers WHERE id = :offerId")
    suspend fun deleteOfferById(offerId: String)

    @Query("DELETE FROM cached_offers")
    suspend fun clearCachedOffers()

    // --- Leaves, Services, Notifications, Audit Logs, Live Locations ---
    @Query("SELECT * FROM local_leaves ORDER BY fromDate DESC")
    suspend fun getAllLeavesOnce(): List<LocalLeaveEntity>

    @Query("SELECT * FROM local_leaves WHERE employeeId = :employeeId ORDER BY fromDate DESC")
    suspend fun getLeavesForEmployeeOnce(employeeId: String): List<LocalLeaveEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeave(leave: LocalLeaveEntity)

    @Query("UPDATE local_leaves SET status = :status WHERE id = :id")
    suspend fun updateLeaveStatus(id: String, status: String)

    @Query("SELECT * FROM local_services ORDER BY name ASC")
    suspend fun getAllServicesOnce(): List<LocalServiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertService(service: LocalServiceEntity)

    @Query("SELECT * FROM local_notifications WHERE targetEmployeeId = 'ALL' OR targetEmployeeId = :employeeId ORDER BY timestamp DESC")
    suspend fun getNotificationsForUser(employeeId: String): List<LocalNotificationEntity>

    @Query("UPDATE local_notifications SET isRead = 1 WHERE targetEmployeeId = 'ALL' OR targetEmployeeId = :employeeId")
    suspend fun markNotificationsReadForUser(employeeId: String)

    @Query("SELECT * FROM local_notifications ORDER BY timestamp DESC")
    suspend fun getAllNotificationsOnce(): List<LocalNotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(notification: LocalNotificationEntity)

    @Query("SELECT * FROM local_audit_logs ORDER BY timestamp DESC")
    suspend fun getAllAuditLogsOnce(): List<LocalAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: LocalAuditLogEntity)

    @Query("SELECT * FROM local_live_locations ORDER BY updatedAt DESC")
    suspend fun getAllLiveLocationsOnce(): List<LocalLiveLocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiveLocation(loc: LocalLiveLocationEntity)
}

@Database(
    entities = [
        LocalUserEntity::class,
        LocalTargetEntity::class,
        LocalLeaveEntity::class,
        LocalServiceEntity::class,
        LocalNotificationEntity::class,
        LocalAuditLogEntity::class,
        LocalLiveLocationEntity::class,
        PendingSubmissionEntity::class,
        CachedVisitEntity::class,
        CachedOrderEntity::class,
        CachedAttendanceEntity::class,
        CachedTaskEntity::class,
        CachedOfferEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SarvXDatabase : RoomDatabase() {
    abstract fun sarvXDao(): SarvXDao
}
