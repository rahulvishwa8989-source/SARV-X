package com.example.ui.admin

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.OfferBanner
import com.example.data.model.ServiceItem
import com.example.data.model.TargetSettings
import com.example.data.model.TaskPriority
import com.example.ui.components.SarvXDualBarChart
import com.example.ui.components.TargetProgressCard
import com.example.ui.components.resolveImageModel

@Composable
fun AdminTasksSection(viewModel: AdminViewModel) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadTasks() }

    if (showCreate) {
        var empId by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var dueDate by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Assign New Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = empId, onValueChange = { empId = it }, label = { Text("Employee ID") })
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.name) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createTask(empId, title, desc, priority, dueDate)
                        showCreate = false
                    },
                    enabled = empId.isNotBlank() && title.isNotBlank()
                ) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Task Management", style = MaterialTheme.typography.headlineSmall)
                Button(onClick = { showCreate = true }) { Text("Assign Task") }
            }
        }
        items(tasks, key = { it.id }) { t ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${t.title} • ${t.status.name}", style = MaterialTheme.typography.titleSmall)
                    Text("Assignee: ${t.employeeName} (${t.employeeId}) | Priority: ${t.priority.name}", style = MaterialTheme.typography.bodySmall)
                    Text("Due: ${t.dueDate}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun AdminPerformanceSection(viewModel: AdminViewModel) {
    val perf by viewModel.performance.collectAsStateWithLifecycle()
    val dash by viewModel.dashboard.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadPerformance()
        viewModel.loadDashboard()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Team Performance", style = MaterialTheme.typography.headlineSmall) }
        item {
            TargetProgressCard("Daily Visits (Team)", perf.daily.visitTarget, perf.daily.visitsCompleted, MaterialTheme.colorScheme.primary)
        }
        item {
            TargetProgressCard("Daily Orders (Team)", perf.daily.orderTarget, perf.daily.ordersCompleted, MaterialTheme.colorScheme.secondary)
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SarvXDualBarChart(dash.weeklyTrendLabels, dash.weeklyVisitSeries, dash.weeklyOrderSeries)
                }
            }
        }
    }
}

@Composable
fun AdminLeavesSection(viewModel: AdminViewModel) {
    val leaves by viewModel.leaves.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadLeaves() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Leave Management", style = MaterialTheme.typography.headlineSmall) }
        if (leaves.isEmpty()) {
            item { Text("No leave requests found.", style = MaterialTheme.typography.bodyMedium) }
        } else {
            items(leaves, key = { it.id }) { lv ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${lv.employeeName} (${lv.employeeId}) • ${lv.status}", style = MaterialTheme.typography.titleSmall)
                        Text("${lv.fromDate} to ${lv.toDate}", style = MaterialTheme.typography.labelMedium)
                        Text(lv.reason, style = MaterialTheme.typography.bodySmall)
                        if (lv.status.equals("PENDING", ignoreCase = true)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.updateLeaveStatus(lv.id, "APPROVED") }) { Text("Approve") }
                                OutlinedButton(onClick = { viewModel.updateLeaveStatus(lv.id, "REJECTED") }) { Text("Reject") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminServicesSection(viewModel: AdminViewModel) {
    val services by viewModel.services.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.loadServices() }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Service") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Service Name") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveService(ServiceItem("", name, desc, true))
                    showAdd = false
                }, enabled = name.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Services Management", style = MaterialTheme.typography.headlineSmall)
                Button(onClick = { showAdd = true }) { Text("Add Service") }
            }
        }
        items(services, key = { it.id }) { svc ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(svc.name, style = MaterialTheme.typography.titleSmall)
                        Text(svc.description, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = svc.isActive, onCheckedChange = { viewModel.saveService(svc.copy(isActive = it)) })
                }
            }
        }
    }
}

