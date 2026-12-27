package com.example.ui.screens

import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberCautionDeep
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.SignWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.VietDriveUiState
import java.util.concurrent.Executors

private const val TAG = "CameraAiScreen"

@Composable
fun CameraAiScreen(
    state: VietDriveUiState,
    onRequestCameraPermission: () -> Unit,
    onToggleCamera: () -> Unit,
    onFrameCaptured: (Bitmap) -> Unit,
    onRunSampleScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.camera_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = {
                        if (!state.cameraPermissionGranted && !state.cameraOn) {
                            onRequestCameraPermission()
                        } else {
                            onToggleCamera()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.cameraOn) CrimsonAlert else EmeraldSafe,
                        contentColor = if (state.cameraOn) SignWhite else CockpitObsidian
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_camera_ai_button")
                ) {
                    Icon(
                        imageVector = if (state.cameraOn) Icons.Default.VideocamOff else Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "  " + if (state.cameraOn) {
                            stringResource(R.string.camera_stop)
                        } else {
                            stringResource(R.string.camera_start)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Transparent Firebase AI Logic notice when Firebase setup was declined
            if (!state.isLiveAiConnected) {
                Surface(
                    color = AmberCautionDeep,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AmberCaution),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("camera_firebase_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = AmberCaution,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.camera_firebase_notice_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberOnContainer
                            )
                            Text(
                                text = stringResource(R.string.camera_firebase_notice_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // CameraX Viewfinder Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(CockpitSurface)
                    .testTag("camera_preview_container"),
                contentAlignment = Alignment.Center
            ) {
                if (state.cameraOn && state.cameraPermissionGranted) {
                    CameraXPreviewWithAnalysis(
                        onFrameCaptured = onFrameCaptured,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.camera_idle_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (!state.cameraPermissionGranted) {
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = onRequestCameraPermission,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("grant_camera_permission_button")
                            ) {
                                Text(stringResource(R.string.grant_camera_permission))
                            }
                        }
                    }
                }

                // Live AI status overlay strip
                Surface(
                    color = CockpitObsidian.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    Text(
                        text = state.aiStatus,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldOnContainer,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("camera_ai_status_text")
                    )
                }
            }

            // Interactive Sample Scan button so user can verify QCVN 41 sign trigger even indoors
            OutlinedButton(
                onClick = onRunSampleScan,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldSafe.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("run_sample_sign_scan_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = EmeraldSafe,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "  " + stringResource(R.string.camera_sample_scan),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CameraXPreviewWithAnalysis(
    onFrameCaptured: (Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                try {
                                    val bitmap = imageProxy.toBitmap()
                                    onFrameCaptured(bitmap)
                                } catch (e: Exception) {
                                    Log.w(TAG, "Frame conversion error", e)
                                } finally {
                                    imageProxy.close()
                                }
                            }
                        }

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "CameraX bind failed", e)
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        }
    )
}
