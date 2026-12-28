package com.example.data

import com.example.model.AlertKind
import com.example.model.OverpassResult
import com.example.model.PointSource
import com.example.model.RoadPoint
import com.example.model.TrafficLawEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class OverpassRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var lastLat: Double = 0.0
    @Volatile
    private var lastLng: Double = 0.0
    @Volatile
    private var lastFetchTimeMs: Long = 0L

    suspend fun fetchRoadContextIfNeeded(lat: Double, lng: Double): OverpassResult? {
        val now = System.currentTimeMillis()
        val movedMeters = TrafficLawEngine.haversineMeters(lastLat, lastLng, lat, lng)
        if (lastFetchTimeMs != 0L && movedMeters < 300.0 && now - lastFetchTimeMs < 15_000L) {
            return null
        }
        lastLat = lat
        lastLng = lng
        lastFetchTimeMs = now

        return withContext(Dispatchers.IO) {
            val query = """
                [out:json][timeout:8];
                (
                  way(around:45,$lat,$lng)["highway"];
                  node(around:600,$lat,$lng)["highway"="speed_camera"];
                  node(around:600,$lat,$lng)["enforcement"];
                  node(around:350,$lat,$lng)["highway"="traffic_signals"];
                  node(around:450,$lat,$lng)["traffic_sign"~"city_limit|maxspeed"];
                  way(around:250,$lat,$lng)["overtaking"="no"];
                  way(around:250,$lat,$lng)["parking:both"~"no|no_stopping"];
                  way(around:250,$lat,$lng)["parking:right"~"no|no_stopping"];
                  way(around:250,$lat,$lng)["parking:lane:both"~"no_parking|no_stopping"];
                  way(around:250,$lat,$lng)["parking:lane:right"~"no_parking|no_stopping"];
                  relation(around:400,$lat,$lng)["type"="restriction"];
                );
                out center tags;
            """.trimIndent()

            try {
                val formBody = FormBody.Builder()
                    .add("data", query)
                    .build()
                val request = Request.Builder()
                    .url("https://overpass-api.de/api/interpreter")
                    .post(formBody)
                    .header("User-Agent", "VietDriveGuard-Android/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val bodyStr = response.body?.string() ?: return@withContext null
                    parseOverpassJson(bodyStr)
                }
            } catch (_: Exception) {
                // Offline fallback: seamlessly continue using Vietnam speed law & Room points
                null
            }
        }
    }

    private fun parseOverpassJson(rawJson: String): OverpassResult {
        val root = JSONObject(rawJson)
        val elements = root.optJSONArray("elements")
            ?: return OverpassResult(null, null, null, emptyList())

        var foundName: String? = null
        var foundSpeed: Int? = null
        var foundDual: Boolean? = null
        val foundPoints = mutableListOf<RoadPoint>()
        val trafficSignals = mutableListOf<RoadPoint>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val type = el.optString("type")
            val id = el.optLong("id")
            val tags = el.optJSONObject("tags") ?: continue

            when (type) {
                "way" -> {
                    if (foundName == null) {
                        val name = tags.optString("name")
                        if (name.isNotBlank()) foundName = name
                    }
                    if (foundSpeed == null) {
                        val maxspeed = tags.optString("maxspeed")
                        val digits = maxspeed.filter { it.isDigit() }
                        val parsed = digits.toIntOrNull()
                        if (parsed != null && parsed in 20..120) {
                            foundSpeed = parsed
                        }
                    }
                    val lanes = tags.optString("lanes").toIntOrNull() ?: 1
                    val oneway = tags.optString("oneway")
                    val highway = tags.optString("highway")
                    if ((oneway == "yes" && lanes >= 2) || highway == "trunk" || highway == "primary") {
                        foundDual = true
                    } else if (foundDual == null) {
                        foundDual = false
                    }

                    // Extract road-level restrictions (no overtaking, no stopping, no parking)
                    val center = el.optJSONObject("center")
                    if (center != null) {
                        val cLat = center.optDouble("lat", Double.NaN)
                        val cLon = center.optDouble("lon", Double.NaN)
                        if (!cLat.isNaN() && !cLon.isNaN()) {
                            if (tags.optString("overtaking") == "no") {
                                foundPoints.add(
                                    RoadPoint(
                                        id = "osm_no_ov_$id",
                                        kind = AlertKind.NO_OVERTAKING,
                                        title = AlertKind.NO_OVERTAKING.defaultTitle,
                                        voiceText = AlertKind.NO_OVERTAKING.defaultVoiceText,
                                        lat = cLat,
                                        lng = cLon,
                                        source = PointSource.OSM
                                    )
                                )
                            }

                            val parkingValues = listOf(
                                tags.optString("parking:both"),
                                tags.optString("parking:right"),
                                tags.optString("parking:lane:both"),
                                tags.optString("parking:lane:right")
                            )
                            when {
                                parkingValues.any { it == "no_stopping" } -> foundPoints.add(
                                    RoadPoint(
                                        id = "osm_no_stop_$id",
                                        kind = AlertKind.NO_STOPPING,
                                        title = AlertKind.NO_STOPPING.defaultTitle,
                                        voiceText = AlertKind.NO_STOPPING.defaultVoiceText,
                                        lat = cLat,
                                        lng = cLon,
                                        source = PointSource.OSM
                                    )
                                )
                                parkingValues.any { it == "no" || it == "no_parking" } -> foundPoints.add(
                                    RoadPoint(
                                        id = "osm_no_park_$id",
                                        kind = AlertKind.NO_PARKING,
                                        title = AlertKind.NO_PARKING.defaultTitle,
                                        voiceText = AlertKind.NO_PARKING.defaultVoiceText,
                                        lat = cLat,
                                        lng = cLon,
                                        source = PointSource.OSM
                                    )
                                )
                            }
                        }
                    }
                }

                "node" -> {
                    val lat = el.optDouble("lat", Double.NaN)
                    val lon = el.optDouble("lon", Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue

                    val highwayTag = tags.optString("highway")
                    val hasEnforcement = tags.has("enforcement")
                    val trafficSignTag = tags.optString("traffic_sign")

                    if (highwayTag == "speed_camera" || hasEnforcement) {
                        foundPoints.add(
                            RoadPoint(
                                id = "osm_cam_$id",
                                kind = AlertKind.SPEED_CAMERA,
                                title = AlertKind.SPEED_CAMERA.defaultTitle,
                                voiceText = AlertKind.SPEED_CAMERA.defaultVoiceText,
                                lat = lat,
                                lng = lon,
                                source = PointSource.OSM
                            )
                        )
                    } else if (highwayTag == "traffic_signals") {
                        // Cluster multi-lane intersection signals within 40m into one alert
                        val isDuplicateIntersection = trafficSignals.any { existing ->
                            TrafficLawEngine.haversineMeters(existing.lat, existing.lng, lat, lon) < 40.0
                        }
                        if (!isDuplicateIntersection) {
                            trafficSignals.add(
                                RoadPoint(
                                    id = "osm_tl_$id",
                                    kind = AlertKind.TRAFFIC_LIGHT,
                                    title = AlertKind.TRAFFIC_LIGHT.defaultTitle,
                                    voiceText = AlertKind.TRAFFIC_LIGHT.defaultVoiceText,
                                    lat = lat,
                                    lng = lon,
                                    source = PointSource.OSM
                                )
                            )
                        }
                    } else if (trafficSignTag.contains("city_limit_end", ignoreCase = true)) {
                        foundPoints.add(
                            RoadPoint(
                                id = "osm_res_end_$id",
                                kind = AlertKind.RESIDENTIAL_END,
                                title = AlertKind.RESIDENTIAL_END.defaultTitle,
                                voiceText = AlertKind.RESIDENTIAL_END.defaultVoiceText,
                                lat = lat,
                                lng = lon,
                                source = PointSource.OSM
                            )
                        )
                    } else if (trafficSignTag.contains("city_limit", ignoreCase = true)) {
                        foundPoints.add(
                            RoadPoint(
                                id = "osm_res_start_$id",
                                kind = AlertKind.RESIDENTIAL_START,
                                title = AlertKind.RESIDENTIAL_START.defaultTitle,
                                voiceText = AlertKind.RESIDENTIAL_START.defaultVoiceText,
                                lat = lat,
                                lng = lon,
                                source = PointSource.OSM
                            )
                        )
                    } else if (trafficSignTag.contains("maxspeed", ignoreCase = true)) {
                        val speedDigits = tags.optString("maxspeed")
                            .ifBlank { trafficSignTag }
                            .filter { it.isDigit() }
                            .toIntOrNull()
                        if (speedDigits != null && speedDigits in 20..120) {
                            foundPoints.add(
                                RoadPoint(
                                    id = "osm_spd_$id",
                                    kind = AlertKind.SPEED_LIMIT,
                                    title = "GIỚI HẠN $speedDigits KM/H",
                                    voiceText = "Phía trước giới hạn tốc độ $speedDigits ki lô mét trên giờ",
                                    lat = lat,
                                    lng = lon,
                                    value = speedDigits,
                                    source = PointSource.OSM
                                )
                            )
                        }
                    }
                }

                "relation" -> {
                    val center = el.optJSONObject("center") ?: continue
                    val cLat = center.optDouble("lat", Double.NaN)
                    val cLon = center.optDouble("lon", Double.NaN)
                    if (cLat.isNaN() || cLon.isNaN()) continue

                    val restriction = tags.optString("restriction")
                    when {
                        restriction.contains("no_left_turn") -> foundPoints.add(
                            RoadPoint(
                                id = "osm_rel_$id",
                                kind = AlertKind.NO_LEFT_TURN,
                                title = AlertKind.NO_LEFT_TURN.defaultTitle,
                                voiceText = AlertKind.NO_LEFT_TURN.defaultVoiceText,
                                lat = cLat,
                                lng = cLon,
                                source = PointSource.OSM
                            )
                        )
                        restriction.contains("no_right_turn") -> foundPoints.add(
                            RoadPoint(
                                id = "osm_rel_$id",
                                kind = AlertKind.NO_RIGHT_TURN,
                                title = AlertKind.NO_RIGHT_TURN.defaultTitle,
                                voiceText = AlertKind.NO_RIGHT_TURN.defaultVoiceText,
                                lat = cLat,
                                lng = cLon,
                                source = PointSource.OSM
                            )
                        )
                        restriction.contains("no_u_turn") -> foundPoints.add(
                            RoadPoint(
                                id = "osm_rel_$id",
                                kind = AlertKind.NO_U_TURN,
                                title = AlertKind.NO_U_TURN.defaultTitle,
                                voiceText = AlertKind.NO_U_TURN.defaultVoiceText,
                                lat = cLat,
                                lng = cLon,
                                source = PointSource.OSM
                            )
                        )
                    }
                }
            }
        }

        foundPoints.addAll(trafficSignals)

        return OverpassResult(
            roadName = foundName,
            maxSpeedKmh = foundSpeed,
            isDualCarriageway = foundDual,
            points = foundPoints
        )
    }
}
