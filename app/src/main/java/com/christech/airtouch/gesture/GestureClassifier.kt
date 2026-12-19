package com.christech.airtouch.gesture

import com.christech.airtouch.vision.HandLandmarkerEngine
import com.christech.airtouch.vision.NormalizedPoint
import kotlin.math.hypot

enum class AirGesture {
    NONE,
    POINT,
    PINCH,
    OPEN_HAND,
    FIST
}

data class GestureResult(
    val rawGesture: AirGesture = AirGesture.NONE,
    val stableGesture: AirGesture = AirGesture.NONE,
    val triggeredActionGesture: AirGesture? = null,
    val pinchDistance: Float = 1f,
    val confidence: Float = 0f
)

class GestureClassifier(
    private val debounceFrames: Int = 3,
    private val actionCooldownMs: Long = 550L,
    private val minConfidence: Float = 0.55f
) {
    private var candidateGesture: AirGesture = AirGesture.NONE
    private var candidateCount: Int = 0
    private var stableGesture: AirGesture = AirGesture.NONE
    private var lastTriggerTimeMs: Long = 0L

    fun classify(
        landmarks: List<NormalizedPoint>,
        confidence: Float,
        pinchThreshold: Float,
        nowMs: Long = System.currentTimeMillis()
    ): GestureResult {
        if (landmarks.size < 21 || confidence < minConfidence) {
            resetDebounce()
            return GestureResult(
                rawGesture = AirGesture.NONE,
                stableGesture = AirGesture.NONE,
                triggeredActionGesture = null,
                confidence = confidence
            )
        }

        val wrist = landmarks[HandLandmarkerEngine.LANDMARK_WRIST]
        val thumbTip = landmarks[HandLandmarkerEngine.LANDMARK_THUMB_TIP]
        val indexTip = landmarks[HandLandmarkerEngine.LANDMARK_INDEX_TIP]
        val indexPip = landmarks[HandLandmarkerEngine.LANDMARK_INDEX_PIP]
        val middleTip = landmarks[HandLandmarkerEngine.LANDMARK_MIDDLE_TIP]
        val middleMcp = landmarks[HandLandmarkerEngine.LANDMARK_MIDDLE_MCP]
        val ringTip = landmarks[HandLandmarkerEngine.LANDMARK_RING_TIP]
        val ringMcp = landmarks[HandLandmarkerEngine.LANDMARK_RING_MCP]
        val pinkyTip = landmarks[HandLandmarkerEngine.LANDMARK_PINKY_TIP]
        val pinkyMcp = landmarks[HandLandmarkerEngine.LANDMARK_PINKY_MCP]

        val rawPinchDist = distance(thumbTip, indexTip)
        val palmSize = distance(wrist, middleMcp).coerceAtLeast(0.08f)
        // Scale-invariant pinch ratio normalized by palm size (0.25f reference palm)
        val pinchDist = rawPinchDist * (0.25f / palmSize)

        val indexExtended = distance(wrist, indexTip) > distance(wrist, indexPip) * 1.12f
        val middleExtended = distance(wrist, middleTip) > distance(wrist, middleMcp) * 1.25f
        val ringExtended = distance(wrist, ringTip) > distance(wrist, ringMcp) * 1.25f
        val pinkyExtended = distance(wrist, pinkyTip) > distance(wrist, pinkyMcp) * 1.25f

        val rawGesture = when {
            pinchDist <= pinchThreshold -> AirGesture.PINCH
            indexExtended && middleExtended && ringExtended && pinkyExtended -> AirGesture.OPEN_HAND
            !indexExtended && !middleExtended && !ringExtended && !pinkyExtended -> AirGesture.FIST
            indexExtended && !middleExtended && !ringExtended -> AirGesture.POINT
            else -> AirGesture.POINT
        }

        if (rawGesture == candidateGesture) {
            candidateCount++
        } else {
            candidateGesture = rawGesture
            candidateCount = 1
        }

        var triggered: AirGesture? = null
        if (candidateCount >= debounceFrames) {
            val previousStable = stableGesture
            stableGesture = candidateGesture

            val isDiscreteTrigger = stableGesture == AirGesture.PINCH ||
                stableGesture == AirGesture.OPEN_HAND ||
                stableGesture == AirGesture.FIST

            if (isDiscreteTrigger &&
                stableGesture != previousStable &&
                (nowMs - lastTriggerTimeMs) >= actionCooldownMs
            ) {
                triggered = stableGesture
                lastTriggerTimeMs = nowMs
            }
        }

        return GestureResult(
            rawGesture = rawGesture,
            stableGesture = stableGesture,
            triggeredActionGesture = triggered,
            pinchDistance = pinchDist,
            confidence = confidence
        )
    }

    fun reset() {
        resetDebounce()
        stableGesture = AirGesture.NONE
    }

    private fun resetDebounce() {
        candidateGesture = AirGesture.NONE
        candidateCount = 0
    }

    private fun distance(a: NormalizedPoint, b: NormalizedPoint): Float {
        return hypot(a.x - b.x, a.y - b.y)
    }
}
