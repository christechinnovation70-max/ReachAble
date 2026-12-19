package com.christech.airtouch.camera

import android.content.Context
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

data class CameraMetrics(
    val isRunning: Boolean = false,
    val currentFps: Float = 0f,
    val lastFrameLatencyMs: Long = 0L,
    val droppedFrames: Long = 0L,
    val errorMessage: String? = null
)

class CameraFrameController(private val context: Context) {

    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor { r ->
        Thread(r, "AirTouch-Camera").apply { priority = Thread.NORM_PRIORITY }
    }

    private val _metrics = MutableStateFlow(CameraMetrics())
    val metrics: StateFlow<CameraMetrics> = _metrics.asStateFlow()

    private var cameraProvider: ProcessCameraProvider? = null
    private val lastProcessedTimestampMs = AtomicLong(0L)
    @Volatile
    var minInferenceIntervalMs: Long = 66L // Default ~15 FPS (Balanced)

    private var fpsFrameCount = 0
    private var fpsWindowStartMs = System.currentTimeMillis()

    fun startCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView? = null,
        onFrame: (ImageProxy) -> Unit
    ) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(320, 240),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    val now = System.currentTimeMillis()
                    val elapsed = now - lastProcessedTimestampMs.get()
                    if (elapsed < minInferenceIntervalMs) {
                        _metrics.value = _metrics.value.copy(
                            droppedFrames = _metrics.value.droppedFrames + 1
                        )
                        imageProxy.close()
                        return@setAnalyzer
                    }

                    lastProcessedTimestampMs.set(now)
                    val startNs = System.nanoTime()
                    try {
                        onFrame(imageProxy)
                    } finally {
                        imageProxy.close()
                    }
                    val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                    updateFps(latencyMs)
                }

                val useCases = mutableListOf<androidx.camera.core.UseCase>(imageAnalysis)
                if (previewView != null) {
                    val preview = Preview.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .build()
                        .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    useCases.add(preview)
                }

                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    *useCases.toTypedArray()
                )

                _metrics.value = _metrics.value.copy(isRunning = true, errorMessage = null)
            } catch (e: Exception) {
                _metrics.value = _metrics.value.copy(
                    isRunning = false,
                    errorMessage = "Camera initialization failed: ${e.localizedMessage ?: "Unknown error"}"
                )
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun updateFps(latencyMs: Long) {
        fpsFrameCount++
        val now = System.currentTimeMillis()
        val windowMs = now - fpsWindowStartMs
        if (windowMs >= 1000L) {
            val fps = (fpsFrameCount * 1000f) / windowMs
            _metrics.value = _metrics.value.copy(
                currentFps = fps,
                lastFrameLatencyMs = latencyMs
            )
            fpsFrameCount = 0
            fpsWindowStartMs = now
        } else {
            _metrics.value = _metrics.value.copy(lastFrameLatencyMs = latencyMs)
        }
    }

    fun stopCamera() {
        cameraProvider?.unbindAll()
        _metrics.value = _metrics.value.copy(isRunning = false, currentFps = 0f)
    }

    fun shutdown() {
        stopCamera()
        cameraExecutor.shutdown()
    }
}
