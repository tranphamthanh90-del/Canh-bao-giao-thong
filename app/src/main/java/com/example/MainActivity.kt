package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.VietDriveTab
import com.example.ui.components.FloatingAlertBanner
import com.example.ui.components.OverspeedBanner
import com.example.ui.components.PipHudView
import com.example.ui.screens.CameraAiScreen
import com.example.ui.screens.DataVaultScreen
import com.example.ui.screens.HudScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.CockpitSurfaceHigh
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EmeraldSafeDeep
import com.example.ui.theme.SignWhite
import com.example.ui.theme.SimIndigo
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VietDriveGuardTheme
import com.example.viewmodel.VietDriveUiState
import com.example.viewmodel.VietDriveViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: VietDriveViewModel by viewModels {
        VietDriveViewModel.Factory(applicationContext)
    }

    private var isInPipModeState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            isInPipModeState = isInPictureInPictureMode
        }

        addOnPictureInPictureModeChangedListener(Consumer { info ->
            isInPipModeState = info.isInPictureInPictureMode
        })

        setContent {
            VietDriveGuardTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                if (isInPipModeState) {
                    PipHudView(state = state)
                } else {
                    VietDriveAppShell(
                        state = state,
                        viewModel = viewModel,
                        onEnterPip = { enterFloatingPipMode() }
                    )
                }
            }
        }
    }

    private fun enterFloatingPipMode(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            return try {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 10))
                    .build()
                enterPictureInPictureMode(params)
                true
            } catch (_: Exception) {
                false
            }
        }
        return false
    }
}

@Composable
private fun VietDriveAppShell(
    state: VietDriveUiState,
    viewModel: VietDriveViewModel,
    onEnterPip: () -> Boolean
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Runtime Location Permission
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    // Runtime Camera Permission
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onCameraPermissionResult(granted)
        if (granted && !state.cameraOn) {
            viewModel.toggleCameraScanner()
        }
    }

    // Zero-permission SAF JSON Import & Export
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPointsFromUri(context, uri)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPointsToUri(context, uri)
        }
    }

    // Sync initial permissions & request GPS on first launch
    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCamera = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        viewModel.onCameraPermissionResult(hasCamera)
        if (hasFine || hasCoarse) {
            viewModel.onLocationPermissionResult(true)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Surface snackbar notices cleanly
    LaunchedEffect(state.bannerNotice) {
        val msg = state.bannerNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBannerNotice()
    }

    // Back press from secondary tabs returns cleanly to HUD
    BackHandler(enabled = state.activeTab != VietDriveTab.HUD) {
        viewModel.selectTab(VietDriveTab.HUD)
    }

    val handleEnterPip = {
        val ok = onEnterPip()
        if (!ok) {
            viewModel.selectTab(VietDriveTab.SETTINGS)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitObsidian)
            .then(
                if (state.isOverspeed) {
                    Modifier.border(4.dp, CrimsonAlert)
                } else {
                    Modifier
                }
            )
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VietDriveTopBar(
                        state = state,
                        onEnterPip = handleEnterPip
                    )
                    OverspeedBanner(
                        visible = state.isOverspeed && state.visiblePopupAlert == null,
                        excessKmh = (state.currentSpeedKmh - state.speedLimitKmh).coerceAtLeast(1)
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    VietDriveBottomNavBar(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    VietDriveNavRail(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.activeTab) {
                        VietDriveTab.HUD -> HudScreen(
                            state = state,
                            onRequestLocationPermission = {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            onSelectVehicle = viewModel::setVehicle,
                            onToggleUrban = viewModel::toggleUrban,
                            onToggleDualRoad = viewModel::toggleDualRoad,
                            onToggleVoice = viewModel::toggleVoice,
                            onPinLocation = { kind, title, voice, value ->
                                viewModel.pinCurrentLocation(kind, title, voice, value)
                            },
                            onToggleSimMode = viewModel::toggleSimMode,
                            onSimSpeedChange = viewModel::setSimSpeed,
                            onSimAlert = { kind, dist -> viewModel.triggerSimAlert(kind, dist) },
                            onSimToggleLimit = viewModel::toggleSimLimitOverride
                        )

                        VietDriveTab.CAMERA -> CameraAiScreen(
                            state = state,
                            onRequestCameraPermission = {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            onToggleCamera = viewModel::toggleCameraScanner,
                            onFrameCaptured = viewModel::onCameraFrameCaptured,
                            onRunSampleScan = viewModel::runManualSampleScan
                        )

                        VietDriveTab.DATA -> DataVaultScreen(
                            state = state,
                            onImportJson = {
                                importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onExportJson = {
                                exportJsonLauncher.launch("vietdrive-points.json")
                            },
                            onAddManualPoint = viewModel::addManualPoint,
                            onDeletePoint = viewModel::deleteCustomPoint
                        )

                        VietDriveTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onToleranceChange = viewModel::setTolerance,
                            onToggleVoice = viewModel::toggleVoice,
                            onToggleBeep = viewModel::toggleBeep,
                            onToggleWarnNearLimit = viewModel::toggleWarnNearLimit,
                            onVoiceRateChange = viewModel::setVoiceRate,
                            onVoiceVolumeChange = viewModel::setVoiceVolume,
                            onSelectVoice = viewModel::selectVoice,
                            onTestVoice = viewModel::testVoiceAlert,
                            onEnterPipMode = handleEnterPip
                        )
                    }
                }
            }
        }

        // High-priority Floating Alert Popup overlaid cleanly below status bar
        FloatingAlertBanner(
            alert = state.visiblePopupAlert,
            onDismiss = viewModel::dismissActivePopup,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )
    }
}

@Composable
private fun VietDriveTopBar(
    state: VietDriveUiState,
    onEnterPip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CockpitSurface)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.top_bar_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldSafe,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("top_bar_title_text")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = if (state.simMode) SimIndigo.copy(alpha = 0.25f) else CockpitSurfaceHigh,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.simMode) SimIndigo else CockpitOutline
                        )
                    ) {
                        val badgeText = when {
                            state.simMode -> stringResource(R.string.sim_badge)
                            state.gpsReading != null -> "GPS ±${state.gpsReading.accuracyMeters}m"
                            else -> "GPS"
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.simMode) SignWhite else TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = if (state.simMode) {
                            stringResource(R.string.sim_road_label)
                        } else {
                            state.roadName
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onEnterPip,
                colors = ButtonDefaults.buttonColors(containerColor = TelemetryBlue),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pip_floating_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PictureInPictureAlt,
                    contentDescription = stringResource(R.string.cd_pip_mode),
                    tint = SignWhite,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "  PiP",
                    style = MaterialTheme.typography.labelLarge,
                    color = SignWhite
                )
            }
        }
        HorizontalDivider(color = CockpitOutline)
    }
}

