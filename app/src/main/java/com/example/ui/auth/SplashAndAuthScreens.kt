package com.example.ui.auth

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.ui.components.ServerConnectionDialog
import com.example.ui.theme.LocalSarvXColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    sessionFlow: kotlinx.coroutines.flow.StateFlow<UserSession>,
    onNavigateToLoginSelection: () -> Unit,
    onNavigateToEmployee: () -> Unit,
    onNavigateToAdmin: () -> Unit
) {
    val session by sessionFlow.collectAsStateWithLifecycle()
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(600, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(650))
        delay(1200)
        if (session.isAuthenticated) {
            if (session.role == UserRole.ADMIN) onNavigateToAdmin() else onNavigateToEmployee()
        } else {
            onNavigateToLoginSelection()
        }
    }

    val ext = LocalSarvXColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ext.heroGradientStart, ext.heroGradientEnd)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_sarv_x_logo_1797347870039),
                contentDescription = "SARV X Brand Logo",
                modifier = Modifier
                    .size(132.dp)
                    .clip(RoundedCornerShape(28.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = "SARV X",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "Work • Track • Grow",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFBAE6FD),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(180.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = Color(0xFF38BDF8),
                trackColor = Color.White.copy(alpha = 0.2f)
            )
        }

        Text(
            text = "Sarv Suvidha Training and Consultancy Services LLP",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
fun LoginSelectionScreen(
    authViewModel: AuthViewModel,
    onSelectEmployeeLogin: () -> Unit,
    onSelectAdminLogin: () -> Unit,
    onAdminCreated: (UserSession) -> Unit = {}
) {
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val hasAdminAccount by authViewModel.hasAdminAccount.collectAsStateWithLifecycle()
    var showServerDialog by remember { mutableStateOf(false) }
    var showAdminSetupDialog by remember { mutableStateOf(false) }

    if (showServerDialog) {
        ServerConnectionDialog(
            currentUrl = uiState.backendUrl,
            isTesting = uiState.isTestingServer,
            testMessage = uiState.serverTestMessage,
            onDismiss = { showServerDialog = false },
            onTestAndSave = { url -> authViewModel.testAndSaveBackendUrl(url) }
        )
    }

    if (showAdminSetupDialog) {
        CreateInitialAdminDialog(
            isLoading = uiState.isLoading,
            errorMessage = uiState.errorMessage,
            onDismiss = {
                authViewModel.clearMessages()
                showAdminSetupDialog = false
            },
            onCreate = { name, adminId, phone, password ->
                authViewModel.createInitialAdmin(name, adminId, phone, password) { session ->
                    showAdminSetupDialog = false
                    onAdminCreated(session)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sarv_x_logo_1797347870039),
                        contentDescription = "SARV X Logo",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column {
                        Text(
                            text = "SARV X",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Work • Track • Grow",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(
                    onClick = { showServerDialog = true },
                    modifier = Modifier.testTag("server_settings_button")
                ) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.backendUrl.isBlank()) "Built-In DB" else "Remote Sync")
                }
            }

            Image(
                painter = painterResource(id = R.drawable.img_field_banner_1797347870231),
                contentDescription = "Field Workforce Management Illustration",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Select Access Portal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Sarv Suvidha Training and Consultancy Services LLP",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (uiState.backendUrl.isBlank() && !hasAdminAccount) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "First-Time Setup: Create Admin ID & Password",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "Set your own Admin ID and Password right now—no external link needed. Inside the Admin Panel you can create Employee IDs & Passwords for your team.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Button(
                            onClick = {
                                authViewModel.clearMessages()
                                showAdminSetupDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("create_initial_admin_button")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create Admin ID & Password")
                        }
                    }
                }
            }

            PortalOptionCard(
                title = "Employee Login",
                subtitle = "Attendance, Field Visits, Orders, Targets & Tasks",
                icon = Icons.Filled.Badge,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                testTag = "employee_portal_button",
                onClick = {
                    authViewModel.clearMessages()
                    onSelectEmployeeLogin()
                }
            )

            PortalOptionCard(
                title = "Admin Login",
                subtitle = "Workforce Management, Live Tracking, Reports & Offers",
                icon = Icons.Filled.AdminPanelSettings,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                testTag = "admin_portal_button",
                onClick = {
                    authViewModel.clearMessages()
                    onSelectAdminLogin()
                }
            )
        }
    }
}

