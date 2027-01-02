package com.example.model

enum class VehicleType(val id: String, val fullLabel: String, val shortLabel: String) {
    MOTORBIKE("motorbike", "Xe máy (>50cc)", "Xe máy"),
    CAR("car", "Ô tô con", "Ô tô"),
    MOPED("moped", "Xe gắn máy (<50cc)", "Xe <50"),
    TRUCK("truck", "Xe tải / Khách lớn", "Xe tải");

    companion object {
        fun fromId(id: String?): VehicleType =
            entries.firstOrNull { it.id == id } ?: MOTORBIKE
    }
}

enum class VietDriveTab(val id: String, val label: String) {
    HUD("hud", "HUD Lái Xe"),
    CAMERA("camera", "Camera AI"),
    DATA("data", "Kho Dữ Liệu"),
    SETTINGS("settings", "Cài Đặt")
}

enum class AppThemeMode(val id: String, val label: String, val description: String) {
    DEFAULT("default", "Mặc định", "Đêm tối tương phản cao"),
    TERRACOTTA("terracotta", "Cam đất", "Ấm áp, dịu mắt lái xe"),
    GLASS("glass", "Glass", "Kính mờ trong suốt hiện đại");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

enum class AlertKind(
    val id: String,
    val shortLabel: String,
    val defaultTitle: String,
    val defaultVoiceText: String
) {
    SPEED_CAMERA(
        id = "speed_camera",
        shortLabel = "Camera",
        defaultTitle = "CAMERA PHẠT NGUỘI",
        defaultVoiceText = "Phía trước có camera phạt nguội"
    ),
    TRAFFIC_LIGHT(
        id = "traffic_light",
        shortLabel = "Đèn xanh đỏ",
        defaultTitle = "ĐÈN TÍN HIỆU GIAO THÔNG",
        defaultVoiceText = "Phía trước có đèn xanh đèn đỏ, chú ý quan sát"
    ),
    NO_OVERTAKING(
        id = "no_overtaking",
        shortLabel = "Cấm vượt",
        defaultTitle = "CẤM VƯỢT",
        defaultVoiceText = "Đoạn đường phía trước cấm vượt"
    ),
    NO_STOPPING(
        id = "no_stopping",
        shortLabel = "Cấm dừng",
        defaultTitle = "CẤM DỪNG & ĐỖ XE",
        defaultVoiceText = "Khu vực phía trước cấm dừng và đỗ xe"
    ),
    NO_PARKING(
        id = "no_parking",
        shortLabel = "Cấm đỗ",
        defaultTitle = "CẤM ĐỖ XE",
        defaultVoiceText = "Khu vực phía trước cấm đỗ xe"
    ),
    NO_LEFT_TURN(
        id = "no_left_turn",
        shortLabel = "Cấm rẽ trái",
        defaultTitle = "CẤM RẼ TRÁI",
        defaultVoiceText = "Phía trước cấm rẽ trái"
    ),
    NO_RIGHT_TURN(
        id = "no_right_turn",
        shortLabel = "Cấm rẽ phải",
        defaultTitle = "CẤM RẼ PHẢI",
        defaultVoiceText = "Phía trước cấm rẽ phải"
    ),
    NO_U_TURN(
        id = "no_u_turn",
        shortLabel = "Cấm quay đầu",
        defaultTitle = "CẤM QUAY ĐẦU",
        defaultVoiceText = "Phía trước cấm quay đầu"
    ),
    NO_ENTRY(
        id = "no_entry",
        shortLabel = "Cấm ngược chiều",
        defaultTitle = "CẤM ĐI NGƯỢC CHIỀU",
        defaultVoiceText = "Phía trước đường cấm đi ngược chiều"
    ),
    SPEED_LIMIT(
        id = "speed_limit",
        shortLabel = "Giới hạn tốc độ",
        defaultTitle = "GIỚI HẠN TỐC ĐỘ",
        defaultVoiceText = "Chú ý biển báo giới hạn tốc độ"
    ),
    RESIDENTIAL_START(
        id = "residential_start",
        shortLabel = "Vào khu dân cư",
        defaultTitle = "BẮT ĐẦU KHU ĐÔNG DÂN CƯ",
        defaultVoiceText = "Bắt đầu khu đông dân cư, chú ý giảm tốc độ"
    ),
    RESIDENTIAL_END(
        id = "residential_end",
        shortLabel = "Hết khu dân cư",
        defaultTitle = "HẾT KHU ĐÔNG DÂN CƯ",
        defaultVoiceText = "Hết khu đông dân cư"
    ),
    CUSTOM(
        id = "custom",
        shortLabel = "Khác",
        defaultTitle = "ĐIỂM CẢNH BÁO",
        defaultVoiceText = "Chú ý phía trước"
    );

    companion object {
        fun fromId(id: String?): AlertKind =
            entries.firstOrNull { it.id == id } ?: CUSTOM
    }
}

enum class PointSource(val id: String) {
    OSM("osm"),
    CUSTOM("custom"),
    AI("ai"),
    SIM("sim");

    companion object {
        fun fromId(id: String?): PointSource =
            entries.firstOrNull { it.id == id } ?: CUSTOM
    }
}

data class RoadPoint(
    val id: String,
    val kind: AlertKind,
    val title: String,
    val voiceText: String,
    val lat: Double,
    val lng: Double,
    val value: Int? = null,
    val source: PointSource = PointSource.CUSTOM
)

data class ActiveAlert(
    val point: RoadPoint,
    val distanceMeters: Int,
    val detectedAtMs: Long? = null
)

data class GpsReading(
    val lat: Double,
    val lng: Double,
    val speedKmh: Int,
    val headingDegrees: Float?,
    val accuracyMeters: Int,
    val altitudeMeters: Double? = null
)

data class WeatherInfo(
    val temperatureC: Int,
    val weatherCode: Int,
    val conditionLabel: String,
    val humidityPercent: Int? = null,
    val elevationMeters: Int? = null
)

data class OsmRoadSpeedData(
    val generalSpeedKmh: Int? = null,
    val carSpeedKmh: Int? = null,
    val motorbikeSpeedKmh: Int? = null,
    val truckSpeedKmh: Int? = null,
    val mopedSpeedKmh: Int? = null,
    val rightLaneSpeedKmh: Int? = null,
    val innerLaneSpeedKmh: Int? = null,
    val highwayClass: String? = null,
    val isExpressway: Boolean = false,
    val osmUrbanHint: Boolean? = null
) {
    val hasAnySpeedData: Boolean
        get() = generalSpeedKmh != null ||
            carSpeedKmh != null ||
            motorbikeSpeedKmh != null ||
            truckSpeedKmh != null ||
            mopedSpeedKmh != null ||
            rightLaneSpeedKmh != null ||
            innerLaneSpeedKmh != null
}

data class OverpassResult(
    val roadName: String?,
    val speedData: OsmRoadSpeedData?,
    val isDualCarriageway: Boolean?,
    val points: List<RoadPoint>
)

data class DetectedSignResult(
    val detected: Boolean,
    val signType: String,
    val speedValue: Int? = null,
    val vietnameseLabel: String = "",
    val isPlaceholderSample: Boolean = false
)
