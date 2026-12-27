package com.example.ai

import android.graphics.Bitmap
import com.example.model.DetectedSignResult
import kotlinx.coroutines.delay

/**
 * Single repository interface for AI-powered QCVN 41 traffic sign recognition.
 * Swap in a Firebase AI Logic (Firebase.ai) implementation once Firebase is enabled.
 */
interface TrafficSignAiRepository {
    val isLiveAiConnected: Boolean
    suspend fun analyzeFrame(frameBitmap: Bitmap): DetectedSignResult
}

/**
 * Placeholder implementation used while Firebase AI Logic is not enabled.
 * Returns clearly labeled sample QCVN 41 responses so the camera & alert pipeline can be previewed.
 */
class PlaceholderTrafficSignAiRepository : TrafficSignAiRepository {

    override val isLiveAiConnected: Boolean = false

    private val sampleCycle = listOf(
        DetectedSignResult(
            detected = false,
            signType = "none",
            vietnameseLabel = "",
            isPlaceholderSample = true
        ),
        DetectedSignResult(
            detected = true,
            signType = "speed_limit",
            speedValue = 50,
            vietnameseLabel = "Mẫu: Giới hạn 50 km/h",
            isPlaceholderSample = true
        ),
        DetectedSignResult(
            detected = true,
            signType = "camera_zone",
            vietnameseLabel = "Mẫu: Khu vực Camera phạt nguội",
            isPlaceholderSample = true
        ),
        DetectedSignResult(
            detected = true,
            signType = "no_left_turn",
            vietnameseLabel = "Mẫu: Cấm rẽ trái",
            isPlaceholderSample = true
        ),
        DetectedSignResult(
            detected = true,
            signType = "residential_start",
            vietnameseLabel = "Mẫu: Bắt đầu khu đông dân cư",
            isPlaceholderSample = true
        )
    )

    private var index = 0

    override suspend fun analyzeFrame(frameBitmap: Bitmap): DetectedSignResult {
        delay(350)
        val result = sampleCycle[index % sampleCycle.size]
        index++
        return result
    }
}
