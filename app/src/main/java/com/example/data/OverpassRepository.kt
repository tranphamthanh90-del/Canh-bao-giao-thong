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
                }

                "node" -> {
                    val lat = el.optDouble("lat", Double.NaN)
                    val lon = el.optDouble("lon", Double.NaN)
                    if (!lat.isNaN() && !lon.isNaN()) {
                        foundPoints.add(
                            RoadPoint(
                                id = "osm_cam_$id",
                                kind = AlertKind.SPEED_CAMERA,
                                title = "CAMERA PHẠT NGUỘI",
                                voiceText = "Phía trước có camera phạt nguội",
                                lat = lat,
                                lng = lon,
                                source = PointSource.OSM
                            )
                        )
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
                                title = "CẤM RẼ TRÁI",
                                voiceText = "Phía trước cấm rẽ trái",
                                lat = cLat,
                                lng = cLon,
                                source = PointSource.OSM
                            )
                        )
                        restriction.contains("no_right_turn") -> foundPoints.add(
                            RoadPoint(
                                id = "osm_rel_$id",
                                kind = AlertKind.NO_RIGHT_TURN,
                                title = "CẤM RẼ PHẢI",
                                voiceText = "Phía trước cấm rẽ phải",
                                lat = cLat,
                                lng = cLon,
                                source = PointSource.OSM
                            )
                        )
                        restriction.contains("no_u_turn") -> foundPoints.add(
                            RoadPoint(
                                id = "osm_rel_$id",
                                kind = AlertKind.NO_U_TURN,
                                title = "CẤM QUAY ĐẦU",
                                voiceText = "Phía trước cấm quay đầu",
                                lat = cLat,
                                lng = cLon,
                                source = PointSource.OSM
                            )
                        )
                    }
                }
            }
        }

        return OverpassResult(
            roadName = foundName,
            maxSpeedKmh = foundSpeed,
            isDualCarriageway = foundDual,
            points = foundPoints
        )
    }
}
