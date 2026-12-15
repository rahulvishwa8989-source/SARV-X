package com.example.ui.employee

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PendingSubmissionEntity
import com.example.data.model.*
import com.example.data.repository.SarvXRepository
import com.example.service.LiveTrackingService
import com.example.util.LocationCaptureResult
import com.example.util.LocationHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class FieldFormState(
    val photoPath: String? = null,
    val gpsResult: LocationCaptureResult? = null,
    val isDetectingGps: Boolean = false,
    val remark: String = "",
    val isSubmitting: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null
)

data class AttendanceScreenState(
    val selfiePath: String? = null,
    val gpsResult: LocationCaptureResult? = null,
    val isDetectingGps: Boolean = false,
    val isSubmitting: Boolean = false,
    val isLoadingHistory: Boolean = false,
    val history: List<AttendanceRecord> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class EmployeeViewModel(
    application: Application,
    private val repository: SarvXRepository
) : AndroidViewModel(application) {

    private val locationHelper = LocationHelper(application)

    val session: StateFlow<UserSession> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSession())

    val pendingCount: StateFlow<Int> = repository.pendingCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val pendingItems: StateFlow<List<PendingSubmissionEntity>> = repository.pendingItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val darkMode: StateFlow<Boolean> = repository.sessionManager.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val trackingConsent: StateFlow<Boolean> = repository.sessionManager.trackingConsentFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isTrackingRunning: StateFlow<Boolean> = LiveTrackingService.isTrackingRunning

    private val _dashboard = MutableStateFlow(EmployeeDashboardData())
    val dashboard: StateFlow<EmployeeDashboardData> = _dashboard.asStateFlow()

    private val _isDashboardLoading = MutableStateFlow(false)
    val isDashboardLoading: StateFlow<Boolean> = _isDashboardLoading.asStateFlow()

    private val _dashboardError = MutableStateFlow<String?>(null)
    val dashboardError: StateFlow<String?> = _dashboardError.asStateFlow()

    private val _visitForm = MutableStateFlow(FieldFormState())
    val visitForm: StateFlow<FieldFormState> = _visitForm.asStateFlow()

    private val _orderForm = MutableStateFlow(FieldFormState())
    val orderForm: StateFlow<FieldFormState> = _orderForm.asStateFlow()

    private val _attendanceState = MutableStateFlow(AttendanceScreenState())
    val attendanceState: StateFlow<AttendanceScreenState> = _attendanceState.asStateFlow()

    private val _tasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val tasks: StateFlow<List<TaskItem>> = _tasks.asStateFlow()

    private val _isTasksLoading = MutableStateFlow(false)
    val isTasksLoading: StateFlow<Boolean> = _isTasksLoading.asStateFlow()

    private val _tasksError = MutableStateFlow<String?>(null)
    val tasksError: StateFlow<String?> = _tasksError.asStateFlow()

    private val _performance = MutableStateFlow(PerformanceOverview())
    val performance: StateFlow<PerformanceOverview> = _performance.asStateFlow()

    private val _isPerfLoading = MutableStateFlow(false)
    val isPerfLoading: StateFlow<Boolean> = _isPerfLoading.asStateFlow()

    private val _perfError = MutableStateFlow<String?>(null)
    val perfError: StateFlow<String?> = _perfError.asStateFlow()

    private val _offers = MutableStateFlow<List<OfferBanner>>(emptyList())
    val offers: StateFlow<List<OfferBanner>> = _offers.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _myLeaves = MutableStateFlow<List<LeaveRequest>>(emptyList())
    val myLeaves: StateFlow<List<LeaveRequest>> = _myLeaves.asStateFlow()

    private val _visitHistory = MutableStateFlow<List<VisitRecord>>(emptyList())
    val visitHistory: StateFlow<List<VisitRecord>> = _visitHistory.asStateFlow()

    private val _orderHistory = MutableStateFlow<List<OrderRecord>>(emptyList())
    val orderHistory: StateFlow<List<OrderRecord>> = _orderHistory.asStateFlow()

    private val _documents = MutableStateFlow<List<DocumentItem>>(emptyList())
    val documents: StateFlow<List<DocumentItem>> = _documents.asStateFlow()

    private val _historyError = MutableStateFlow<String?>(null)
    val historyError: StateFlow<String?> = _historyError.asStateFlow()

    private val _profileFeedback = MutableStateFlow<String?>(null)
    val profileFeedback: StateFlow<String?> = _profileFeedback.asStateFlow()

    fun refreshDashboard() {
        viewModelScope.launch {
            _isDashboardLoading.value = true
            _dashboardError.value = null
            repository.loadEmployeeDashboard().fold(
                onSuccess = { data ->
                    _dashboard.value = data
                    _offers.value = data.activeOffers
                    _isDashboardLoading.value = false
                },
                onFailure = { err ->
                    _dashboardError.value = err.message ?: "Unable to refresh dashboard."
                    _isDashboardLoading.value = false
                }
            )
        }
    }

    // --- VISIT ---
    fun detectVisitGps() {
        viewModelScope.launch {
            _visitForm.update { it.copy(isDetectingGps = true, errorMessage = null) }
            val result = locationHelper.captureCurrentLocation()
            _visitForm.update { it.copy(isDetectingGps = false, gpsResult = result) }
        }
    }

    fun setVisitPhoto(path: String?) {
        _visitForm.update { it.copy(photoPath = path, errorMessage = null, successMessage = null) }
    }

    fun setVisitRemark(remark: String) {
        _visitForm.update { it.copy(remark = remark, errorMessage = null, successMessage = null) }
    }

    fun submitVisit(onCompleteRefresh: () -> Unit = {}) {
        val current = _visitForm.value
        if (current.isSubmitting) return
        val photo = current.photoPath
        if (photo.isNullOrBlank()) {
            _visitForm.update { it.copy(errorMessage = "Please capture a Visit photograph before submitting.") }
            return
        }
        val gps = (current.gpsResult as? LocationCaptureResult.Success)?.reading
        if (gps == null) {
            _visitForm.update { it.copy(errorMessage = "Valid GPS location is required before submitting.") }
            return
        }
        viewModelScope.launch {
            _visitForm.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.submitVisit(gps, current.remark, photo)) {
                is SubmissionResult.Synced -> {
                    _visitForm.value = FieldFormState(successMessage = res.message)
                    refreshDashboard()
                    onCompleteRefresh()
                }
                is SubmissionResult.QueuedOffline -> {
                    _visitForm.value = FieldFormState(successMessage = res.message)
                    refreshDashboard()
                    onCompleteRefresh()
                }
                is SubmissionResult.Failed -> {
                    // Preserve entered photo, GPS, and remark on failure
                    _visitForm.update { it.copy(isSubmitting = false, errorMessage = res.error) }
                }
            }
        }
    }

    // --- ORDER ---
    fun detectOrderGps() {
        viewModelScope.launch {
            _orderForm.update { it.copy(isDetectingGps = true, errorMessage = null) }
            val result = locationHelper.captureCurrentLocation()
            _orderForm.update { it.copy(isDetectingGps = false, gpsResult = result) }
        }
    }

    fun setOrderPhoto(path: String?) {
        _orderForm.update { it.copy(photoPath = path, errorMessage = null, successMessage = null) }
    }

    fun setOrderRemark(remark: String) {
        _orderForm.update { it.copy(remark = remark, errorMessage = null, successMessage = null) }
    }

    fun submitOrder(onCompleteRefresh: () -> Unit = {}) {
        val current = _orderForm.value
        if (current.isSubmitting) return
        val photo = current.photoPath
        if (photo.isNullOrBlank()) {
            _orderForm.update { it.copy(errorMessage = "Please capture an Order photograph before submitting.") }
            return
        }
        val gps = (current.gpsResult as? LocationCaptureResult.Success)?.reading
        if (gps == null) {
            _orderForm.update { it.copy(errorMessage = "Valid GPS location is required before submitting.") }
            return
        }
        viewModelScope.launch {
            _orderForm.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = repository.submitOrder(gps, current.remark, photo)) {
                is SubmissionResult.Synced -> {
                    _orderForm.value = FieldFormState(successMessage = res.message)
                    refreshDashboard()
                    onCompleteRefresh()
                }
                is SubmissionResult.QueuedOffline -> {
                    _orderForm.value = FieldFormState(successMessage = res.message)
                    refreshDashboard()
                    onCompleteRefresh()
                }
                is SubmissionResult.Failed -> {
                    _orderForm.update { it.copy(isSubmitting = false, errorMessage = res.error) }
                }
            }
        }
    }

    // --- ATTENDANCE ---
    fun detectAttendanceGps() {
        viewModelScope.launch {
            _attendanceState.update { it.copy(isDetectingGps = true, errorMessage = null) }
            val result = locationHelper.captureCurrentLocation()
            _attendanceState.update { it.copy(isDetectingGps = false, gpsResult = result) }
        }
    }

    fun setAttendanceSelfie(path: String?) {
        _attendanceState.update { it.copy(selfiePath = path, errorMessage = null, statusMessage = null) }
    }

    fun clockIn() {
        val att = _dashboard.value.attendance
        if (att.isCheckedIn) {
            _attendanceState.update { it.copy(errorMessage = "You have already clocked in today.") }
            return
        }
        val state = _attendanceState.value
        if (state.isSubmitting) return
        val selfie = state.selfiePath
        if (selfie.isNullOrBlank()) {
            _attendanceState.update { it.copy(errorMessage = "Capture a front-camera selfie to Clock In.") }
            return
        }
        val gps = (state.gpsResult as? LocationCaptureResult.Success)?.reading
        if (gps == null) {
            _attendanceState.update { it.copy(errorMessage = "GPS location is required to Clock In.") }
            return
        }
        viewModelScope.launch {
            _attendanceState.update { it.copy(isSubmitting = true, errorMessage = null, statusMessage = null) }
            when (val res = repository.clockIn(gps, selfie)) {
                is SubmissionResult.Synced -> {
                    _attendanceState.update {
                        it.copy(isSubmitting = false, selfiePath = null, statusMessage = res.message)
                    }
                    refreshDashboard()
                    loadAttendanceHistory()
                }
                is SubmissionResult.QueuedOffline -> {
                    _attendanceState.update {
                        it.copy(isSubmitting = false, selfiePath = null, statusMessage = res.message)
                    }
                    refreshDashboard()
                }
                is SubmissionResult.Failed -> {
                    _attendanceState.update { it.copy(isSubmitting = false, errorMessage = res.error) }
                }
            }
        }
    }

    fun clockOut() {
        val att = _dashboard.value.attendance
        if (!att.isCheckedIn) {
            _attendanceState.update { it.copy(errorMessage = "Cannot Clock Out before a valid Clock In.") }
            return
        }
        if (att.isCheckedOut) {
            _attendanceState.update { it.copy(errorMessage = "You have already clocked out today.") }
            return
        }
        val state = _attendanceState.value
        if (state.isSubmitting) return
        val gps = (state.gpsResult as? LocationCaptureResult.Success)?.reading
        if (gps == null) {
            _attendanceState.update { it.copy(errorMessage = "GPS location is required to Clock Out.") }
            return
        }
        viewModelScope.launch {
            _attendanceState.update { it.copy(isSubmitting = true, errorMessage = null, statusMessage = null) }
            when (val res = repository.clockOut(gps)) {
                is SubmissionResult.Synced -> {
                    _attendanceState.update { it.copy(isSubmitting = false, statusMessage = res.message) }
                    refreshDashboard()
                    loadAttendanceHistory()
                }
                is SubmissionResult.QueuedOffline -> {
                    _attendanceState.update { it.copy(isSubmitting = false, statusMessage = res.message) }
                    refreshDashboard()
                }
                is SubmissionResult.Failed -> {
                    _attendanceState.update { it.copy(isSubmitting = false, errorMessage = res.error) }
                }
            }
        }
    }

    fun loadAttendanceHistory() {
        viewModelScope.launch {
            _attendanceState.update { it.copy(isLoadingHistory = true) }
            repository.getAttendanceHistory().fold(
                onSuccess = { list ->
                    _attendanceState.update { it.copy(isLoadingHistory = false, history = list) }
                },
                onFailure = { err ->
                    _attendanceState.update {
                        it.copy(isLoadingHistory = false, errorMessage = err.message)
                    }
                }
            )
        }
    }

    // --- TASKS ---
    fun loadTasks() {
        viewModelScope.launch {
            _isTasksLoading.value = true
            _tasksError.value = null
            repository.getTasks().fold(
                onSuccess = { list ->
                    _tasks.value = list
                    _isTasksLoading.value = false
                },
                onFailure = { err ->
                    _tasksError.value = err.message ?: "Unable to fetch tasks."
                    _isTasksLoading.value = false
                }
            )
        }
    }

    fun updateTaskStatus(taskId: String, status: TaskStatus) {
        viewModelScope.launch {
            repository.updateTaskStatus(taskId, status).fold(
                onSuccess = {
                    _tasks.update { list ->
                        list.map { if (it.id == taskId) it.copy(status = status) else it }
                    }
                    refreshDashboard()
                },
                onFailure = { err ->
                    _tasksError.value = err.message ?: "Unable to update task."
                }
            )
        }
    }

    // --- PERFORMANCE ---
    fun loadPerformance() {
        viewModelScope.launch {
            _isPerfLoading.value = true
            _perfError.value = null
            repository.getPerformance().fold(
                onSuccess = { perf ->
                    _performance.value = perf
                    _isPerfLoading.value = false
                },
                onFailure = { err ->
                    _perfError.value = err.message ?: "Unable to fetch performance metrics."
                    _isPerfLoading.value = false
                }
            )
        }
    }

    // --- OFFERS, NOTIFICATIONS, HISTORIES, PROFILE ---
    fun loadOffers() {
        viewModelScope.launch {
            repository.getOffers(includeInactive = false).onSuccess { _offers.value = it }
        }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            repository.getNotifications().onSuccess { _notifications.value = it }
            repository.markNotificationsRead()
            refreshDashboard()
        }
    }

    fun loadMyLeaves() {
        viewModelScope.launch {
            repository.getMyLeaves().onSuccess { _myLeaves.value = it }
        }
    }

    fun submitLeaveRequest(fromDate: String, toDate: String, reason: String) {
        viewModelScope.launch {
            _attendanceState.update { it.copy(errorMessage = null, statusMessage = null) }
            repository.submitLeaveRequest(fromDate, toDate, reason).fold(
                onSuccess = {
                    _attendanceState.update { it.copy(statusMessage = "Leave request submitted to Admin.") }
                    loadMyLeaves()
                },
                onFailure = { err ->
                    _attendanceState.update { it.copy(errorMessage = err.message ?: "Unable to submit leave.") }
                }
            )
        }
    }

    fun loadVisitHistory() {
        viewModelScope.launch {
            _historyError.value = null
            repository.getVisitHistory().fold(
                onSuccess = { _visitHistory.value = it },
                onFailure = { _historyError.value = it.message }
            )
        }
    }

    fun loadOrderHistory() {
        viewModelScope.launch {
            _historyError.value = null
            repository.getOrderHistory().fold(
                onSuccess = { _orderHistory.value = it },
                onFailure = { _historyError.value = it.message }
            )
        }
    }

    fun loadDocuments() {
        viewModelScope.launch {
            _historyError.value = null
            repository.getDocuments().fold(
                onSuccess = { _documents.value = it },
                onFailure = { _historyError.value = it.message }
            )
        }
    }

    fun updateProfile(name: String, phone: String, designation: String, photoUri: Uri?) {
        viewModelScope.launch {
            _profileFeedback.value = null
            repository.updateProfile(name, phone, designation, photoUri).fold(
                onSuccess = { _profileFeedback.value = "Profile updated successfully." },
                onFailure = { _profileFeedback.value = it.message ?: "Failed to update profile." }
            )
        }
    }

    fun changePassword(current: String, next: String) {
        viewModelScope.launch {
            _profileFeedback.value = null
            repository.changePassword(current, next).fold(
                onSuccess = { _profileFeedback.value = it },
                onFailure = { _profileFeedback.value = it.message ?: "Password change failed." }
            )
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.sessionManager.setDarkMode(enabled) }
    }

    fun setTrackingConsent(enabled: Boolean) {
        viewModelScope.launch {
            repository.sessionManager.setTrackingConsent(enabled)
            val ctx = getApplication<Application>()
            if (enabled && locationHelper.hasLocationPermission() && locationHelper.isLocationEnabled()) {
                LiveTrackingService.start(ctx)
            } else {
                LiveTrackingService.stop(ctx)
            }
        }
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            repository.syncPendingQueueOnce()
            refreshDashboard()
        }
    }

    fun clearProfileFeedback() {
        _profileFeedback.value = null
    }

    class Factory(
        private val application: Application,
        private val repository: SarvXRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            EmployeeViewModel(application, repository) as T
    }
}
