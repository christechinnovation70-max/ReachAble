package com.christech.airtouch.interaction

import com.christech.airtouch.calibration.CoordinateMapper
import com.christech.airtouch.calibration.ProximityZone
import com.christech.airtouch.calibration.ScreenPoint
import com.christech.airtouch.gesture.AirGesture
import com.christech.airtouch.settings.AirTouchSettings
import kotlin.math.abs

data class VirtualCursorState(
    val x: Float = 0f,
    val y: Float = 0f,
    val isVisible: Boolean = false,
    val isPaused: Boolean = false,
    val isScrollMode: Boolean = false,
    val activeGesture: AirGesture = AirGesture.NONE,
    val proximityZone: ProximityZone = ProximityZone.UNKNOWN
)

class CursorController(
    private val mapper: CoordinateMapper = CoordinateMapper()
) {
    private var smoothedX: Float? = null
    private var smoothedY: Float? = null
    private var lastScrollY: Float? = null

    fun updateCursor(
        normalizedX: Float?,
        normalizedY: Float?,
        handScale: Float,
        screenWidth: Float,
        screenHeight: Float,
        settings: AirTouchSettings,
        gesture: AirGesture,
        isPaused: Boolean,
        isScrollMode: Boolean
    ): Pair<VirtualCursorState, Float?> {
        if (normalizedX == null || normalizedY == null || isPaused) {
            lastScrollY = null
            return VirtualCursorState(
                x = smoothedX ?: (screenWidth / 2f),
                y = smoothedY ?: (screenHeight / 2f),
                isVisible = false,
                isPaused = isPaused,
                isScrollMode = isScrollMode,
                activeGesture = gesture,
                proximityZone = ProximityZone.UNKNOWN
            ) to null
        }

        val target: ScreenPoint = mapper.mapToScreen(
            normalizedX = normalizedX,
            normalizedY = normalizedY,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            calibration = settings.calibration,
            sensitivity = settings.cursorSensitivity
        )

        val alpha = settings.cursorSmoothing.coerceIn(0.05f, 0.95f)
        val prevX = smoothedX
        val prevY = smoothedY
        val nextX = if (prevX == null) target.x else prevX + alpha * (target.x - prevX)
        val nextY = if (prevY == null) target.y else prevY + alpha * (target.y - prevY)
        smoothedX = nextX
        smoothedY = nextY

        var scrollDeltaY: Float? = null
        if (isScrollMode && gesture == AirGesture.POINT) {
            val prevScroll = lastScrollY
            if (prevScroll != null) {
                val dy = (nextY - prevScroll) * settings.scrollSensitivity
                if (abs(dy) >= 18f) {
                    scrollDeltaY = dy
                    lastScrollY = nextY
                }
            } else {
                lastScrollY = nextY
            }
        } else {
            lastScrollY = null
        }

        val proximity = mapper.estimateProximityZone(
            handScale = handScale,
            referenceScale = settings.calibration.referenceHandScale
        )

        return VirtualCursorState(
            x = nextX,
            y = nextY,
            isVisible = true,
            isPaused = false,
            isScrollMode = isScrollMode,
            activeGesture = gesture,
            proximityZone = proximity
        ) to scrollDeltaY
    }

    fun reset() {
        smoothedX = null
        smoothedY = null
        lastScrollY = null
    }
}
