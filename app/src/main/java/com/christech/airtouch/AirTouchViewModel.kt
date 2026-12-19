package com.christech.airtouch

import android.app.Application
import androidx.camera.view.PreviewView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.christech.airtouch.accessibility.AirTouchAccessibilityService
import com.christech.airtouch.camera.CameraFrameController
import com.christech.airtouch.camera.CameraMetrics
import com.christech.airtouch.gesture.AirGesture
import com.christech.airtouch.gesture.GestureClassifier
import com.christech.airtouch.gesture.GestureResult
import com.christech.airtouch.interaction.CursorController
import com.christech.airtouch.interaction.VirtualCursorState
import com.christech.airtouch.settings.AirTouchSettings
import com.christech.airtouch.settings.CalibrationData
import com.christech.airtouch.settings.ConfigurableAction
import com.christech.airtouch.settings.PerformanceProfile
import com.christech.airtouch.vision.HandLandmarkerEngine
import com.christech.airtouch.vision.HandTrackingState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AirTouchViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = (application as AirTouchApplication).settingsRepository
    private val cameraController = CameraFrameController(application)
    private val handEngine = HandLandmarkerEngine(application)
    private val gestureClassifier = GestureClassifier()
    private val cursorController = CursorController()

    val settings: StateFlow<AirTouchSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AirTouchSettings())

    val cameraMetrics: StateFlow<CameraMetrics> = cameraController.metrics
    val handState: StateFlow<HandTrackingState> = handEngine.state
    val accessibilityConnected: StateFlow<Boolean> = AirTouchAccessibilityService.isConnected
    val emergencyStopped: StateFlow<Boolean> = AirTouchAccessibilityService.emergencyStopped

    private val _gestureResult = MutableStateFlow(GestureResult())
    val gestureResult: StateFlow<GestureResult> = _gestureResult.asStateFlow()

    private val _cursorState = MutableStateFlow(VirtualCursorState())
    val cursorState: StateFlow<VirtualCursorState> = _cursorState.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isScrollMode = MutableStateFlow(false)
    val isScrollMode: StateFlow<Boolean> = _isScrollMode.asStateFlow()

    private var screenWidth = 1080f
    private var screenHeight = 1920f

    init {
        viewModelScope.launch {
            settings.collect { s ->
                cameraController.minInferenceIntervalMs = s.performanceProfile.inferenceIntervalMs
            }
        }
    }

    fun updateScreenSize(width: Float, height: Float) {
        if (width > 0f && height > 0f) {
            screenWidth = width
            screenHeight = height
        }
    }

    fun startTracking(lifecycleOwner: LifecycleOwner, previewView: PreviewView? = null) {
        handEngine.initialize()
        cameraController.startCamera(lifecycleOwner, previewView) { imageProxy ->
            handEngine.processImageProxy(imageProxy)
            val tracking = handEngine.state.value
            val currentSettings = settings.value

            val gesture = gestureClassifier.classify(
                landmarks = tracking.landmarks,
                confidence = tracking.confidence,
                pinchThreshold = currentSettings.pinchThreshold
            )
            _gestureResult.value = gesture

            handleTriggeredGesture(gesture.triggeredActionGesture, currentSettings)

            val (cursor, scrollDeltaY) = cursorController.updateCursor(
                normalizedX = tracking.indexTip?.x,
                normalizedY = tracking.indexTip?.y,
                handScale = tracking.handScale,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                settings = currentSettings,
                gesture = gesture.stableGesture,
                isPaused = _isPaused.value || emergencyStopped.value,
                isScrollMode = _isScrollMode.value
            )
            _cursorState.value = cursor

            if (scrollDeltaY != null && !emergencyStopped.value) {
                AirTouchAccessibilityService.performScroll(cursor.x, cursor.y, scrollDeltaY)
            }
        }
    }

    private fun handleTriggeredGesture(gesture: AirGesture?, currentSettings: AirTouchSettings) {
        if (gesture == null || emergencyStopped.value) return
        when (gesture) {
            AirGesture.PINCH -> {
                if (!_isPaused.value) {
                    val c = _cursorState.value
                    AirTouchAccessibilityService.performTap(c.x, c.y)
                }
            }
            AirGesture.OPEN_HAND -> executeConfigurableAction(currentSettings.openHandAction)
            AirGesture.FIST -> executeConfigurableAction(currentSettings.fistAction)
            else -> Unit
        }
    }

    private fun executeConfigurableAction(action: ConfigurableAction) {
        when (action) {
            ConfigurableAction.NONE -> Unit
            ConfigurableAction.BACK -> AirTouchAccessibilityService.performBack()
            ConfigurableAction.PAUSE_RESUME -> _isPaused.value = !_isPaused.value
            ConfigurableAction.SCROLL_MODE -> _isScrollMode.value = !_isScrollMode.value
            ConfigurableAction.EMERGENCY_STOP -> triggerEmergencyStop()
        }
    }

    fun triggerEmergencyStop() {
        AirTouchAccessibilityService.setEmergencyStop(true)
        _isPaused.value = true
    }

    fun clearEmergencyStop() {
        AirTouchAccessibilityService.setEmergencyStop(false)
        _isPaused.value = false
    }

    fun togglePause() {
        _isPaused.value = !_isPaused.value
    }

    fun toggleScrollMode() {
        _isScrollMode.value = !_isScrollMode.value
    }

    fun stopTracking() {
        cameraController.stopCamera()
        gestureClassifier.reset()
        cursorController.reset()
    }

    fun completeOnboarding() = viewModelScope.launch {
        settingsRepo.setOnboardingCompleted(true)
    }

    fun updateSensitivity(cursor: Float, smoothing: Float, scroll: Float) = viewModelScope.launch {
        settingsRepo.updateSensitivity(cursor, smoothing, scroll)
    }

    fun updatePinchThreshold(threshold: Float) = viewModelScope.launch {
        settingsRepo.updatePinchThreshold(threshold)
    }

    fun updateGestureActions(openHand: ConfigurableAction, fist: ConfigurableAction) = viewModelScope.launch {
        settingsRepo.updateGestureActions(openHand, fist)
    }

    fun updatePerformanceProfile(profile: PerformanceProfile) = viewModelScope.launch {
        settingsRepo.updatePerformanceProfile(profile)
    }

    fun saveCalibration(calibration: CalibrationData) = viewModelScope.launch {
        settingsRepo.updateCalibration(calibration)
    }

    fun resetCalibration() = viewModelScope.launch {
        settingsRepo.resetCalibration()
    }

    override fun onCleared() {
        super.onCleared()
        cameraController.shutdown()
        handEngine.close()
    }
}
