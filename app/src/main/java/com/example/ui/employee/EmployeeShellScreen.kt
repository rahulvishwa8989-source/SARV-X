package com.example.ui.employee

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.ui.components.SarvXTopAppBar
import com.example.ui.navigation.EmployeeTab

@Composable
fun EmployeeShellScreen(
    viewModel: EmployeeViewModel,
    onNavigateToOrder: () -> Unit,
    onNavigateToAttendance: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToOffers: () -> Unit,
    onNavigateToEditProfile: () -> Unit,
    onNavigateToMyInfo: () -> Unit,
    onNavigateToAttendanceHistory: () -> Unit,
    onNavigateToVisitHistory: () -> Unit,
    onNavigateToOrderHistory: () -> Unit,
    onNavigateToDocuments: () -> Unit,
    onNavigateToChangePassword: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit
) {
    var currentTab by rememberSaveable { mutableStateOf(EmployeeTab.HOME) }

    BackHandler(enabled = currentTab != EmployeeTab.HOME) {
        currentTab = EmployeeTab.HOME
    }

    Scaffold(
        topBar = {
            if (currentTab != EmployeeTab.HOME) {
                SarvXTopAppBar(
                    title = "SARV X",
                    subtitle = currentTab.label
                )
            }
        },
        bottomBar = {
            NavigationBar {
                EmployeeTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val icon = when (tab) {
                        EmployeeTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                        EmployeeTab.VISIT -> if (selected) Icons.Filled.AddLocationAlt else Icons.Outlined.AddLocationAlt
                        EmployeeTab.TASKS -> if (selected) Icons.Filled.TaskAlt else Icons.Outlined.TaskAlt
                        EmployeeTab.PERFORMANCE -> if (selected) Icons.Filled.Insights else Icons.Outlined.Insights
                        EmployeeTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) },
                        modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                EmployeeTab.HOME -> EmployeeHomeScreen(
                    viewModel = viewModel,
                    onNavigateToVisit = { currentTab = EmployeeTab.VISIT },
                    onNavigateToOrder = onNavigateToOrder,
                    onNavigateToAttendance = onNavigateToAttendance,
                    onNavigateToTasks = { currentTab = EmployeeTab.TASKS },
                    onNavigateToPerformance = { currentTab = EmployeeTab.PERFORMANCE },
                    onNavigateToHistory = onNavigateToVisitHistory,
                    onNavigateToNotifications = onNavigateToNotifications,
                    onNavigateToOffers = onNavigateToOffers
                )
                EmployeeTab.VISIT -> VisitSubmissionScreen(
                    viewModel = viewModel,
                    onSubmittedSuccess = { currentTab = EmployeeTab.HOME }
                )
                EmployeeTab.TASKS -> TasksScreen(viewModel = viewModel)
                EmployeeTab.PERFORMANCE -> PerformanceScreen(viewModel = viewModel)
                EmployeeTab.PROFILE -> EmployeeProfileScreen(
                    viewModel = viewModel,
                    onEditProfile = onNavigateToEditProfile,
                    onMyInfo = onNavigateToMyInfo,
                    onAttendanceHistory = onNavigateToAttendanceHistory,
                    onVisitHistory = onNavigateToVisitHistory,
                    onOrderHistory = onNavigateToOrderHistory,
                    onDocuments = onNavigateToDocuments,
                    onChangePassword = onNavigateToChangePassword,
                    onNotifications = onNavigateToNotifications,
                    onSettings = onNavigateToSettings,
                    onLogout = onLogout
                )
            }
        }
    }
}
