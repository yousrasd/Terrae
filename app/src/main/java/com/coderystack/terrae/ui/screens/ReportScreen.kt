package com.coderystack.terrae.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import coil.compose.AsyncImage
import com.coderystack.terrae.R
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.ui.theme.SeverityHigh
import com.coderystack.terrae.ui.theme.SeverityLow
import com.coderystack.terrae.ui.theme.SeverityMedium
import com.coderystack.terrae.ui.theme.TerraPrimary
import com.coderystack.terrae.ui.viewmodel.ScanUiState
import com.coderystack.terrae.ui.viewmodel.TerraViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ReportScreen(
    viewModel: TerraViewModel = hiltViewModel(),
    fromGallery: Boolean = false,
    onReportSubmitted: () -> Unit,
    onCancel: () -> Unit
) {
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val deviceLocation by viewModel.deviceLocation.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val photoFile = remember {
        File(context.getExternalFilesDir("Pictures"), "report_${System.currentTimeMillis()}.jpg")
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            photoBitmap = loadBitmap(context, photoUri!!)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri
            photoBitmap = loadBitmap(context, uri)
        }
    }

    fun launchCamera() {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        photoUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        }
    }

    // Launch camera or gallery immediately on first composition
    LaunchedEffect(Unit) {
        viewModel.resetScan()
        if (fromGallery) {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            if (context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    // No auto-navigate — user sees results and taps Confirm

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFFF0F7F4)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Photo preview — fixed height
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                if (photoBitmap != null) {
                    Image(
                        bitmap = photoBitmap!!.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_report_photo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = stringResource(R.string.cd_report_photo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFE8F5E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = TerraPrimary,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }
                // Gradient fade to background at bottom
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xFFF0F7F4))
                            )
                        )
                )
            }

            // Analysis card + location + actions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (val state = scanState) {
                    is ScanUiState.Scanning -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = TerraPrimary)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.report_scanning),
                                    color = Color(0xFF495057),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    is ScanUiState.Success -> {
                        val report = state.report
                        // AI analysis card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, RoundedCornerShape(16.dp))
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.report_ai_analysis),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1B4332)
                                )
                                SeverityPill(report.severity)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = report.description,
                                fontSize = 13.sp,
                                color = Color(0xFF495057)
                            )
                        }

                        // Location row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFF52B788),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (deviceLocation != null)
                                    stringResource(R.string.report_location_lat_lng,
                                        deviceLocation!!.latitude, deviceLocation!!.longitude)
                                else stringResource(R.string.report_location_unknown),
                                fontSize = 13.sp,
                                color = Color(0xFF1B4332)
                            )
                        }

                        // Confirm — navigate back (report already submitted)
                        Button(
                            onClick = { viewModel.resetScan(); onReportSubmitted() },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TerraPrimary)
                        ) {
                            Text(
                                text = stringResource(R.string.report_confirm),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.resetScan()
                                photoBitmap = null
                                launchCamera()
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TerraPrimary)
                        ) {
                            Text(
                                text = stringResource(R.string.report_retake),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    is ScanUiState.Idle -> {
                        // Waiting for photo — show scan prompt
                        if (photoBitmap != null) {
                            Button(
                                onClick = {
                                    val bmp = photoBitmap!!
                                    val loc = deviceLocation
                                    if (loc != null) {
                                        scope.launch {
                                            viewModel.submitReport(bmp, loc.latitude, loc.longitude)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 16.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TerraPrimary)
                            ) {
                                Text(stringResource(R.string.report_scan_analyze))
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.resetScan(); onCancel() },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TerraPrimary)
                        ) {
                            Text(stringResource(R.string.report_cancel))
                        }
                    }

                    is ScanUiState.Error -> {
                        Text(
                            text = stringResource(state.messageRes),
                            color = SeverityHigh,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.report_cancel))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeverityPill(severity: Severity) {
    val (bg, label) = when (severity) {
        Severity.LOW -> SeverityLow to "LOW"
        Severity.MEDIUM -> SeverityMedium to "MEDIUM"
        Severity.HIGH -> SeverityHigh to "HIGH"
    }
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun loadBitmap(context: Context, uri: Uri): Bitmap? = try {
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
} catch (e: Exception) { null }
