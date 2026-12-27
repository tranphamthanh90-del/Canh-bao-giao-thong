package com.example.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Vietnam speed limit rules per Circular 38/2024/TT-BGTVT and directional road alert geometry.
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
        osmMaxSpeed: Int?,
        aiOverrideSpeed: Int?,
        simMode: Boolean,
        simLimitOverride: Int?
    ): Int {
        if (simMode && simLimitOverride != null) return simLimitOverride
        if (aiOverrideSpeed != null) return aiOverrideSpeed
        if (vehicle == VehicleType.MOPED) return 40
        val defaultLimit = getVietnamDefaultLimit(vehicle, isUrban, isDualCarriageway)
        if (osmMaxSpeed != null) return minOf(osmMaxSpeed, defaultLimit)
        return defaultLimit
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusMeters = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2.0).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2.0).pow(2)
        return 2.0 * earthRadiusMeters * asin(sqrt(a.coerceIn(0.0, 1.0)))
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
