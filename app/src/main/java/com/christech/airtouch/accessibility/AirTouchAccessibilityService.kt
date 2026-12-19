package com.christech.airtouch.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AirTouchAccessibilityService : AccessibilityService() {

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _emergencyStopped = MutableStateFlow(false)
        val emergencyStopped: StateFlow<Boolean> = _emergencyStopped.asStateFlow()

        @Volatile
        private var instance: AirTouchAccessibilityService? = null

        fun setEmergencyStop(stopped: Boolean) {
            _emergencyStopped.value = stopped
        }

        fun performTap(x: Float, y: Float, onResult: ((Boolean) -> Unit)? = null): Boolean {
            val service = instance ?: return false
            if (_emergencyStopped.value) return false

            val path = Path().apply { moveTo(x, y) }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()

            return service.dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        onResult?.invoke(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        onResult?.invoke(false)
                    }
                },
                null
            )
        }

        fun performScroll(x: Float, y: Float, deltaY: Float): Boolean {
            val service = instance ?: return false
            if (_emergencyStopped.value) return false

            val endY = (y + deltaY).coerceAtLeast(10f)
            val path = Path().apply {
                moveTo(x, y)
                lineTo(x, endY)
            }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 180L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            return service.dispatchGesture(gesture, null, null)
        }

        fun performBack(): Boolean {
            val service = instance ?: return false
            if (_emergencyStopped.value) return false
            return service.performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // We do not silently inspect or log user content from other apps.
    }

    override fun onInterrupt() {
        _isConnected.value = false
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
    }
}
