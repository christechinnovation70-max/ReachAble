package com.christech.airtouch.calibration

import com.christech.airtouch.settings.CalibrationData

enum class ProximityZone(val label: String) {
    UNKNOWN("Hand not detected"),
    TOO_CLOSE("Too close to camera"),
    OPTIMAL_ZONE("Optimal ~5 cm zone"),
    TOO_FAR("Move hand closer (~5 cm)")
}

data class ScreenPoint(val x: Float, val y: Float)

class CoordinateMapper {

    fun mapToScreen(
        normalizedX: Float,
        normalizedY: Float,
        screenWidth: Float,
        screenHeight: Float,
        calibration: CalibrationData,
        sensitivity: Float
    ): ScreenPoint {
        val spanX = (calibration.maxX - calibration.minX).coerceAtLeast(0.1f)
        val spanY = (calibration.maxY - calibration.minY).coerceAtLeast(0.1f)

        val relX = ((normalizedX - calibration.minX) / spanX).coerceIn(0f, 1f)
        val relY = ((normalizedY - calibration.minY) / spanY).coerceIn(0f, 1f)

        // Apply sensitivity around center (0.5, 0.5)
        val scaledX = (0.5f + (relX - 0.5f) * sensitivity).coerceIn(0f, 1f)
        val scaledY = (0.5f + (relY - 0.5f) * sensitivity).coerceIn(0f, 1f)

        return ScreenPoint(
            x = scaledX * screenWidth,
            y = scaledY * screenHeight
        )
    }

    /**
     * Estimates whether the hand is in the calibrated ~5 cm interaction zone using
     * normalized hand bounding-box width. Note: Monocular front cameras cannot measure
     * exact metric distance; this is a relative scale heuristic.
     */
    fun estimateProximityZone(handScale: Float, referenceScale: Float): ProximityZone {
        if (handScale <= 0.01f) return ProximityZone.UNKNOWN
        val ratio = handScale / referenceScale.coerceAtLeast(0.1f)
        return when {
            ratio > 1.38f -> ProximityZone.TOO_CLOSE
            ratio < 0.68f -> ProximityZone.TOO_FAR
            else -> ProximityZone.OPTIMAL_ZONE
        }
    }
}
