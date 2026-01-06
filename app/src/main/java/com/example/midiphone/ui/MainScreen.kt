package com.example.midiphone.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.midiphone.detection.DistanceCalculator
import com.example.midiphone.detection.HandDetector
import com.example.midiphone.midi.MidiController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import java.util.concurrent.Executors

@Composable
fun MainScreen(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit
) {
    if (hasPermission) {
        CameraScreen()
    } else {
        PermissionScreen(onRequestPermission)
    }
}

@Composable
private fun PermissionScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Camera Permission Required",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "This app needs camera access to detect your palm distance.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = onRequestPermission) {
            Text("Grant Permission")
        }
    }
}

@Composable
private fun CameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var midiValue by remember { mutableIntStateOf(0) }
    var currentSpread by remember { mutableFloatStateOf(0f) }
    var handDetected by remember { mutableStateOf(false) }

    val distanceCalculator = remember { DistanceCalculator() }
    val handDetector = remember { HandDetector(context) }
    val midiController = remember { MidiController(context) }

    DisposableEffect(Unit) {
        onDispose {
            midiController.close()
            handDetector.close()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Camera Preview
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()

                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()

                    imageAnalysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                        processImage(
                            imageProxy,
                            handDetector,
                            distanceCalculator
                        ) { spread, value, detected ->
                            currentSpread = spread
                            midiValue = value
                            handDetected = detected
                            midiController.onNoteChange(
                                note = if (detected) value else null,
                                handDetected = detected
                            )
                            // Also send CC for easier debugging
                            if (detected) {
                                midiController.sendCC(value)
                            }
                        }
                        imageProxy.close()
                    }

                    val cameraSelector = CameraSelector.Builder()
                        .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                        .build()

                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageAnalysis
                        )
                    } catch (e: Exception) {
                        Log.e("CameraScreen", "Camera binding failed", e)
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Overlay UI
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hand detection indicator
            Box(
                modifier = Modifier
                    .background(
                        if (handDetected) Color(0x8800FF00) else Color(0x88FF0000),
                        shape = MaterialTheme.shapes.small
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (handDetected) "Hand Detected" else "No Hand",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Large MIDI value display
            Text(
                text = midiValue.toString(),
                fontSize = 150.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .background(Color(0x88000000), shape = MaterialTheme.shapes.large)
                    .padding(32.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Calibration buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = {
                        if (currentSpread > 0) {
                            distanceCalculator.calibrateFar(currentSpread)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1976D2)
                    )
                ) {
                    Text("Set Far (0)")
                }

                Button(
                    onClick = {
                        if (currentSpread > 0) {
                            distanceCalculator.calibrateNear(currentSpread)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF388E3C)
                    )
                ) {
                    Text("Set Near (127)")
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

private fun processImage(
    imageProxy: ImageProxy,
    handDetector: HandDetector,
    distanceCalculator: DistanceCalculator,
    onResult: (Float, Int, Boolean) -> Unit
) {
    val bitmap = imageProxy.toBitmap()

    // Mirror the bitmap for front camera
    val matrix = Matrix().apply { preScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f) }
    val mirroredBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

    val result = handDetector.detect(mirroredBitmap)
    val spread = result?.let { distanceCalculator.calculatePalmSpread(it) }

    if (spread != null) {
        val midiValue = distanceCalculator.spreadToMidiValue(spread)
        onResult(spread, midiValue, true)
    } else {
        onResult(0f, 0, false)
    }

    if (mirroredBitmap != bitmap) {
        mirroredBitmap.recycle()
    }
}
