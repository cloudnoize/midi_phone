package com.example.midiphone.detection

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

class HandDetector(context: Context) {

    private var handLandmarker: HandLandmarker? = null
    private var lastResult: HandLandmarkerResult? = null

    init {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath("hand_landmarker.task")
                .build()

            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.IMAGE)
                .setNumHands(1)
                .setMinHandDetectionConfidence(0.5f)
                .setMinHandPresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .build()

            handLandmarker = HandLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing HandLandmarker: ${e.message}")
        }
    }

    fun detect(bitmap: Bitmap): HandLandmarkerResult? {
        return try {
            val mpImage = BitmapImageBuilder(bitmap).build()
            lastResult = handLandmarker?.detect(mpImage)
            lastResult
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting hands: ${e.message}")
            null
        }
    }

    fun close() {
        handLandmarker?.close()
        handLandmarker = null
    }

    companion object {
        private const val TAG = "HandDetector"
    }
}
