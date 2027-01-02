package com.example.data

import com.example.model.TrafficLawEngine
import com.example.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Live weather and terrain elevation telemetry powered by Open-Meteo (HTTPS, zero API key required).
 */
class WeatherRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var lastLat: Double = 0.0
    @Volatile
    private var lastLng: Double = 0.0
    @Volatile
    private var lastFetchMs: Long = 0L

    suspend fun fetchWeatherIfNeeded(lat: Double, lng: Double): WeatherInfo? {
        val now = System.currentTimeMillis()
        val movedMeters = TrafficLawEngine.haversineMeters(lastLat, lastLng, lat, lng)
        // Refresh every 10 minutes or when moving more than 2 km
        if (lastFetchMs != 0L && movedMeters < 2_000.0 && now - lastFetchMs < 600_000L) {
            return null
        }
        lastLat = lat
        lastLng = lng
        lastFetchMs = now

        return withContext(Dispatchers.IO) {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,weather_code&timezone=auto",
                lat,
                lng
            )
            try {
                val request = Request.Builder()
                    .url(url)
                    .get()
                    .header("User-Agent", "VietDriveGuard-Android/4.1")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string() ?: return@withContext null
                    parseOpenMeteoJson(body)
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun parseOpenMeteoJson(raw: String): WeatherInfo? {
        val root = JSONObject(raw)
        val current = root.optJSONObject("current") ?: return null
        val temp = current.optDouble("temperature_2m", Double.NaN)
        if (temp.isNaN()) return null
        val code = current.optInt("weather_code", 0)
        val humidity = if (current.has("relative_humidity_2m")) {
            current.optInt("relative_humidity_2m")
        } else {
            null
        }
        val elevation = root.optDouble("elevation", Double.NaN)
            .takeIf { !it.isNaN() }
            ?.roundToInt()

        return WeatherInfo(
            temperatureC = temp.roundToInt(),
            weatherCode = code,
            conditionLabel = mapWmoCodeToVietnamese(code),
            humidityPercent = humidity,
            elevationMeters = elevation
        )
    }

    private fun mapWmoCodeToVietnamese(code: Int): String = when (code) {
        0 -> "Trời quang"
        1, 2 -> "Ít mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 56, 57 -> "Mưa phùn"
        61, 63, 65, 66, 67 -> "Có mưa"
        71, 73, 75, 77 -> "Tuyết rơi"
        80, 81, 82 -> "Mưa rào"
        95, 96, 99 -> "Mưa dông"
        else -> "Ổn định"
    }
}