@Composable
private fun VietDriveBottomNavBar(
    activeTab: VietDriveTab,
    onSelectTab: (VietDriveTab) -> Unit
) {
    NavigationBar(
        containerColor = CockpitSurface,
        windowInsets = WindowInsets.navigationBars
    ) {
        VietDriveTab.entries.forEach { tab ->
            val selected = activeTab == tab
            val icon = tabIcon(tab, selected)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = EmeraldSafe,
                    selectedTextColor = EmeraldSafe,
                    indicatorColor = EmeraldSafeDeep,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                ),
                modifier = Modifier.testTag("nav_tab_${tab.id}")
            )
        }
    }
}

@Composable
private fun VietDriveNavRail(
    activeTab: VietDriveTab,
    onSelectTab: (VietDriveTab) -> Unit
) {
    NavigationRail(
        containerColor = CockpitSurface
    ) {
        VietDriveTab.entries.forEach { tab ->
            val selected = activeTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = EmeraldSafe,
                    selectedTextColor = EmeraldSafe,
                    indicatorColor = EmeraldSafeDeep,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                ),
                modifier = Modifier.testTag("nav_rail_${tab.id}")
            )
        }
    }
}

private fun tabIcon(tab: VietDriveTab, selected: Boolean) = when (tab) {
    VietDriveTab.HUD -> if (selected) Icons.Filled.Speed else Icons.Outlined.Speed
    VietDriveTab.CAMERA -> if (selected) Icons.Filled.CameraAlt else Icons.Outlined.CameraAlt
    VietDriveTab.DATA -> if (selected) Icons.Filled.Storage else Icons.Outlined.Storage
    VietDriveTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
