package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.model.UserRole
import com.example.service.LiveTrackingService
import com.example.ui.admin.AdminShellScreen
import com.example.ui.admin.AdminViewModel
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.LoginSelectionScreen
import com.example.ui.auth.RoleLoginScreen
import com.example.ui.auth.SplashScreen
import com.example.ui.employee.*
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.SarvXTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SarvXApplication
        setContent {
            val darkPref by app.container.sessionManager.darkModeFlow
                .collectAsStateWithLifecycle(initialValue = false)

            SarvXTheme(darkTheme = darkPref) {
                SarvXAppNavHost(app = app)
            }
        }
    }
}

@Composable
fun SarvXAppNavHost(app: SarvXApplication) {
    val navController = rememberNavController()
    val repository = app.container.repository
    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(repository))
    val session by authViewModel.sessionFlow.collectAsStateWithLifecycle()

    val performLogout: () -> Unit = {
        LiveTrackingService.stop(app)
        authViewModel.logout {
            navController.navigate(AppRoute.LoginSelection) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoute.Splash
    ) {
        composable<AppRoute.Splash> {
            SplashScreen(
                sessionFlow = authViewModel.sessionFlow,
                onNavigateToLoginSelection = {
                    navController.navigate(AppRoute.LoginSelection) {
                        popUpTo(AppRoute.Splash) { inclusive = true }
                    }
                },
                onNavigateToEmployee = {
                    navController.navigate(AppRoute.EmployeeShell) {
                        popUpTo(AppRoute.Splash) { inclusive = true }
                    }
                },
                onNavigateToAdmin = {
                    navController.navigate(AppRoute.AdminShell) {
                        popUpTo(AppRoute.Splash) { inclusive = true }
                    }
                }
            )
        }

        composable<AppRoute.LoginSelection> {
            LoginSelectionScreen(
                authViewModel = authViewModel,
                onSelectEmployeeLogin = { navController.navigate(AppRoute.EmployeeLogin) },
                onSelectAdminLogin = { navController.navigate(AppRoute.AdminLogin) },
                onAdminCreated = {
                    navController.navigate(AppRoute.AdminShell) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable<AppRoute.EmployeeLogin> {
            RoleLoginScreen(
                role = UserRole.EMPLOYEE,
                authViewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() },
                onLoginSuccess = { loggedSession ->
                    val dest = if (loggedSession.role == UserRole.ADMIN) {
                        AppRoute.AdminShell
                    } else {
                        AppRoute.EmployeeShell
                    }
                    navController.navigate(dest) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable<AppRoute.AdminLogin> {
            RoleLoginScreen(
                role = UserRole.ADMIN,
                authViewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() },
                onLoginSuccess = { loggedSession ->
                    if (loggedSession.role == UserRole.ADMIN) {
                        navController.navigate(AppRoute.AdminShell) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable<AppRoute.EmployeeShell> {
            if (!session.isAuthenticated) {
                // Guard protected screen
                LoginSelectionScreen(
                    authViewModel = authViewModel,
                    onSelectEmployeeLogin = { navController.navigate(AppRoute.EmployeeLogin) },
                    onSelectAdminLogin = { navController.navigate(AppRoute.AdminLogin) }
                )
            } else {
                val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
                EmployeeShellScreen(
                    viewModel = empVm,
                    onNavigateToOrder = { navController.navigate(AppRoute.EmployeeOrder) },
                    onNavigateToAttendance = { navController.navigate(AppRoute.EmployeeAttendance) },
                    onNavigateToNotifications = { navController.navigate(AppRoute.EmployeeNotifications) },
                    onNavigateToOffers = { navController.navigate(AppRoute.EmployeeOffers) },
                    onNavigateToEditProfile = { navController.navigate(AppRoute.EmployeeEditProfile) },
                    onNavigateToMyInfo = { navController.navigate(AppRoute.EmployeeMyInfo) },
                    onNavigateToAttendanceHistory = { navController.navigate(AppRoute.EmployeeAttendanceHistory) },
                    onNavigateToVisitHistory = { navController.navigate(AppRoute.EmployeeVisitHistory) },
                    onNavigateToOrderHistory = { navController.navigate(AppRoute.EmployeeOrderHistory) },
                    onNavigateToDocuments = { navController.navigate(AppRoute.EmployeeDocuments) },
                    onNavigateToChangePassword = { navController.navigate(AppRoute.EmployeeChangePassword) },
                    onNavigateToSettings = { navController.navigate(AppRoute.EmployeeSettings) },
                    onLogout = performLogout
                )
            }
        }

        composable<AppRoute.EmployeeOrder> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            OrderSubmissionScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeAttendance> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            AttendanceScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeOffers> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            OffersListScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeNotifications> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            NotificationsScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeEditProfile> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            EditProfileScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeMyInfo> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            MyInformationScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeAttendanceHistory> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            AttendanceScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeVisitHistory> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            VisitHistoryScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeOrderHistory> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            OrderHistoryScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeDocuments> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            DocumentsScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeChangePassword> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            ChangePasswordScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.EmployeeSettings> {
            val empVm: EmployeeViewModel = viewModel(factory = EmployeeViewModel.Factory(app, repository))
            EmployeeSettingsScreen(viewModel = empVm, onNavigateBack = { navController.popBackStack() })
        }

        composable<AppRoute.AdminShell> {
            // Strict role enforcement: only ADMIN can access AdminShell
            if (!session.isAuthenticated || session.role != UserRole.ADMIN) {
                LoginSelectionScreen(
                    authViewModel = authViewModel,
                    onSelectEmployeeLogin = { navController.navigate(AppRoute.EmployeeLogin) },
                    onSelectAdminLogin = { navController.navigate(AppRoute.AdminLogin) }
                )
            } else {
                val adminVm: AdminViewModel = viewModel(factory = AdminViewModel.Factory(app, repository))
                AdminShellScreen(
                    viewModel = adminVm,
                    onLogout = performLogout
                )
            }
        }
    }
}
