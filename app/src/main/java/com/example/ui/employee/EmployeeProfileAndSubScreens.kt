package com.example.ui.employee

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.SarvXTopAppBar
import com.example.ui.components.SyncStatusBadge
import com.example.ui.components.resolveImageModel
import com.example.ui.theme.LocalSarvXColors

@Composable
fun EmployeeProfileScreen(
    viewModel: EmployeeViewModel,
    onEditProfile: () -> Unit,
    onMyInfo: () -> Unit,
    onAttendanceHistory: () -> Unit,
    onVisitHistory: () -> Unit,
    onOrderHistory: () -> Unit,
    onDocuments: () -> Unit,
    onChangePassword: () -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    var showLogoutDialog by remember { mutableStateOf(false) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Confirm Logout") },
            text = { Text("Are you sure you want to sign out of SARV X? Unsynced offline records remain safe on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text("Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile Header Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (session.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = resolveImageModel(session.photoUrl),
                            contentDescription = "Employee Profile Photo",
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.Person,
                                    contentDescription = "Employee Avatar",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = session.name.ifBlank { "Employee" },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "ID: ${session.userId.ifBlank { session.loginId }}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (session.phone.isNotBlank()) {
                            Text(
                                text = session.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = session.designation.ifBlank { "Field Executive" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // All 10 functional profile menu items
        val options = listOf(
            Triple("1. Edit Profile", Icons.Filled.Edit, onEditProfile),
            Triple("2. My Information", Icons.Filled.Badge, onMyInfo),
            Triple("3. Attendance History", Icons.Filled.EventAvailable, onAttendanceHistory),
            Triple("4. Visit History", Icons.Filled.LocationOn, onVisitHistory),
            Triple("5. Order History", Icons.Filled.ShoppingBag, onOrderHistory),
            Triple("6. Documents", Icons.Filled.FolderShared, onDocuments),
            Triple("7. Change Password", Icons.Filled.LockReset, onChangePassword),
            Triple("8. Notifications", Icons.Filled.Notifications, onNotifications),
            Triple("9. Settings", Icons.Filled.Settings, onSettings)
        )

        items(options) { (label, icon, action) ->
            ProfileOptionRow(label = label, icon = icon, onClick = action)
        }

        item {
            ProfileOptionRow(
                label = "10. Logout",
                icon = Icons.Filled.Logout,
                isDestructive = true,
                testTag = "profile_logout_button",
                onClick = { showLogoutDialog = true }
            )
        }
    }
}

@Composable
private fun ProfileOptionRow(
    label: String,
    icon: ImageVector,
    isDestructive: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint)
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EditProfileScreen(viewModel: EmployeeViewModel, onNavigateBack: () -> Unit) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val feedback by viewModel.profileFeedback.collectAsStateWithLifecycle()

    var name by remember(session.name) { mutableStateOf(session.name) }
    var phone by remember(session.phone) { mutableStateOf(session.phone) }
    var designation by remember(session.designation) { mutableStateOf(session.designation) }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) selectedPhotoUri = uri }

    DisposableEffect(Unit) {
        onDispose { viewModel.clearProfileFeedback() }
    }

    Scaffold(
        topBar = {
            SarvXTopAppBar(
                title = "Edit Profile",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (selectedPhotoUri != null) "New Photo Selected" else "Select Profile Photo")
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = designation,
                onValueChange = { designation = it },
                label = { Text("Designation") },
                modifier = Modifier.fillMaxWidth()
            )

            if (!feedback.isNullOrBlank()) {
                Text(feedback!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = { viewModel.updateProfile(name, phone, designation, selectedPhotoUri) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Profile Changes")
            }
        }
    }
}

@Composable
fun MyInformationScreen(viewModel: EmployeeViewModel, onNavigateBack: () -> Unit) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            SarvXTopAppBar(title = "My Information", canNavigateBack = true, onNavigateBack = onNavigateBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoCardRow("Employee ID", session.userId)
            InfoCardRow("Login ID", session.loginId)
            InfoCardRow("Full Name", session.name)
            InfoCardRow("Phone", session.phone.ifBlank { "Not set" })
            InfoCardRow("Designation", session.designation.ifBlank { "Field Executive" })
            InfoCardRow("Role", session.role.name)
        }
    }
}

@Composable
private fun InfoCardRow(label: String, value: String) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
fun VisitHistoryScreen(viewModel: EmployeeViewModel, onNavigateBack: () -> Unit) {
    val visits by viewModel.visitHistory.collectAsStateWithLifecycle()
    val error by viewModel.historyError.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.loadVisitHistory() }

    Scaffold(
        topBar = { SarvXTopAppBar(title = "Visit History", canNavigateBack = true, onNavigateBack = onNavigateBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!error.isNullOrBlank()) {
                item { Text(error!!, color = MaterialTheme.colorScheme.error) }
            }
            if (visits.isEmpty()) {
                item { Text("No visit records found yet.", style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(visits, key = { it.id }) { visit ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val imgModel = resolveImageModel(visit.photoUrl.ifBlank { visit.localPhotoPath })
                            if (imgModel != null) {
                                AsyncImage(
                                    model = imgModel,
                                    contentDescription = "Visit Photo",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(visit.timestampIso, style = MaterialTheme.typography.labelMedium)
                                SyncStatusBadge(visit.syncStatus)
                            }
                            Text(
                                "GPS: ${"%.5f".format(visit.latitude)}, ${"%.5f".format(visit.longitude)} (±${"%.1f".format(visit.accuracyMeters)}m)",
                                style = MaterialTheme.typography.labelSmall
                            )
                            if (visit.remark.isNotBlank()) {
                                Text("Remark: ${visit.remark}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderHistoryScreen(viewModel: EmployeeViewModel, onNavigateBack: () -> Unit) {
    val orders by viewModel.orderHistory.collectAsStateWithLifecycle()
    val error by viewModel.historyError.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.loadOrderHistory() }

    Scaffold(
        topBar = { SarvXTopAppBar(title = "Order History", canNavigateBack = true, onNavigateBack = onNavigateBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!error.isNullOrBlank()) {
                item { Text(error!!, color = MaterialTheme.colorScheme.error) }
            }
            if (orders.isEmpty()) {
                item { Text("No order records found yet.", style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(orders, key = { it.id }) { order ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val imgModel = resolveImageModel(order.photoUrl.ifBlank { order.localPhotoPath })
                            if (imgModel != null) {
                                AsyncImage(
                                    model = imgModel,
                                    contentDescription = "Order Photo",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(order.timestampIso, style = MaterialTheme.typography.labelMedium)
                                SyncStatusBadge(order.syncStatus)
                            }
                            Text(
                                "GPS: ${"%.5f".format(order.latitude)}, ${"%.5f".format(order.longitude)} (±${"%.1f".format(order.accuracyMeters)}m)",
                                style = MaterialTheme.typography.labelSmall
                            )
                            if (order.remark.isNotBlank()) {
                                Text("Remark: ${order.remark}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OffersListScreen(viewModel: EmployeeViewModel, onNavigateBack: () -> Unit) {
    val offers by viewModel.offers.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadOffers() }

    Scaffold(
        topBar = { SarvXTopAppBar(title = "Offers & Promotions", canNavigateBack = true, onNavigateBack = onNavigateBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (offers.isEmpty()) {
                item { Text("No active offers available right now.", style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(offers, key = { it.id }) { offer ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            if (offer.imageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = resolveImageModel(offer.imageUrl),
                                    contentDescription = offer.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(offer.title, style = MaterialTheme.typography.titleMedium)
                                Text(offer.description, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Valid: ${offer.startDate} to ${offer.expiryDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(viewModel: EmployeeViewModel, onNavigateBack: () -> Unit) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadNotifications() }

    Scaffold(
        topBar = { SarvXTopAppBar(title = "Notifications", canNavigateBack = true, onNavigateBack = onNavigateBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item { Text("No notifications yet.", style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(notifications, key = { it.id }) { n ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall)
                                Text(n.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(n.message, style = MaterialTheme.typography.bodySmall)
                            Text(n.timestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentsScreen(viewModel: EmployeeViewModel, onNavigateBack: () -> Unit) {
    val docs by viewModel.documents.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) { viewModel.loadDocuments() }

    Scaffold(
        topBar = { SarvXTopAppBar(title = "Documents", canNavigateBack = true, onNavigateBack = onNavigateBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (docs.isEmpty()) {
                item {
                    Text(
                        "No shared documents available yet. Connect a SarvSetu /exec URL in Server Settings to view Google Drive documents.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(docs, key = { it.id }) { doc ->
                    Card(
                        onClick = {
                            if (doc.driveUrl.isNotBlank()) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(doc.driveUrl)))
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.titleSmall)
                                Text("${doc.category} • ${doc.uploadedAt}", style = MaterialTheme.typography.labelSmall)
                            }
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Open document")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChangePasswordScreen(viewModel: EmployeeViewModel, onNavigateBack: () -> Unit) {
    val feedback by viewModel.profileFeedback.collectAsStateWithLifecycle()
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }

    DisposableEffect(Unit) { onDispose { viewModel.clearProfileFeedback() } }

    Scaffold(
        topBar = { SarvXTopAppBar(title = "Change Password", canNavigateBack = true, onNavigateBack = onNavigateBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = currentPw,
                onValueChange = { currentPw = it },
                label = { Text("Current Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newPw,
                onValueChange = { newPw = it },
                label = { Text("New Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirmPw,
                onValueChange = { confirmPw = it },
                label = { Text("Confirm New Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            if (!feedback.isNullOrBlank()) {
                Text(feedback!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (newPw.isNotBlank() && newPw == confirmPw) {
                        viewModel.changePassword(currentPw, newPw)
                    }
                },
                enabled = currentPw.isNotBlank() && newPw.length >= 4 && newPw == confirmPw,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Update Password")
            }
        }
    }
}

@Composable
fun EmployeeSettingsScreen(viewModel: EmployeeViewModel, onNavigateBack: () -> Unit) {
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val trackingConsent by viewModel.trackingConsent.collectAsStateWithLifecycle()
    val isTracking by viewModel.isTrackingRunning.collectAsStateWithLifecycle()
    val pendingItems by viewModel.pendingItems.collectAsStateWithLifecycle()

    val trackingPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        val locGranted = res[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            res[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locGranted) {
            viewModel.setTrackingConsent(true)
        }
    }

    Scaffold(
        topBar = { SarvXTopAppBar(title = "Settings & Offline Sync", canNavigateBack = true, onNavigateBack = onNavigateBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark Theme", style = MaterialTheme.typography.titleSmall)
                            Text("Switch between light and dark enterprise theme", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = darkMode, onCheckedChange = { viewModel.setDarkMode(it) })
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Field Location Sharing", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (isTracking) "Foreground location service is active" else "Consent to share live GPS during work hours",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = trackingConsent && isTracking,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val perms = buildList {
                                        add(Manifest.permission.ACCESS_FINE_LOCATION)
                                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }.toTypedArray()
                                    trackingPermLauncher.launch(perms)
                                } else {
                                    viewModel.setTrackingConsent(false)
                                }
                            }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Offline Sync Queue (${pendingItems.size})", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { viewModel.triggerManualSync() }) { Text("Sync Now") }
                }
            }

            items(pendingItems, key = { it.idempotencyKey }) { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.recordType, style = MaterialTheme.typography.titleSmall)
                            Text(item.timestampIso, style = MaterialTheme.typography.labelSmall)
                            if (!item.lastError.isNullOrBlank()) {
                                Text(item.lastError, style = MaterialTheme.typography.bodySmall, color = LocalSarvXColors.current.error)
                            }
                        }
                        SyncStatusBadge(com.example.data.model.SyncStatus.valueOf(item.syncStatus))
                    }
                }
            }
        }
    }
}
