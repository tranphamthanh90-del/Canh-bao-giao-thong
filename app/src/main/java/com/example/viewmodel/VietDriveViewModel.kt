package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.PlaceholderTrafficSignAiRepository
import com.example.ai.TrafficSignAiRepository
import com.example.audio.VoiceAlertManager
import com.example.audio.VoiceEngineStatus
import com.example.data.LocationTracker
import com.example.data.OverpassRepository
import com.example.data.RoadPointRepository
import com.example.data.UserPreferencesRepository
import com.example.data.UserSettings
import com.example.data.VietDriveDatabase
import com.example.data.WeatherRepository
import com.example.model.ActiveAlert
import com.example.model.AlertKind
import com.example.model.AppThemeMode
import com.example.model.GpsReading
import com.example.model.OsmRoadSpeedData
import com.example.model.PointSource
import com.example.model.RoadPoint
import com.example.model.TrafficLawEngine
import com.example.model.VehicleType
import com.example.model.VietDriveTab
import com.example.model.WeatherInfo
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VietDriveUiState(
    val activeTab: VietDriveTab = VietDriveTab.HUD,
    val settings: UserSettings = UserSettings(),
    val locationPermissionGranted: Boolean = false,
    val cameraPermissionGranted: Boolean = false,
    val gpsStatus: String = "Đang chờ cấp quyền & tín hiệu GPS...",
    val gpsReading: GpsReading? = null,
    val weatherInfo: WeatherInfo? = null,
    val roadName: String = "Chưa xác định tuyến đường",
    val osmSpeedData: OsmRoadSpeedData? = null,
    val osmPoints: List<RoadPoint> = emptyList(),
    val customPoints: List<RoadPoint> = emptyList(),
    // Simulation mode
    val simMode: Boolean = false,
    val simSpeedKmh: Int = 0,
    val simLimitOverride: Int? = null,
    val simAlert: ActiveAlert? = null,
    // Camera AI
    val cameraOn: Boolean = false,
    val isLiveAiConnected: Boolean = false,
    val aiStatus: String = "Chưa bật camera quét biển",
    val aiOverrideLimit: Int? = null,
    val aiOverrideExpiresAtMs: Long = 0L,
    val aiAlert: ActiveAlert? = null,
    val isAnalyzingFrame: Boolean = false,
    // Alert dismissal & Toast/Snackbar notice
    val dismissedAlertId: String? = null,
    val bannerNotice: String? = null,
    val voiceEngineStatus: VoiceEngineStatus = VoiceEngineStatus(),
    val nowTickMs: Long = System.currentTimeMillis()
) {
    val validAiLimit: Int?
        get() = if (aiOverrideLimit != null && aiOverrideExpiresAtMs > nowTickMs) aiOverrideLimit else null

    val currentSpeedKmh: Int
        get() = if (simMode) simSpeedKmh else (gpsReading?.speedKmh ?: 0)

    val displayAltitudeMeters: Int?
        get() = gpsReading?.altitudeMeters?.roundToInt() ?: weatherInfo?.elevationMeters

    val speedLimitKmh: Int
        get() = TrafficLawEngine.computeEffectiveLimit(
            vehicle = settings.vehicle,
            isUrban = settings.isUrban,
            isDualCarriageway = settings.isDualRoad,
            osmSpeedData = osmSpeedData,
            aiOverrideSpeed = validAiLimit,
            simMode = simMode,
            simLimitOverride = simLimitOverride
        )

    val limitSourceLabel: String
        get() = when {
            simMode && simLimitOverride != null -> "Nguồn: Mô phỏng"
            validAiLimit != null -> if (isLiveAiConnected) "Nguồn: Camera AI" else "Nguồn: Mẫu AI"
            osmSpeedData?.hasAnySpeedData == true -> when {
                osmSpeedData.isExpressway -> "OSM • Cao tốc"
                settings.vehicle == VehicleType.MOTORBIKE && osmSpeedData.motorbikeSpeedKmh != null -> "OSM • Xe máy"
                settings.vehicle == VehicleType.CAR && osmSpeedData.carSpeedKmh != null -> "OSM • Ô tô"
                else -> "OSM • ${settings.vehicle.shortLabel}"
            }
            else -> "Luật TT38/2024"
        }

    val isOverspeed: Boolean
        get() = currentSpeedKmh > speedLimitKmh + settings.toleranceKmh

    val isNearLimit: Boolean
        get() = !isOverspeed && currentSpeedKmh >= speedLimitKmh - 5 && currentSpeedKmh > 0

    val activeAlert: ActiveAlert?
        get() {
            if (simMode && simAlert != null) return simAlert
            val currentAiAlert = aiAlert
            if (currentAiAlert != null && currentAiAlert.detectedAtMs != null &&
                nowTickMs - currentAiAlert.detectedAtMs < 12_000L
            ) {
                return currentAiAlert
            }
            return TrafficLawEngine.findNearestAlertAhead(
                gps = gpsReading,
                customPoints = customPoints,
                osmPoints = osmPoints
            )
        }

    val visiblePopupAlert: ActiveAlert?
        get() = activeAlert?.takeIf { it.point.id != dismissedAlertId }
}