@Composable
private fun CreateInitialAdminDialog(
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onCreate: (name: String, adminId: String, phone: String, password: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var adminId by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val localValidationError = when {
        confirmPassword.isNotEmpty() && password != confirmPassword -> "Passwords do not match."
        password.isNotEmpty() && password.length < 4 -> "Password must be at least 4 characters."
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
        title = { Text("Create SARV X Admin Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Admin Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("setup_admin_name")
                )
                OutlinedTextField(
                    value = adminId,
                    onValueChange = { adminId = it },
                    label = { Text("Choose Admin ID (e.g. ADMIN01)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("setup_admin_id")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Create Password") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = null)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("setup_admin_password")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm Password") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("setup_admin_confirm")
                )
                val err = localValidationError ?: errorMessage
                if (!err.isNullOrBlank()) {
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, adminId, phone, password) },
                enabled = !isLoading && name.isNotBlank() && adminId.isNotBlank() && password.length >= 4 && password == confirmPassword,
                modifier = Modifier.testTag("confirm_create_admin_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Create & Sign In")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PortalOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    border: BorderStroke? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = contentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f)
                )
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
fun RoleLoginScreen(
    role: UserRole,
    authViewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    onLoginSuccess: (UserSession) -> Unit
) {
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val hasAdminAccount by authViewModel.hasAdminAccount.collectAsStateWithLifecycle()
    val isAdmin = role == UserRole.ADMIN

    var loginId by remember(role, uiState.savedLoginId) {
        mutableStateOf(if (!isAdmin && uiState.rememberMe) uiState.savedLoginId else "")
    }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var showAdminSetupDialog by remember { mutableStateOf(false) }

    if (showServerDialog) {
        ServerConnectionDialog(
            currentUrl = uiState.backendUrl,
            isTesting = uiState.isTestingServer,
            testMessage = uiState.serverTestMessage,
            onDismiss = { showServerDialog = false },
            onTestAndSave = { url -> authViewModel.testAndSaveBackendUrl(url) }
        )
    }

    if (showAdminSetupDialog) {
        CreateInitialAdminDialog(
            isLoading = uiState.isLoading,
            errorMessage = uiState.errorMessage,
            onDismiss = {
                authViewModel.clearMessages()
                showAdminSetupDialog = false
            },
            onCreate = { name, adminId, phone, pw ->
                authViewModel.createInitialAdmin(name, adminId, phone, pw) { session ->
                    showAdminSetupDialog = false
                    onLoginSuccess(session)
                }
            }
        )
    }

    if (showForgotDialog) {
        var resetId by remember { mutableStateOf(loginId) }
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("Forgot Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your ${if (isAdmin) "Admin ID" else "Employee ID"} to submit a password reset request.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = resetId,
                        onValueChange = { resetId = it },
                        label = { Text(if (isAdmin) "Admin ID" else "Employee / Login ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    authViewModel.requestPasswordReset(resetId, role)
                    showForgotDialog = false
                }) {
                    Text("Submit Request")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text("Cancel") }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("login_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                TextButton(onClick = { showServerDialog = true }) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Server URL")
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sarv_x_logo_1797347870039),
                    contentDescription = "SARV X Logo",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Column {
                    Text(
                        text = if (isAdmin) "SARV X • Admin Portal" else "SARV X • Employee Login",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isAdmin) "Sign in with your Admin ID & Password" else "Sign in with your Employee ID & Password",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isAdmin && uiState.backendUrl.isBlank() && !hasAdminAccount) {
                OutlinedButton(
                    onClick = { showAdminSetupDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("First Time? Create Admin ID & Password")
                }
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = loginId,
                        onValueChange = { loginId = it },
                        label = { Text(if (isAdmin) "Admin ID" else "Employee ID / Login ID") },
                        leadingIcon = {
                            Icon(
                                if (isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Badge,
                                contentDescription = null
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_id_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(if (isAdmin) "Admin Password" else "Password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("toggle_password_visibility")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isAdmin) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = uiState.rememberMe,
                                    onCheckedChange = { authViewModel.setRememberMe(it) },
                                    modifier = Modifier.testTag("remember_me_checkbox")
                                )
                                Text("Remember Me", style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        TextButton(
                            onClick = { showForgotDialog = true },
                            modifier = Modifier.testTag("forgot_password_button")
                        ) {
                            Text("Forgot Password?")
                        }
                    }

                    if (!uiState.errorMessage.isNullOrBlank()) {
                        Surface(
                            color = LocalSarvXColors.current.errorBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.errorMessage!!,
                                color = LocalSarvXColors.current.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (!uiState.infoMessage.isNullOrBlank()) {
                        Surface(
                            color = LocalSarvXColors.current.successBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.infoMessage!!,
                                color = LocalSarvXColors.current.success,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            authViewModel.login(
                                loginId = loginId,
                                password = password,
                                role = role,
                                rememberMe = if (isAdmin) false else uiState.rememberMe,
                                onSuccess = onLoginSuccess
                            )
                        },
                        enabled = !uiState.isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_submit_button")
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Verifying...")
                        } else {
                            Text(
                                text = if (isAdmin) "Sign In as Admin" else "Sign In as Employee",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
