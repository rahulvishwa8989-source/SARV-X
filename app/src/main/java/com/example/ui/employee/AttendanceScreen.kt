package com.example.ui.employee

import androidx.camera.core.CameraSelector
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.AttendanceRecord
import com.example.ui.components.CameraCapturePanel
import com.example.ui.components.GpsStatusCard
import com.example.ui.components.SarvXTopAppBar
import com.example.ui.components.SyncStatusBadge
import com.example.ui.components.resolveImageModel
import com.example.ui.theme.LocalSarvXColors
import java.util.Calendar

@Composable
fun AttendanceScreen(
    viewModel: EmployeeViewModel,
    onNavigateBack: () -> Unit
) {
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val state by viewModel.attendanceState.collectAsStateWithLifecycle()
    val myLeaves by viewModel.myLeaves.collectAsStateWithLifecycle()
    val ext = LocalSarvXColors.current

    var selectedRecord by remember { mutableStateOf<AttendanceRecord?>(null) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.detectAttendanceGps()
        viewModel.loadAttendanceHistory()
        viewModel.loadMyLeaves()
    }

    if (showLeaveDialog) {
        var fromDate by remember { mutableStateOf("") }
        var toDate by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Apply for Leave") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fromDate,
                        onValueChange = { fromDate = it },
                        label = { Text("From Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = toDate,
                        onValueChange = { toDate = it },
                        label = { Text("To Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitLeaveRequest(fromDate, toDate, reason)
                        showLeaveDialog = false
                    },
                    enabled = fromDate.isNotBlank() && toDate.isNotBlank() && reason.isNotBlank()
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (selectedRecord != null) {
        val rec = selectedRecord!!
        AlertDialog(
            onDismissRequest = { selectedRecord = null },
            title = { Text("Attendance • ${rec.date}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (rec.selfieUrl.isNotBlank()) {
                        AsyncImage(
                            model = resolveImageModel(rec.selfieUrl),
                            contentDescription = "Attendance selfie",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text("Status: ${rec.status}", fontWeight = FontWeight.SemiBold)
                    Text("Clock In: ${rec.clockInTime}")
                    Text("Clock Out: ${rec.clockOutTime}")
                    Text("Working Hours: ${rec.workingHours}")
                    if (rec.clockInLat != null && rec.clockInLng != null) {
                        Text(
                            "In GPS: ${"%.5f".format(rec.clockInLat)}, ${"%.5f".format(rec.clockInLng)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (rec.clockOutLat != null && rec.clockOutLng != null) {
                        Text(
                            "Out GPS: ${"%.5f".format(rec.clockOutLat)}, ${"%.5f".format(rec.clockOutLng)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedRecord = null }) { Text("Close") }
            }
        )
    }

    val att = dashboard.attendance

    Scaffold(
        topBar = {
            SarvXTopAppBar(
                title = "Attendance",
                subtitle = "SARV X • Clock In & Clock Out",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Today's Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Today's Shift", style = MaterialTheme.typography.titleMedium)
                            Surface(
                                color = if (att.isCheckedIn) ext.successBg else ext.warningBg,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = att.statusLabel,
                                    color = if (att.isCheckedIn) ext.success else ext.warning,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Clock In", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(att.clockInTime, style = MaterialTheme.typography.titleSmall)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Clock Out", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(att.clockOutTime, style = MaterialTheme.typography.titleSmall)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Hours", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(att.workingHours, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }

            // Front Camera Selfie when not clocked in
            if (!att.isCheckedIn) {
                item {
                    CameraCapturePanel(
                        capturedPhotoPath = state.selfiePath,
                        defaultLensFacing = CameraSelector.LENS_FACING_FRONT,
                        allowCameraSwitch = true,
                        label = "Front Camera Selfie (Clock In)",
                        onPhotoCaptured = { path -> viewModel.setAttendanceSelfie(path) },
                        onRemovePhoto = { viewModel.setAttendanceSelfie(null) }
                    )
                }
            }

            // Automatic GPS
            if (!att.isCheckedOut) {
                item {
                    GpsStatusCard(
                        gpsState = state.gpsResult,
                        isLoading = state.isDetectingGps,
                        onRetryGps = { viewModel.detectAttendanceGps() }
                    )
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = ext.errorBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage!!,
                            color = ext.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (!state.statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = ext.successBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.statusMessage!!,
                            color = ext.success,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Clock In / Clock Out Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { viewModel.clockIn() },
                        enabled = !att.isCheckedIn && !state.isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("clock_in_button")
                    ) {
                        Icon(Icons.Filled.Login, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Clock In")
                    }

                    Button(
                        onClick = { viewModel.clockOut() },
                        enabled = att.isCheckedIn && !att.isCheckedOut && !state.isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("clock_out_button")
                    ) {
                        Icon(Icons.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Clock Out")
                    }
                }
            }

            // Monthly Attendance Calendar
            item {
                MonthlyAttendanceCalendarCard(
                    records = state.history,
                    onSelectDayRecord = { selectedRecord = it }
                )
            }

            // Attendance History
            item {
                Text(
                    text = "Attendance History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (state.isLoadingHistory) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            } else if (state.history.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No attendance history records returned by server yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.history, key = { it.id }) { rec ->
                    Card(
                        onClick = { selectedRecord = rec },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(rec.date, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "In: ${rec.clockInTime}  •  Out: ${rec.clockOutTime}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Working: ${rec.workingHours}  •  ${rec.status}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            SyncStatusBadge(rec.syncStatus)
                        }
                    }
                }
            }

            // Leave Requests Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My Leave Requests",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier.testTag("apply_leave_button")
                    ) {
                        Icon(Icons.Filled.EventBusy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply Leave")
                    }
                }
            }

            if (myLeaves.isEmpty()) {
                item {
                    Text(
                        text = "No leave requests submitted yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(myLeaves, key = { it.id }) { lv ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${lv.fromDate} to ${lv.toDate}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    lv.status,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when (lv.status.uppercase()) {
                                        "APPROVED" -> ext.success
                                        "REJECTED" -> ext.error
                                        else -> ext.warning
                                    }
                                )
                            }
                            Text(lv.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyAttendanceCalendarCard(
    records: List<AttendanceRecord>,
    onSelectDayRecord: (AttendanceRecord) -> Unit
) {
    val cal = remember { Calendar.getInstance() }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthPrefix = "%04d-%02d-".format(year, month)
    val ext = LocalSarvXColors.current

    val recordByDay = remember(records) {
        records.filter { it.date.startsWith(monthPrefix) }
            .associateBy { it.date.takeLast(2).toIntOrNull() ?: -1 }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Monthly Attendance Calendar (${"%04d-%02d".format(year, month)})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            val weeks = (1..daysInMonth).chunked(7)
            weeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    week.forEach { day ->
                        val rec = recordByDay[day]
                        val bg = when {
                            rec != null && rec.status.contains("Present", ignoreCase = true) -> ext.successBg
                            rec != null && rec.status.contains("Checked", ignoreCase = true) -> ext.successBg
                            rec != null -> ext.warningBg
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                        val fg = when {
                            rec != null && (rec.status.contains("Present", true) || rec.status.contains("Checked", true)) -> ext.success
                            rec != null -> ext.warning
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .clickable(enabled = rec != null) {
                                    if (rec != null) onSelectDayRecord(rec)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$day",
                                style = MaterialTheme.typography.labelMedium,
                                color = fg,
                                fontWeight = if (rec != null) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    repeat(7 - week.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
