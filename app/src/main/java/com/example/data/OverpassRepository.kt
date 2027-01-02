package com.example.data

import com.example.model.AlertKind
import com.example.model.OsmRoadSpeedData
import com.example.model.OverpassResult
import com.example.model.PointSource
import com.example.model.RoadPoint
import com.example.model.TrafficLawEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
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

    private data class WayCandidate(
        val id: Long,
        val tags: JSONObject,
        val distanceMeters: Double,
        val headingScoreMeters: Double,
        val isMovingForwardAlongWay: Boolean
    )

    suspend fun fetchRoadContextIfNeeded(
        lat: Double,
        lng: Double,
        headingDegrees: Float? = null
    ): OverpassResult? {
        val now = System.currentTimeMillis()
        val movedMeters = TrafficLawEngine.haversineMeters(lastLat, lastLng, lat, lng)
        // Responsive road sync: refresh every 100m or 10 seconds so speed limits update quickly when turning streets
        if (lastFetchTimeMs != 0L && movedMeters < 100.0 && now - lastFetchTimeMs < 10_000L) {
            return null
        }
        lastLat = lat
        lastLng = lng
        lastFetchTimeMs = now

        return withContext(Dispatchers.IO) {
            val query = """
                [out:json][timeout:8];
                (
                  way(around:45,$lat,$lng)["highway"~"^(motorway|motorway_link|trunk|trunk_link|primary|primary_link|secondary|secondary_link|tertiary|tertiary_link|unclassified|residential|living_street)$"];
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
                out geom tags;
            """.trimIndent()

            try {
                val formBody = FormBody.Builder()
                    .add("data", query)
                    .build()
                val request = Request.Builder()
                    .url("https://overpass-api.de/api/interpreter")
                    .post(formBody)
                    .header("User-Agent", "VietDriveGuard-Android/4.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val bodyStr = response.body?.string() ?: return@withContext null
                    parseOverpassJson(bodyStr, lat, lng, headingDegrees)
                }
            } catch (_: Exception) {
                // Offline fallback: seamlessly continue using Vietnam speed law & Room points
                null
            }
        }
    }

    private fun parseOverpassJson(
        rawJson: String,
        userLat: Double,
        userLng: Double,
        userHeading: Float?
    ): OverpassResult {
        val root = JSONObject(rawJson)
        val elements = root.optJSONArray("elements")
            ?: return OverpassResult(null, null, null, emptyList())

        val roadCandidates = mutableListOf<WayCandidate>()
        val foundPoints = mutableListOf<RoadPoint>()
        val trafficSignals = mutableListOf<RoadPoint>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val type = el.optString("type")
            val id = el.optLong("id")
            val tags = el.optJSONObject("tags") ?: continue

            when (type) {
                "way" -> {
                    val geom = el.optJSONArray("geometry")
                    val highway = tags.optString("highway")

                    // Candidate drivable road scoring by actual polyline distance + heading alignment
                    if (highway in DRIVABLE_HIGHWAYS) {
                        val eval = evaluateWayMatch(geom, userLat, userLng, userHeading, tags.optString("oneway"))
                        if (eval != null && eval.distanceMeters <= 55.0) {
                            roadCandidates.add(
                                WayCandidate(
                                    id = id,
                                    tags = tags,
                                    distanceMeters = eval.distanceMeters,
                                    headingScoreMeters = eval.score,
                                    isMovingForwardAlongWay = eval.movingForward
                                )
                            )
                        }
                    }

                    // Extract road-level restrictions (no overtaking, no stopping, no parking)
                    val repCoord = representativeCoord(el, geom)
                    if (repCoord != null) {
                        val (cLat, cLon) = repCoord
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
                        val speedDigits = parseSpeedKmh(tags.optString("maxspeed").ifBlank { trafficSignTag })
                        if (speedDigits != null) {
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
                    val coord = representativeCoord(el, el.optJSONArray("geometry")) ?: continue
                    val (cLat, cLon) = coord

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

        // Pick the single best-matching road the user is actually driving on
        val bestRoad = roadCandidates.minByOrNull { it.headingScoreMeters }
        val isInVietnam = isInsideVietnam(userLat, userLng)
        val foundName = if (isInVietnam) {
            bestRoad?.tags?.optString("name")?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val foundDual = if (isInVietnam) bestRoad?.let { inferDualCarriageway(it.tags) } else null
        val speedData = if (isInVietnam) {
            bestRoad?.let { extractSpeedData(it.tags, it.isMovingForwardAlongWay) }
        } else {
            null
        }

        return OverpassResult(
            roadName = foundName,
            speedData = speedData,
            isDualCarriageway = foundDual,
            points = foundPoints
        )
    }

    private fun isInsideVietnam(lat: Double, lng: Double): Boolean =
        lat in 8.0..23.6 && lng in 102.0..110.0

    /**
     * Strict Vietnam TT38/2024 dual-carriageway / 2+ oneway motor-lane check.
     * IMPORTANT: Does NOT blindly treat `highway=primary` as a dual road (most Vietnamese urban
     * primary streets like Quang Trung, CMT8, Truong Chinh without physical medians are 50 km/h!).
     */
    private fun inferDualCarriageway(tags: JSONObject): Boolean {
        val highway = tags.optString("highway")
        if (highway == "motorway" || highway == "motorway_link") return true

        val dualTag = tags.optString("dual_carriageway")
        if (dualTag.equals("yes", ignoreCase = true)) return true

        val dividerTag = tags.optString("divider")
        if (dividerTag.equals("yes", ignoreCase = true) ||
            dividerTag.equals("barrier", ignoreCase = true) ||
            dividerTag.equals("median", ignoreCase = true)
        ) {
            return true
        }

        val separation = tags.optString("separation")
        if (separation.isNotBlank() &&
            !separation.equals("no", ignoreCase = true) &&
            !separation.equals("solid_line", ignoreCase = true) &&
            !separation.equals("dashed_line", ignoreCase = true)
        ) {
            return true
        }

        val oneway = tags.optString("oneway")
        val isOneway = oneway == "yes" || oneway == "1" || oneway == "-1"
        if (isOneway) {
            // Under TT38/2024: one-way road gets 60 km/h ONLY if it explicitly has >= 2 motor-vehicle lanes.
            // If OSM omits `lanes` or says `lanes=1`, stay safely on 50 km/h (false).
            val explicitLanes = tags.optString("lanes").toIntOrNull()
                ?: tags.optString("lanes:forward").toIntOrNull()
            return explicitLanes != null && explicitLanes >= 2
        }

        return false
    }

    private fun extractSpeedData(tags: JSONObject, movingForward: Boolean): OsmRoadSpeedData {
        val dirSuffix = if (movingForward) "forward" else "backward"

        val generalSpeed = parseSpeedKmh(tags.optString("maxspeed:$dirSuffix"))
            ?: parseSpeedKmh(tags.optString("maxspeed"))

        val carSpeed = parseSpeedKmh(tags.optString("maxspeed:motorcar:$dirSuffix"))
            ?: parseSpeedKmh(tags.optString("maxspeed:motorcar"))

        val motoSpeed = parseSpeedKmh(tags.optString("maxspeed:motorcycle:$dirSuffix"))
            ?: parseSpeedKmh(tags.optString("maxspeed:motorcycle"))

        val truckSpeed = parseSpeedKmh(tags.optString("maxspeed:hgv:$dirSuffix"))
            ?: parseSpeedKmh(tags.optString("maxspeed:hgv"))
            ?: parseSpeedKmh(tags.optString("maxspeed:bus:$dirSuffix"))
            ?: parseSpeedKmh(tags.optString("maxspeed:bus"))

        val mopedSpeed = parseSpeedKmh(tags.optString("maxspeed:moped"))

        // Parse Vietnam multi-lane speed tags (e.g. maxspeed:lanes=60|60|50 -> left/inner = car 60, right = motorbike 50)
        val lanesRaw = tags.optString("maxspeed:lanes:$dirSuffix")
            .ifBlank { tags.optString("maxspeed:lanes") }
        var innerLaneSpeed: Int? = null
        var rightLaneSpeed: Int? = null
        if (lanesRaw.isNotBlank()) {
            val laneLimits = lanesRaw.split("|").mapNotNull { parseSpeedKmh(it) }
            if (laneLimits.isNotEmpty()) {
                // Right-hand traffic in Vietnam: first/leftmost lane is inner car lane, rightmost lane is motorbike lane
                innerLaneSpeed = laneLimits.first()
                rightLaneSpeed = laneLimits.last()
            }
        }

        val highway = tags.optString("highway").takeIf { it.isNotBlank() }
        val zoneTag = (tags.optString("zone:traffic") + " " + tags.optString("maxspeed:type") + " " + tags.optString("source:maxspeed")).lowercase()
        val urbanHint = when {
            zoneTag.contains("urban") || highway == "residential" || highway == "living_street" -> true
            zoneTag.contains("rural") -> false
            else -> null
        }

        return OsmRoadSpeedData(
            generalSpeedKmh = generalSpeed,
            carSpeedKmh = carSpeed,
            motorbikeSpeedKmh = motoSpeed,
            truckSpeedKmh = truckSpeed,
            mopedSpeedKmh = mopedSpeed,
            rightLaneSpeedKmh = rightLaneSpeed,
            innerLaneSpeedKmh = innerLaneSpeed,
            highwayClass = highway,
            isExpressway = highway == "motorway",
            osmUrbanHint = urbanHint
        )
    }

    private fun parseSpeedKmh(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim().lowercase()
        if (trimmed == "vn:urban") return 50
        if (trimmed == "vn:rural") return 80
        val match = Regex("""\b(\d{2,3})\b""").find(trimmed) ?: return null
        val rawNumber = match.groupValues[1].toIntOrNull() ?: return null
        // Convert mph tags if encountered, then normalize to standard QCVN 41 Vietnamese multiples of 10 km/h
        val kmh = if (trimmed.contains("mph")) {
            (rawNumber * 1.60934).toInt()
        } else {
            rawNumber
        }
        if (kmh !in 20..125) return null
        val snapped = ((kmh + 5) / 10) * 10
        return snapped.coerceIn(20, 120)
    }

    private data class WayEval(
        val distanceMeters: Double,
        val score: Double,
        val movingForward: Boolean
    )

    private fun evaluateWayMatch(
        geom: JSONArray?,
        userLat: Double,
        userLng: Double,
        userHeading: Float?,
        onewayTag: String
    ): WayEval? {
        if (geom == null || geom.length() < 2) return null

        var minDist = Double.MAX_VALUE
        var bestBearing = 0.0

        for (i in 0 until geom.length() - 1) {
            val a = geom.optJSONObject(i) ?: continue
            val b = geom.optJSONObject(i + 1) ?: continue
            val aLat = a.optDouble("lat", Double.NaN)
            val aLon = a.optDouble("lon", Double.NaN)
            val bLat = b.optDouble("lat", Double.NaN)
            val bLon = b.optDouble("lon", Double.NaN)
            if (aLat.isNaN() || aLon.isNaN() || bLat.isNaN() || bLon.isNaN()) continue

            val dist = TrafficLawEngine.pointToSegmentMeters(userLat, userLng, aLat, aLon, bLat, bLon)
            if (dist < minDist) {
                minDist = dist
                bestBearing = TrafficLawEngine.calculateBearing(aLat, aLon, bLat, bLon)
            }
        }

        if (minDist == Double.MAX_VALUE) return null

        var movingForward = true
        var headingPenalty = 0.0
        if (userHeading != null && !userHeading.isNaN()) {
            val fwdDiff = TrafficLawEngine.angleDiff(userHeading.toDouble(), bestBearing)
            val revDiff = TrafficLawEngine.angleDiff(userHeading.toDouble(), (bestBearing + 180.0) % 360.0)
            movingForward = fwdDiff <= revDiff

            val isOnewayForward = onewayTag == "yes" || onewayTag == "1"
            val isOnewayReverse = onewayTag == "-1"
            val effectiveAngleDiff = when {
                isOnewayForward -> fwdDiff
                isOnewayReverse -> revDiff
                else -> minOf(fwdDiff, revDiff)
            }
            // Penalize perpendicular cross-streets or wrong-way carriageways strongly
            headingPenalty = when {
                effectiveAngleDiff <= 35.0 -> 0.0
                effectiveAngleDiff <= 60.0 -> 15.0
                else -> 65.0
            }
        }

        return WayEval(
            distanceMeters = minDist,
            score = minDist + headingPenalty,
            movingForward = movingForward
        )
    }

    private fun representativeCoord(el: JSONObject, geom: JSONArray?): Pair<Double, Double>? {
        val center = el.optJSONObject("center")
        if (center != null) {
            val lat = center.optDouble("lat", Double.NaN)
            val lon = center.optDouble("lon", Double.NaN)
            if (!lat.isNaN() && !lon.isNaN()) return lat to lon
        }
        if (geom != null && geom.length() > 0) {
            val mid = geom.optJSONObject(geom.length() / 2)
            if (mid != null) {
                val lat = mid.optDouble("lat", Double.NaN)
                val lon = mid.optDouble("lon", Double.NaN)
                if (!lat.isNaN() && !lon.isNaN()) return lat to lon
            }
        }
        return null
    }

    companion object {
        private val DRIVABLE_HIGHWAYS = setOf(
            "motorway",
            "motorway_link",
            "trunk",
            "trunk_link",
            "primary",
            "primary_link",
            "secondary",
            "secondary_link",
            "tertiary",
            "tertiary_link",
            "unclassified",
            "residential",
            "living_street"
        )
    }
}
