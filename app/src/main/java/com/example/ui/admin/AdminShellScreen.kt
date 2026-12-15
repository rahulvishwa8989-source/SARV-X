package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.navigation.AdminSection
import com.example.ui.theme.LocalSarvXColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShellScreen(
    viewModel: AdminViewModel,
    onLogout: () -> Unit
) {
    var selectedSection by rememberSaveable { mutableStateOf(AdminSection.DASHBOARD) }
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val ext = LocalSarvXColors.current

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen || selectedSection != AdminSection.DASHBOARD) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            selectedSection = AdminSection.DASHBOARD
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

        val sidebarContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(268.dp)
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sarv_x_logo_1797347870039),
                        contentDescription = "SARV X Logo",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column {
                        Text("SARV X", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Admin Panel", style = MaterialTheme.typography.labelSmall)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))

                AdminSection.entries.forEach { section ->
                    NavigationDrawerItem(
                        label = { Text(section.label, maxLines = 1) },
                        selected = selectedSection == section,
                        onClick = {
                            if (section == AdminSection.LOGOUT) {
                                onLogout()
                            } else {
                                viewModel.clearMessages()
                                selectedSection = section
                                if (!isWideScreen) {
                                    scope.launch { drawerState.close() }
                                }
                            }
                        },
                        icon = { Icon(sectionIcon(section), contentDescription = null) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_nav_${section.name.lowercase()}")
                    )
                }
            }
        }

        val mainBody: @Composable () -> Unit = {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_sarv_x_logo_1797347870039),
                                    contentDescription = "SARV X",
                                    modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Text("SARV X • ${selectedSection.label}", style = MaterialTheme.typography.titleMedium)
                            }
                        },
                        navigationIcon = {
                            if (!isWideScreen) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("admin_drawer_toggle")
                                ) {
                                    Icon(Icons.Filled.Menu, contentDescription = "Open Admin Sidebar")
                                }
                            }
                        }
                    )
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    if (!error.isNullOrBlank()) {
                        Surface(color = ext.errorBg, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                error!!,
                                color = ext.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    if (!feedback.isNullOrBlank()) {
                        Surface(color = ext.successBg, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                feedback!!,
                                color = ext.success,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedSection) {
                            AdminSection.DASHBOARD -> AdminDashboardSection(viewModel) { selectedSection = it }
                            AdminSection.EMPLOYEES -> AdminEmployeesSection(viewModel)
                            AdminSection.LIVE_TRACKING -> AdminLiveTrackingSection(viewModel)
                            AdminSection.ATTENDANCE -> AdminAttendanceSection(viewModel)
                            AdminSection.VISITS -> AdminVisitsSection(viewModel)
                            AdminSection.ORDERS -> AdminOrdersSection(viewModel)
                            AdminSection.TASKS -> AdminTasksSection(viewModel)
                            AdminSection.PERFORMANCE -> AdminPerformanceSection(viewModel)
                            AdminSection.LEAVES -> AdminLeavesSection(viewModel)
                            AdminSection.SERVICES -> AdminServicesSection(viewModel)
                            AdminSection.TARGETS -> AdminTargetsSection(viewModel)
                            AdminSection.OFFERS -> AdminOffersSection(viewModel)
                            AdminSection.NOTIFICATIONS -> AdminNotificationsSection(viewModel)
                            AdminSection.REPORTS -> AdminReportsSection(viewModel)
                            AdminSection.DOCUMENTS -> AdminDocumentsSection(viewModel)
                            AdminSection.SETTINGS -> AdminSettingsSection(viewModel)
                            AdminSection.AUDIT_LOGS -> AdminAuditLogsSection(viewModel)
                            AdminSection.LOGOUT -> Unit
                        }
                    }
                }
            }
        }

        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                sidebarContent()
                VerticalDivider()
                Box(modifier = Modifier.weight(1f)) { mainBody() }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = { ModalDrawerSheet { sidebarContent() } }
            ) {
                mainBody()
            }
        }
    }
}

private fun sectionIcon(section: AdminSection): ImageVector = when (section) {
    AdminSection.DASHBOARD -> Icons.Filled.Dashboard
    AdminSection.EMPLOYEES -> Icons.Filled.Groups
    AdminSection.LIVE_TRACKING -> Icons.Filled.MyLocation
    AdminSection.ATTENDANCE -> Icons.Filled.EventAvailable
    AdminSection.VISITS -> Icons.Filled.LocationOn
    AdminSection.ORDERS -> Icons.Filled.ShoppingBag
    AdminSection.TASKS -> Icons.Filled.TaskAlt
    AdminSection.PERFORMANCE -> Icons.Filled.Insights
    AdminSection.LEAVES -> Icons.Filled.EventBusy
    AdminSection.SERVICES -> Icons.Filled.BusinessCenter
    AdminSection.TARGETS -> Icons.Filled.Flag
    AdminSection.OFFERS -> Icons.Filled.Campaign
    AdminSection.NOTIFICATIONS -> Icons.Filled.Notifications
    AdminSection.REPORTS -> Icons.Filled.Assessment
    AdminSection.DOCUMENTS -> Icons.Filled.FolderShared
    AdminSection.SETTINGS -> Icons.Filled.Settings
    AdminSection.AUDIT_LOGS -> Icons.Filled.History
    AdminSection.LOGOUT -> Icons.Filled.Logout
}
