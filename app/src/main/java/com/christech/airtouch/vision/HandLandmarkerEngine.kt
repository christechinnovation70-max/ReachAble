package com.christech.airtouch.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.min

data class NormalizedPoint(val x: Float, val y: Float, val z: Float = 0f)

data class HandTrackingState(
    val isModelReady: Boolean = false,
    val isHandDetected: Boolean = false,
    val confidence: Float = 0f,
    val landmarks: List<NormalizedPoint> = emptyList(),
    val indexTip: NormalizedPoint? = null,
    val thumbTip: NormalizedPoint? = null,
    val handScale: Float = 0f, // Normalized bounding-box width, used to estimate ~5cm zone
    val trackingLost: Boolean = true,
    val inferenceTimeMs: Long = 0L,
    val errorMessage: String? = null
)

class HandLandmarkerEngine(private val context: Context) {

    private var handLandmarker: HandLandmarker? = null
    private val openCvPreprocessor = OpenCvPreprocessor()
    private var reusableBitmap: Bitmap? = null
    private var reusableRotatedBitmap: Bitmap? = null
    private val transformMatrix = Matrix()
    private var lastDetectionTimeMs: Long = 0L

    private val _state = MutableStateFlow(HandTrackingState())
    val state: StateFlow<HandTrackingState> = _state.asStateFlow()

    companion object {
        const val MODEL_ASSET_PATH = "hand_landmarker.task"
        const val TRACKING_LOSS_TIMEOUT_MS = 450L
        const val LANDMARK_WRIST = 0
        const val LANDMARK_THUMB_TIP = 4
        const val LANDMARK_INDEX_MCP = 5
        const val LANDMARK_INDEX_PIP = 6
        const val LANDMARK_INDEX_TIP = 8
        const val LANDMARK_MIDDLE_MCP = 9
        const val LANDMARK_MIDDLE_TIP = 12
        const val LANDMARK_RING_MCP = 13
        const val LANDMARK_RING_TIP = 16
        const val LANDMARK_PINKY_MCP = 17
        const val LANDMARK_PINKY_TIP = 20
    }

    fun initialize() {
        openCvPreprocessor.initialize()
        if (handLandmarker != null) return
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_ASSET_PATH)
                .setDelegate(Delegate.CPU) // CPU delegate is safest for ARMv7 2GB RAM devices
                .build()

            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.IMAGE)
                .setNumHands(1)
                .setMinHandDetectionConfidence(0.55f)
                .setMinHandPresenceConfidence(0.55f)
                .setMinTrackingConfidence(0.55f)
                .build()

            handLandmarker = HandLandmarker.createFromOptions(context, options)
            _state.value = _state.value.copy(isModelReady = true, errorMessage = null)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isModelReady = false,
                errorMessage = "MediaPipe HandLandmarker init failed: ${e.localizedMessage ?: "Ensure hand_landmarker.task is in assets/"}"
            )
        }
    }

    fun processImageProxy(imageProxy: ImageProxy) {
        val landmarker = handLandmarker ?: return
        val startNs = System.nanoTime()

        try {
            val bitmap = imageProxyToRotatedMirroredBitmap(imageProxy)
            openCvPreprocessor.enhanceInPlace(bitmap)
            val mpImage = BitmapImageBuilder(bitmap).build()
            val result: HandLandmarkerResult = landmarker.detect(mpImage)
            val inferenceMs = (System.nanoTime() - startNs) / 1_000_000L

            val now = System.currentTimeMillis()
            val handLandmarks = result.landmarks().firstOrNull()

            if (handLandmarks != null && handLandmarks.size >= 21) {
                lastDetectionTimeMs = now
                val points = handLandmarks.map { NormalizedPoint(it.x(), it.y(), it.z()) }
                var minX = 1f
                var maxX = 0f
                for (p in points) {
                    minX = min(minX, p.x)
                    maxX = max(maxX, p.x)
                }
                val handScale = (maxX - minX).coerceIn(0f, 1f)
                val confidence = result.handedness().firstOrNull()?.firstOrNull()?.score() ?: 0.8f

                _state.value = _state.value.copy(
                    isHandDetected = true,
                    confidence = confidence,
                    landmarks = points,
                    indexTip = points[LANDMARK_INDEX_TIP],
                    thumbTip = points[LANDMARK_THUMB_TIP],
                    handScale = handScale,
                    trackingLost = false,
                    inferenceTimeMs = inferenceMs,
                    errorMessage = null
                )
            } else {
                val lost = (now - lastDetectionTimeMs) > TRACKING_LOSS_TIMEOUT_MS
                _state.value = _state.value.copy(
                    isHandDetected = false,
                    confidence = 0f,
                    trackingLost = lost,
                    inferenceTimeMs = inferenceMs
                )
            }
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                errorMessage = "Frame inference error: ${e.localizedMessage}"
            )
        }
    }

    private fun imageProxyToRotatedMirroredBitmap(imageProxy: ImageProxy): Bitmap {
        val width = imageProxy.width
        val height = imageProxy.height
        val buffer = imageProxy.planes[0].buffer
        buffer.rewind()

        val baseBitmap = reusableBitmap?.takeIf { it.width == width && it.height == height }
            ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                reusableBitmap = it
            }
        baseBitmap.copyPixelsFromBuffer(buffer)

        val rotation = imageProxy.imageInfo.rotationDegrees
        val targetWidth = if (rotation == 90 || rotation == 270) height else width
        val targetHeight = if (rotation == 90 || rotation == 270) width else height

        val outBitmap = reusableRotatedBitmap?.takeIf {
            it.width == targetWidth && it.height == targetHeight
        } ?: Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888).also {
            reusableRotatedBitmap = it
        }

        transformMatrix.reset()
        transformMatrix.postTranslate(-width / 2f, -height / 2f)
        transformMatrix.postRotate(rotation.toFloat())
        // Mirror horizontally for natural front-camera interaction
        transformMatrix.postScale(-1f, 1f)
        transformMatrix.postTranslate(targetWidth / 2f, targetHeight / 2f)

        val canvas = Canvas(outBitmap)
        canvas.drawBitmap(baseBitmap, transformMatrix, null)
        return outBitmap
    }

    fun close() {
        openCvPreprocessor.release()
        handLandmarker?.close()
        handLandmarker = null
        reusableBitmap?.recycle()
        reusableBitmap = null
        reusableRotatedBitmap?.recycle()
        reusableRotatedBitmap = null
        _state.value = HandTrackingState()
    }
}
