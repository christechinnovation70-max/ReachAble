package com.christech.airtouch.calibration

import com.christech.airtouch.settings.CalibrationData
import org.junit.Assert.assertEquals
import org.junit.Test

class CoordinateMapperTest {

    private val mapper = CoordinateMapper()

    @Test
    fun `maps center of calibration bounds to center of screen`() {
        val cal = CalibrationData(minX = 0.2f, maxX = 0.8f, minY = 0.2f, maxY = 0.8f)
        val pt = mapper.mapToScreen(0.5f, 0.5f, 1080f, 1920f, cal, sensitivity = 1.5f)
        assertEquals(540f, pt.x, 0.5f)
        assertEquals(960f, pt.y, 0.5f)
    }

    @Test
    fun `estimates proximity zones relative to reference scale`() {
        assertEquals(ProximityZone.UNKNOWN, mapper.estimateProximityZone(0f, 0.28f))
        assertEquals(ProximityZone.OPTIMAL_ZONE, mapper.estimateProximityZone(0.28f, 0.28f))
        assertEquals(ProximityZone.TOO_CLOSE, mapper.estimateProximityZone(0.45f, 0.28f))
        assertEquals(ProximityZone.TOO_FAR, mapper.estimateProximityZone(0.12f, 0.28f))
    }
}
