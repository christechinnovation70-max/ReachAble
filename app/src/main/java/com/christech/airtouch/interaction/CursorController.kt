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
    private val filterX = OneEuroFilter(minCutoff = 1.2f, beta = 0.015f)
    private val filterY = OneEuroFilter(minCutoff = 1.2f, beta = 0.015f)
    private var lastX: Float? = null
    private var lastY: Float? = null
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
        isScrollMode: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<VirtualCursorState, Float?> {
        if (normalizedX == null || normalizedY == null || isPaused) {
            lastScrollY = null
            return VirtualCursorState(
                x = lastX ?: (screenWidth / 2f),
                y = lastY ?: (screenHeight / 2f),
                isVisible = false,
                isPaused = isPaused,
                isScrollMode = isScrollMode,
                activeGesture = gesture,
                proximityZone = ProximityZone.UNKNOWN
            ) to null
        }

        // Anchor cursor position during PINCH to prevent fingertip shift from causing mis-clicks
        val nextX: Float
        val nextY: Float
        if (gesture == AirGesture.PINCH && lastX != null && lastY != null) {
            nextX = lastX!!
            nextY = lastY!!
        } else {
            val target: ScreenPoint = mapper.mapToScreen(
                normalizedX = normalizedX,
                normalizedY = normalizedY,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                calibration = settings.calibration,
                sensitivity = settings.cursorSensitivity
            )
            // Blend One-Euro Filter with user's smoothing preference
            val euroX = filterX.filter(target.x, nowMs)
            val euroY = filterY.filter(target.y, nowMs)
            val alpha = settings.cursorSmoothing.coerceIn(0.15f, 1.0f)
            nextX = if (lastX == null) euroX else lastX!! + alpha * (euroX - lastX!!)
            nextY = if (lastY == null) euroY else lastY!! + alpha * (euroY - lastY!!)
            lastX = nextX
            lastY = nextY
        }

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
        filterX.reset()
        filterY.reset()
        lastX = null
        lastY = null
        lastScrollY = null
    }
}
