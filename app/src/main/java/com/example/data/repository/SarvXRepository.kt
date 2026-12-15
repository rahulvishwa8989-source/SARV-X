package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.work.*
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.remote.BackendNotConfiguredException
import com.example.data.remote.SarvSetuApiClient
import com.example.data.remote.ServerRejectedException
import com.example.util.PasswordHasher
import com.example.worker.SyncWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

class SarvXRepository(
    private val context: Context,
    private val dao: SarvXDao,
    private val api: SarvSetuApiClient,
    val sessionManager: SessionManager
) {
    val sessionFlow: Flow<UserSession> = sessionManager.sessionFlow
    val backendUrlFlow: Flow<String> = sessionManager.backendUrlFlow
    val pendingCountFlow: Flow<Int> = dao.observePendingCount()
    val pendingItemsFlow: Flow<List<PendingSubmissionEntity>> = dao.observePendingSubmissions()
    val hasAdminAccountFlow: Flow<Boolean> = dao.observeAdminCount().map { it > 0 }

    private suspend fun isRemoteConfigured(): Boolean =
        sessionManager.getBackendUrl().isNotBlank()

    fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun testBackendConnection(url: String): Result<String> = api.testConnection(url)

    suspend fun saveBackendUrl(url: String) = sessionManager.saveBackendUrl(url)

    suspend fun createInitialAdmin(
        name: String,
        loginId: String,
        phone: String,
        password: String,
        rememberMe: Boolean = true
    ): Result<UserSession> = runCatching {
        val cleanId = loginId.trim()
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "Admin full name is required." }
        require(cleanId.isNotBlank()) { "Admin ID is required." }
        require(password.length >= 4) { "Password must be at least 4 characters." }
        if (dao.getAdminCountOnce() > 0) {
            throw IllegalStateException("An Admin account already exists. Please sign in.")
        }
        val salt = PasswordHasher.generateSaltHex()
        val hash = PasswordHasher.hashPassword(password, salt)
        val today = formatDateOnlyNow()
        val adminEntity = LocalUserEntity(
            id = cleanId,
            loginId = cleanId,
            name = cleanName,
            phone = phone.trim(),
            designation = "System Administrator",
            photoUrl = "",
            role = UserRole.ADMIN.name,
            isActive = true,
            passwordHash = hash,
            passwordSalt = salt,
            joinedDate = today
        )
        dao.upsertUser(adminEntity)
        if (dao.getTargetForEmployee("ALL") == null) {
            dao.upsertTarget(
                LocalTargetEntity(
                    employeeId = "ALL",
                    dailyVisitTarget = 30,
                    dailyOrderTarget = 10,
                    weeklyVisitTarget = 0,
                    weeklyOrderTarget = 0,
                    monthlyVisitTarget = 0,
                    monthlyOrderTarget = 0
                )
            )
        }
        recordAudit(cleanName, "ADMIN_SETUP", "Initialized SARV X Admin account ($cleanId)")
        val session = UserSession(
            token = "local_${UUID.randomUUID()}",
            userId = adminEntity.id,
            loginId = adminEntity.loginId,
            name = adminEntity.name,
            role = UserRole.ADMIN,
            designation = adminEntity.designation,
            phone = adminEntity.phone,
            photoUrl = ""
        )
        sessionManager.saveSession(session, rememberMe)
        session
    }

    suspend fun login(
        loginId: String,
        password: String,
        expectedRole: UserRole,
        rememberMe: Boolean
    ): Result<UserSession> {
        if (isRemoteConfigured()) {
            val result = api.login(loginId, password, expectedRole)
            result.onSuccess { session ->
                sessionManager.saveSession(session, rememberMe)
            }
            return result
        }
        return runCatching {
            val cleanId = loginId.trim()
            val user = dao.findUserByLoginOrId(cleanId)
                ?: throw IllegalArgumentException(
                    if (expectedRole == UserRole.ADMIN && dao.getAdminCountOnce() == 0) {
                        "No Admin account found yet. Tap 'Create Admin ID & Password' first."
                    } else {
                        "Invalid ID or password."
                    }
                )
            if (!user.isActive) {
                throw IllegalStateException("This account is deactivated. Contact your Administrator.")
            }
            val userRole = UserRole.fromString(user.role)
            if (expectedRole == UserRole.ADMIN && userRole != UserRole.ADMIN) {
                throw IllegalAccessException("Access denied: This ID does not have Admin privileges.")
            }
            if (expectedRole == UserRole.EMPLOYEE && userRole == UserRole.ADMIN) {
                throw IllegalAccessException("Please use Admin Login for Administrator accounts.")
            }
            val valid = PasswordHasher.verifyPassword(password, user.passwordSalt, user.passwordHash)
            if (!valid) {
                throw IllegalArgumentException("Incorrect password.")
            }
            val session = UserSession(
                token = "local_${UUID.randomUUID()}",
                userId = user.id,
                loginId = user.loginId,
                name = user.name,
                role = userRole,
                designation = user.designation,
                phone = user.phone,
                photoUrl = user.photoUrl
            )
            sessionManager.saveSession(session, rememberMe)
            recordAudit(user.name, "LOGIN", "${userRole.name} signed in (${user.loginId})")
            session
        }
    }

    suspend fun requestPasswordReset(loginId: String, role: UserRole): Result<String> {
        if (isRemoteConfigured()) {
            return api.requestPasswordReset(loginId, role)
        }
        return runCatching {
            val cleanId = loginId.trim()
            val user = dao.findUserByLoginOrId(cleanId)
                ?: throw IllegalArgumentException("No account found for ID '$cleanId'.")
            if (role == UserRole.ADMIN) {
                "Admin password resets require signing in with an existing Admin account or re-configuring local data."
            } else {
                dao.upsertNotification(
                    LocalNotificationEntity(
                        id = UUID.randomUUID().toString(),
                        targetEmployeeId = "ADMIN",
                        title = "Password Reset Requested",
                        message = "${user.name} (${user.loginId}) requested a password reset.",
                        category = "Security",
                        timestamp = formatIsoNow(),
                        isRead = false
                    )
                )
                "Reset request logged for Admin in Notifications."
            }
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<String> {
        val session = sessionManager.getSession()
        if (isRemoteConfigured()) {
            return api.changePassword(session, currentPassword, newPassword)
        }
        return runCatching {
            val user = dao.findUserById(session.userId)
                ?: throw IllegalStateException("Account record not found.")
            if (!PasswordHasher.verifyPassword(currentPassword, user.passwordSalt, user.passwordHash)) {
                throw IllegalArgumentException("Current password is incorrect.")
            }
            val newSalt = PasswordHasher.generateSaltHex()
            val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
            dao.updateUserPassword(user.id, newHash, newSalt)
            recordAudit(session.name, "CHANGE_PASSWORD", "Updated password for ${user.loginId}")
            "Password updated successfully."
        }
    }

    suspend fun logout() {
        sessionManager.clearSession()
    }

    suspend fun loadEmployeeDashboard(): Result<EmployeeDashboardData> {
        val session = sessionManager.getSession()
        if (isRemoteConfigured()) {
            val pending = dao.getPendingSubmissionsOnce().filter { it.employeeId == session.userId }
            val pendingVisitsToday = pending.count { it.recordType == "VISIT" }
            val pendingOrdersToday = pending.count { it.recordType == "ORDER" }
            val pendingClockIn = pending.lastOrNull { it.recordType == "CLOCK_IN" }
            val pendingClockOut = pending.lastOrNull { it.recordType == "CLOCK_OUT" }

            return api.fetchEmployeeDashboard(session).map { remote ->
                dao.clearCachedOffers()
                dao.upsertOffers(
                    remote.activeOffers.map {
                        CachedOfferEntity(
                            id = it.id,
                            title = it.title,
                            description = it.description,
                            imageUrl = it.imageUrl,
                            startDate = it.startDate,
                            expiryDate = it.expiryDate,
                            isActive = it.isActive
                        )
                    }
                )
                val mergedAttendance = when {
                    pendingClockOut != null -> remote.attendance.copy(
                        isCheckedIn = true,
                        isCheckedOut = true,
                        statusLabel = "Checked Out (Pending Sync)",
                        clockOutTime = pendingClockOut.timestampIso.takeLast(8),
                        syncStatus = SyncStatus.PENDING_SYNC
                    )
                    pendingClockIn != null -> remote.attendance.copy(
                        isCheckedIn = true,
                        isCheckedOut = false,
                        statusLabel = "Present (Pending Sync)",
                        clockInTime = pendingClockIn.timestampIso.takeLast(8),
                        syncStatus = SyncStatus.PENDING_SYNC
                    )
                    else -> remote.attendance
                }
                val pendingActivities = pending.map {
                    ActivityFeedItem(
                        id = it.idempotencyKey,
                        type = it.recordType,
                        title = "${it.recordType.replace('_', ' ')} (Pending Sync)",
                        subtitle = it.remark.ifBlank { "GPS: ${"%.4f".format(it.latitude)}, ${"%.4f".format(it.longitude)}" },
                        timestamp = it.timestampIso,
                        syncStatus = SyncStatus.valueOf(it.syncStatus)
                    )
                }
                remote.copy(
                    attendance = mergedAttendance,
                    completedVisitsToday = remote.completedVisitsToday + pendingVisitsToday,
                    completedOrdersToday = remote.completedOrdersToday + pendingOrdersToday,
                    recentActivities = pendingActivities + remote.recentActivities
                )
            }
        }

        // Built-in Enterprise Room mode
        return runCatching {
            val today = formatDateOnlyNow()
            val attRow = dao.getAttendanceForEmployeeDate(session.userId, today)
            val attendance = if (attRow != null) {
                AttendanceSummary(
                    isCheckedIn = true,
                    isCheckedOut = attRow.clockOutTime != "--",
                    statusLabel = attRow.status,
                    clockInTime = attRow.clockInTime,
                    clockOutTime = attRow.clockOutTime,
                    workingHours = attRow.workingHours,
                    clockInLat = attRow.clockInLat,
                    clockInLng = attRow.clockInLng,
                    clockOutLat = attRow.clockOutLat,
                    clockOutLng = attRow.clockOutLng,
                    selfieUrl = attRow.selfieUrl.ifBlank { attRow.localSelfiePath }
                )
            } else {
                AttendanceSummary()
            }

            val targets = resolveTargetForEmployee(session.userId)
            val visits = dao.getVisitsForEmployeeOnce(session.userId)
            val orders = dao.getOrdersForEmployeeOnce(session.userId)
            val visitsToday = visits.count { it.timestampIso.startsWith(today) }
            val ordersToday = orders.count { it.timestampIso.startsWith(today) }
            val tasks = dao.getTasksForEmployeeOnce(session.userId)
            val pendingTasks = tasks.count { it.status != TaskStatus.COMPLETED.name }
            val offers = filterValidOffers(dao.getActiveOffersOnce(), today)
            val notifications = dao.getNotificationsForUser(session.userId)

            val activities = buildList {
                visits.take(5).forEach { v ->
                    add(
                        ActivityFeedItem(
                            id = "v_${v.id}",
                            type = "VISIT",
                            title = "Field Visit Logged",
                            subtitle = v.remark.ifBlank { "GPS: ${"%.4f".format(v.latitude)}, ${"%.4f".format(v.longitude)}" },
                            timestamp = v.timestampIso,
                            syncStatus = SyncStatus.valueOf(v.syncStatus)
                        )
                    )
                }
                orders.take(5).forEach { o ->
                    add(
                        ActivityFeedItem(
                            id = "o_${o.id}",
                            type = "ORDER",
                            title = "Field Order Logged",
                            subtitle = o.remark.ifBlank { "GPS: ${"%.4f".format(o.latitude)}, ${"%.4f".format(o.longitude)}" },
                            timestamp = o.timestampIso,
                            syncStatus = SyncStatus.valueOf(o.syncStatus)
                        )
                    )
                }
                if (attRow != null) {
                    add(
                        ActivityFeedItem(
                            id = "a_${attRow.id}",
                            type = "ATTENDANCE",
                            title = "Attendance: ${attRow.status}",
                            subtitle = "In ${attRow.clockInTime} • Out ${attRow.clockOutTime}",
                            timestamp = "${attRow.date} ${attRow.clockInTime}",
                            syncStatus = SyncStatus.SYNCED
                        )
                    )
                }
            }.sortedByDescending { it.timestamp }.take(10)

            EmployeeDashboardData(
                currentDate = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date()),
                attendance = attendance,
                dailyVisitTarget = targets.dailyVisitTarget,
                completedVisitsToday = visitsToday,
                dailyOrderTarget = targets.dailyOrderTarget,
                completedOrdersToday = ordersToday,
                pendingTasksCount = pendingTasks,
                activeOffers = offers,
                recentActivities = activities,
                unreadNotificationsCount = notifications.count { !it.isRead }
            )
        }
    }

    suspend fun submitVisit(
        gps: GpsReading,
        remark: String,
        localPhotoPath: String
    ): SubmissionResult {
        val session = sessionManager.getSession()
        val key = UUID.randomUUID().toString()
        if (!isRemoteConfigured()) {
            dao.upsertVisits(
                listOf(
                    CachedVisitEntity(
                        id = key,
                        employeeId = session.userId,
                        employeeName = session.name,
                        latitude = gps.latitude,
                        longitude = gps.longitude,
                        accuracyMeters = gps.accuracyMeters,
                        timestampIso = gps.timestampIso,
                        remark = remark.trim(),
                        photoUrl = localPhotoPath,
                        localPhotoPath = localPhotoPath,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            )
            recordAudit(session.name, "SUBMIT_VISIT", "Logged visit at ${"%.4f".format(gps.latitude)}, ${"%.4f".format(gps.longitude)}")
            return SubmissionResult.Synced("Visit saved with photo & GPS verification.")
        }

        if (isNetworkConnected()) {
            val remote = api.submitVisit(
                session = session,
                idempotencyKey = key,
                latitude = gps.latitude,
                longitude = gps.longitude,
                accuracyMeters = gps.accuracyMeters,
                timestampIso = gps.timestampIso,
                remark = remark.trim(),
                localPhotoPath = localPhotoPath
            )
            if (remote.isSuccess) {
                val record = remote.getOrThrow()
                dao.upsertVisits(
                    listOf(
                        CachedVisitEntity(
                            id = record.id,
                            employeeId = record.employeeId,
                            employeeName = record.employeeName,
                            latitude = record.latitude,
                            longitude = record.longitude,
                            accuracyMeters = record.accuracyMeters,
                            timestampIso = record.timestampIso,
                            remark = record.remark,
                            photoUrl = record.photoUrl,
                            localPhotoPath = record.localPhotoPath,
                            syncStatus = SyncStatus.SYNCED.name
                        )
                    )
                )
                return SubmissionResult.Synced("Visit uploaded to Google Drive & saved in Google Sheets.")
            }
            val ex = remote.exceptionOrNull()
            if (ex is ServerRejectedException || ex is BackendNotConfiguredException) {
                return SubmissionResult.Failed(ex.message ?: "Visit rejected by backend.")
            }
        }

        dao.upsertPendingSubmission(
            PendingSubmissionEntity(
                idempotencyKey = key,
                recordType = "VISIT",
                employeeId = session.userId,
                employeeName = session.name,
                latitude = gps.latitude,
                longitude = gps.longitude,
                accuracyMeters = gps.accuracyMeters,
                timestampIso = gps.timestampIso,
                remark = remark.trim(),
                localPhotoPath = localPhotoPath,
                syncStatus = SyncStatus.PENDING_SYNC.name
            )
        )
        scheduleBackgroundSync()
        return SubmissionResult.QueuedOffline("No connection. Visit saved locally & queued for auto-sync.")
    }

    suspend fun submitOrder(
        gps: GpsReading,
        remark: String,
        localPhotoPath: String
    ): SubmissionResult {
        val session = sessionManager.getSession()
        val key = UUID.randomUUID().toString()
        if (!isRemoteConfigured()) {
            dao.upsertOrders(
                listOf(
                    CachedOrderEntity(
                        id = key,
                        employeeId = session.userId,
                        employeeName = session.name,
                        latitude = gps.latitude,
                        longitude = gps.longitude,
                        accuracyMeters = gps.accuracyMeters,
                        timestampIso = gps.timestampIso,
                        remark = remark.trim(),
                        photoUrl = localPhotoPath,
                        localPhotoPath = localPhotoPath,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            )
            recordAudit(session.name, "SUBMIT_ORDER", "Logged order at ${"%.4f".format(gps.latitude)}, ${"%.4f".format(gps.longitude)}")
            return SubmissionResult.Synced("Order saved with photo & GPS verification.")
        }

        if (isNetworkConnected()) {
            val remote = api.submitOrder(
                session = session,
                idempotencyKey = key,
                latitude = gps.latitude,
                longitude = gps.longitude,
                accuracyMeters = gps.accuracyMeters,
                timestampIso = gps.timestampIso,
                remark = remark.trim(),
                localPhotoPath = localPhotoPath
            )
            if (remote.isSuccess) {
                val record = remote.getOrThrow()
                dao.upsertOrders(
                    listOf(
                        CachedOrderEntity(
                            id = record.id,
                            employeeId = record.employeeId,
                            employeeName = record.employeeName,
                            latitude = record.latitude,
                            longitude = record.longitude,
                            accuracyMeters = record.accuracyMeters,
                            timestampIso = record.timestampIso,
                            remark = record.remark,
                            photoUrl = record.photoUrl,
                            localPhotoPath = record.localPhotoPath,
                            syncStatus = SyncStatus.SYNCED.name
                        )
                    )
                )
                return SubmissionResult.Synced("Order uploaded to Google Drive & saved in Google Sheets.")
            }
            val ex = remote.exceptionOrNull()
            if (ex is ServerRejectedException || ex is BackendNotConfiguredException) {
                return SubmissionResult.Failed(ex.message ?: "Order rejected by backend.")
            }
        }

        dao.upsertPendingSubmission(
            PendingSubmissionEntity(
                idempotencyKey = key,
                recordType = "ORDER",
                employeeId = session.userId,
                employeeName = session.name,
                latitude = gps.latitude,
                longitude = gps.longitude,
                accuracyMeters = gps.accuracyMeters,
                timestampIso = gps.timestampIso,
                remark = remark.trim(),
                localPhotoPath = localPhotoPath,
                syncStatus = SyncStatus.PENDING_SYNC.name
            )
        )
        scheduleBackgroundSync()
        return SubmissionResult.QueuedOffline("No connection. Order saved locally & queued for auto-sync.")
    }

    suspend fun clockIn(gps: GpsReading, localSelfiePath: String): SubmissionResult {
        val session = sessionManager.getSession()
        val key = UUID.randomUUID().toString()
        if (!isRemoteConfigured()) {
            val today = formatDateOnlyNow()
            val existing = dao.getAttendanceForEmployeeDate(session.userId, today)
            if (existing != null) {
                return SubmissionResult.Failed("You have already clocked in today.")
            }
            val timeOnly = gps.timestampIso.takeLast(8)
            dao.upsertAttendance(
                listOf(
                    CachedAttendanceEntity(
                        id = "${session.userId}_$today",
                        employeeId = session.userId,
                        employeeName = session.name,
                        date = today,
                        clockInTime = timeOnly,
                        clockOutTime = "--",
                        workingHours = "0h 00m",
                        status = "Present",
                        clockInLat = gps.latitude,
                        clockInLng = gps.longitude,
                        clockOutLat = null,
                        clockOutLng = null,
                        selfieUrl = localSelfiePath,
                        localSelfiePath = localSelfiePath,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            )
            recordAudit(session.name, "CLOCK_IN", "Clocked in at $timeOnly")
            return SubmissionResult.Synced("Clock In recorded at $timeOnly.")
        }

        if (isNetworkConnected()) {
            val remote = api.clockIn(
                session = session,
                idempotencyKey = key,
                latitude = gps.latitude,
                longitude = gps.longitude,
                accuracyMeters = gps.accuracyMeters,
                timestampIso = gps.timestampIso,
                localSelfiePath = localSelfiePath
            )
            if (remote.isSuccess) {
                return SubmissionResult.Synced("Clock In confirmed by SarvSetu server.")
            }
            val ex = remote.exceptionOrNull()
            if (ex is ServerRejectedException || ex is BackendNotConfiguredException) {
                return SubmissionResult.Failed(ex.message ?: "Clock In rejected.")
            }
        }

        dao.upsertPendingSubmission(
            PendingSubmissionEntity(
                idempotencyKey = key,
                recordType = "CLOCK_IN",
                employeeId = session.userId,
                employeeName = session.name,
                latitude = gps.latitude,
                longitude = gps.longitude,
                accuracyMeters = gps.accuracyMeters,
                timestampIso = gps.timestampIso,
                remark = "Attendance Clock In",
                localPhotoPath = localSelfiePath,
                syncStatus = SyncStatus.PENDING_SYNC.name
            )
        )
        scheduleBackgroundSync()
        return SubmissionResult.QueuedOffline("Offline Clock In saved locally & queued for sync.")
    }

    suspend fun clockOut(gps: GpsReading): SubmissionResult {
        val session = sessionManager.getSession()
        val key = UUID.randomUUID().toString()
        if (!isRemoteConfigured()) {
            val today = formatDateOnlyNow()
            val existing = dao.getAttendanceForEmployeeDate(session.userId, today)
                ?: return SubmissionResult.Failed("Cannot Clock Out before a valid Clock In.")
            if (existing.clockOutTime != "--") {
                return SubmissionResult.Failed("You have already clocked out today.")
            }
            val outTimeOnly = gps.timestampIso.takeLast(8)
            val working = calculateWorkingHours(existing.clockInTime, outTimeOnly)
            dao.upsertAttendance(
                listOf(
                    existing.copy(
                        clockOutTime = outTimeOnly,
                        workingHours = working,
                        status = "Checked Out",
                        clockOutLat = gps.latitude,
                        clockOutLng = gps.longitude,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            )
            recordAudit(session.name, "CLOCK_OUT", "Clocked out at $outTimeOnly ($working)")
            return SubmissionResult.Synced("Clock Out recorded. Working hours: $working.")
        }

        if (isNetworkConnected()) {
            val remote = api.clockOut(
                session = session,
                idempotencyKey = key,
                latitude = gps.latitude,
                longitude = gps.longitude,
                accuracyMeters = gps.accuracyMeters,
                timestampIso = gps.timestampIso
            )
            if (remote.isSuccess) {
                return SubmissionResult.Synced("Clock Out confirmed & working hours calculated.")
            }
            val ex = remote.exceptionOrNull()
            if (ex is ServerRejectedException || ex is BackendNotConfiguredException) {
                return SubmissionResult.Failed(ex.message ?: "Clock Out rejected.")
            }
        }

        dao.upsertPendingSubmission(
            PendingSubmissionEntity(
                idempotencyKey = key,
                recordType = "CLOCK_OUT",
                employeeId = session.userId,
                employeeName = session.name,
                latitude = gps.latitude,
                longitude = gps.longitude,
                accuracyMeters = gps.accuracyMeters,
                timestampIso = gps.timestampIso,
                remark = "Attendance Clock Out",
                localPhotoPath = "",
                syncStatus = SyncStatus.PENDING_SYNC.name
            )
        )
        scheduleBackgroundSync()
        return SubmissionResult.QueuedOffline("Offline Clock Out saved locally & queued for sync.")
    }

    suspend fun syncPendingQueueOnce(): Int {
        val session = sessionManager.getSession()
        if (!session.isAuthenticated || !isRemoteConfigured() || !isNetworkConnected()) {
            return 0
        }
        val items = dao.getPendingSubmissionsOnce()
        var syncedCount = 0
        for (item in items) {
            dao.updatePendingStatus(item.idempotencyKey, SyncStatus.SYNCING.name, item.retryCount, null)
            val result = when (item.recordType) {
                "VISIT" -> api.submitVisit(
                    session = session,
                    idempotencyKey = item.idempotencyKey,
                    latitude = item.latitude,
                    longitude = item.longitude,
                    accuracyMeters = item.accuracyMeters,
                    timestampIso = item.timestampIso,
                    remark = item.remark,
                    localPhotoPath = item.localPhotoPath
                ).map { Unit }
                "ORDER" -> api.submitOrder(
                    session = session,
                    idempotencyKey = item.idempotencyKey,
                    latitude = item.latitude,
                    longitude = item.longitude,
                    accuracyMeters = item.accuracyMeters,
                    timestampIso = item.timestampIso,
                    remark = item.remark,
                    localPhotoPath = item.localPhotoPath
                ).map { Unit }
                "CLOCK_IN" -> api.clockIn(
                    session = session,
                    idempotencyKey = item.idempotencyKey,
                    latitude = item.latitude,
                    longitude = item.longitude,
                    accuracyMeters = item.accuracyMeters,
                    timestampIso = item.timestampIso,
                    localSelfiePath = item.localPhotoPath
                ).map { Unit }
                "CLOCK_OUT" -> api.clockOut(
                    session = session,
                    idempotencyKey = item.idempotencyKey,
                    latitude = item.latitude,
                    longitude = item.longitude,
                    accuracyMeters = item.accuracyMeters,
                    timestampIso = item.timestampIso
                ).map { Unit }
                else -> Result.failure(IllegalStateException("Unknown record type ${item.recordType}"))
            }

            if (result.isSuccess) {
                dao.deletePendingSubmission(item.idempotencyKey)
                syncedCount++
            } else {
                val err = result.exceptionOrNull()?.message ?: "Sync failed"
                dao.updatePendingStatus(
                    key = item.idempotencyKey,
                    status = SyncStatus.FAILED.name,
                    retryCount = item.retryCount + 1,
                    error = err
                )
            }
        }
        return syncedCount
    }

    fun scheduleBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "sarvx_offline_sync",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    suspend fun getVisitHistory(employeeIdFilter: String? = null, dateFilter: String? = null): Result<List<VisitRecord>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val targetId = if (session.role == UserRole.ADMIN) employeeIdFilter else session.userId
                val list = if (targetId.isNullOrBlank()) dao.getAllVisitsOnce() else dao.getVisitsForEmployeeOnce(targetId)
                list.filter { dateFilter.isNullOrBlank() || it.timestampIso.startsWith(dateFilter) }
                    .map {
                        VisitRecord(
                            id = it.id,
                            employeeId = it.employeeId,
                            employeeName = it.employeeName,
                            latitude = it.latitude,
                            longitude = it.longitude,
                            accuracyMeters = it.accuracyMeters,
                            timestampIso = it.timestampIso,
                            remark = it.remark,
                            photoUrl = it.photoUrl,
                            localPhotoPath = it.localPhotoPath,
                            syncStatus = SyncStatus.valueOf(it.syncStatus)
                        )
                    }
            }
        }
        val pending = dao.getPendingSubmissionsOnce()
            .filter { it.recordType == "VISIT" && (employeeIdFilter == null || it.employeeId == employeeIdFilter) }
            .map {
                VisitRecord(
                    id = it.idempotencyKey,
                    employeeId = it.employeeId,
                    employeeName = it.employeeName,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    accuracyMeters = it.accuracyMeters,
                    timestampIso = it.timestampIso,
                    remark = it.remark,
                    localPhotoPath = it.localPhotoPath,
                    syncStatus = SyncStatus.valueOf(it.syncStatus),
                    errorMessage = it.lastError
                )
            }
        return api.fetchVisits(session, employeeIdFilter, dateFilter).map { remote ->
            dao.upsertVisits(
                remote.map {
                    CachedVisitEntity(
                        id = it.id,
                        employeeId = it.employeeId,
                        employeeName = it.employeeName,
                        latitude = it.latitude,
                        longitude = it.longitude,
                        accuracyMeters = it.accuracyMeters,
                        timestampIso = it.timestampIso,
                        remark = it.remark,
                        photoUrl = it.photoUrl,
                        localPhotoPath = it.localPhotoPath,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                }
            )
            pending + remote
        }
    }

    suspend fun getOrderHistory(employeeIdFilter: String? = null, dateFilter: String? = null): Result<List<OrderRecord>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val targetId = if (session.role == UserRole.ADMIN) employeeIdFilter else session.userId
                val list = if (targetId.isNullOrBlank()) dao.getAllOrdersOnce() else dao.getOrdersForEmployeeOnce(targetId)
                list.filter { dateFilter.isNullOrBlank() || it.timestampIso.startsWith(dateFilter) }
                    .map {
                        OrderRecord(
                            id = it.id,
                            employeeId = it.employeeId,
                            employeeName = it.employeeName,
                            latitude = it.latitude,
                            longitude = it.longitude,
                            accuracyMeters = it.accuracyMeters,
                            timestampIso = it.timestampIso,
                            remark = it.remark,
                            photoUrl = it.photoUrl,
                            localPhotoPath = it.localPhotoPath,
                            syncStatus = SyncStatus.valueOf(it.syncStatus)
                        )
                    }
            }
        }
        val pending = dao.getPendingSubmissionsOnce()
            .filter { it.recordType == "ORDER" && (employeeIdFilter == null || it.employeeId == employeeIdFilter) }
            .map {
                OrderRecord(
                    id = it.idempotencyKey,
                    employeeId = it.employeeId,
                    employeeName = it.employeeName,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    accuracyMeters = it.accuracyMeters,
                    timestampIso = it.timestampIso,
                    remark = it.remark,
                    localPhotoPath = it.localPhotoPath,
                    syncStatus = SyncStatus.valueOf(it.syncStatus),
                    errorMessage = it.lastError
                )
            }
        return api.fetchOrders(session, employeeIdFilter, dateFilter).map { remote ->
            dao.upsertOrders(
                remote.map {
                    CachedOrderEntity(
                        id = it.id,
                        employeeId = it.employeeId,
                        employeeName = it.employeeName,
                        latitude = it.latitude,
                        longitude = it.longitude,
                        accuracyMeters = it.accuracyMeters,
                        timestampIso = it.timestampIso,
                        remark = it.remark,
                        photoUrl = it.photoUrl,
                        localPhotoPath = it.localPhotoPath,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                }
            )
            pending + remote
        }
    }

    suspend fun getAttendanceHistory(employeeIdFilter: String? = null): Result<List<AttendanceRecord>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val targetId = if (session.role == UserRole.ADMIN) employeeIdFilter else session.userId
                val list = if (targetId.isNullOrBlank()) dao.getAllAttendanceOnce() else dao.getAttendanceForEmployeeOnce(targetId)
                list.map {
                    AttendanceRecord(
                        id = it.id,
                        employeeId = it.employeeId,
                        employeeName = it.employeeName,
                        date = it.date,
                        clockInTime = it.clockInTime,
                        clockOutTime = it.clockOutTime,
                        workingHours = it.workingHours,
                        status = it.status,
                        clockInLat = it.clockInLat,
                        clockInLng = it.clockInLng,
                        clockOutLat = it.clockOutLat,
                        clockOutLng = it.clockOutLng,
                        selfieUrl = it.selfieUrl,
                        localSelfiePath = it.localSelfiePath,
                        syncStatus = SyncStatus.valueOf(it.syncStatus)
                    )
                }
            }
        }
        return api.fetchAttendanceHistory(session, employeeIdFilter)
    }

    suspend fun getTasks(employeeIdFilter: String? = null): Result<List<TaskItem>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val list = if (session.role == UserRole.ADMIN) {
                    if (employeeIdFilter.isNullOrBlank()) dao.getAllTasksOnce() else dao.getTasksForEmployeeOnce(employeeIdFilter)
                } else {
                    dao.getTasksForEmployeeOnce(session.userId)
                }
                list.map {
                    TaskItem(
                        id = it.id,
                        employeeId = it.employeeId,
                        employeeName = it.employeeName,
                        title = it.title,
                        description = it.description,
                        assignedDate = it.assignedDate,
                        dueDate = it.dueDate,
                        priority = TaskPriority.fromString(it.priority),
                        status = TaskStatus.fromString(it.status)
                    )
                }
            }
        }
        return api.fetchTasks(session, employeeIdFilter).onSuccess { tasks ->
            dao.upsertTasks(
                tasks.map {
                    CachedTaskEntity(
                        id = it.id,
                        employeeId = it.employeeId,
                        employeeName = it.employeeName,
                        title = it.title,
                        description = it.description,
                        assignedDate = it.assignedDate,
                        dueDate = it.dueDate,
                        priority = it.priority.name,
                        status = it.status.name
                    )
                }
            )
        }
    }

    suspend fun updateTaskStatus(taskId: String, status: TaskStatus): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.updateTaskStatusLocal(taskId, status.name)
                recordAudit(session.name, "TASK_UPDATE", "Task $taskId marked ${status.name}")
            }
        }
        return api.updateTaskStatus(session, taskId, status).onSuccess {
            dao.updateTaskStatusLocal(taskId, status.name)
        }
    }

    suspend fun createTask(
        targetEmployeeId: String,
        title: String,
        description: String,
        priority: TaskPriority,
        dueDate: String
    ): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val emp = dao.findUserByLoginOrId(targetEmployeeId.trim())
                val empId = emp?.id ?: targetEmployeeId.trim()
                val empName = emp?.name ?: targetEmployeeId.trim()
                dao.upsertTasks(
                    listOf(
                        CachedTaskEntity(
                            id = UUID.randomUUID().toString(),
                            employeeId = empId,
                            employeeName = empName,
                            title = title.trim(),
                            description = description.trim(),
                            assignedDate = formatDateOnlyNow(),
                            dueDate = dueDate.trim().ifBlank { formatDateOnlyNow() },
                            priority = priority.name,
                            status = TaskStatus.PENDING.name
                        )
                    )
                )
                dao.upsertNotification(
                    LocalNotificationEntity(
                        id = UUID.randomUUID().toString(),
                        targetEmployeeId = empId,
                        title = "New Task Assigned",
                        message = title.trim(),
                        category = "Tasks",
                        timestamp = formatIsoNow(),
                        isRead = false
                    )
                )
                recordAudit(session.name, "CREATE_TASK", "Assigned '$title' to $empName")
            }
        }
        return api.createTask(session, targetEmployeeId, title, description, priority, dueDate)
    }

    suspend fun getPerformance(targetEmployeeId: String? = null): Result<PerformanceOverview> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val empId = if (session.role == UserRole.ADMIN && targetEmployeeId.isNullOrBlank()) null else (targetEmployeeId ?: session.userId)
                val visits = if (empId == null) dao.getAllVisitsOnce() else dao.getVisitsForEmployeeOnce(empId)
                val orders = if (empId == null) dao.getAllOrdersOnce() else dao.getOrdersForEmployeeOnce(empId)
                val attendance = if (empId == null) dao.getAllAttendanceOnce() else dao.getAttendanceForEmployeeOnce(empId)
                val target = resolveTargetForEmployee(empId ?: "ALL")

                val today = formatDateOnlyNow()
                val weekDates = lastNDaysStrings(7)
                val monthPrefix = today.take(7)

                val dVisits = visits.count { it.timestampIso.startsWith(today) }
                val dOrders = orders.count { it.timestampIso.startsWith(today) }
                val wVisits = visits.count { v -> weekDates.any { v.timestampIso.startsWith(it) } }
                val wOrders = orders.count { o -> weekDates.any { o.timestampIso.startsWith(it) } }
                val mVisits = visits.count { it.timestampIso.startsWith(monthPrefix) }
                val mOrders = orders.count { it.timestampIso.startsWith(monthPrefix) }

                val weekLabels = weekDates.map { it.takeLast(5) }
                val weekVisitSeries = weekDates.map { d -> visits.count { it.timestampIso.startsWith(d) } }
                val weekOrderSeries = weekDates.map { d -> orders.count { it.timestampIso.startsWith(d) } }

                val wAttPresent = attendance.count { a -> weekDates.any { a.date == it } }
                val mAttPresent = attendance.count { it.date.startsWith(monthPrefix) }

                val effWeeklyVisits = if (target.weeklyVisitTarget > 0) target.weeklyVisitTarget else target.dailyVisitTarget * 6
                val effWeeklyOrders = if (target.weeklyOrderTarget > 0) target.weeklyOrderTarget else target.dailyOrderTarget * 6
                val effMonthlyVisits = if (target.monthlyVisitTarget > 0) target.monthlyVisitTarget else target.dailyVisitTarget * 26
                val effMonthlyOrders = if (target.monthlyOrderTarget > 0) target.monthlyOrderTarget else target.dailyOrderTarget * 26

                PerformanceOverview(
                    daily = PerformancePeriodMetrics(
                        visitTarget = target.dailyVisitTarget,
                        visitsCompleted = dVisits,
                        orderTarget = target.dailyOrderTarget,
                        ordersCompleted = dOrders,
                        achievementPercent = calcAchievement(dVisits, target.dailyVisitTarget, dOrders, target.dailyOrderTarget),
                        chartLabels = listOf("Today"),
                        chartVisits = listOf(dVisits),
                        chartOrders = listOf(dOrders)
                    ),
                    weekly = PerformancePeriodMetrics(
                        visitTarget = effWeeklyVisits,
                        visitsCompleted = wVisits,
                        orderTarget = effWeeklyOrders,
                        ordersCompleted = wOrders,
                        attendanceDaysPresent = wAttPresent,
                        attendanceTotalDays = 7,
                        attendanceSummaryText = "Present $wAttPresent day(s) in the last 7 days",
                        achievementPercent = calcAchievement(wVisits, effWeeklyVisits, wOrders, effWeeklyOrders),
                        chartLabels = weekLabels,
                        chartVisits = weekVisitSeries,
                        chartOrders = weekOrderSeries
                    ),
                    monthly = PerformancePeriodMetrics(
                        visitTarget = effMonthlyVisits,
                        visitsCompleted = mVisits,
                        orderTarget = effMonthlyOrders,
                        ordersCompleted = mOrders,
                        attendanceDaysPresent = mAttPresent,
                        attendanceTotalDays = 30,
                        attendanceSummaryText = "Present $mAttPresent day(s) in $monthPrefix",
                        achievementPercent = calcAchievement(mVisits, effMonthlyVisits, mOrders, effMonthlyOrders),
                        chartLabels = weekLabels,
                        chartVisits = weekVisitSeries,
                        chartOrders = weekOrderSeries
                    )
                )
            }
        }
        return api.fetchPerformance(session, targetEmployeeId)
    }

    suspend fun getOffers(includeInactive: Boolean = false): Result<List<OfferBanner>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val raw = if (includeInactive) dao.getAllOffersOnce() else dao.getActiveOffersOnce()
                val mapped = raw.map {
                    OfferBanner(it.id, it.title, it.description, it.imageUrl, it.startDate, it.expiryDate, it.isActive)
                }
                if (includeInactive) mapped else {
                    val today = formatDateOnlyNow()
                    mapped.filter {
                        it.isActive &&
                            (it.startDate.isBlank() || it.startDate <= today) &&
                            (it.expiryDate.isBlank() || it.expiryDate >= today)
                    }
                }
            }
        }
        return api.fetchOffers(session, includeInactive)
    }

    suspend fun saveOffer(offer: OfferBanner, imageUri: Uri?): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val id = offer.id.ifBlank { UUID.randomUUID().toString() }
                val storedPath = if (imageUri != null) copyUriToAppStorage(imageUri, "offer_banners", "offer_$id.jpg") else offer.imageUrl
                dao.upsertOffers(
                    listOf(
                        CachedOfferEntity(
                            id = id,
                            title = offer.title.trim(),
                            description = offer.description.trim(),
                            imageUrl = storedPath,
                            startDate = offer.startDate.trim(),
                            expiryDate = offer.expiryDate.trim(),
                            isActive = offer.isActive
                        )
                    )
                )
                if (offer.isActive) {
                    dao.upsertNotification(
                        LocalNotificationEntity(
                            id = UUID.randomUUID().toString(),
                            targetEmployeeId = "ALL",
                            title = "New Offer: ${offer.title.trim()}",
                            message = offer.description.trim(),
                            category = "Offers",
                            timestamp = formatIsoNow(),
                            isRead = false
                        )
                    )
                }
                recordAudit(session.name, "SAVE_OFFER", "Saved offer '${offer.title}'")
            }
        }
        return api.saveOffer(session, offer, imageUri)
    }

    suspend fun deleteOffer(offerId: String): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.deleteOfferById(offerId)
                recordAudit(session.name, "DELETE_OFFER", "Deleted offer $offerId")
            }
        }
        return api.deleteOffer(session, offerId)
    }

    suspend fun getNotifications(): Result<List<AppNotification>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val rows = if (session.role == UserRole.ADMIN) {
                    dao.getAllNotificationsOnce()
                } else {
                    dao.getNotificationsForUser(session.userId)
                }
                rows.map { AppNotification(it.id, it.title, it.message, it.category, it.timestamp, it.isRead) }
            }
        }
        return api.fetchNotifications(session)
    }

    suspend fun markNotificationsRead() {
        if (!isRemoteConfigured()) {
            val session = sessionManager.getSession()
            if (session.userId.isNotBlank()) {
                dao.markNotificationsReadForUser(session.userId)
            }
        }
    }

    suspend fun sendAdminNotification(title: String, message: String, targetEmployeeId: String): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.upsertNotification(
                    LocalNotificationEntity(
                        id = UUID.randomUUID().toString(),
                        targetEmployeeId = targetEmployeeId.ifBlank { "ALL" },
                        title = title.trim(),
                        message = message.trim(),
                        category = "Announcement",
                        timestamp = formatIsoNow(),
                        isRead = false
                    )
                )
                recordAudit(session.name, "SEND_NOTIFICATION", "Sent '$title' to $targetEmployeeId")
            }
        }
        return api.sendAdminNotification(session, title, message, targetEmployeeId)
    }

    suspend fun updateProfile(name: String, phone: String, designation: String, photoUri: Uri?): Result<String> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val photoPath = if (photoUri != null) {
                    copyUriToAppStorage(photoUri, "profile_photos", "profile_${session.userId}.jpg")
                } else {
                    session.photoUrl
                }
                dao.updateUserProfile(session.userId, name.trim(), phone.trim(), designation.trim(), photoPath)
                sessionManager.updateProfileFields(name.trim(), phone.trim(), designation.trim(), photoPath)
                recordAudit(name.trim(), "UPDATE_PROFILE", "Updated own profile")
                photoPath
            }
        }
        return api.updateProfile(session, name, phone, designation, photoUri).onSuccess { photoUrl ->
            sessionManager.updateProfileFields(name, phone, designation, photoUrl)
        }
    }

    suspend fun getAdminDashboard(): Result<AdminDashboardData> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val users = dao.getAllUsersOnce().filter { it.role != UserRole.ADMIN.name }
                val today = formatDateOnlyNow()
                val attendanceToday = dao.getAllAttendanceOnce().filter { it.date == today }
                val visits = dao.getAllVisitsOnce()
                val orders = dao.getAllOrdersOnce()
                val tasks = dao.getAllTasksOnce()
                val targetAll = resolveTargetForEmployee("ALL")

                val visitsToday = visits.count { it.timestampIso.startsWith(today) }
                val ordersToday = orders.count { it.timestampIso.startsWith(today) }
                val presentCount = attendanceToday.size
                val absentCount = (users.count { it.isActive } - presentCount).coerceAtLeast(0)

                val performers = users.map { u ->
                    val empTarget = resolveTargetForEmployee(u.id)
                    val vCount = visits.count { it.employeeId == u.id && it.timestampIso.startsWith(today) }
                    val oCount = orders.count { it.employeeId == u.id && it.timestampIso.startsWith(today) }
                    val pct = calcAchievement(vCount, empTarget.dailyVisitTarget, oCount, empTarget.dailyOrderTarget)
                    EmployeePerformanceRow(u.id, u.name, vCount, oCount, pct)
                }.sortedByDescending { it.targetPercent }

                val weekDates = lastNDaysStrings(7)
                AdminDashboardData(
                    totalEmployees = users.size,
                    activeEmployeesToday = presentCount,
                    todaysVisits = visitsToday,
                    todaysOrders = ordersToday,
                    pendingTasks = tasks.count { it.status != TaskStatus.COMPLETED.name },
                    presentCount = presentCount,
                    absentCount = absentCount,
                    recentActivities = emptyList(),
                    topPerformers = performers,
                    weeklyTrendLabels = weekDates.map { it.takeLast(5) },
                    weeklyVisitSeries = weekDates.map { d -> visits.count { it.timestampIso.startsWith(d) } },
                    weeklyOrderSeries = weekDates.map { d -> orders.count { it.timestampIso.startsWith(d) } }
                )
            }
        }
        return api.fetchAdminDashboard(session)
    }

    suspend fun getEmployees(): Result<List<EmployeeProfile>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.getAllUsersOnce()
                    .filter { it.role != UserRole.ADMIN.name }
                    .map {
                        EmployeeProfile(
                            id = it.id,
                            loginId = it.loginId,
                            name = it.name,
                            phone = it.phone,
                            designation = it.designation,
                            photoUrl = it.photoUrl,
                            isActive = it.isActive,
                            role = UserRole.fromString(it.role),
                            joinedDate = it.joinedDate
                        )
                    }
            }
        }
        return api.fetchEmployees(session)
    }

    suspend fun saveEmployee(employee: EmployeeProfile, password: String?, photoUri: Uri?): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val cleanLogin = employee.loginId.trim()
                require(cleanLogin.isNotBlank()) { "Employee Login ID is required." }
                require(employee.name.isNotBlank()) { "Employee name is required." }
                val existing = if (employee.id.isNotBlank()) dao.findUserById(employee.id) else dao.findUserByLoginOrId(cleanLogin)
                val targetId = existing?.id ?: cleanLogin
                if (existing == null && password.isNullOrBlank()) {
                    throw IllegalArgumentException("Initial password is required when creating a new employee.")
                }
                val (hash, salt) = if (!password.isNullOrBlank()) {
                    val s = PasswordHasher.generateSaltHex()
                    PasswordHasher.hashPassword(password, s) to s
                } else {
                    existing!!.passwordHash to existing.passwordSalt
                }
                val photoPath = if (photoUri != null) {
                    copyUriToAppStorage(photoUri, "profile_photos", "emp_$targetId.jpg")
                } else {
                    existing?.photoUrl ?: employee.photoUrl
                }
                dao.upsertUser(
                    LocalUserEntity(
                        id = targetId,
                        loginId = cleanLogin,
                        name = employee.name.trim(),
                        phone = employee.phone.trim(),
                        designation = employee.designation.trim().ifBlank { "Field Executive" },
                        photoUrl = photoPath,
                        role = UserRole.EMPLOYEE.name,
                        isActive = employee.isActive,
                        passwordHash = hash,
                        passwordSalt = salt,
                        joinedDate = existing?.joinedDate ?: formatDateOnlyNow()
                    )
                )
                recordAudit(session.name, "SAVE_EMPLOYEE", "Saved employee ${employee.name} ($cleanLogin)")
            }
        }
        return api.saveEmployee(session, employee, password, photoUri)
    }

    suspend fun toggleEmployeeStatus(employeeId: String, isActive: Boolean): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.setUserActive(employeeId, isActive)
                recordAudit(session.name, "EMPLOYEE_STATUS", "$employeeId active=$isActive")
            }
        }
        return api.toggleEmployeeStatus(session, employeeId, isActive)
    }

    suspend fun resetEmployeePassword(employeeId: String, newPassword: String): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                val salt = PasswordHasher.generateSaltHex()
                val hash = PasswordHasher.hashPassword(newPassword, salt)
                dao.updateUserPassword(employeeId, hash, salt)
                recordAudit(session.name, "RESET_PASSWORD", "Reset password for $employeeId")
            }
        }
        return api.resetEmployeePassword(session, employeeId, newPassword)
    }

    suspend fun getLiveLocations(): Result<List<LiveLocationPoint>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.getAllLiveLocationsOnce().map {
                    LiveLocationPoint(it.employeeId, it.employeeName, it.latitude, it.longitude, it.accuracyMeters, it.updatedAt, it.isTrackingActive)
                }
            }
        }
        return api.fetchLiveLocations(session)
    }

    suspend fun pushLiveLocation(gps: GpsReading): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                if (session.isAuthenticated) {
                    dao.upsertLiveLocation(
                        LocalLiveLocationEntity(
                            employeeId = session.userId,
                            employeeName = session.name,
                            latitude = gps.latitude,
                            longitude = gps.longitude,
                            accuracyMeters = gps.accuracyMeters,
                            updatedAt = gps.timestampIso,
                            isTrackingActive = true
                        )
                    )
                }
            }
        }
        return api.pushLiveLocation(session, gps.latitude, gps.longitude, gps.accuracyMeters, gps.timestampIso)
    }

    suspend fun getTargets(): Result<List<TargetSettings>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.getAllTargetsOnce().map {
                    TargetSettings(it.employeeId, it.dailyVisitTarget, it.dailyOrderTarget, it.weeklyVisitTarget, it.weeklyOrderTarget, it.monthlyVisitTarget, it.monthlyOrderTarget)
                }
            }
        }
        return api.fetchTargets(session)
    }

    suspend fun saveTargets(targets: TargetSettings): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.upsertTarget(
                    LocalTargetEntity(
                        employeeId = targets.employeeId.ifBlank { "ALL" },
                        dailyVisitTarget = targets.dailyVisitTarget,
                        dailyOrderTarget = targets.dailyOrderTarget,
                        weeklyVisitTarget = targets.weeklyVisitTarget,
                        weeklyOrderTarget = targets.weeklyOrderTarget,
                        monthlyVisitTarget = targets.monthlyVisitTarget,
                        monthlyOrderTarget = targets.monthlyOrderTarget
                    )
                )
                recordAudit(session.name, "SAVE_TARGETS", "Updated targets for ${targets.employeeId}")
            }
        }
        return api.saveTargets(session, targets)
    }

    suspend fun getLeaves(): Result<List<LeaveRequest>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.getAllLeavesOnce().map {
                    LeaveRequest(it.id, it.employeeId, it.employeeName, it.fromDate, it.toDate, it.reason, it.status)
                }
            }
        }
        return api.fetchLeaves(session)
    }

    suspend fun updateLeaveStatus(leaveId: String, status: String): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.updateLeaveStatus(leaveId, status)
                recordAudit(session.name, "LEAVE_STATUS", "Leave $leaveId -> $status")
            }
        }
        return api.updateLeaveStatus(session, leaveId, status)
    }

    suspend fun getMyLeaves(): Result<List<LeaveRequest>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.getLeavesForEmployeeOnce(session.userId).map {
                    LeaveRequest(it.id, it.employeeId, it.employeeName, it.fromDate, it.toDate, it.reason, it.status)
                }
            }
        }
        return api.fetchLeaves(session).map { list ->
            list.filter { it.employeeId == session.userId }
        }
    }

    suspend fun submitLeaveRequest(fromDate: String, toDate: String, reason: String): Result<Unit> {
        val session = sessionManager.getSession()
        if (isRemoteConfigured()) {
            return Result.failure(IllegalStateException("Leave submission via remote backend requires Admin panel or SarvSetu web portal."))
        }
        return runCatching {
            val cleanFrom = fromDate.trim()
            val cleanTo = toDate.trim()
            val cleanReason = reason.trim()
            require(cleanFrom.isNotBlank() && cleanTo.isNotBlank()) { "From Date and To Date are required." }
            require(cleanReason.isNotBlank()) { "Please enter a reason for leave." }
            val id = UUID.randomUUID().toString()
            dao.upsertLeave(
                LocalLeaveEntity(
                    id = id,
                    employeeId = session.userId,
                    employeeName = session.name,
                    fromDate = cleanFrom,
                    toDate = cleanTo,
                    reason = cleanReason,
                    status = "PENDING"
                )
            )
            dao.upsertNotification(
                LocalNotificationEntity(
                    id = UUID.randomUUID().toString(),
                    targetEmployeeId = "ADMIN",
                    title = "Leave Request: ${session.name}",
                    message = "$cleanFrom to $cleanTo — $cleanReason",
                    category = "Leaves",
                    timestamp = formatIsoNow(),
                    isRead = false
                )
            )
            recordAudit(session.name, "APPLY_LEAVE", "$cleanFrom to $cleanTo ($cleanReason)")
        }
    }

    suspend fun getServices(): Result<List<ServiceItem>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.getAllServicesOnce().map { ServiceItem(it.id, it.name, it.description, it.isActive) }
            }
        }
        return api.fetchServices(session)
    }

    suspend fun saveService(service: ServiceItem): Result<Unit> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.upsertService(
                    LocalServiceEntity(
                        id = service.id.ifBlank { UUID.randomUUID().toString() },
                        name = service.name.trim(),
                        description = service.description.trim(),
                        isActive = service.isActive
                    )
                )
                recordAudit(session.name, "SAVE_SERVICE", "Saved service '${service.name}'")
            }
        }
        return api.saveService(session, service)
    }

    suspend fun getDocuments(): Result<List<DocumentItem>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) return Result.success(emptyList())
        return api.fetchDocuments(session)
    }

    suspend fun getAuditLogs(): Result<List<AuditLogItem>> {
        val session = sessionManager.getSession()
        if (!isRemoteConfigured()) {
            return runCatching {
                dao.getAllAuditLogsOnce().map {
                    AuditLogItem(it.id, it.actorName, it.action, it.details, it.timestamp)
                }
            }
        }
        return api.fetchAuditLogs(session)
    }

    private suspend fun resolveTargetForEmployee(employeeId: String): TargetSettings {
        val specific = dao.getTargetForEmployee(employeeId)
        val fallback = dao.getTargetForEmployee("ALL")
        val row = specific ?: fallback
        return if (row != null) {
            TargetSettings(row.employeeId, row.dailyVisitTarget, row.dailyOrderTarget, row.weeklyVisitTarget, row.weeklyOrderTarget, row.monthlyVisitTarget, row.monthlyOrderTarget)
        } else {
            TargetSettings()
        }
    }

    private fun filterValidOffers(list: List<CachedOfferEntity>, today: String): List<OfferBanner> =
        list.filter {
            it.isActive &&
                (it.startDate.isBlank() || it.startDate <= today) &&
                (it.expiryDate.isBlank() || it.expiryDate >= today)
        }.map { OfferBanner(it.id, it.title, it.description, it.imageUrl, it.startDate, it.expiryDate, it.isActive) }

    private fun calcAchievement(vDone: Int, vTarget: Int, oDone: Int, oTarget: Int): Int {
        val parts = mutableListOf<Float>()
        if (vTarget > 0) parts.add((vDone.toFloat() / vTarget).coerceIn(0f, 1f))
        if (oTarget > 0) parts.add((oDone.toFloat() / oTarget).coerceIn(0f, 1f))
        if (parts.isEmpty()) return 0
        return ((parts.average() * 100).toInt()).coerceIn(0, 100)
    }

    private fun calculateWorkingHours(inTime: String, outTime: String): String {
        return try {
            val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
            val d1 = sdf.parse(inTime) ?: return "--"
            val d2 = sdf.parse(outTime) ?: return "--"
            val mins = ((d2.time - d1.time) / 60_000L).coerceAtLeast(0L)
            "${mins / 60}h ${"%02d".format(mins % 60)}m"
        } catch (_: Exception) {
            "--"
        }
    }

    private suspend fun recordAudit(actor: String, action: String, details: String) {
        dao.insertAuditLog(
            LocalAuditLogEntity(
                id = UUID.randomUUID().toString(),
                actorName = actor,
                action = action,
                details = details,
                timestamp = formatIsoNow()
            )
        )
    }

    private fun copyUriToAppStorage(uri: Uri, folder: String, fileName: String): String {
        val dir = File(context.filesDir, folder).apply { mkdirs() }
        val outFile = File(dir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        }
        return outFile.absolutePath
    }

    private fun lastNDaysStrings(days: Int): List<String> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        return (days - 1 downTo 0).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, -offset)
            sdf.format(c.time)
        }
    }

    companion object {
        fun formatIsoNow(): String =
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

        fun formatDateOnlyNow(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
