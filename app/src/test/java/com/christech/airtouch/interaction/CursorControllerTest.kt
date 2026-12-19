package com.christech.airtouch.interaction

import com.christech.airtouch.gesture.AirGesture
import com.christech.airtouch.settings.AirTouchSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CursorControllerTest {

    @Test
    fun `hides cursor when paused or tracking lost`() {
        val controller = CursorController()
        val settings = AirTouchSettings()

        val (lostCursor, _) = controller.updateCursor(
            normalizedX = null,
            normalizedY = null,
            handScale = 0f,
            screenWidth = 1080f,
            screenHeight = 1920f,
            settings = settings,
            gesture = AirGesture.NONE,
            isPaused = false,
            isScrollMode = false
        )
        assertFalse(lostCursor.isVisible)

        val (pausedCursor, _) = controller.updateCursor(
            normalizedX = 0.5f,
            normalizedY = 0.5f,
            handScale = 0.28f,
            screenWidth = 1080f,
            screenHeight = 1920f,
            settings = settings,
            gesture = AirGesture.POINT,
            isPaused = true,
            isScrollMode = false
        )
        assertFalse(pausedCursor.isVisible)
    }

    @Test
    fun `emits scroll delta in scroll mode when finger moves vertically`() {
        val controller = CursorController()
        val settings = AirTouchSettings(cursorSmoothing = 1.0f, scrollSensitivity = 1.0f)

        controller.updateCursor(0.5f, 0.3f, 0.28f, 1080f, 1920f, settings, AirGesture.POINT, false, true)
        val (cursor, deltaY) = controller.updateCursor(0.5f, 0.5f, 0.28f, 1080f, 1920f, settings, AirGesture.POINT, false, true)

        assertTrue(cursor.isVisible)
        assertNotNull(deltaY)
    }
}
