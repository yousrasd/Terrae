package com.coderystack.terrae.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.coderystack.terrae.R
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.Status
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.ui.theme.SeverityHigh
import com.coderystack.terrae.ui.theme.SeverityLow
import com.coderystack.terrae.ui.theme.SeverityMedium
import com.coderystack.terrae.ui.theme.TerraPrimary
import com.coderystack.terrae.ui.viewmodel.CleanFlowState
import com.coderystack.terrae.ui.viewmodel.TerraViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    reportId: String,
    viewModel: TerraViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val feedState by viewModel.feedState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val cleanFlowState by viewModel.cleanFlowState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val cleanPrepSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val report = feedState.find { it.id == reportId }

    // Camera setup for clean photo
    val cleanPhotoFile = remember {
        File(context.getExternalFilesDir("Pictures"), "clean_${System.currentTimeMillis()}.jpg")
    }
    var cleanPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cleanPhotoUri != null && report != null) {
            val bitmap = loadCleanBitmap(context, cleanPhotoUri!!)
            if (bitmap != null) viewModel.verifyAndConfirmClean(bitmap, report)
            else viewModel.resetCleanFlow()
        } else {
            viewModel.resetCleanFlow()
        }
    }

    fun launchCleanCamera() {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cleanPhotoFile
        )
        cleanPhotoUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCleanCamera()
        } else {
            viewModel.resetCleanFlow()
        }
    }

    // Launch camera when state is PhotoRequired
    LaunchedEffect(cleanFlowState) {
        if (cleanFlowState is CleanFlowState.PhotoRequired) {
            if (context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCleanCamera()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    // Snackbar for clean success
    val cleanSuccessTemplate = stringResource(R.string.clean_success)
    val completedPoints = (cleanFlowState as? CleanFlowState.Completed)?.pointsEarned
    LaunchedEffect(cleanFlowState) {
        if (cleanFlowState is CleanFlowState.Completed && completedPoints != null) {
            snackbarHostState.showSnackbar(cleanSuccessTemplate.format(completedPoints))
            viewModel.resetCleanFlow()
        }
    }

    // Snackbar for clean error
    val cleanErrorResId = (cleanFlowState as? CleanFlowState.Error)?.messageRes
    val cleanErrorString = cleanErrorResId?.let { stringResource(it) }
    LaunchedEffect(cleanFlowState) {
        if (cleanFlowState is CleanFlowState.Error && cleanErrorString != null) {
            snackbarHostState.showSnackbar(cleanErrorString)
            viewModel.resetCleanFlow()
        }
    }

    val errorText = errorMessage?.let { stringResource(it) }
    LaunchedEffect(errorMessage) {
        if (errorMessage != null && errorText != null) {
            snackbarHostState.showSnackbar(errorText)
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFFF0F7F4)
    ) { innerPadding ->
        if (report == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = TerraPrimary)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // Hero image with back button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(288.dp)
            ) {
                AsyncImage(
                    model = report.imageUrl,
                    contentDescription = stringResource(R.string.cd_report_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xFFF0F7F4)),
                                startY = 400f
                            )
                        )
                )
                // Back button
                Box(
                    modifier = Modifier
                        .padding(16.dp)
                        .size(40.dp)
                        .background(Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color(0xFF1B4332)
                        )
                    }
                }
            }

            // Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Mini map showing report location
                val reportLatLng = LatLng(report.lat, report.lng)
                val cameraPositionState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(reportLatLng, 15f)
                }
                LaunchedEffect(reportLatLng) {
                    cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(reportLatLng, 15f))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = false,
                            scrollGesturesEnabled = false,
                            zoomGesturesEnabled = false,
                            tiltGesturesEnabled = false,
                            rotationGesturesEnabled = false,
                            myLocationButtonEnabled = false
                        ),
                        properties = MapProperties()
                    ) {
                        Marker(
                            state = MarkerState(position = reportLatLng),
                            icon = BitmapDescriptorFactory.defaultMarker(
                                when (report.severity) {
                                    Severity.LOW -> BitmapDescriptorFactory.HUE_GREEN
                                    Severity.MEDIUM -> 30f  // orange
                                    Severity.HIGH -> BitmapDescriptorFactory.HUE_RED
                                }
                            )
                        )
                    }
                }

                // Severity + status badges row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .background(report.severity.toDetailColor(), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(report.severity.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (report.status == Status.CLEANED) {
                        Box(
                            modifier = Modifier
                                .background(SeverityLow, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(stringResource(R.string.status_cleaned), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .background(TerraPrimary, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(stringResource(R.string.status_open), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Points reward pill
                Box(
                    modifier = Modifier
                        .background(TerraPrimary, RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.detail_points_reward, report.points),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Reporter row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(TerraPrimary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.detail_anonymous_reporter),
                        fontSize = 14.sp,
                        color = Color(0xFF1B4332)
                    )
                }

                // Clean CTA — only if OPEN
                if (report.status == Status.OPEN) {
                    when (val state = cleanFlowState) {
                        is CleanFlowState.Idle -> {
                            Button(
                                onClick = { viewModel.requestClean(report) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TerraPrimary)
                            ) {
                                Text(
                                    text = stringResource(R.string.detail_ill_clean_this),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        is CleanFlowState.Preparing -> Unit
                        is CleanFlowState.PhotoRequired -> {
                            // Camera is launching — nothing to show
                        }
                        is CleanFlowState.Verifying -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = TerraPrimary,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.clean_verifying),
                                    color = Color(0xFF1B4332)
                                )
                            }
                        }
                        is CleanFlowState.Rejected -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.clean_rejected_title),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF1B4332)
                                    )
                                    Text(
                                        text = stringResource(R.string.clean_rejected_body, state.reason),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF1B4332)
                                    )
                                    OutlinedButton(
                                        onClick = { viewModel.resetCleanFlow() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(stringResource(R.string.btn_retry_clean))
                                    }
                                }
                            }
                        }
                        is CleanFlowState.Error, is CleanFlowState.Completed -> {
                            // Handled via LaunchedEffect snackbar
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }

        if (report.status == Status.OPEN && cleanFlowState is CleanFlowState.Preparing) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.resetCleanFlow() },
                sheetState = cleanPrepSheetState
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.clean_prep_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1B4332)
                    )
                    Text(
                        text = stringResource(R.string.clean_prep_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF1B4332)
                    )
                    Button(
                        onClick = { viewModel.confirmReadyToCapture() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TerraPrimary)
                    ) {
                        Text(
                            text = stringResource(R.string.clean_prep_confirm_cta),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.resetCleanFlow() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.clean_prep_dismiss_cta))
                    }
                }
            }
        }
    }
}

private fun Severity.toDetailColor(): Color = when (this) {
    Severity.LOW -> SeverityLow
    Severity.MEDIUM -> SeverityMedium
    Severity.HIGH -> SeverityHigh
}

private fun loadCleanBitmap(context: Context, uri: Uri): Bitmap? = try {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream)
    }
} catch (e: Exception) {
    null
}