class VietDriveViewModel(
    private val pointRepository: RoadPointRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val overpassRepository: OverpassRepository,
    private val weatherRepository: WeatherRepository,
    private val locationTracker: LocationTracker,
    private val aiRepository: TrafficSignAiRepository,
    private val voiceManager: VoiceAlertManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        VietDriveUiState(isLiveAiConnected = aiRepository.isLiveAiConnected)
    )
    val uiState: StateFlow<VietDriveUiState> = _uiState.asStateFlow()

    private var locationJob: Job? = null
    private var prevSpeedLimit: Int? = null
    private var lastOverspeedVoiceMs: Long = 0L
    private var lastNearLimitVoiceMs: Long = 0L
    private var lastAlertVoiceKey: String = ""
    private var lastAlertVoiceMs: Long = 0L
    private var lastAiScanMs: Long = 0L

    init {
        viewModelScope.launch {
            pointRepository.ensureSeeded()
        }
        viewModelScope.launch {
            pointRepository.customPoints.collect { points ->
                _uiState.update { it.copy(customPoints = points) }
                evaluateAudioTriggers()
            }
        }
        viewModelScope.launch {
            prefsRepository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                voiceManager.applyPreferredVoice(settings.selectedVoiceName)
                evaluateAudioTriggers()
            }
        }
        viewModelScope.launch {
            voiceManager.status.collect { voiceStatus ->
                _uiState.update { it.copy(voiceEngineStatus = voiceStatus) }
                val savedVoice = _uiState.value.settings.selectedVoiceName
                if (voiceStatus.isReady && savedVoice.isNotBlank()) {
                    voiceManager.applyPreferredVoice(savedVoice)
                }
            }
        }
        // Lightweight 1-second clock tick for expiring temporary AI overrides & alerts
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val now = System.currentTimeMillis()
                val state = _uiState.value
                val hasActiveTimer = state.aiOverrideLimit != null || state.aiAlert != null
                if (hasActiveTimer) {
                    _uiState.update { it.copy(nowTickMs = now) }
                }
            }
        }
    }

    fun selectTab(tab: VietDriveTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                locationPermissionGranted = granted,
                gpsStatus = if (granted) {
                    "Đang dò tín hiệu vệ tinh GPS..."
                } else {
                    "Chưa cấp quyền GPS (Hãy cho phép Vị trí)"
                }
            )
        }
        if (granted) {
            startLocationUpdates()
        } else {
            locationJob?.cancel()
            locationJob = null
        }
    }

    fun onCameraPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                cameraPermissionGranted = granted,
                aiStatus = if (granted) {
                    if (it.cameraOn) "Đang quét biển báo (mỗi 3 giây)..." else "Camera sẵn sàng"
                } else {
                    "Chưa cấp quyền Camera"
                },
                cameraOn = if (granted) it.cameraOn else false
            )
        }
    }

    private fun startLocationUpdates() {
        if (locationJob?.isActive == true) return
        locationJob = viewModelScope.launch {
            locationTracker.observeLocation()
                .catch {
                    _uiState.update { st ->
                        st.copy(gpsStatus = "Không đọc được tín hiệu GPS, đang thử lại...")
                    }
                }
                .collect { reading ->
                    _uiState.update {
                        it.copy(
                            gpsReading = reading,
                            gpsStatus = "GPS hoạt động tốt (±${reading.accuracyMeters}m)"
                        )
                    }
                    evaluateAudioTriggers()
                    fetchOverpassForLocation(
                        lat = reading.lat,
                        lng = reading.lng,
                        headingDegrees = reading.headingDegrees
                    )
                    fetchWeatherForLocation(
                        lat = reading.lat,
                        lng = reading.lng
                    )
                }
        }
    }

    private fun fetchWeatherForLocation(lat: Double, lng: Double) {
        viewModelScope.launch {
            val info = weatherRepository.fetchWeatherIfNeeded(lat, lng) ?: return@launch
            _uiState.update { it.copy(weatherInfo = info) }
        }
    }

    private fun fetchOverpassForLocation(lat: Double, lng: Double, headingDegrees: Float?) {
        viewModelScope.launch {
            val result = overpassRepository.fetchRoadContextIfNeeded(lat, lng, headingDegrees) ?: return@launch
            _uiState.update { current ->
                current.copy(
                    roadName = result.roadName ?: current.roadName,
                    osmSpeedData = result.speedData,
                    osmPoints = result.points
                )
            }
            if (result.isDualCarriageway != null) {
                prefsRepository.setDualRoad(result.isDualCarriageway)
            }
            val osmUrbanHint = result.speedData?.osmUrbanHint
            if (osmUrbanHint != null) {
                prefsRepository.setUrban(osmUrbanHint)
            }
            evaluateAudioTriggers()
        }
    }

    // ---- Settings & Quick Toggles ----
    fun setVehicle(vehicle: VehicleType) {
        viewModelScope.launch {
            prefsRepository.setVehicle(vehicle)
            speak("Chế độ ${vehicle.fullLabel}")
        }
    }

    fun toggleUrban() {
        val next = !_uiState.value.settings.isUrban
        viewModelScope.launch {
            prefsRepository.setUrban(next)
            speak(if (next) "Trong khu đông dân cư" else "Ngoài khu đông dân cư")
        }
    }

    fun toggleDualRoad() {
        val next = !_uiState.value.settings.isDualRoad
        viewModelScope.launch {
            prefsRepository.setDualRoad(next)
            speak(if (next) "Đường đôi nhiều làn xe" else "Đường hai chiều")
        }
    }

    fun toggleVoice() {
        val next = !_uiState.value.settings.voiceEnabled
        viewModelScope.launch {
            prefsRepository.setVoiceEnabled(next)
            if (next) {
                voiceManager.ensureInitialized()
                val s = _uiState.value.settings
                voiceManager.playAlertChime(s.beepEnabled)
                voiceManager.speakVietnamese(
                    text = "Đã bật giọng nói cảnh báo VietDrive Guard",
                    enabled = true,
                    rate = s.voiceRate,
                    volume = s.voiceVolume
                )
                if (voiceManager.isMediaVolumeMuted()) {
                    _uiState.update {
                        it.copy(bannerNotice = "Âm lượng Media đang ở 0% — Hãy tăng âm lượng để nghe giọng cảnh báo.")
                    }
                }
            }
        }
    }

    fun toggleBeep() {
        viewModelScope.launch {
            val next = !_uiState.value.settings.beepEnabled
            prefsRepository.setBeepEnabled(next)
            if (next) voiceManager.playAlertChime(true)
        }
    }

    fun toggleWarnNearLimit() {
        viewModelScope.launch {
            prefsRepository.setWarnNearLimitEnabled(!_uiState.value.settings.warnNearLimitEnabled)
        }
    }

    fun setVoiceRate(rate: Float) {
        viewModelScope.launch { prefsRepository.setVoiceRate(rate) }
    }

    fun setVoiceVolume(volume: Float) {
        viewModelScope.launch { prefsRepository.setVoiceVolume(volume) }
    }

    fun selectVoice(voiceName: String) {
        viewModelScope.launch {
            prefsRepository.setSelectedVoiceName(voiceName)
            voiceManager.applyPreferredVoice(voiceName)
            val s = _uiState.value.settings
            voiceManager.speakVietnamese(
                text = "Xin chào, đây là giọng nói cảnh báo giao thông tiếng Việt",
                enabled = true,
                rate = s.voiceRate,
                volume = s.voiceVolume
            )
        }
    }

    fun testVoiceAlert() {
        val state = _uiState.value
        val s = state.settings
        voiceManager.ensureInitialized()
        if (voiceManager.isMediaVolumeMuted()) {
            _uiState.update {
                it.copy(bannerNotice = "Âm lượng Media điện thoại đang tắt (0%). Hãy bấm nút tăng âm lượng!")
            }
        }
        voiceManager.playAlertChime(s.beepEnabled)
        val spoken = voiceManager.speakVietnamese(
            text = "VietDrive Guard sẵn sàng. Phía trước có đèn xanh đèn đỏ và camera phạt nguội, tốc độ giới hạn ${state.speedLimitKmh} ki lô mét trên giờ.",
            enabled = true,
            rate = s.voiceRate,
            volume = s.voiceVolume
        )
        if (!spoken && !state.voiceEngineStatus.isReady) {
            _uiState.update {
                it.copy(
                    bannerNotice = "Đang kết nối bộ đọc giọng nói... Nếu chưa nghe thấy, hãy bấm Cài giọng Tiếng Việt bên dưới."
                )
            }
        }
    }

    fun setTolerance(kmh: Int) {
        viewModelScope.launch { prefsRepository.setTolerance(kmh) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
            _uiState.update { it.copy(bannerNotice = "Đã chuyển chủ đề: ${mode.label}") }
        }
    }

    fun cycleThemeMode() {
        val all = AppThemeMode.entries
        val current = _uiState.value.settings.themeMode
        val next = all[(all.indexOf(current) + 1) % all.size]
        setThemeMode(next)
    }

    // ---- Simulation Mode ----
    fun toggleSimMode() {
        _uiState.update {
            it.copy(
                simMode = !it.simMode,
                simAlert = null,
                simLimitOverride = null,
                dismissedAlertId = null
            )
        }
        evaluateAudioTriggers()
    }

    fun setSimSpeed(speed: Int) {
        _uiState.update { it.copy(simSpeedKmh = speed.coerceIn(0, 120)) }
        evaluateAudioTriggers()
    }

    fun triggerSimAlert(kind: AlertKind, distanceMeters: Int = 150, speedValue: Int? = null) {
        val resolvedValue = if (kind == AlertKind.SPEED_LIMIT) (speedValue ?: 60) else speedValue
        val resolvedTitle = if (kind == AlertKind.SPEED_LIMIT && resolvedValue != null) {
            "GIỚI HẠN TỐC ĐỘ $resolvedValue KM/H"
        } else {
            kind.defaultTitle
        }
        val resolvedVoice = if (kind == AlertKind.SPEED_LIMIT && resolvedValue != null) {
            "Phía trước biển báo giới hạn tốc độ $resolvedValue ki lô mét trên giờ"
        } else {
            kind.defaultVoiceText
        }

        if (kind == AlertKind.RESIDENTIAL_START) {
            viewModelScope.launch { prefsRepository.setUrban(true) }
        } else if (kind == AlertKind.RESIDENTIAL_END) {
            viewModelScope.launch { prefsRepository.setUrban(false) }
        }

        val alert = ActiveAlert(
            point = RoadPoint(
                id = "sim_${kind.id}_${resolvedValue ?: 0}_${System.currentTimeMillis()}",
                kind = kind,
                title = resolvedTitle,
                voiceText = resolvedVoice,
                lat = 0.0,
                lng = 0.0,
                value = resolvedValue,
                source = PointSource.SIM
            ),
            distanceMeters = distanceMeters
        )
        _uiState.update {
            it.copy(
                simAlert = alert,
                simLimitOverride = if (kind == AlertKind.SPEED_LIMIT && resolvedValue != null) {
                    resolvedValue
                } else {
                    it.simLimitOverride
                },
                dismissedAlertId = null
            )
        }
        evaluateAudioTriggers()
    }

    fun toggleSimLimitOverride() {
        val standardLimits = listOf(40, 50, 60, 70, 80, 90)
        val current = _uiState.value.simLimitOverride
        val nextIndex = current?.let { (standardLimits.indexOf(it) + 1) % standardLimits.size } ?: 1
        val nextLimit = standardLimits[nextIndex]
        triggerSimAlert(
            kind = AlertKind.SPEED_LIMIT,
            distanceMeters = 120,
            speedValue = nextLimit
        )
    }

    // ---- Alerts & Pinning ----
    fun dismissActivePopup() {
        val currentId = _uiState.value.activeAlert?.point?.id ?: return
        _uiState.update { it.copy(dismissedAlertId = currentId) }
    }

    fun clearBannerNotice() {
        _uiState.update { it.copy(bannerNotice = null) }
    }

    fun pinCurrentLocation(kind: AlertKind, title: String, voiceText: String, value: Int? = null) {
        val gps = _uiState.value.gpsReading
        val lat = gps?.lat ?: 10.7769
        val lng = gps?.lng ?: 106.7009
        val newPoint = RoadPoint(
            id = "pin_${System.currentTimeMillis()}",
            kind = kind,
            title = title,
            voiceText = voiceText,
            lat = lat,
            lng = lng,
            value = value,
            source = PointSource.CUSTOM
        )
        viewModelScope.launch {
            pointRepository.addPoint(newPoint)
            _uiState.update { it.copy(bannerNotice = "Đã ghim: $title") }
            speak("Đã ghim $title")
        }
    }

    fun addManualPoint(
        kind: AlertKind,
        title: String,
        lat: Double,
        lng: Double,
        speedValue: Int?
    ) {
        val rawTitle = title.trim().uppercase()
        val cleanTitle = when {
            kind == AlertKind.SPEED_LIMIT && (rawTitle.isEmpty() || rawTitle == kind.defaultTitle) ->
                "GIỚI HẠN TỐC ĐỘ ${speedValue ?: 50} KM/H"
            rawTitle.isNotEmpty() -> rawTitle
            else -> kind.defaultTitle
        }
        val voiceText = when (kind) {
            AlertKind.SPEED_LIMIT -> "Phía trước giới hạn tốc độ ${speedValue ?: 50} ki lô mét trên giờ"
            AlertKind.CUSTOM -> "Chú ý phía trước, $cleanTitle"
            else -> kind.defaultVoiceText
        }
        viewModelScope.launch {
            pointRepository.addPoint(
                RoadPoint(
                    id = "manual_${System.currentTimeMillis()}",
                    kind = kind,
                    title = cleanTitle,
                    voiceText = voiceText,
                    lat = lat,
                    lng = lng,
                    value = speedValue,
                    source = PointSource.CUSTOM
                )
            )
            _uiState.update { it.copy(bannerNotice = "Đã thêm điểm: $cleanTitle") }
        }
    }

    fun deleteCustomPoint(id: String) {
        viewModelScope.launch {
            pointRepository.deletePoint(id)
            _uiState.update { it.copy(bannerNotice = "Đã xóa điểm cảnh báo") }
        }
    }

    // ---- JSON Import / Export via Storage Access Framework ----
    fun importPointsFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val rawText = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (rawText.isNullOrBlank()) {
                    _uiState.update { it.copy(bannerNotice = "Không đọc được nội dung file JSON.") }
                    return@launch
                }
                val count = pointRepository.importFromJson(rawText)
                _uiState.update {
                    it.copy(
                        bannerNotice = if (count > 0) {
                            "Đã nạp thành công $count điểm cảnh báo!"
                        } else {
                            "Không tìm thấy tọa độ hợp lệ trong file JSON."
                        }
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(bannerNotice = "File JSON không đúng định dạng mảng tọa độ.") }
            }
        }
    }

    fun exportPointsToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val json = pointRepository.exportToJson(_uiState.value.customPoints)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                        it.write(json)
                    }
                }
                _uiState.update { it.copy(bannerNotice = "Đã xuất ${_uiState.value.customPoints.size} điểm ra file JSON.") }
            } catch (_: Exception) {
                _uiState.update { it.copy(bannerNotice = "Không thể lưu file JSON.") }
            }
        }
    }

    // ---- Camera AI Sign Scanner ----
    fun toggleCameraScanner() {
        val next = !_uiState.value.cameraOn
        _uiState.update {
            it.copy(
                cameraOn = next,
                aiStatus = if (next) {
                    if (it.isLiveAiConnected) {
                        "Đang quét biển báo thực tế (mỗi 3 giây)..."
                    } else {
                        "Chế độ xem thử mẫu (Cần bật Firebase AI Logic để quét Gemini thật)"
                    }
                } else {
                    "Camera AI đang tắt"
                }
            )
        }
    }

    fun onCameraFrameCaptured(bitmap: Bitmap) {
        val state = _uiState.value
        if (!state.cameraOn || state.isAnalyzingFrame) return
        val now = System.currentTimeMillis()
        if (now - lastAiScanMs < 3_000L) return
        lastAiScanMs = now
        analyzeBitmapInternal(bitmap)
    }

    fun runManualSampleScan() {
        if (_uiState.value.isAnalyzingFrame) return
        val dummy = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        analyzeBitmapInternal(dummy)
    }

    private fun analyzeBitmapInternal(bitmap: Bitmap) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingFrame = true) }
            try {
                val result = aiRepository.analyzeFrame(bitmap)
                val now = System.currentTimeMillis()
                if (result.detected && result.signType != "none") {
                    val label = result.vietnameseLabel.ifBlank { result.signType }
                    val prefix = if (result.isPlaceholderSample) "[MẪU] " else "AI: "
                    _uiState.update {
                        it.copy(
                            aiStatus = "${prefix}Đọc thấy: $label",
                            nowTickMs = now
                        )
                    }
                    when (result.signType) {
                        "speed_limit" -> {
                            val speed = result.speedValue
                            if (speed != null && speed >= 20) {
                                _uiState.update {
                                    it.copy(
                                        aiOverrideLimit = speed,
                                        aiOverrideExpiresAtMs = now + 15_000L,
                                        nowTickMs = now
                                    )
                                }
                                evaluateAudioTriggers()
                            }
                        }

                        "residential_start" -> {
                            prefsRepository.setUrban(true)
                            val gps = _uiState.value.gpsReading
                            val alert = ActiveAlert(
                                point = RoadPoint(
                                    id = "ai_res_in_$now",
                                    kind = AlertKind.RESIDENTIAL_START,
                                    title = "${prefix}${AlertKind.RESIDENTIAL_START.defaultTitle}",
                                    voiceText = AlertKind.RESIDENTIAL_START.defaultVoiceText,
                                    lat = gps?.lat ?: 0.0,
                                    lng = gps?.lng ?: 0.0,
                                    source = PointSource.AI
                                ),
                                distanceMeters = 0,
                                detectedAtMs = now
                            )
                            _uiState.update {
                                it.copy(aiAlert = alert, dismissedAlertId = null, nowTickMs = now)
                            }
                            evaluateAudioTriggers()
                        }

                        "residential_end" -> {
                            prefsRepository.setUrban(false)
                            val gps = _uiState.value.gpsReading
                            val alert = ActiveAlert(
                                point = RoadPoint(
                                    id = "ai_res_out_$now",
                                    kind = AlertKind.RESIDENTIAL_END,
                                    title = "${prefix}${AlertKind.RESIDENTIAL_END.defaultTitle}",
                                    voiceText = AlertKind.RESIDENTIAL_END.defaultVoiceText,
                                    lat = gps?.lat ?: 0.0,
                                    lng = gps?.lng ?: 0.0,
                                    source = PointSource.AI
                                ),
                                distanceMeters = 0,
                                detectedAtMs = now
                            )
                            _uiState.update {
                                it.copy(aiAlert = alert, dismissedAlertId = null, nowTickMs = now)
                            }
                            evaluateAudioTriggers()
                        }

                        else -> {
                            val mappedKind = when (result.signType) {
                                "traffic_light" -> AlertKind.TRAFFIC_LIGHT
                                "no_left_turn" -> AlertKind.NO_LEFT_TURN
                                "no_right_turn" -> AlertKind.NO_RIGHT_TURN
                                "no_u_turn" -> AlertKind.NO_U_TURN
                                "no_entry" -> AlertKind.NO_ENTRY
                                "no_overtaking" -> AlertKind.NO_OVERTAKING
                                "no_stopping" -> AlertKind.NO_STOPPING
                                "no_parking" -> AlertKind.NO_PARKING
                                "camera_zone" -> AlertKind.SPEED_CAMERA
                                else -> AlertKind.CUSTOM
                            }
                            val gps = _uiState.value.gpsReading
                            val alert = ActiveAlert(
                                point = RoadPoint(
                                    id = "ai_$now",
                                    kind = mappedKind,
                                    title = "$prefix${label.uppercase()}",
                                    voiceText = "Phát hiện biển $label",
                                    lat = gps?.lat ?: 0.0,
                                    lng = gps?.lng ?: 0.0,
                                    source = PointSource.AI
                                ),
                                distanceMeters = 0,
                                detectedAtMs = now
                            )
                            _uiState.update {
                                it.copy(
                                    aiAlert = alert,
                                    dismissedAlertId = null,
                                    nowTickMs = now
                                )
                            }
                            evaluateAudioTriggers()
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            aiStatus = if (result.isPlaceholderSample) {
                                "Chế độ mẫu: Chưa phát hiện biển báo (Cần bật Firebase AI Logic để dùng Gemini)"
                            } else {
                                "Đang quét đường... (Chưa thấy biển báo)"
                            }
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(aiStatus = "Không thể phân tích khung hình, đang thử lại...") }
            } finally {
                _uiState.update { it.copy(isAnalyzingFrame = false) }
            }
        }
    }

    // ---- Audio & Voice Triggers with Cooldown ----
    private fun speak(text: String) {
        val s = _uiState.value.settings
        voiceManager.speakVietnamese(
            text = text,
            enabled = s.voiceEnabled,
            rate = s.voiceRate,
            volume = s.voiceVolume
        )
    }

    private fun evaluateAudioTriggers() {
        val state = _uiState.value
        val s = state.settings
        val limit = state.speedLimitKmh
        val now = System.currentTimeMillis()

        // 1. Speed limit changed announcement
        if (prevSpeedLimit != null && prevSpeedLimit != limit) {
            speak("Tốc độ giới hạn $limit ki lô mét trên giờ")
        }
        prevSpeedLimit = limit

        // 2. Overspeed alarm (6s cooldown)
        if (state.isOverspeed && now - lastOverspeedVoiceMs > 6_000L) {
            lastOverspeedVoiceMs = now
            voiceManager.playOverspeedBeep(s.beepEnabled)
            speak("Cảnh báo! Bạn đang chạy quá tốc độ giới hạn $limit")
        } else if (state.isNearLimit && s.warnNearLimitEnabled && now - lastNearLimitVoiceMs > 12_000L) {
            // 3. Early near-limit warning (12s cooldown)
            lastNearLimitVoiceMs = now
            speak("Chú ý, sắp đạt tốc độ giới hạn $limit")
        }

        // 4. Road / Camera / Traffic Light / Prohibition / AI alert (15s per-point cooldown)
        val alert = state.activeAlert
        if (alert != null) {
            if (lastAlertVoiceKey != alert.point.id || now - lastAlertVoiceMs > 15_000L) {
                lastAlertVoiceKey = alert.point.id
                lastAlertVoiceMs = now
                _uiState.update { it.copy(dismissedAlertId = null) }
                voiceManager.playAlertChime(s.beepEnabled)
                val distSuffix = if (alert.distanceMeters > 0) {
                    ", cách ${alert.distanceMeters} mét"
                } else {
                    ""
                }
                speak("${alert.point.voiceText}$distSuffix")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        locationJob?.cancel()
        voiceManager.release()
    }

    class Factory(private val appContext: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = VietDriveDatabase.getInstance(appContext)
            return VietDriveViewModel(
                pointRepository = RoadPointRepository(db.roadPointDao()),
                prefsRepository = UserPreferencesRepository(appContext),
                overpassRepository = OverpassRepository(),
                weatherRepository = WeatherRepository(),
                locationTracker = LocationTracker(appContext),
                aiRepository = PlaceholderTrafficSignAiRepository(),
                voiceManager = VoiceAlertManager(appContext)
            ) as T
        }
    }
}
