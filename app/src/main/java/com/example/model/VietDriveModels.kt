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

enum class AlertKind(val id: String) {
    SPEED_CAMERA("speed_camera"),
    NO_LEFT_TURN("no_left_turn"),
    NO_RIGHT_TURN("no_right_turn"),
    NO_U_TURN("no_u_turn"),
    NO_ENTRY("no_entry"),
    NO_OVERTAKING("no_overtaking"),
    SPEED_LIMIT("speed_limit"),
    CUSTOM("custom");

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
    val accuracyMeters: Int
)

data class OverpassResult(
    val roadName: String?,
    val maxSpeedKmh: Int?,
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
