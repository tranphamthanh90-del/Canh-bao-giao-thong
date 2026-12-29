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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.VideocamOff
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
import com.example.ui.theme.SignWhite
import com.example.ui.theme.VietDriveTheme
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
    val c = VietDriveTheme.colors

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
                    color = c.textPrimary,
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
                        containerColor = if (state.cameraOn) c.danger else c.accent,
                        contentColor = if (state.cameraOn) SignWhite else c.onAccent
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_camera_ai_button")
                ) {
                    Icon(
                        imageVector = if (state.cameraOn) Icons.Rounded.VideocamOff else Icons.Rounded.CameraAlt,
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
                    color = c.cautionDeep,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, c.caution),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("camera_firebase_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c.caution.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = c.caution,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.camera_firebase_notice_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = c.cautionOnContainer
                            )
                            Text(
                                text = stringResource(R.string.camera_firebase_notice_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textPrimary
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
                    .clip(RoundedCornerShape(26.dp))
                    .background(c.surface)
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
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(c.surfaceHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = c.textSecondary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.camera_idle_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (!state.cameraPermissionGranted) {
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = onRequestCameraPermission,
                                shape = RoundedCornerShape(16.dp),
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
                    color = c.chromeBar.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, c.outline),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    Text(
                        text = state.aiStatus,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.accentOnContainer,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("camera_ai_status_text")
                    )
                }
            }

            // Interactive Sample Scan button so user can verify QCVN 41 sign trigger even indoors
            OutlinedButton(
                onClick = onRunSampleScan,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, c.accent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("run_sample_sign_scan_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "  " + stringResource(R.string.camera_sample_scan),
                    color = c.textPrimary,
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
