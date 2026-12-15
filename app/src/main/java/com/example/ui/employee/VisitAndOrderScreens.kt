package com.example.ui.employee

import androidx.camera.core.CameraSelector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CameraCapturePanel
import com.example.ui.components.GpsStatusCard
import com.example.ui.components.SarvXTopAppBar
import com.example.ui.theme.LocalSarvXColors

/**
 * STRICT RULE: Visit form contains ONLY 3 items:
 * 1. Photo Capture (Rear camera default + Front/Rear switch)
 * 2. Automatic GPS Location
 * 3. Optional Remark
 */
@Composable
fun VisitSubmissionScreen(
    viewModel: EmployeeViewModel,
    onSubmittedSuccess: () -> Unit = {}
) {
    val form by viewModel.visitForm.collectAsStateWithLifecycle()
    val ext = LocalSarvXColors.current

    LaunchedEffect(Unit) {
        if (form.gpsResult == null) {
            viewModel.detectVisitGps()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "New Field Visit",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )

        // 1. PHOTO CAPTURE
        CameraCapturePanel(
            capturedPhotoPath = form.photoPath,
            defaultLensFacing = CameraSelector.LENS_FACING_BACK,
            allowCameraSwitch = true,
            label = "1. Visit Photo Capture",
            onPhotoCaptured = { path -> viewModel.setVisitPhoto(path) },
            onRemovePhoto = { viewModel.setVisitPhoto(null) }
        )

        // 2. AUTOMATIC GPS LOCATION
        GpsStatusCard(
            gpsState = form.gpsResult,
            isLoading = form.isDetectingGps,
            onRetryGps = { viewModel.detectVisitGps() }
        )

        // 3. OPTIONAL REMARK
        OutlinedTextField(
            value = form.remark,
            onValueChange = { viewModel.setVisitRemark(it) },
            label = { Text("3. Optional Remark") },
            placeholder = { Text("Add visit notes (optional)") },
            leadingIcon = { Icon(Icons.Filled.Notes, contentDescription = null) },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("visit_remark_input")
        )

        if (!form.errorMessage.isNullOrBlank()) {
            Surface(
                color = ext.errorBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = form.errorMessage!!,
                    color = ext.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (!form.successMessage.isNullOrBlank()) {
            Surface(
                color = ext.successBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.success)
                    Text(
                        text = form.successMessage!!,
                        color = ext.success,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Button(
            onClick = { viewModel.submitVisit(onSubmittedSuccess) },
            enabled = !form.isSubmitting,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("submit_visit_button")
        ) {
            if (form.isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("Uploading Visit...")
            } else {
                Icon(Icons.Filled.CloudUpload, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Submit Visit", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/**
 * STRICT RULE: Order form contains ONLY 3 items:
 * 1. Photo Capture (Rear camera default + Front/Rear switch)
 * 2. Automatic GPS Location
 * 3. Optional Remark
 */
@Composable
fun OrderSubmissionScreen(
    viewModel: EmployeeViewModel,
    onNavigateBack: () -> Unit
) {
    val form by viewModel.orderForm.collectAsStateWithLifecycle()
    val ext = LocalSarvXColors.current

    LaunchedEffect(Unit) {
        if (form.gpsResult == null) {
            viewModel.detectOrderGps()
        }
    }

    Scaffold(
        topBar = {
            SarvXTopAppBar(
                title = "New Order",
                subtitle = "SARV X • Field Order",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. PHOTO CAPTURE
            CameraCapturePanel(
                capturedPhotoPath = form.photoPath,
                defaultLensFacing = CameraSelector.LENS_FACING_BACK,
                allowCameraSwitch = true,
                label = "1. Order Photo Capture",
                onPhotoCaptured = { path -> viewModel.setOrderPhoto(path) },
                onRemovePhoto = { viewModel.setOrderPhoto(null) }
            )

            // 2. AUTOMATIC GPS LOCATION
            GpsStatusCard(
                gpsState = form.gpsResult,
                isLoading = form.isDetectingGps,
                onRetryGps = { viewModel.detectOrderGps() }
            )

            // 3. OPTIONAL REMARK
            OutlinedTextField(
                value = form.remark,
                onValueChange = { viewModel.setOrderRemark(it) },
                label = { Text("3. Optional Remark") },
                placeholder = { Text("Add order notes (optional)") },
                leadingIcon = { Icon(Icons.Filled.Notes, contentDescription = null) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_remark_input")
            )

            if (!form.errorMessage.isNullOrBlank()) {
                Surface(
                    color = ext.errorBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = form.errorMessage!!,
                        color = ext.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!form.successMessage.isNullOrBlank()) {
                Surface(
                    color = ext.successBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.success)
                        Text(
                            text = form.successMessage!!,
                            color = ext.success,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Button(
                onClick = { viewModel.submitOrder() },
                enabled = !form.isSubmitting,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_order_button")
            ) {
                if (form.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Submitting Order...")
                } else {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Submit Order", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
