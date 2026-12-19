package com.christech.airtouch.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "airtouch_settings")

enum class PerformanceProfile(val targetFps: Int, val inferenceIntervalMs: Long, val label: String) {
    LOW_POWER(targetFps = 12, inferenceIntervalMs = 83L, label = "Low Power (12 FPS)"),
    BALANCED(targetFps = 15, inferenceIntervalMs = 66L, label = "Balanced (15 FPS)"),
    HIGH_RESPONSIVENESS(targetFps = 20, inferenceIntervalMs = 50L, label = "Responsive (20 FPS)")
}

enum class ConfigurableAction(val label: String) {
    NONE("None"),
    BACK("Back Navigation"),
    PAUSE_RESUME("Pause / Resume Tracking"),
    SCROLL_MODE("Toggle Scroll Mode"),
    EMERGENCY_STOP("Emergency Stop")
}

data class CalibrationData(
    val minX: Float = 0.2f,
    val maxX: Float = 0.8f,
    val minY: Float = 0.2f,
    val maxY: Float = 0.8f,
    val referenceHandScale: Float = 0.28f, // Estimated hand bounding-box width at ~5 cm
    val isCalibrated: Boolean = false
)

data class AirTouchSettings(
    val onboardingCompleted: Boolean = false,
    val cursorSensitivity: Float = 1.4f,
    val cursorSmoothing: Float = 0.35f,
    val scrollSensitivity: Float = 1.2f,
    val pinchThreshold: Float = 0.055f,
    val openHandAction: ConfigurableAction = ConfigurableAction.BACK,
    val fistAction: ConfigurableAction = ConfigurableAction.PAUSE_RESUME,
    val performanceProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val showDebugOverlay: Boolean = true,
    val calibration: CalibrationData = CalibrationData()
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CURSOR_SENSITIVITY = floatPreferencesKey("cursor_sensitivity")
        val CURSOR_SMOOTHING = floatPreferencesKey("cursor_smoothing")
        val SCROLL_SENSITIVITY = floatPreferencesKey("scroll_sensitivity")
        val PINCH_THRESHOLD = floatPreferencesKey("pinch_threshold")
        val OPEN_HAND_ACTION = stringPreferencesKey("open_hand_action")
        val FIST_ACTION = stringPreferencesKey("fist_action")
        val PERFORMANCE_PROFILE = stringPreferencesKey("performance_profile")
        val SHOW_DEBUG_OVERLAY = booleanPreferencesKey("show_debug_overlay")
        val CAL_MIN_X = floatPreferencesKey("cal_min_x")
        val CAL_MAX_X = floatPreferencesKey("cal_max_x")
        val CAL_MIN_Y = floatPreferencesKey("cal_min_y")
        val CAL_MAX_Y = floatPreferencesKey("cal_max_y")
        val CAL_HAND_SCALE = floatPreferencesKey("cal_hand_scale")
        val CAL_IS_CALIBRATED = booleanPreferencesKey("cal_is_calibrated")
    }

    val settingsFlow: Flow<AirTouchSettings> = context.dataStore.data.map { prefs ->
        AirTouchSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            cursorSensitivity = prefs[Keys.CURSOR_SENSITIVITY] ?: 1.4f,
            cursorSmoothing = prefs[Keys.CURSOR_SMOOTHING] ?: 0.35f,
            scrollSensitivity = prefs[Keys.SCROLL_SENSITIVITY] ?: 1.2f,
            pinchThreshold = prefs[Keys.PINCH_THRESHOLD] ?: 0.055f,
            openHandAction = prefs[Keys.OPEN_HAND_ACTION]?.let {
                runCatching { ConfigurableAction.valueOf(it) }.getOrNull()
            } ?: ConfigurableAction.BACK,
            fistAction = prefs[Keys.FIST_ACTION]?.let {
                runCatching { ConfigurableAction.valueOf(it) }.getOrNull()
            } ?: ConfigurableAction.PAUSE_RESUME,
            performanceProfile = prefs[Keys.PERFORMANCE_PROFILE]?.let {
                runCatching { PerformanceProfile.valueOf(it) }.getOrNull()
            } ?: PerformanceProfile.BALANCED,
            showDebugOverlay = prefs[Keys.SHOW_DEBUG_OVERLAY] ?: true,
            calibration = CalibrationData(
                minX = prefs[Keys.CAL_MIN_X] ?: 0.2f,
                maxX = prefs[Keys.CAL_MAX_X] ?: 0.8f,
                minY = prefs[Keys.CAL_MIN_Y] ?: 0.2f,
                maxY = prefs[Keys.CAL_MAX_Y] ?: 0.8f,
                referenceHandScale = prefs[Keys.CAL_HAND_SCALE] ?: 0.28f,
                isCalibrated = prefs[Keys.CAL_IS_CALIBRATED] ?: false
            )
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updateSensitivity(cursor: Float, smoothing: Float, scroll: Float) {
        context.dataStore.edit {
            it[Keys.CURSOR_SENSITIVITY] = cursor.coerceIn(0.5f, 3.0f)
            it[Keys.CURSOR_SMOOTHING] = smoothing.coerceIn(0.05f, 0.9f)
            it[Keys.SCROLL_SENSITIVITY] = scroll.coerceIn(0.5f, 3.0f)
        }
    }

    suspend fun updatePinchThreshold(threshold: Float) {
        context.dataStore.edit {
            it[Keys.PINCH_THRESHOLD] = threshold.coerceIn(0.02f, 0.12f)
        }
    }

    suspend fun updateGestureActions(openHand: ConfigurableAction, fist: ConfigurableAction) {
        context.dataStore.edit {
            it[Keys.OPEN_HAND_ACTION] = openHand.name
            it[Keys.FIST_ACTION] = fist.name
        }
    }

    suspend fun updatePerformanceProfile(profile: PerformanceProfile) {
        context.dataStore.edit { it[Keys.PERFORMANCE_PROFILE] = profile.name }
    }

    suspend fun updateCalibration(calibration: CalibrationData) {
        context.dataStore.edit {
            it[Keys.CAL_MIN_X] = calibration.minX
            it[Keys.CAL_MAX_X] = calibration.maxX
            it[Keys.CAL_MIN_Y] = calibration.minY
            it[Keys.CAL_MAX_Y] = calibration.maxY
            it[Keys.CAL_HAND_SCALE] = calibration.referenceHandScale
            it[Keys.CAL_IS_CALIBRATED] = calibration.isCalibrated
        }
    }

    suspend fun resetCalibration() {
        updateCalibration(CalibrationData())
    }
}
