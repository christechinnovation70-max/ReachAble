package com.christech.airtouch.gesture

import com.christech.airtouch.vision.NormalizedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GestureClassifierTest {

    private fun baseHandLandmarks(
        thumbTip: NormalizedPoint = NormalizedPoint(0.45f, 0.55f),
        indexTip: NormalizedPoint = NormalizedPoint(0.50f, 0.25f),
        middleExtended: Boolean = false,
        ringExtended: Boolean = false,
        pinkyExtended: Boolean = false
    ): List<NormalizedPoint> {
        val pts = MutableList(21) { NormalizedPoint(0.5f, 0.5f) }
        pts[0] = NormalizedPoint(0.5f, 0.8f) // Wrist
        pts[4] = thumbTip
        pts[5] = NormalizedPoint(0.48f, 0.5f) // Index MCP
        pts[6] = NormalizedPoint(0.49f, 0.4f) // Index PIP
        pts[8] = indexTip
        pts[9] = NormalizedPoint(0.52f, 0.5f) // Middle MCP
        pts[12] = if (middleExtended) NormalizedPoint(0.52f, 0.2f) else NormalizedPoint(0.52f, 0.55f)
        pts[13] = NormalizedPoint(0.56f, 0.52f) // Ring MCP
        pts[16] = if (ringExtended) NormalizedPoint(0.56f, 0.22f) else NormalizedPoint(0.56f, 0.57f)
        pts[17] = NormalizedPoint(0.60f, 0.55f) // Pinky MCP
        pts[20] = if (pinkyExtended) NormalizedPoint(0.60f, 0.25f) else NormalizedPoint(0.60f, 0.60f)
        return pts
    }

    @Test
    fun `detects POINT after debounce frames`() {
        val classifier = GestureClassifier(debounceFrames = 3)
        val landmarks = baseHandLandmarks()

        repeat(2) {
            val res = classifier.classify(landmarks, 0.9f, 0.055f, nowMs = 1000L + it * 50L)
            assertEquals(AirGesture.POINT, res.rawGesture)
            assertEquals(AirGesture.NONE, res.stableGesture)
        }
        val stable = classifier.classify(landmarks, 0.9f, 0.055f, nowMs = 1150L)
        assertEquals(AirGesture.POINT, stable.stableGesture)
        assertNull(stable.triggeredActionGesture)
    }

    @Test
    fun `detects PINCH and triggers discrete click with cooldown`() {
        val classifier = GestureClassifier(debounceFrames = 2, actionCooldownMs = 500L)
        val pinchLandmarks = baseHandLandmarks(
            thumbTip = NormalizedPoint(0.50f, 0.30f),
            indexTip = NormalizedPoint(0.51f, 0.31f)
        )

        classifier.classify(pinchLandmarks, 0.9f, 0.055f, nowMs = 1000L)
        val triggered = classifier.classify(pinchLandmarks, 0.9f, 0.055f, nowMs = 1050L)
        assertEquals(AirGesture.PINCH, triggered.stableGesture)
        assertEquals(AirGesture.PINCH, triggered.triggeredActionGesture)
    }

    @Test
    fun `detects OPEN_HAND when all fingers extended`() {
        val classifier = GestureClassifier(debounceFrames = 2)
        val openLandmarks = baseHandLandmarks(
            middleExtended = true,
            ringExtended = true,
            pinkyExtended = true
        )

        classifier.classify(openLandmarks, 0.9f, 0.055f, nowMs = 1000L)
        val res = classifier.classify(openLandmarks, 0.9f, 0.055f, nowMs = 1050L)
        assertEquals(AirGesture.OPEN_HAND, res.stableGesture)
        assertEquals(AirGesture.OPEN_HAND, res.triggeredActionGesture)
    }

    @Test
    fun `rejects low confidence frames`() {
        val classifier = GestureClassifier(debounceFrames = 1, minConfidence = 0.6f)
        val res = classifier.classify(baseHandLandmarks(), 0.3f, 0.055f, nowMs = 1000L)
        assertEquals(AirGesture.NONE, res.rawGesture)
        assertEquals(AirGesture.NONE, res.stableGesture)
    }
}
