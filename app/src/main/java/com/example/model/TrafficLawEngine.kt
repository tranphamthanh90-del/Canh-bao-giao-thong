package com.example.model

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Vietnam speed limit rules per Circular 38/2024/TT-BGTVT (effective 01/01/2025)
 * synchronized with per-vehicle & per-lane OpenStreetMap road data and directional geometry.
 */
object TrafficLawEngine {

    fun getVietnamDefaultLimit(
        vehicle: VehicleType,
        isUrban: Boolean,
        isDualCarriageway: Boolean
    ): Int {
        if (vehicle == VehicleType.MOPED) return 40
        if (isUrban) {
            return if (isDualCarriageway) 60 else 50
        }
        return when (vehicle) {
            VehicleType.CAR -> if (isDualCarriageway) 90 else 80
            VehicleType.MOTORBIKE -> if (isDualCarriageway) 70 else 60
            VehicleType.TRUCK -> if (isDualCarriageway) 80 else 70
            VehicleType.MOPED -> 40
        }
    }

    fun computeEffectiveLimit(
        vehicle: VehicleType,
        isUrban: Boolean,
        isDualCarriageway: Boolean,
        osmSpeedData: OsmRoadSpeedData?,
        aiOverrideSpeed: Int?,
        simMode: Boolean,
        simLimitOverride: Int?
    ): Int {
        if (simMode && simLimitOverride != null) return simLimitOverride
        if (aiOverrideSpeed != null) return aiOverrideSpeed

        // TT38/2024: Xe gắn máy (<50cc / xe máy điện) is strictly capped at 40 km/h everywhere.
        if (vehicle == VehicleType.MOPED) {
            val mopedTag = osmSpeedData?.mopedSpeedKmh
                ?: osmSpeedData?.rightLaneSpeedKmh
                ?: osmSpeedData?.generalSpeedKmh
            return minOf(40, mopedTag ?: 40)
        }

        val defaultLimit = getVietnamDefaultLimit(vehicle, isUrban, isDualCarriageway)
        if (osmSpeedData == null || !osmSpeedData.hasAnySpeedData) {
            return defaultLimit
        }

        val isExpressway = osmSpeedData.isExpressway || osmSpeedData.highwayClass == "motorway"

        return when (vehicle) {
            VehicleType.MOTORBIKE -> {
                // 1. Explicit motorcycle sign/tag in OSM (e.g. maxspeed:motorcycle=50)
                val explicitMoto = osmSpeedData.motorbikeSpeedKmh
                if (explicitMoto != null) {
                    return explicitMoto.coerceIn(20, if (isUrban) 70 else 80)
                }
                // 2. Lane-separated road (e.g. maxspeed:lanes=60|60|50 -> rightmost lane for motorbike)
                val rightLane = osmSpeedData.rightLaneSpeedKmh
                if (rightLane != null) {
                    return minOf(rightLane, defaultLimit)
                }
                // 3. General road maxspeed: cap by legal motorbike ceiling under TT38/2024
                val general = osmSpeedData.generalSpeedKmh
                if (general != null) {
                    return minOf(general, defaultLimit)
                }
                defaultLimit
            }

            VehicleType.CAR -> {
                val maxCap = if (isExpressway) 120 else 90
                // 1. Explicit motorcar sign/tag in OSM
                val explicitCar = osmSpeedData.carSpeedKmh
                if (explicitCar != null) {
                    return explicitCar.coerceIn(20, maxCap)
                }
                // 2. Lane-separated road (inner/leftmost motorcar lane)
                val innerLane = osmSpeedData.innerLaneSpeedKmh
                if (innerLane != null) {
                    return innerLane.coerceIn(20, maxCap)
                }
                // 3. General road maxspeed: on expressways or signed roads (P.127), sign governs up to legal cap
                val general = osmSpeedData.generalSpeedKmh
                if (general != null) {
                    return if (isExpressway) {
                        general.coerceIn(60, 120)
                    } else {
                        // On urban/rural roads, explicit OSM maxspeed (e.g., 50 on primary, or 70/80 signed)
                        // is respected if <= 90, while capping at defaultLimit if general equals rural tag inside urban
                        minOf(general, maxCap)
                    }
                }
                defaultLimit
            }

            VehicleType.TRUCK -> {
                val maxCap = if (isExpressway) 100 else defaultLimit
                val explicitTruck = osmSpeedData.truckSpeedKmh
                if (explicitTruck != null) {
                    return explicitTruck.coerceIn(20, maxCap)
                }
                val laneSpeed = osmSpeedData.rightLaneSpeedKmh ?: osmSpeedData.generalSpeedKmh
                if (laneSpeed != null) {
                    return minOf(laneSpeed, maxCap)
                }
                defaultLimit
            }

            VehicleType.MOPED -> 40
        }
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusMeters = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2.0).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2.0).pow(2)
        return 2.0 * earthRadiusMeters * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /**
     * Shortest planar-approximated distance in meters from GPS point P to road segment A-B.
     */
    fun pointToSegmentMeters(
        pLat: Double,
        pLng: Double,
        aLat: Double,
        aLng: Double,
        bLat: Double,
        bLng: Double
    ): Double {
        val metersPerDegLat = 111_320.0
        val metersPerDegLng = 111_320.0 * cos(Math.toRadians(pLat))

        val ax = (aLng - pLng) * metersPerDegLng
        val ay = (aLat - pLat) * metersPerDegLat
        val bx = (bLng - pLng) * metersPerDegLng
        val by = (bLat - pLat) * metersPerDegLat

        val dx = bx - ax
        val dy = by - ay
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6) return hypot(ax, ay)

        val t = (-(ax * dx + ay * dy) / lenSq).coerceIn(0.0, 1.0)
        val projX = ax + t * dx
        val projY = ay + t * dy
        return hypot(projX, projY)
    }

    fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val lat1Rad = Math.toRadians(lat1)
        val lat2Rad = Math.toRadians(lat2)
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(lat2Rad)
        val x = cos(lat1Rad) * sin(lat2Rad) - sin(lat1Rad) * cos(lat2Rad) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun angleDiff(a: Double, b: Double): Double {
        val diff = abs(a - b) % 360.0
        return if (diff > 180.0) 360.0 - diff else diff
    }

    fun findNearestAlertAhead(
        gps: GpsReading?,
        customPoints: List<RoadPoint>,
        osmPoints: List<RoadPoint>
    ): ActiveAlert? {
        if (gps == null) return null
        val allPoints = customPoints + osmPoints
        var best: ActiveAlert? = null

        for (pt in allPoints) {
            val dist = haversineMeters(gps.lat, gps.lng, pt.lat, pt.lng).roundToInt()
            if (dist < 10 || dist > 260) continue

            if (gps.headingDegrees != null && !gps.headingDegrees.isNaN() && gps.speedKmh > 5) {
                val bearing = calculateBearing(gps.lat, gps.lng, pt.lat, pt.lng)
                if (angleDiff(gps.headingDegrees.toDouble(), bearing) > 65.0) continue
            }

            if (best == null || dist < best.distanceMeters) {
                best = ActiveAlert(point = pt, distanceMeters = dist)
            }
        }
        return best
    }
}
