package com.example.data.model

import kotlinx.serialization.Serializable

enum class UserRole {
    EMPLOYEE,
    ADMIN;

    companion object {
        fun fromString(raw: String?): UserRole =
            when (raw?.trim()?.uppercase()) {
                "ADMIN", "SUPER_ADMIN", "ADMINISTRATOR" -> ADMIN
                else -> EMPLOYEE
            }
    }
}

enum class SyncStatus {
    SYNCED,
    PENDING_SYNC,
    SYNCING,
    FAILED
}

enum class TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED;

    companion object {
        fun fromString(raw: String?): TaskStatus =
            when (raw?.trim()?.uppercase()?.replace(" ", "_")) {
                "IN_PROGRESS", "INPROGRESS", "ONGOING" -> IN_PROGRESS
                "COMPLETED", "DONE" -> COMPLETED
                else -> PENDING
            }
    }
}

enum class TaskPriority {
    HIGH,
    MEDIUM,
    LOW;

    companion object {
        fun fromString(raw: String?): TaskPriority =
            when (raw?.trim()?.uppercase()) {
                "HIGH", "URGENT" -> HIGH
                "LOW" -> LOW
                else -> MEDIUM
            }
    }
}

@Serializable
data class UserSession(
    val token: String = "",
    val userId: String = "",
    val loginId: String = "",
    val name: String = "",
    val role: UserRole = UserRole.EMPLOYEE,
    val designation: String = "",
    val phone: String = "",
    val photoUrl: String = ""
) {
    val isAuthenticated: Boolean
        get() = token.isNotBlank() && userId.isNotBlank()
}

data class GpsReading(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timestampIso: String,
    val capturedAtMillis: Long
)

data class AttendanceSummary(
    val isCheckedIn: Boolean = false,
    val isCheckedOut: Boolean = false,
    val statusLabel: String = "Not Checked In",
    val clockInTime: String = "--",
    val clockOutTime: String = "--",
    val workingHours: String = "0h 00m",
    val clockInLat: Double? = null,
    val clockInLng: Double? = null,
    val clockOutLat: Double? = null,
    val clockOutLng: Double? = null,
    val selfieUrl: String = "",
    val syncStatus: SyncStatus = SyncStatus.SYNCED
)

data class AttendanceRecord(
    val id: String,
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
    val selfieUrl: String = "",
    val localSelfiePath: String = "",
    val syncStatus: SyncStatus = SyncStatus.SYNCED
)

data class VisitRecord(
    val id: String,
    val employeeId: String,
    val employeeName: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timestampIso: String,
    val remark: String,
    val photoUrl: String = "",
    val localPhotoPath: String = "",
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val errorMessage: String? = null
)

data class OrderRecord(
    val id: String,
    val employeeId: String,
    val employeeName: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timestampIso: String,
    val remark: String,
    val photoUrl: String = "",
    val localPhotoPath: String = "",
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val errorMessage: String? = null
)

data class TaskItem(
    val id: String,
    val employeeId: String,
    val employeeName: String,
    val title: String,
    val description: String,
    val assignedDate: String,
    val dueDate: String,
    val priority: TaskPriority,
    val status: TaskStatus
)

data class TargetSettings(
    val employeeId: String = "ALL",
    val dailyVisitTarget: Int = 30,
    val dailyOrderTarget: Int = 10,
    val weeklyVisitTarget: Int = 0,
    val weeklyOrderTarget: Int = 0,
    val monthlyVisitTarget: Int = 0,
    val monthlyOrderTarget: Int = 0
)

data class PerformancePeriodMetrics(
    val visitTarget: Int = 0,
    val visitsCompleted: Int = 0,
    val orderTarget: Int = 0,
    val ordersCompleted: Int = 0,
    val attendanceDaysPresent: Int = 0,
    val attendanceTotalDays: Int = 0,
    val attendanceSummaryText: String = "",
    val achievementPercent: Int = 0,
    val rank: Int? = null,
    val chartLabels: List<String> = emptyList(),
    val chartVisits: List<Int> = emptyList(),
    val chartOrders: List<Int> = emptyList()
)

data class PerformanceOverview(
    val daily: PerformancePeriodMetrics = PerformancePeriodMetrics(visitTarget = 30, orderTarget = 10),
    val weekly: PerformancePeriodMetrics = PerformancePeriodMetrics(),
    val monthly: PerformancePeriodMetrics = PerformancePeriodMetrics()
)

data class OfferBanner(
    val id: String,
    val title: String,
    val description: String,
    val imageUrl: String,
    val startDate: String,
    val expiryDate: String,
    val isActive: Boolean
)

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val category: String,
    val timestamp: String,
    val isRead: Boolean
)

data class ActivityFeedItem(
    val id: String,
    val type: String,
    val title: String,
    val subtitle: String,
    val timestamp: String,
    val syncStatus: SyncStatus = SyncStatus.SYNCED
)

data class EmployeeDashboardData(
    val currentDate: String = "",
    val attendance: AttendanceSummary = AttendanceSummary(),
    val dailyVisitTarget: Int = 30,
    val completedVisitsToday: Int = 0,
    val dailyOrderTarget: Int = 10,
    val completedOrdersToday: Int = 0,
    val pendingTasksCount: Int = 0,
    val activeOffers: List<OfferBanner> = emptyList(),
    val recentActivities: List<ActivityFeedItem> = emptyList(),
    val unreadNotificationsCount: Int = 0
)

data class EmployeeProfile(
    val id: String,
    val loginId: String,
    val name: String,
    val phone: String,
    val designation: String,
    val photoUrl: String = "",
    val isActive: Boolean = true,
    val role: UserRole = UserRole.EMPLOYEE,
    val joinedDate: String = ""
)

data class LiveLocationPoint(
    val employeeId: String,
    val employeeName: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val updatedAt: String,
    val isTrackingActive: Boolean
)

data class LeaveRequest(
    val id: String,
    val employeeId: String,
    val employeeName: String,
    val fromDate: String,
    val toDate: String,
    val reason: String,
    val status: String
)

data class ServiceItem(
    val id: String,
    val name: String,
    val description: String,
    val isActive: Boolean
)

data class DocumentItem(
    val id: String,
    val title: String,
    val category: String,
    val driveUrl: String,
    val uploadedAt: String
)

data class AuditLogItem(
    val id: String,
    val actorName: String,
    val action: String,
    val details: String,
    val timestamp: String
)

data class AdminDashboardData(
    val totalEmployees: Int = 0,
    val activeEmployeesToday: Int = 0,
    val todaysVisits: Int = 0,
    val todaysOrders: Int = 0,
    val pendingTasks: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val recentActivities: List<ActivityFeedItem> = emptyList(),
    val topPerformers: List<EmployeePerformanceRow> = emptyList(),
    val weeklyTrendLabels: List<String> = emptyList(),
    val weeklyVisitSeries: List<Int> = emptyList(),
    val weeklyOrderSeries: List<Int> = emptyList()
)

data class EmployeePerformanceRow(
    val employeeId: String,
    val employeeName: String,
    val visitsCompleted: Int,
    val ordersCompleted: Int,
    val targetPercent: Int
)

sealed class SubmissionResult {
    data class Synced(val message: String) : SubmissionResult()
    data class QueuedOffline(val message: String) : SubmissionResult()
    data class Failed(val error: String) : SubmissionResult()
}
