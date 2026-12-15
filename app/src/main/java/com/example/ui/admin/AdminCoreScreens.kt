package com.example.ui.admin

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.EmployeeProfile
import com.example.data.model.UserRole
import com.example.ui.components.SarvXDualBarChart
import com.example.ui.components.resolveImageModel
import com.example.ui.navigation.AdminSection
import com.example.ui.theme.LocalSarvXColors

@Composable
fun AdminDashboardSection(
    viewModel: AdminViewModel,
    onNavigateSection: (AdminSection) -> Unit
) {
    val dash by viewModel.dashboard.collectAsStateWithLifecycle()
    val ext = LocalSarvXColors.current

    LaunchedEffect(Unit) { viewModel.loadDashboard() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(ext.heroGradientStart, ext.heroGradientEnd)))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "SARV X • Enterprise Command",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                "Sarv Suvidha Training and Consultancy Services LLP",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFBAE6FD)
                            )
                        }
                        IconButton(onClick = { viewModel.loadDashboard() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh Admin Dashboard", tint = Color.White)
                        }
                    }
                }
            }
        }

        // KPI Row 1
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiTile("Total Staff", "${dash.totalEmployees}", Icons.Filled.Groups, Modifier.weight(1f))
                AdminKpiTile("Active Today", "${dash.activeEmployeesToday}", Icons.Filled.VerifiedUser, Modifier.weight(1f))
                AdminKpiTile("Pending Tasks", "${dash.pendingTasks}", Icons.Filled.TaskAlt, Modifier.weight(1f))
            }
        }

        // KPI Row 2
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiTile("Today's Visits", "${dash.todaysVisits}", Icons.Filled.LocationOn, Modifier.weight(1f))
                AdminKpiTile("Today's Orders", "${dash.todaysOrders}", Icons.Filled.ShoppingBag, Modifier.weight(1f))
                AdminKpiTile("Present / Absent", "${dash.presentCount}/${dash.absentCount}", Icons.Filled.EventAvailable, Modifier.weight(1f))
            }
        }

        // Quick Actions
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = { onNavigateSection(AdminSection.EMPLOYEES) },
                    modifier = Modifier.weight(1f)
                ) { Text("Employees") }
                FilledTonalButton(
                    onClick = { onNavigateSection(AdminSection.LIVE_TRACKING) },
                    modifier = Modifier.weight(1f)
                ) { Text("Live Map") }
                FilledTonalButton(
                    onClick = { onNavigateSection(AdminSection.OFFERS) },
                    modifier = Modifier.weight(1f)
                ) { Text("Offers") }
            }
        }

        // Analytics Chart
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Workforce Analytics", style = MaterialTheme.typography.titleMedium)
                    SarvXDualBarChart(
                        labels = dash.weeklyTrendLabels,
                        primarySeries = dash.weeklyVisitSeries,
                        secondarySeries = dash.weeklyOrderSeries
                    )
                }
            }
        }

        // Top Performers
        item {
            Text("Employee Performance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (dash.topPerformers.isEmpty()) {
            item {
                Text(
                    "Performance rankings will populate when backend records sync.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(dash.topPerformers, key = { it.employeeId }) { row ->
                Card(
                    shape = RoundedCornerShape(14.dp),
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
                        Column {
                            Text(row.employeeName, style = MaterialTheme.typography.titleSmall)
                            Text("Visits: ${row.visitsCompleted} • Orders: ${row.ordersCompleted}", style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                "${row.targetPercent}%",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiTile(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AdminEmployeesSection(viewModel: AdminViewModel) {
    val employees by viewModel.employees.collectAsStateWithLifecycle()
    var editingEmployee by remember { mutableStateOf<EmployeeProfile?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var resetTarget by remember { mutableStateOf<EmployeeProfile?>(null) }

    LaunchedEffect(Unit) { viewModel.loadEmployees() }

    if (showFormDialog) {
        EmployeeFormDialog(
            initial = editingEmployee,
            onDismiss = { showFormDialog = false },
            onSave = { emp, pw, uri ->
                viewModel.saveEmployee(emp, pw, uri)
                showFormDialog = false
            }
        )
    }

    if (resetTarget != null) {
        var newPw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resetTarget = null },
            title = { Text("Reset Password • ${resetTarget!!.name}") },
            text = {
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it },
                    label = { Text("New Password") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetEmployeePassword(resetTarget!!.id, newPw)
                        resetTarget = null
                    },
                    enabled = newPw.length >= 4
                ) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { resetTarget = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Employee Management", style = MaterialTheme.typography.headlineSmall)
                Button(
                    onClick = {
                        editingEmployee = null
                        showFormDialog = true
                    },
                    modifier = Modifier.testTag("admin_add_employee_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Employee")
                }
            }
        }

        if (employees.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No Employees Added Yet", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tap 'Add Employee' above to create an Employee Login ID and Password for your field staff.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(employees, key = { it.id }) { emp ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (emp.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = resolveImageModel(emp.photoUrl),
                                contentDescription = emp.name,
                                modifier = Modifier.size(44.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(emp.name, style = MaterialTheme.typography.titleSmall)
                            Text("ID: ${emp.loginId} • ${emp.designation}", style = MaterialTheme.typography.bodySmall)
                            Text(emp.phone, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = emp.isActive,
                            onCheckedChange = { viewModel.toggleEmployeeStatus(emp.id, it) }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            editingEmployee = emp
                            showFormDialog = true
                        }) { Text("Edit") }
                        OutlinedButton(onClick = { resetTarget = emp }) { Text("Reset Password") }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmployeeFormDialog(
    initial: EmployeeProfile?,
    onDismiss: () -> Unit,
    onSave: (EmployeeProfile, String?, Uri?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var loginId by remember { mutableStateOf(initial?.loginId.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var designation by remember { mutableStateOf(initial?.designation.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val isNewEmployee = initial == null
    val passwordValid = if (isNewEmployee) password.length >= 4 else (password.isEmpty() || password.length >= 4)
    val passwordHint = when {
        isNewEmployee && password.isNotEmpty() && password.length < 4 -> "Password must be at least 4 characters."
        !isNewEmployee && password.isNotEmpty() && password.length < 4 -> "New password must be at least 4 characters."
        else -> null
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNewEmployee) "Add Employee" else "Edit Employee") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (photoUri != null) "Photo Selected" else "Upload Profile Photo")
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") })
                OutlinedTextField(value = loginId, onValueChange = { loginId = it }, label = { Text("Employee Login ID") })
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") })
                OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Designation") })
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (isNewEmployee) "Initial Password (min 4 chars)" else "New Password (optional)") }
                )
                if (passwordHint != null) {
                    Text(passwordHint, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        EmployeeProfile(
                            id = initial?.id.orEmpty(),
                            loginId = loginId,
                            name = name,
                            phone = phone,
                            designation = designation,
                            isActive = initial?.isActive ?: true,
                            role = UserRole.EMPLOYEE
                        ),
                        password.ifBlank { null },
                        photoUri
                    )
                },
                enabled = name.isNotBlank() && loginId.isNotBlank() && passwordValid
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminLiveTrackingSection(viewModel: AdminViewModel) {
    val locations by viewModel.liveLocations.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.loadLiveLocations() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Employee Tracking", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = { viewModel.loadLiveLocations() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh live locations")
                }
            }
        }
        if (locations.isEmpty()) {
            item {
                Text(
                    "No active field employee GPS updates available yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(locations, key = { it.employeeId }) { point ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(point.employeeName, style = MaterialTheme.typography.titleSmall)
                            Surface(
                                color = if (point.isTrackingActive) LocalSarvXColors.current.successBg else LocalSarvXColors.current.warningBg,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    if (point.isTrackingActive) "Live" else "Idle",
                                    color = if (point.isTrackingActive) LocalSarvXColors.current.success else LocalSarvXColors.current.warning,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            "Lat: ${"%.6f".format(point.latitude)}, Lng: ${"%.6f".format(point.longitude)} (±${"%.1f".format(point.accuracyMeters)}m)",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text("Last Updated: ${point.updatedAt}", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(
                            onClick = {
                                val geo = Uri.parse("geo:${point.latitude},${point.longitude}?q=${point.latitude},${point.longitude}(${Uri.encode(point.employeeName)})")
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, geo))
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Open on Map")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAttendanceSection(viewModel: AdminViewModel) {
    val records by viewModel.attendance.collectAsStateWithLifecycle()
    var employeeFilter by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.loadAttendance() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Attendance Management", style = MaterialTheme.typography.headlineSmall) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = employeeFilter,
                    onValueChange = { employeeFilter = it },
                    label = { Text("Filter Employee ID") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { viewModel.loadAttendance(employeeFilter.ifBlank { null }) }) {
                    Text("Filter")
                }
            }
        }
        items(records, key = { it.id }) { rec ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (rec.selfieUrl.isNotBlank()) {
                        AsyncImage(
                            model = resolveImageModel(rec.selfieUrl),
                            contentDescription = "Selfie ${rec.employeeName}",
                            modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text("${rec.employeeName} (${rec.employeeId}) • ${rec.date}", style = MaterialTheme.typography.titleSmall)
                    Text("In: ${rec.clockInTime} | Out: ${rec.clockOutTime} | Hrs: ${rec.workingHours}", style = MaterialTheme.typography.bodySmall)
                    if (rec.clockInLat != null && rec.clockInLng != null) {
                        Text("GPS: ${"%.5f".format(rec.clockInLat)}, ${"%.5f".format(rec.clockInLng)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminVisitsSection(viewModel: AdminViewModel) {
    val visits by viewModel.visits.collectAsStateWithLifecycle()
    var empFilter by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.loadVisits() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Visits Management", style = MaterialTheme.typography.headlineSmall) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = empFilter,
                    onValueChange = { empFilter = it },
                    label = { Text("Employee ID") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dateFilter,
                    onValueChange = { dateFilter = it },
                    label = { Text("YYYY-MM-DD") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { viewModel.loadVisits(empFilter.ifBlank { null }, dateFilter.ifBlank { null }) }) {
                    Text("Go")
                }
            }
        }
        items(visits, key = { it.id }) { v ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (v.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = resolveImageModel(v.photoUrl),
                            contentDescription = "Visit photo",
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text("${v.employeeName} (${v.employeeId})", style = MaterialTheme.typography.titleSmall)
                    Text("Time: ${v.timestampIso}", style = MaterialTheme.typography.bodySmall)
                    Text("GPS: ${"%.5f".format(v.latitude)}, ${"%.5f".format(v.longitude)} (±${"%.1f".format(v.accuracyMeters)}m)", style = MaterialTheme.typography.labelSmall)
                    if (v.remark.isNotBlank()) Text("Remark: ${v.remark}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun AdminOrdersSection(viewModel: AdminViewModel) {
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    var empFilter by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.loadOrders() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Orders Management", style = MaterialTheme.typography.headlineSmall) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = empFilter,
                    onValueChange = { empFilter = it },
                    label = { Text("Employee ID") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dateFilter,
                    onValueChange = { dateFilter = it },
                    label = { Text("YYYY-MM-DD") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { viewModel.loadOrders(empFilter.ifBlank { null }, dateFilter.ifBlank { null }) }) {
                    Text("Go")
                }
            }
        }
        items(orders, key = { it.id }) { o ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (o.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = resolveImageModel(o.photoUrl),
                            contentDescription = "Order photo",
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text("${o.employeeName} (${o.employeeId})", style = MaterialTheme.typography.titleSmall)
                    Text("Time: ${o.timestampIso}", style = MaterialTheme.typography.bodySmall)
                    Text("GPS: ${"%.5f".format(o.latitude)}, ${"%.5f".format(o.longitude)} (±${"%.1f".format(o.accuracyMeters)}m)", style = MaterialTheme.typography.labelSmall)
                    if (o.remark.isNotBlank()) Text("Remark: ${o.remark}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
