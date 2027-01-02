package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.example.model.GpsReading
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.roundToInt

class LocationTracker(context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)

    @SuppressLint("MissingPermission")
    fun observeLocation(): Flow<GpsReading> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
            .setMinUpdateIntervalMillis(500L)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val rawKmh = if (loc.hasSpeed() && loc.speed > 0f) {
                    (loc.speed * 3.6f).roundToInt()
                } else {
                    0
                }
                val filteredKmh = if (rawKmh < 3) 0 else rawKmh
                val heading = if (loc.hasBearing()) loc.bearing else null
                val altitude = if (loc.hasAltitude()) loc.altitude else null
                trySend(
                    GpsReading(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        speedKmh = filteredKmh,
                        headingDegrees = heading,
                        accuracyMeters = loc.accuracy.roundToInt(),
                        altitudeMeters = altitude
                    )
                )
            }
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            .addOnFailureListener { close(it) }

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }
}
