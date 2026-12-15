package com.example.ui.admin

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.SarvXRepository
import com.example.util.CsvExporter
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AdminViewModel(
    application: Application,
    private val repository: SarvXRepository
) : AndroidViewModel(application) {

    val session: StateFlow<UserSession> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSession())

    val backendUrl: StateFlow<String> = repository.backendUrlFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val darkMode: StateFlow<Boolean> = repository.sessionManager.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _dashboard = MutableStateFlow(AdminDashboardData())
    val dashboard: StateFlow<AdminDashboardData> = _dashboard.asStateFlow()

    private val _employees = MutableStateFlow<List<EmployeeProfile>>(emptyList())
    val employees: StateFlow<List<EmployeeProfile>> = _employees.asStateFlow()

    private val _liveLocations = MutableStateFlow<List<LiveLocationPoint>>(emptyList())
    val liveLocations: StateFlow<List<LiveLocationPoint>> = _liveLocations.asStateFlow()

    private val _attendance = MutableStateFlow<List<AttendanceRecord>>(emptyList())
    val attendance: StateFlow<List<AttendanceRecord>> = _attendance.asStateFlow()

    private val _visits = MutableStateFlow<List<VisitRecord>>(emptyList())
    val visits: StateFlow<List<VisitRecord>> = _visits.asStateFlow()

    private val _orders = MutableStateFlow<List<OrderRecord>>(emptyList())
    val orders: StateFlow<List<OrderRecord>> = _orders.asStateFlow()

    private val _tasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val tasks: StateFlow<List<TaskItem>> = _tasks.asStateFlow()

    private val _leaves = MutableStateFlow<List<LeaveRequest>>(emptyList())
    val leaves: StateFlow<List<LeaveRequest>> = _leaves.asStateFlow()

    private val _services = MutableStateFlow<List<ServiceItem>>(emptyList())
    val services: StateFlow<List<ServiceItem>> = _services.asStateFlow()

    private val _targets = MutableStateFlow<List<TargetSettings>>(emptyList())
    val targets: StateFlow<List<TargetSettings>> = _targets.asStateFlow()

    private val _offers = MutableStateFlow<List<OfferBanner>>(emptyList())
    val offers: StateFlow<List<OfferBanner>> = _offers.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _documents = MutableStateFlow<List<DocumentItem>>(emptyList())
    val documents: StateFlow<List<DocumentItem>> = _documents.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLogItem>>(emptyList())
    val auditLogs: StateFlow<List<AuditLogItem>> = _auditLogs.asStateFlow()

    private val _performance = MutableStateFlow(PerformanceOverview())
    val performance: StateFlow<PerformanceOverview> = _performance.asStateFlow()

    fun clearMessages() {
        _feedback.value = null
        _error.value = null
    }

    fun loadDashboard() = runTask {
        repository.getAdminDashboard().fold(
            onSuccess = { _dashboard.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadEmployees() = runTask {
        repository.getEmployees().fold(
            onSuccess = { _employees.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun saveEmployee(employee: EmployeeProfile, password: String?, photoUri: Uri?) = runTask {
        repository.saveEmployee(employee, password, photoUri).fold(
            onSuccess = {
                _feedback.value = "Employee saved successfully."
                loadEmployees()
            },
            onFailure = { _error.value = it.message }
        )
    }

    fun toggleEmployeeStatus(id: String, active: Boolean) = runTask {
        repository.toggleEmployeeStatus(id, active).fold(
            onSuccess = {
                _feedback.value = if (active) "Employee activated." else "Employee deactivated."
                loadEmployees()
            },
            onFailure = { _error.value = it.message }
        )
    }

    fun resetEmployeePassword(id: String, newPassword: String) = runTask {
        repository.resetEmployeePassword(id, newPassword).fold(
            onSuccess = { _feedback.value = "Employee password reset." },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadLiveLocations() = runTask {
        repository.getLiveLocations().fold(
            onSuccess = { _liveLocations.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadAttendance(employeeId: String? = null) = runTask {
        repository.getAttendanceHistory(employeeId).fold(
            onSuccess = { _attendance.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadVisits(employeeId: String? = null, date: String? = null) = runTask {
        repository.getVisitHistory(employeeId, date).fold(
            onSuccess = { _visits.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadOrders(employeeId: String? = null, date: String? = null) = runTask {
        repository.getOrderHistory(employeeId, date).fold(
            onSuccess = { _orders.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadTasks(employeeId: String? = null) = runTask {
        repository.getTasks(employeeId).fold(
            onSuccess = { _tasks.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun createTask(
        employeeId: String,
        title: String,
        description: String,
        priority: TaskPriority,
        dueDate: String
    ) = runTask {
        repository.createTask(employeeId, title, description, priority, dueDate).fold(
            onSuccess = {
                _feedback.value = "Task assigned successfully."
                loadTasks()
            },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadPerformance(employeeId: String? = null) = runTask {
        repository.getPerformance(employeeId).fold(
            onSuccess = { _performance.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadLeaves() = runTask {
        repository.getLeaves().fold(
            onSuccess = { _leaves.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun updateLeaveStatus(leaveId: String, status: String) = runTask {
        repository.updateLeaveStatus(leaveId, status).fold(
            onSuccess = {
                _feedback.value = "Leave marked $status."
                loadLeaves()
            },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadServices() = runTask {
        repository.getServices().fold(
            onSuccess = { _services.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun saveService(service: ServiceItem) = runTask {
        repository.saveService(service).fold(
            onSuccess = {
                _feedback.value = "Service saved."
                loadServices()
            },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadTargets() = runTask {
        repository.getTargets().fold(
            onSuccess = { _targets.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun saveTargets(targets: TargetSettings) = runTask {
        repository.saveTargets(targets).fold(
            onSuccess = {
                _feedback.value = "Targets saved to backend."
                loadTargets()
            },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadOffers() = runTask {
        repository.getOffers(includeInactive = true).fold(
            onSuccess = { _offers.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun saveOffer(offer: OfferBanner, imageUri: Uri?) = runTask {
        repository.saveOffer(offer, imageUri).fold(
            onSuccess = {
                _feedback.value = "Offer saved & banner uploaded."
                loadOffers()
            },
            onFailure = { _error.value = it.message }
        )
    }

    fun deleteOffer(offerId: String) = runTask {
        repository.deleteOffer(offerId).fold(
            onSuccess = {
                _feedback.value = "Offer deleted."
                loadOffers()
            },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadNotifications() = runTask {
        repository.getNotifications().fold(
            onSuccess = { _notifications.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun sendNotification(title: String, message: String, targetEmployeeId: String) = runTask {
        repository.sendAdminNotification(title, message, targetEmployeeId).fold(
            onSuccess = {
                _feedback.value = "Notification sent."
                loadNotifications()
            },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadDocuments() = runTask {
        repository.getDocuments().fold(
            onSuccess = { _documents.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun loadAuditLogs() = runTask {
        repository.getAuditLogs().fold(
            onSuccess = { _auditLogs.value = it },
            onFailure = { _error.value = it.message }
        )
    }

    fun exportCsvReport(reportType: String) {
        val ctx = getApplication<Application>()
        val result = when (reportType) {
            "EMPLOYEES" -> CsvExporter.exportAndShareCsv(
                ctx,
                "sarvx_employees.csv",
                listOf("ID", "Login ID", "Name", "Phone", "Designation", "Active"),
                _employees.value.map { listOf(it.id, it.loginId, it.name, it.phone, it.designation, it.isActive.toString()) }
            )
            "ATTENDANCE" -> CsvExporter.exportAndShareCsv(
                ctx,
                "sarvx_attendance.csv",
                listOf("Date", "Employee", "Clock In", "Clock Out", "Working Hours", "Status"),
                _attendance.value.map { listOf(it.date, it.employeeName, it.clockInTime, it.clockOutTime, it.workingHours, it.status) }
            )
            "VISITS" -> CsvExporter.exportAndShareCsv(
                ctx,
                "sarvx_visits.csv",
                listOf("Timestamp", "Employee", "Latitude", "Longitude", "Accuracy", "Remark", "Photo URL"),
                _visits.value.map { listOf(it.timestampIso, it.employeeName, "${it.latitude}", "${it.longitude}", "${it.accuracyMeters}", it.remark, it.photoUrl) }
            )
            "ORDERS" -> CsvExporter.exportAndShareCsv(
                ctx,
                "sarvx_orders.csv",
                listOf("Timestamp", "Employee", "Latitude", "Longitude", "Accuracy", "Remark", "Photo URL"),
                _orders.value.map { listOf(it.timestampIso, it.employeeName, "${it.latitude}", "${it.longitude}", "${it.accuracyMeters}", it.remark, it.photoUrl) }
            )
            else -> CsvExporter.exportAndShareCsv(
                ctx,
                "sarvx_performance.csv",
                listOf("Employee ID", "Employee Name", "Visits", "Orders", "Target %"),
                _dashboard.value.topPerformers.map { listOf(it.employeeId, it.employeeName, "${it.visitsCompleted}", "${it.ordersCompleted}", "${it.targetPercent}%") }
            )
        }
        result.fold(
            onSuccess = { file -> _feedback.value = "Exported ${file.name}" },
            onFailure = { _error.value = it.message ?: "CSV export failed." }
        )
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.sessionManager.setDarkMode(enabled) }
    }

    fun saveBackendUrl(url: String) = runTask {
        val clean = url.trim()
        if (clean.isBlank()) {
            repository.saveBackendUrl("")
            _feedback.value = "Switched to Built-In Enterprise database mode."
            return@runTask
        }
        repository.testBackendConnection(clean).fold(
            onSuccess = { msg ->
                repository.saveBackendUrl(clean)
                _feedback.value = "Connected: $msg"
            },
            onFailure = { err ->
                repository.saveBackendUrl(clean)
                _error.value = "URL saved, check note: ${err.message}"
            }
        )
    }

    private fun runTask(block: suspend () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            block()
            _isLoading.value = false
        }
    }

    class Factory(
        private val application: Application,
        private val repository: SarvXRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AdminViewModel(application, repository) as T
    }
}
