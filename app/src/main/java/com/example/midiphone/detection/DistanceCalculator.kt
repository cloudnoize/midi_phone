package com.example.midiphone.detection

import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlin.math.sqrt

class DistanceCalculator {

    private var minSpread: Float = DEFAULT_MIN_SPREAD
    private var maxSpread: Float = DEFAULT_MAX_SPREAD

    fun calculatePalmSpread(result: HandLandmarkerResult): Float? {
        if (result.landmarks().isEmpty()) return null

        val landmarks = result.landmarks()[0]
        if (landmarks.size < 21) return null

        // Key palm landmarks:
        // 0 = wrist
        // 5 = index finger MCP (base)
        // 17 = pinky MCP (base)
        val wrist = landmarks[0]
        val indexBase = landmarks[5]
        val pinkyBase = landmarks[17]

        // Calculate distances between palm points
        val wristToIndex = distance(wrist.x(), wrist.y(), indexBase.x(), indexBase.y())
        val wristToPinky = distance(wrist.x(), wrist.y(), pinkyBase.x(), pinkyBase.y())
        val indexToPinky = distance(indexBase.x(), indexBase.y(), pinkyBase.x(), pinkyBase.y())

        // Palm spread is the sum of these distances (normalized coordinates 0-1)
        return wristToIndex + wristToPinky + indexToPinky
    }

    fun spreadToMidiValue(spread: Float): Int {
        // Map spread to 0-127 range
        // Larger spread = closer to camera = higher value
        val normalized = ((spread - minSpread) / (maxSpread - minSpread)).coerceIn(0f, 1f)
        return (normalized * 127).toInt()
    }

    fun calibrateNear(spread: Float) {
        maxSpread = spread
    }

    fun calibrateFar(spread: Float) {
        minSpread = spread
    }

    fun getCalibration(): Pair<Float, Float> = Pair(minSpread, maxSpread)

    fun setCalibration(min: Float, max: Float) {
        minSpread = min
        maxSpread = max
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }

    companion object {
        private const val DEFAULT_MIN_SPREAD = 0.3f
        private const val DEFAULT_MAX_SPREAD = 0.8f
    }
}
