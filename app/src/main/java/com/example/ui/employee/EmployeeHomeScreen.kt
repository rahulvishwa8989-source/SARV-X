package com.example.ui.employee

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.OfferBanner
import com.example.ui.components.SyncStatusBadge
import com.example.ui.components.TargetProgressCard
import com.example.ui.components.resolveImageModel
import com.example.ui.theme.LocalSarvXColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EmployeeHomeScreen(
    viewModel: EmployeeViewModel,
    onNavigateToVisit: () -> Unit,
    onNavigateToOrder: () -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToPerformance: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToOffers: () -> Unit
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val isLoading by viewModel.isDashboardLoading.collectAsStateWithLifecycle()
    val error by viewModel.dashboardError.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
    val isTracking by viewModel.isTrackingRunning.collectAsStateWithLifecycle()

    var selectedOffer by remember { mutableStateOf<OfferBanner?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshDashboard()
    }

    if (selectedOffer != null) {
        val offer = selectedOffer!!
        AlertDialog(
            onDismissRequest = { selectedOffer = null },
            title = { Text(offer.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (offer.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = resolveImageModel(offer.imageUrl),
                            contentDescription = offer.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text(offer.description, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Valid: ${offer.startDate} to ${offer.expiryDate}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedOffer = null }) { Text("Close") }
            }
        )
    }

    val ext = LocalSarvXColors.current
    val displayDate = dashboard.currentDate.ifBlank {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Brand + Employee Hero Header
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(ext.heroGradientStart, ext.heroGradientEnd)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_sarv_x_logo_1797347870039),
                                    contentDescription = "SARV X Logo",
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column {
                                    Text(
                                        text = "SARV X",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = displayDate,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFBAE6FD)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.refreshDashboard() },
                                    modifier = Modifier.testTag("refresh_dashboard_button")
                                ) {
                                    Icon(
                                        Icons.Filled.Refresh,
                                        contentDescription = "Refresh dashboard",
                                        tint = Color.White
                                    )
                                }
                                BadgedBox(
                                    badge = {
                                        if (dashboard.unreadNotificationsCount > 0) {
                                            Badge {
                                                Text("${dashboard.unreadNotificationsCount}")
                                            }
                                        }
                                    }
                                ) {
                                    IconButton(
                                        onClick = onNavigateToNotifications,
                                        modifier = Modifier.testTag("notifications_icon_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Notifications,
                                            contentDescription = "Notifications",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (session.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = resolveImageModel(session.photoUrl),
                                    contentDescription = "Employee Profile Photo",
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Person,
                                            contentDescription = "Employee Avatar",
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.name.ifBlank { "Field Executive" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "ID: ${session.userId.ifBlank { session.loginId }} • ${session.designation.ifBlank { "Employee" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFE0F2FE)
                                )
                            }
                            if (isTracking) {
                                Surface(
                                    color = Color(0xFF10B981),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "GPS Live",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Offline Pending Sync Banner
        if (pendingCount > 0) {
            item {
                Surface(
                    color = ext.warningBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CloudQueue, contentDescription = null, tint = ext.warning)
                            Text(
                                text = "$pendingCount record(s) queued offline for sync",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(onClick = { viewModel.triggerManualSync() }) {
                            Text("Sync Now")
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        if (!error.isNullOrBlank()) {
            item {
                Surface(
                    color = ext.errorBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = error!!,
                        color = ext.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Attendance Card
        item {
            val att = dashboard.attendance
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Fingerprint,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Today's Attendance", style = MaterialTheme.typography.titleMedium)
                        }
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
                        StatMiniColumn("Clock In", att.clockInTime, Modifier.weight(1f))
                        StatMiniColumn("Clock Out", att.clockOutTime, Modifier.weight(1f))
                        StatMiniColumn("Working Hrs", att.workingHours, Modifier.weight(1f))
                    }

                    Button(
                        onClick = onNavigateToAttendance,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_punch_attendance_button")
                    ) {
                        Icon(Icons.Filled.CameraFront, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                !att.isCheckedIn -> "Clock In Now"
                                !att.isCheckedOut -> "Manage / Clock Out"
                                else -> "View Attendance Details"
                            }
                        )
                    }
                }
            }
        }

        // Daily Targets
        item {
            TargetProgressCard(
                title = "Daily Visit Target",
                target = dashboard.dailyVisitTarget,
                completed = dashboard.completedVisitsToday,
                accentColor = MaterialTheme.colorScheme.primary
            )
        }

        item {
            TargetProgressCard(
                title = "Daily Order Target",
                target = dashboard.dailyOrderTarget,
                completed = dashboard.completedOrdersToday,
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }

        // 4 Summary Stats Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardStatTile(
                    label = "Today's Visits",
                    value = "${dashboard.completedVisitsToday}",
                    icon = Icons.Filled.LocationOn,
                    modifier = Modifier.weight(1f)
                )
                DashboardStatTile(
                    label = "Today's Orders",
                    value = "${dashboard.completedOrdersToday}",
                    icon = Icons.Filled.ShoppingBag,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardStatTile(
                    label = "Pending Tasks",
                    value = "${dashboard.pendingTasksCount}",
                    icon = Icons.Filled.TaskAlt,
                    modifier = Modifier.weight(1f)
                )
                DashboardStatTile(
                    label = "Attendance",
                    value = if (dashboard.attendance.isCheckedIn) "Present" else "Not In",
                    icon = Icons.Filled.VerifiedUser,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Actions (6 Required)
        item {
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile("New Visit", Icons.Filled.AddLocationAlt, Modifier.weight(1f), "qa_new_visit", onNavigateToVisit)
                    QuickActionTile("New Order", Icons.Filled.AddShoppingCart, Modifier.weight(1f), "qa_new_order", onNavigateToOrder)
                    QuickActionTile("Punch Att.", Icons.Filled.Fingerprint, Modifier.weight(1f), "qa_attendance", onNavigateToAttendance)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile("My Tasks", Icons.Filled.Checklist, Modifier.weight(1f), "qa_tasks", onNavigateToTasks)
                    QuickActionTile("Performance", Icons.Filled.Insights, Modifier.weight(1f), "qa_performance", onNavigateToPerformance)
                    QuickActionTile("History", Icons.Filled.History, Modifier.weight(1f), "qa_history", onNavigateToHistory)
                }
            }
        }

        // Offers Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Active Offers & Schemes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onNavigateToOffers) { Text("View All") }
            }
        }

        if (dashboard.activeOffers.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Active promotional banners from Admin will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(dashboard.activeOffers, key = { it.id }) { offer ->
                        Card(
                            onClick = { selectedOffer = offer },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.width(270.dp)
                        ) {
                            Column {
                                if (offer.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = resolveImageModel(offer.imageUrl),
                                        contentDescription = offer.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(120.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = offer.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = offer.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Activities
        item {
            Text(
                text = "Recent Activities",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (dashboard.recentActivities.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No recent activity logs synced yet today.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(dashboard.recentActivities, key = { it.id }) { act ->
                Card(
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
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(act.title, style = MaterialTheme.typography.titleSmall)
                            if (act.subtitle.isNotBlank()) {
                                Text(
                                    act.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                act.timestamp,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SyncStatusBadge(act.syncStatus)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DashboardStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Column {
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
