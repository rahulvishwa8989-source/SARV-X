package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.BuildConfig
import com.example.data.local.SessionManager
import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class BackendNotConfiguredException(message: String) : IOException(message)
class ServerRejectedException(message: String) : IOException(message)

class SarvSetuApiClient(
    private val context: Context,
    private val sessionManager: SessionManager
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val okHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)

        if (BuildConfig.DEBUG) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
        }
        builder.build()
    }

    suspend fun testConnection(candidateUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = validateUrl(candidateUrl)
            val request = Request.Builder()
                .url("$cleanUrl?action=ping")
                .get()
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code}: ${response.message}")
                }
                if (body.trimStart().startsWith("<")) {
                    throw ServerRejectedException(
                        "Apps Script returned an HTML page instead of JSON. Ensure Web App access is set to 'Anyone'."
                    )
                }
                val json = JSONObject(body)
                json.optString("message").ifBlank { "Connected to SarvSetu 2.0 backend." }
            }
        }
    }

    suspend fun login(
        loginId: String,
        password: String,
        expectedRole: UserRole
    ): Result<UserSession> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("action", "login")
                put("loginId", loginId.trim())
                put("employeeId", loginId.trim())
                put("password", password)
                put("expectedRole", expectedRole.name)
            }
            val data = executePost(payload)
            val userObj = data.optJSONObject("user") ?: data
            val serverRole = UserRole.fromString(
                userObj.optString("role", data.optString("role", expectedRole.name))
            )
            if (expectedRole == UserRole.ADMIN && serverRole != UserRole.ADMIN) {
                throw ServerRejectedException("Access denied: This account does not have Admin privileges.")
            }
            if (expectedRole == UserRole.EMPLOYEE && serverRole == UserRole.ADMIN) {
                // Allow admin or reject based on strict role gate; prompt says separate login
                throw ServerRejectedException("Please use the Admin Login portal for Administrator accounts.")
            }
            val token = data.optString("token")
                .ifBlank { userObj.optString("token") }
                .ifBlank { userObj.optString("sessionToken") }
            val userId = userObj.optString("id")
                .ifBlank { userObj.optString("employeeId") }
                .ifBlank { loginId.trim() }
            if (token.isBlank()) {
                throw ServerRejectedException("Server did not return an authenticated session token.")
            }
            UserSession(
                token = token,
                userId = userId,
                loginId = userObj.optString("loginId").ifBlank { loginId.trim() },
                name = userObj.optString("name").ifBlank { userObj.optString("fullName", userId) },
                role = serverRole,
                designation = userObj.optString("designation").ifBlank { serverRole.name },
                phone = userObj.optString("phone"),
                photoUrl = userObj.optString("photoUrl")
            )
        }
    }

    suspend fun requestPasswordReset(loginId: String, role: UserRole): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("action", "forgotPassword")
                    put("loginId", loginId.trim())
                    put("role", role.name)
                }
                val root = executePostRaw(payload)
                root.optString("message").ifBlank {
                    "Password reset request submitted to your administrator."
                }
            }
        }

    suspend fun changePassword(
        session: UserSession,
        currentPassword: String,
        newPassword: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("changePassword", session).apply {
                put("currentPassword", currentPassword)
                put("newPassword", newPassword)
            }
            val root = executePostRaw(payload)
            root.optString("message").ifBlank { "Password updated successfully." }
        }
    }

    suspend fun fetchEmployeeDashboard(session: UserSession): Result<EmployeeDashboardData> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getDashboard", session)
                val data = executePost(payload)
                val attObj = data.optJSONObject("attendance") ?: JSONObject()
                val attendance = AttendanceSummary(
                    isCheckedIn = attObj.optBoolean("isCheckedIn", false),
                    isCheckedOut = attObj.optBoolean("isCheckedOut", false),
                    statusLabel = attObj.optString("status", "Not Checked In"),
                    clockInTime = attObj.optString("clockInTime", "--"),
                    clockOutTime = attObj.optString("clockOutTime", "--"),
                    workingHours = attObj.optString("workingHours", "0h 00m"),
                    clockInLat = attObj.optNullableDouble("clockInLat"),
                    clockInLng = attObj.optNullableDouble("clockInLng"),
                    clockOutLat = attObj.optNullableDouble("clockOutLat"),
                    clockOutLng = attObj.optNullableDouble("clockOutLng"),
                    selfieUrl = attObj.optString("selfieUrl")
                )
                val offers = parseOffers(data.optJSONArray("offers") ?: data.optJSONArray("activeOffers"))
                val activities = parseActivities(data.optJSONArray("recentActivities"))
                EmployeeDashboardData(
                    currentDate = data.optString("currentDate"),
                    attendance = attendance,
                    dailyVisitTarget = data.optInt("dailyVisitTarget", 30),
                    completedVisitsToday = data.optInt("completedVisitsToday", 0),
                    dailyOrderTarget = data.optInt("dailyOrderTarget", 10),
                    completedOrdersToday = data.optInt("completedOrdersToday", 0),
                    pendingTasksCount = data.optInt("pendingTasksCount", 0),
                    activeOffers = offers,
                    recentActivities = activities,
                    unreadNotificationsCount = data.optInt("unreadNotificationsCount", 0)
                )
            }
        }

    suspend fun submitVisit(
        session: UserSession,
        idempotencyKey: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float,
        timestampIso: String,
        remark: String,
        localPhotoPath: String
    ): Result<VisitRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val base64Photo = encodeFileToBase64(localPhotoPath)
            val payload = authorizedPayload("submitVisit", session).apply {
                put("idempotencyKey", idempotencyKey)
                put("latitude", latitude)
                put("longitude", longitude)
                put("accuracy", accuracyMeters.toDouble())
                put("timestamp", timestampIso)
                put("remark", remark)
                put("photoBase64", base64Photo)
                put("photoMimeType", "image/jpeg")
                put("photoFileName", "visit_${session.userId}_${System.currentTimeMillis()}.jpg")
            }
            val data = executePost(payload)
            VisitRecord(
                id = data.optString("id").ifBlank { idempotencyKey },
                employeeId = session.userId,
                employeeName = session.name,
                latitude = latitude,
                longitude = longitude,
                accuracyMeters = accuracyMeters,
                timestampIso = timestampIso,
                remark = remark,
                photoUrl = data.optString("photoUrl"),
                localPhotoPath = localPhotoPath,
                syncStatus = SyncStatus.SYNCED
            )
        }
    }

    suspend fun submitOrder(
        session: UserSession,
        idempotencyKey: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float,
        timestampIso: String,
        remark: String,
        localPhotoPath: String
    ): Result<OrderRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val base64Photo = encodeFileToBase64(localPhotoPath)
            val payload = authorizedPayload("submitOrder", session).apply {
                put("idempotencyKey", idempotencyKey)
                put("latitude", latitude)
                put("longitude", longitude)
                put("accuracy", accuracyMeters.toDouble())
                put("timestamp", timestampIso)
                put("remark", remark)
                put("photoBase64", base64Photo)
                put("photoMimeType", "image/jpeg")
                put("photoFileName", "order_${session.userId}_${System.currentTimeMillis()}.jpg")
            }
            val data = executePost(payload)
            OrderRecord(
                id = data.optString("id").ifBlank { idempotencyKey },
                employeeId = session.userId,
                employeeName = session.name,
                latitude = latitude,
                longitude = longitude,
                accuracyMeters = accuracyMeters,
                timestampIso = timestampIso,
                remark = remark,
                photoUrl = data.optString("photoUrl"),
                localPhotoPath = localPhotoPath,
                syncStatus = SyncStatus.SYNCED
            )
        }
    }

    suspend fun clockIn(
        session: UserSession,
        idempotencyKey: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float,
        timestampIso: String,
        localSelfiePath: String
    ): Result<AttendanceSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val base64Selfie = encodeFileToBase64(localSelfiePath)
            val payload = authorizedPayload("clockIn", session).apply {
                put("idempotencyKey", idempotencyKey)
                put("latitude", latitude)
                put("longitude", longitude)
                put("accuracy", accuracyMeters.toDouble())
                put("timestamp", timestampIso)
                put("photoBase64", base64Selfie)
                put("photoMimeType", "image/jpeg")
                put("photoFileName", "attendance_in_${session.userId}_${System.currentTimeMillis()}.jpg")
            }
            val data = executePost(payload)
            AttendanceSummary(
                isCheckedIn = true,
                isCheckedOut = false,
                statusLabel = data.optString("status", "Present"),
                clockInTime = data.optString("clockInTime", timestampIso),
                clockOutTime = "--",
                workingHours = data.optString("workingHours", "0h 00m"),
                clockInLat = latitude,
                clockInLng = longitude,
                selfieUrl = data.optString("selfieUrl"),
                syncStatus = SyncStatus.SYNCED
            )
        }
    }

    suspend fun clockOut(
        session: UserSession,
        idempotencyKey: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float,
        timestampIso: String
    ): Result<AttendanceSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("clockOut", session).apply {
                put("idempotencyKey", idempotencyKey)
                put("latitude", latitude)
                put("longitude", longitude)
                put("accuracy", accuracyMeters.toDouble())
                put("timestamp", timestampIso)
            }
            val data = executePost(payload)
            AttendanceSummary(
                isCheckedIn = true,
                isCheckedOut = true,
                statusLabel = data.optString("status", "Checked Out"),
                clockInTime = data.optString("clockInTime", "--"),
                clockOutTime = data.optString("clockOutTime", timestampIso),
                workingHours = data.optString("workingHours", "--"),
                clockOutLat = latitude,
                clockOutLng = longitude,
                syncStatus = SyncStatus.SYNCED
            )
        }
    }

    suspend fun fetchAttendanceHistory(
        session: UserSession,
        employeeIdFilter: String? = null
    ): Result<List<AttendanceRecord>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("getAttendanceHistory", session).apply {
                if (!employeeIdFilter.isNullOrBlank()) put("targetEmployeeId", employeeIdFilter)
            }
            val data = executePost(payload)
            val arr = data.optJSONArray("records") ?: data.optJSONArray("attendance") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        AttendanceRecord(
                            id = obj.optString("id", "att_$i"),
                            employeeId = obj.optString("employeeId", session.userId),
                            employeeName = obj.optString("employeeName", session.name),
                            date = obj.optString("date"),
                            clockInTime = obj.optString("clockInTime", "--"),
                            clockOutTime = obj.optString("clockOutTime", "--"),
                            workingHours = obj.optString("workingHours", "0h 00m"),
                            status = obj.optString("status", "Present"),
                            clockInLat = obj.optNullableDouble("clockInLat"),
                            clockInLng = obj.optNullableDouble("clockInLng"),
                            clockOutLat = obj.optNullableDouble("clockOutLat"),
                            clockOutLng = obj.optNullableDouble("clockOutLng"),
                            selfieUrl = obj.optString("selfieUrl"),
                            syncStatus = SyncStatus.SYNCED
                        )
                    )
                }
            }
        }
    }

    suspend fun fetchVisits(
        session: UserSession,
        employeeIdFilter: String? = null,
        dateFilter: String? = null
    ): Result<List<VisitRecord>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("getVisits", session).apply {
                if (!employeeIdFilter.isNullOrBlank()) put("targetEmployeeId", employeeIdFilter)
                if (!dateFilter.isNullOrBlank()) put("date", dateFilter)
            }
            val data = executePost(payload)
            val arr = data.optJSONArray("visits") ?: data.optJSONArray("records") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        VisitRecord(
                            id = obj.optString("id", "visit_$i"),
                            employeeId = obj.optString("employeeId", session.userId),
                            employeeName = obj.optString("employeeName", session.name),
                            latitude = obj.optDouble("latitude", 0.0),
                            longitude = obj.optDouble("longitude", 0.0),
                            accuracyMeters = obj.optDouble("accuracy", 0.0).toFloat(),
                            timestampIso = obj.optString("timestamp"),
                            remark = obj.optString("remark"),
                            photoUrl = obj.optString("photoUrl"),
                            syncStatus = SyncStatus.SYNCED
                        )
                    )
                }
            }
        }
    }

    suspend fun fetchOrders(
        session: UserSession,
        employeeIdFilter: String? = null,
        dateFilter: String? = null
    ): Result<List<OrderRecord>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("getOrders", session).apply {
                if (!employeeIdFilter.isNullOrBlank()) put("targetEmployeeId", employeeIdFilter)
                if (!dateFilter.isNullOrBlank()) put("date", dateFilter)
            }
            val data = executePost(payload)
            val arr = data.optJSONArray("orders") ?: data.optJSONArray("records") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        OrderRecord(
                            id = obj.optString("id", "order_$i"),
                            employeeId = obj.optString("employeeId", session.userId),
                            employeeName = obj.optString("employeeName", session.name),
                            latitude = obj.optDouble("latitude", 0.0),
                            longitude = obj.optDouble("longitude", 0.0),
                            accuracyMeters = obj.optDouble("accuracy", 0.0).toFloat(),
                            timestampIso = obj.optString("timestamp"),
                            remark = obj.optString("remark"),
                            photoUrl = obj.optString("photoUrl"),
                            syncStatus = SyncStatus.SYNCED
                        )
                    )
                }
            }
        }
    }

    suspend fun fetchTasks(
        session: UserSession,
        employeeIdFilter: String? = null
    ): Result<List<TaskItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("getTasks", session).apply {
                if (!employeeIdFilter.isNullOrBlank()) put("targetEmployeeId", employeeIdFilter)
            }
            val data = executePost(payload)
            val arr = data.optJSONArray("tasks") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        TaskItem(
                            id = obj.optString("id", "task_$i"),
                            employeeId = obj.optString("employeeId", session.userId),
                            employeeName = obj.optString("employeeName", session.name),
                            title = obj.optString("title"),
                            description = obj.optString("description"),
                            assignedDate = obj.optString("assignedDate"),
                            dueDate = obj.optString("dueDate"),
                            priority = TaskPriority.fromString(obj.optString("priority")),
                            status = TaskStatus.fromString(obj.optString("status"))
                        )
                    )
                }
            }
        }
    }

    suspend fun updateTaskStatus(
        session: UserSession,
        taskId: String,
        newStatus: TaskStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("updateTaskStatus", session).apply {
                put("taskId", taskId)
                put("status", newStatus.name)
            }
            executePost(payload)
            Unit
        }
    }

    suspend fun createTask(
        session: UserSession,
        targetEmployeeId: String,
        title: String,
        description: String,
        priority: TaskPriority,
        dueDate: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("createTask", session).apply {
                put("targetEmployeeId", targetEmployeeId)
                put("title", title)
                put("description", description)
                put("priority", priority.name)
                put("dueDate", dueDate)
            }
            executePost(payload)
            Unit
        }
    }

    suspend fun fetchPerformance(
        session: UserSession,
        targetEmployeeId: String? = null
    ): Result<PerformanceOverview> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("getPerformance", session).apply {
                if (!targetEmployeeId.isNullOrBlank()) put("targetEmployeeId", targetEmployeeId)
            }
            val data = executePost(payload)
            PerformanceOverview(
                daily = parsePeriodMetrics(data.optJSONObject("daily")),
                weekly = parsePeriodMetrics(data.optJSONObject("weekly")),
                monthly = parsePeriodMetrics(data.optJSONObject("monthly"))
            )
        }
    }

    suspend fun fetchOffers(session: UserSession, includeInactive: Boolean = false): Result<List<OfferBanner>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getOffers", session).apply {
                    put("includeInactive", includeInactive)
                }
                val data = executePost(payload)
                parseOffers(data.optJSONArray("offers"))
            }
        }

    suspend fun saveOffer(
        session: UserSession,
        offer: OfferBanner,
        imageUri: Uri?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("saveOffer", session).apply {
                put("id", offer.id)
                put("title", offer.title)
                put("description", offer.description)
                put("startDate", offer.startDate)
                put("expiryDate", offer.expiryDate)
                put("isActive", offer.isActive)
                if (imageUri != null) {
                    put("photoBase64", encodeUriToBase64(imageUri))
                    put("photoMimeType", "image/jpeg")
                    put("photoFileName", "offer_${System.currentTimeMillis()}.jpg")
                } else {
                    put("imageUrl", offer.imageUrl)
                }
            }
            executePost(payload)
            Unit
        }
    }

    suspend fun deleteOffer(session: UserSession, offerId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("deleteOffer", session).apply {
                    put("offerId", offerId)
                }
                executePost(payload)
                Unit
            }
        }

    suspend fun fetchNotifications(session: UserSession): Result<List<AppNotification>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getNotifications", session)
                val data = executePost(payload)
                val arr = data.optJSONArray("notifications") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            AppNotification(
                                id = obj.optString("id", "notif_$i"),
                                title = obj.optString("title"),
                                message = obj.optString("message"),
                                category = obj.optString("category", "General"),
                                timestamp = obj.optString("timestamp"),
                                isRead = obj.optBoolean("isRead", false)
                            )
                        )
                    }
                }
            }
        }

    suspend fun sendAdminNotification(
        session: UserSession,
        title: String,
        message: String,
        targetEmployeeId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("sendNotification", session).apply {
                put("title", title)
                put("message", message)
                put("targetEmployeeId", targetEmployeeId)
            }
            executePost(payload)
            Unit
        }
    }

    suspend fun updateProfile(
        session: UserSession,
        name: String,
        phone: String,
        designation: String,
        photoUri: Uri?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("updateProfile", session).apply {
                put("name", name)
                put("phone", phone)
                put("designation", designation)
                if (photoUri != null) {
                    put("photoBase64", encodeUriToBase64(photoUri))
                    put("photoMimeType", "image/jpeg")
                    put("photoFileName", "profile_${session.userId}_${System.currentTimeMillis()}.jpg")
                }
            }
            val data = executePost(payload)
            data.optString("photoUrl", session.photoUrl)
        }
    }

    suspend fun fetchAdminDashboard(session: UserSession): Result<AdminDashboardData> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getAdminDashboard", session)
                val data = executePost(payload)
                val perfArr = data.optJSONArray("topPerformers") ?: JSONArray()
                val performers = buildList {
                    for (i in 0 until perfArr.length()) {
                        val o = perfArr.optJSONObject(i) ?: continue
                        add(
                            EmployeePerformanceRow(
                                employeeId = o.optString("employeeId"),
                                employeeName = o.optString("employeeName"),
                                visitsCompleted = o.optInt("visitsCompleted", 0),
                                ordersCompleted = o.optInt("ordersCompleted", 0),
                                targetPercent = o.optInt("targetPercent", 0)
                            )
                        )
                    }
                }
                AdminDashboardData(
                    totalEmployees = data.optInt("totalEmployees", 0),
                    activeEmployeesToday = data.optInt("activeEmployeesToday", 0),
                    todaysVisits = data.optInt("todaysVisits", 0),
                    todaysOrders = data.optInt("todaysOrders", 0),
                    pendingTasks = data.optInt("pendingTasks", 0),
                    presentCount = data.optInt("presentCount", 0),
                    absentCount = data.optInt("absentCount", 0),
                    recentActivities = parseActivities(data.optJSONArray("recentActivities")),
                    topPerformers = performers,
                    weeklyTrendLabels = parseStringArray(data.optJSONArray("weeklyLabels")),
                    weeklyVisitSeries = parseIntArray(data.optJSONArray("weeklyVisits")),
                    weeklyOrderSeries = parseIntArray(data.optJSONArray("weeklyOrders"))
                )
            }
        }

    suspend fun fetchEmployees(session: UserSession): Result<List<EmployeeProfile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getEmployees", session)
                val data = executePost(payload)
                val arr = data.optJSONArray("employees") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            EmployeeProfile(
                                id = o.optString("id"),
                                loginId = o.optString("loginId"),
                                name = o.optString("name"),
                                phone = o.optString("phone"),
                                designation = o.optString("designation"),
                                photoUrl = o.optString("photoUrl"),
                                isActive = o.optBoolean("isActive", true),
                                role = UserRole.fromString(o.optString("role")),
                                joinedDate = o.optString("joinedDate")
                            )
                        )
                    }
                }
            }
        }

    suspend fun saveEmployee(
        session: UserSession,
        employee: EmployeeProfile,
        password: String?,
        photoUri: Uri?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("saveEmployee", session).apply {
                put("targetEmployeeId", employee.id)
                put("loginId", employee.loginId)
                put("name", employee.name)
                put("phone", employee.phone)
                put("designation", employee.designation)
                put("isActive", employee.isActive)
                put("role", employee.role.name)
                if (!password.isNullOrBlank()) put("password", password)
                if (photoUri != null) {
                    put("photoBase64", encodeUriToBase64(photoUri))
                    put("photoMimeType", "image/jpeg")
                    put("photoFileName", "emp_${employee.loginId}_${System.currentTimeMillis()}.jpg")
                }
            }
            executePost(payload)
            Unit
        }
    }

    suspend fun toggleEmployeeStatus(
        session: UserSession,
        targetEmployeeId: String,
        isActive: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("toggleEmployeeStatus", session).apply {
                put("targetEmployeeId", targetEmployeeId)
                put("isActive", isActive)
            }
            executePost(payload)
            Unit
        }
    }

    suspend fun resetEmployeePassword(
        session: UserSession,
        targetEmployeeId: String,
        newPassword: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("resetEmployeePassword", session).apply {
                put("targetEmployeeId", targetEmployeeId)
                put("newPassword", newPassword)
            }
            executePost(payload)
            Unit
        }
    }

    suspend fun fetchLiveLocations(session: UserSession): Result<List<LiveLocationPoint>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getLiveLocations", session)
                val data = executePost(payload)
                val arr = data.optJSONArray("locations") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            LiveLocationPoint(
                                employeeId = o.optString("employeeId"),
                                employeeName = o.optString("employeeName"),
                                latitude = o.optDouble("latitude", 0.0),
                                longitude = o.optDouble("longitude", 0.0),
                                accuracyMeters = o.optDouble("accuracy", 0.0).toFloat(),
                                updatedAt = o.optString("updatedAt"),
                                isTrackingActive = o.optBoolean("isTrackingActive", false)
                            )
                        )
                    }
                }
            }
        }

    suspend fun pushLiveLocation(
        session: UserSession,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float,
        timestampIso: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("updateLiveLocation", session).apply {
                put("latitude", latitude)
                put("longitude", longitude)
                put("accuracy", accuracyMeters.toDouble())
                put("timestamp", timestampIso)
            }
            executePost(payload)
            Unit
        }
    }

    suspend fun fetchTargets(session: UserSession): Result<List<TargetSettings>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getTargets", session)
                val data = executePost(payload)
                val arr = data.optJSONArray("targets") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            TargetSettings(
                                employeeId = o.optString("employeeId", "ALL"),
                                dailyVisitTarget = o.optInt("dailyVisitTarget", 30),
                                dailyOrderTarget = o.optInt("dailyOrderTarget", 10),
                                weeklyVisitTarget = o.optInt("weeklyVisitTarget", 0),
                                weeklyOrderTarget = o.optInt("weeklyOrderTarget", 0),
                                monthlyVisitTarget = o.optInt("monthlyVisitTarget", 0),
                                monthlyOrderTarget = o.optInt("monthlyOrderTarget", 0)
                            )
                        )
                    }
                }
            }
        }

    suspend fun saveTargets(session: UserSession, targets: TargetSettings): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("saveTargets", session).apply {
                    put("targetEmployeeId", targets.employeeId)
                    put("dailyVisitTarget", targets.dailyVisitTarget)
                    put("dailyOrderTarget", targets.dailyOrderTarget)
                    put("weeklyVisitTarget", targets.weeklyVisitTarget)
                    put("weeklyOrderTarget", targets.weeklyOrderTarget)
                    put("monthlyVisitTarget", targets.monthlyVisitTarget)
                    put("monthlyOrderTarget", targets.monthlyOrderTarget)
                }
                executePost(payload)
                Unit
            }
        }

    suspend fun fetchLeaves(session: UserSession): Result<List<LeaveRequest>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getLeaves", session)
                val data = executePost(payload)
                val arr = data.optJSONArray("leaves") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            LeaveRequest(
                                id = o.optString("id"),
                                employeeId = o.optString("employeeId"),
                                employeeName = o.optString("employeeName"),
                                fromDate = o.optString("fromDate"),
                                toDate = o.optString("toDate"),
                                reason = o.optString("reason"),
                                status = o.optString("status", "PENDING")
                            )
                        )
                    }
                }
            }
        }

    suspend fun updateLeaveStatus(
        session: UserSession,
        leaveId: String,
        status: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = authorizedPayload("updateLeaveStatus", session).apply {
                put("leaveId", leaveId)
                put("status", status)
            }
            executePost(payload)
            Unit
        }
    }

    suspend fun fetchServices(session: UserSession): Result<List<ServiceItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getServices", session)
                val data = executePost(payload)
                val arr = data.optJSONArray("services") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            ServiceItem(
                                id = o.optString("id"),
                                name = o.optString("name"),
                                description = o.optString("description"),
                                isActive = o.optBoolean("isActive", true)
                            )
                        )
                    }
                }
            }
        }

    suspend fun saveService(session: UserSession, service: ServiceItem): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("saveService", session).apply {
                    put("id", service.id)
                    put("name", service.name)
                    put("description", service.description)
                    put("isActive", service.isActive)
                }
                executePost(payload)
                Unit
            }
        }

    suspend fun fetchDocuments(session: UserSession): Result<List<DocumentItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getDocuments", session)
                val data = executePost(payload)
                val arr = data.optJSONArray("documents") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            DocumentItem(
                                id = o.optString("id"),
                                title = o.optString("title"),
                                category = o.optString("category"),
                                driveUrl = o.optString("driveUrl"),
                                uploadedAt = o.optString("uploadedAt")
                            )
                        )
                    }
                }
            }
        }

    suspend fun fetchAuditLogs(session: UserSession): Result<List<AuditLogItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = authorizedPayload("getAuditLogs", session)
                val data = executePost(payload)
                val arr = data.optJSONArray("logs") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            AuditLogItem(
                                id = o.optString("id"),
                                actorName = o.optString("actorName"),
                                action = o.optString("action"),
                                details = o.optString("details"),
                                timestamp = o.optString("timestamp")
                            )
                        )
                    }
                }
            }
        }

    private suspend fun executePost(payload: JSONObject): JSONObject {
        val root = executePostRaw(payload)
        return root.optJSONObject("data") ?: root
    }

    private suspend fun executePostRaw(payload: JSONObject): JSONObject {
        val url = validateUrl(sessionManager.getBackendUrl())
        val requestBody = payload.toString().toRequestBody(jsonMediaType)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .header("Accept", "application/json")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Backend HTTP ${response.code}: ${response.message}")
            }
            if (rawBody.trimStart().startsWith("<")) {
                throw ServerRejectedException(
                    "SarvSetu Apps Script returned HTML instead of JSON. Verify Web App URL ends with /exec and access is set to 'Anyone'."
                )
            }
            val json = JSONObject(rawBody)
            val status = json.optString("status").lowercase()
            val okFlag = if (json.has("success")) json.optBoolean("success", true) else true
            if (status == "error" || status == "fail" || !okFlag) {
                val errMsg = json.optString("message").ifBlank {
                    json.optString("error", "Backend rejected the request.")
                }
                throw ServerRejectedException(errMsg)
            }
            return json
        }
    }

    private fun authorizedPayload(action: String, session: UserSession): JSONObject =
        JSONObject().apply {
            put("action", action)
            put("token", session.token)
            put("userId", session.userId)
            put("employeeId", session.userId)
            put("role", session.role.name)
        }

    private fun validateUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) {
            throw BackendNotConfiguredException(
                "SarvSetu 2.0 backend URL is not configured. Open Server Settings to enter your Google Apps Script /exec URL."
            )
        }
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            throw BackendNotConfiguredException("Backend URL must start with https://")
        }
        return trimmed
    }

    private fun parseOffers(arr: JSONArray?): List<OfferBanner> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    OfferBanner(
                        id = o.optString("id", "offer_$i"),
                        title = o.optString("title"),
                        description = o.optString("description"),
                        imageUrl = o.optString("imageUrl"),
                        startDate = o.optString("startDate"),
                        expiryDate = o.optString("expiryDate"),
                        isActive = o.optBoolean("isActive", true)
                    )
                )
            }
        }
    }

    private fun parseActivities(arr: JSONArray?): List<ActivityFeedItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ActivityFeedItem(
                        id = o.optString("id", "act_$i"),
                        type = o.optString("type", "ACTIVITY"),
                        title = o.optString("title"),
                        subtitle = o.optString("subtitle"),
                        timestamp = o.optString("timestamp"),
                        syncStatus = SyncStatus.SYNCED
                    )
                )
            }
        }
    }

    private fun parsePeriodMetrics(obj: JSONObject?): PerformancePeriodMetrics {
        if (obj == null) return PerformancePeriodMetrics()
        return PerformancePeriodMetrics(
            visitTarget = obj.optInt("visitTarget", 0),
            visitsCompleted = obj.optInt("visitsCompleted", 0),
            orderTarget = obj.optInt("orderTarget", 0),
            ordersCompleted = obj.optInt("ordersCompleted", 0),
            attendanceDaysPresent = obj.optInt("attendanceDaysPresent", 0),
            attendanceTotalDays = obj.optInt("attendanceTotalDays", 0),
            attendanceSummaryText = obj.optString("attendanceSummary"),
            achievementPercent = obj.optInt("achievementPercent", 0),
            rank = if (obj.has("rank") && !obj.isNull("rank")) obj.optInt("rank") else null,
            chartLabels = parseStringArray(obj.optJSONArray("chartLabels")),
            chartVisits = parseIntArray(obj.optJSONArray("chartVisits")),
            chartOrders = parseIntArray(obj.optJSONArray("chartOrders"))
        )
    }

    private fun parseStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return List(arr.length()) { idx -> arr.optString(idx) }
    }

    private fun parseIntArray(arr: JSONArray?): List<Int> {
        if (arr == null) return emptyList()
        return List(arr.length()) { idx -> arr.optInt(idx, 0) }
    }

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (has(key) && !isNull(key)) optDouble(key) else null

    private fun encodeFileToBase64(path: String): String {
        val file = File(path)
        if (!file.exists()) throw IOException("Captured photo file not found at $path")
        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            ?: throw IOException("Unable to decode captured image.")
        return compressBitmapToBase64(bitmap)
    }

    private fun encodeUriToBase64(uri: Uri): String {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open selected image URI.")
        val bitmap = input.use { BitmapFactory.decodeStream(it) }
            ?: throw IOException("Unable to decode selected image.")
        return compressBitmapToBase64(bitmap)
    }

    private fun compressBitmapToBase64(source: Bitmap): String {
        val maxDim = 1280
        val ratio = minOf(
            maxDim.toFloat() / source.width.coerceAtLeast(1),
            maxDim.toFloat() / source.height.coerceAtLeast(1),
            1f
        )
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * ratio).toInt().coerceAtLeast(1),
                (source.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