@Composable
fun AdminTargetsSection(viewModel: AdminViewModel) {
    val targets by viewModel.targets.collectAsStateWithLifecycle()
    var empId by remember { mutableStateOf("ALL") }
    var dVisits by remember { mutableStateOf("30") }
    var dOrders by remember { mutableStateOf("10") }
    var wVisits by remember { mutableStateOf("") }
    var wOrders by remember { mutableStateOf("") }
    var mVisits by remember { mutableStateOf("") }
    var mOrders by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.loadTargets() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Targets Management", style = MaterialTheme.typography.headlineSmall) }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = empId, onValueChange = { empId = it }, label = { Text("Employee ID or ALL") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dVisits, onValueChange = { dVisits = it }, label = { Text("Daily Visits") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = dOrders, onValueChange = { dOrders = it }, label = { Text("Daily Orders") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = wVisits, onValueChange = { wVisits = it }, label = { Text("Weekly Visits") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = wOrders, onValueChange = { wOrders = it }, label = { Text("Weekly Orders") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = mVisits, onValueChange = { mVisits = it }, label = { Text("Monthly Visits") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = mOrders, onValueChange = { mOrders = it }, label = { Text("Monthly Orders") }, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            viewModel.saveTargets(
                                TargetSettings(
                                    employeeId = empId.ifBlank { "ALL" },
                                    dailyVisitTarget = dVisits.toIntOrNull() ?: 30,
                                    dailyOrderTarget = dOrders.toIntOrNull() ?: 10,
                                    weeklyVisitTarget = wVisits.toIntOrNull() ?: 0,
                                    weeklyOrderTarget = wOrders.toIntOrNull() ?: 0,
                                    monthlyVisitTarget = mVisits.toIntOrNull() ?: 0,
                                    monthlyOrderTarget = mOrders.toIntOrNull() ?: 0
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Targets") }
                }
            }
        }
        items(targets, key = { it.employeeId }) { t ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Scope: ${t.employeeId}", style = MaterialTheme.typography.titleSmall)
                    Text("Daily: ${t.dailyVisitTarget}V / ${t.dailyOrderTarget}O | Weekly: ${t.weeklyVisitTarget}V / ${t.weeklyOrderTarget}O | Monthly: ${t.monthlyVisitTarget}V / ${t.monthlyOrderTarget}O", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun AdminOffersSection(viewModel: AdminViewModel) {
    val offers by viewModel.offers.collectAsStateWithLifecycle()
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<OfferBanner?>(null) }

    LaunchedEffect(Unit) { viewModel.loadOffers() }

    if (showEditor) {
        var title by remember { mutableStateOf(editing?.title.orEmpty()) }
        var desc by remember { mutableStateOf(editing?.description.orEmpty()) }
        var start by remember { mutableStateOf(editing?.startDate.orEmpty()) }
        var expiry by remember { mutableStateOf(editing?.expiryDate.orEmpty()) }
        var active by remember { mutableStateOf(editing?.isActive ?: true) }
        var imageUri by remember { mutableStateOf<Uri?>(null) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) imageUri = uri
        }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editing == null) "Upload Offer Banner" else "Edit Offer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (imageUri != null) "Banner Image Selected" else "Select Promotional Banner Image")
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Date (YYYY-MM-DD)") })
                    OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry Date (YYYY-MM-DD)") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = active, onCheckedChange = { active = it })
                        Text("Active")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveOffer(
                            OfferBanner(editing?.id.orEmpty(), title, desc, editing?.imageUrl.orEmpty(), start, expiry, active),
                            imageUri
                        )
                        showEditor = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Save Offer") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Offers & Banners", style = MaterialTheme.typography.headlineSmall)
                Button(onClick = { editing = null; showEditor = true }) { Text("New Offer") }
            }
        }
        items(offers, key = { it.id }) { offer ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (offer.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = resolveImageModel(offer.imageUrl),
                            contentDescription = offer.title,
                            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(offer.title, style = MaterialTheme.typography.titleSmall)
                            Text("${offer.startDate} -> ${offer.expiryDate}", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = offer.isActive,
                            onCheckedChange = { viewModel.saveOffer(offer.copy(isActive = it), null) }
                        )
                    }
                    Text(offer.description, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editing = offer; showEditor = true }) { Text("Edit") }
                        OutlinedButton(
                            onClick = { viewModel.deleteOffer(offer.id) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Delete") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminNotificationsSection(viewModel: AdminViewModel) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("ALL") }

    LaunchedEffect(Unit) { viewModel.loadNotifications() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Notifications & Announcements", style = MaterialTheme.typography.headlineSmall) }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Employee ID or ALL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.sendNotification(title, message, target.ifBlank { "ALL" })
                            title = ""
                            message = ""
                        },
                        enabled = title.isNotBlank() && message.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Broadcast Notification") }
                }
            }
        }
        items(notifications, key = { it.id }) { n ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                    Text(n.message, style = MaterialTheme.typography.bodySmall)
                    Text(n.timestamp, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun AdminReportsSection(viewModel: AdminViewModel) {
    LaunchedEffect(Unit) {
        viewModel.loadEmployees()
        viewModel.loadAttendance()
        viewModel.loadVisits()
        viewModel.loadOrders()
        viewModel.loadDashboard()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Reports & CSV Export", style = MaterialTheme.typography.headlineSmall) }
        val types = listOf(
            "EMPLOYEES" to "Employee Roster Report (CSV)",
            "ATTENDANCE" to "Attendance Report (CSV)",
            "VISITS" to "Field Visits Report (CSV)",
            "ORDERS" to "Orders Report (CSV)",
            "PERFORMANCE" to "Performance Summary Report (CSV)"
        )
        items(types) { (key, label) ->
            Card(
                onClick = { viewModel.exportCsvReport(key) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.titleSmall)
                    Icon(Icons.Filled.Download, contentDescription = "Export $label", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun AdminDocumentsSection(viewModel: AdminViewModel) {
    val docs by viewModel.documents.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) { viewModel.loadDocuments() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("Drive Documents", style = MaterialTheme.typography.headlineSmall) }
        items(docs, key = { it.id }) { doc ->
            Card(
                onClick = {
                    if (doc.driveUrl.isNotBlank()) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(doc.driveUrl)))
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.title, style = MaterialTheme.typography.titleSmall)
                        Text("${doc.category} • ${doc.uploadedAt}", style = MaterialTheme.typography.labelSmall)
                    }
                    Icon(Icons.Filled.OpenInNew, contentDescription = "Open Drive Document")
                }
            }
        }
    }
}

@Composable
fun AdminSettingsSection(viewModel: AdminViewModel) {
    val backendUrl by viewModel.backendUrl.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    var urlInput by remember(backendUrl) { mutableStateOf(backendUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Admin Settings", style = MaterialTheme.typography.headlineSmall) }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Server Mode & SarvSetu 2.0 URL", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Web App /exec URL (blank = Built-In DB)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.saveBackendUrl(urlInput) }) {
                            Text("Test & Save URL")
                        }
                        if (backendUrl.isNotBlank()) {
                            OutlinedButton(onClick = {
                                urlInput = ""
                                viewModel.saveBackendUrl("")
                            }) {
                                Text("Use Built-In DB")
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Enterprise Theme", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = darkMode, onCheckedChange = { viewModel.setDarkMode(it) })
                }
            }
        }
    }
}

@Composable
fun AdminAuditLogsSection(viewModel: AdminViewModel) {
    val logs by viewModel.auditLogs.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadAuditLogs() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("Audit Logs", style = MaterialTheme.typography.headlineSmall) }
        items(logs, key = { it.id }) { log ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${log.action} • ${log.actorName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(log.details, style = MaterialTheme.typography.bodySmall)
                    Text(log.timestamp, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
