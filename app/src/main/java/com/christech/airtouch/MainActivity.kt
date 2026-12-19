package com.christech.airtouch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.christech.airtouch.gesture.AirGesture
import com.christech.airtouch.interaction.VirtualCursorState
import com.christech.airtouch.ui.screens.AccessibilitySetupScreen
import com.christech.airtouch.ui.screens.CalibrationScreen
import com.christech.airtouch.ui.screens.DashboardScreen
import com.christech.airtouch.ui.screens.GestureConfigScreen
import com.christech.airtouch.ui.screens.LiveTrackingScreen
import com.christech.airtouch.ui.screens.OnboardingScreen
import com.christech.airtouch.ui.screens.PerformanceMonitorScreen
import com.christech.airtouch.ui.screens.PermissionsScreen
import com.christech.airtouch.ui.screens.PrivacyAboutScreen
import com.christech.airtouch.ui.screens.SensitivityScreen
import com.christech.airtouch.ui.screens.SplashScreen
import com.christech.airtouch.ui.screens.TroubleshootingScreen
import com.christech.airtouch.ui.screens.UserGuideScreen
import com.christech.airtouch.ui.theme.AccentCyan
import com.christech.airtouch.ui.theme.AccentTeal
import com.christech.airtouch.ui.theme.ChristechAirTouchTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AirTouchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChristechAirTouchTheme {
                AirTouchApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun AirTouchApp(viewModel: AirTouchViewModel) {
    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cameraMetrics by viewModel.cameraMetrics.collectAsStateWithLifecycle()
    val handState by viewModel.handState.collectAsStateWithLifecycle()
    val gestureResult by viewModel.gestureResult.collectAsStateWithLifecycle()
    val cursorState by viewModel.cursorState.collectAsStateWithLifecycle()
    val accessibilityConnected by viewModel.accessibilityConnected.collectAsStateWithLifecycle()
    val emergencyStopped by viewModel.emergencyStopped.collectAsStateWithLifecycle()
    val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
    val isScrollMode by viewModel.isScrollMode.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                viewModel.updateScreenSize(size.width.toFloat(), size.height.toFloat())
            }
    ) {
        NavHost(navController = navController, startDestination = "splash") {
            composable("splash") {
                SplashScreen(
                    onboardingCompleted = settings.onboardingCompleted,
                    onNavigateNext = { completed ->
                        val dest = if (completed) "dashboard" else "onboarding"
                        navController.navigate(dest) {
                            popUpTo("splash") { inclusive = true }
                        }
                    }
                )
            }
            composable("onboarding") {
                OnboardingScreen(onContinue = { navController.navigate("permissions") })
            }
            composable("permissions") {
                PermissionsScreen(onGranted = { navController.navigate("accessibility_setup") })
            }
            composable("accessibility_setup") {
                AccessibilitySetupScreen(
                    isConnected = accessibilityConnected,
                    onContinue = {
                        viewModel.completeOnboarding()
                        navController.navigate("dashboard") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable("dashboard") {
                DashboardScreen(
                    accessibilityConnected = accessibilityConnected,
                    emergencyStopped = emergencyStopped,
                    cameraMetrics = cameraMetrics,
                    handState = handState,
                    cursorState = cursorState,
                    isPaused = isPaused,
                    isScrollMode = isScrollMode,
                    onTogglePause = { viewModel.togglePause() },
                    onToggleScrollMode = { viewModel.toggleScrollMode() },
                    onEmergencyStop = { viewModel.triggerEmergencyStop() },
                    onClearEmergencyStop = { viewModel.clearEmergencyStop() },
                    onApplyPreset = { c, s, sc -> viewModel.updateSensitivity(c, s, sc) },
                    onNavigate = { route -> navController.navigate(route) }
                )
            }
            composable("live_tracking") {
                LiveTrackingScreen(
                    handState = handState,
                    gestureResult = gestureResult,
                    cameraMetrics = cameraMetrics,
                    onStartCamera = { owner, preview -> viewModel.startTracking(owner, preview) },
                    onStopCamera = { viewModel.stopTracking() },
                    onBack = { navController.popBackStack() }
                )
            }
            composable("calibration") {
                CalibrationScreen(
                    handState = handState,
                    currentCalibration = settings.calibration,
                    onSaveCalibration = { viewModel.saveCalibration(it) },
                    onResetCalibration = { viewModel.resetCalibration() },
                    onBack = { navController.popBackStack() }
                )
            }
            composable("gesture_config") {
                GestureConfigScreen(
                    settings = settings,
                    onSaveActions = { open, fist -> viewModel.updateGestureActions(open, fist) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable("sensitivity") {
                SensitivityScreen(
                    settings = settings,
                    onSaveSensitivity = { c, s, sc -> viewModel.updateSensitivity(c, s, sc) },
                    onSavePinchThreshold = { viewModel.updatePinchThreshold(it) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable("performance") {
                PerformanceMonitorScreen(
                    settings = settings,
                    cameraMetrics = cameraMetrics,
                    handState = handState,
                    onSelectProfile = { viewModel.updatePerformanceProfile(it) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable("user_guide") {
                UserGuideScreen(onBack = { navController.popBackStack() })
            }
            composable("troubleshooting") {
                TroubleshootingScreen(onBack = { navController.popBackStack() })
            }
            composable("privacy_about") {
                PrivacyAboutScreen(onBack = { navController.popBackStack() })
            }
        }

        VirtualCursorOverlay(cursorState = cursorState)
    }
}

@Composable
fun VirtualCursorOverlay(cursorState: VirtualCursorState) {
    if (!cursorState.isVisible) return
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(cursorState.x, cursorState.y)
        val color = when (cursorState.activeGesture) {
            AirGesture.PINCH -> AccentTeal
            AirGesture.FIST -> Color.Red
            else -> AccentCyan
        }
        drawCircle(color = color.copy(alpha = 0.25f), radius = 28f, center = center)
        drawCircle(color = color, radius = 16f, center = center, style = Stroke(width = 4f))
        drawCircle(color = Color.White, radius = 5f, center = center)
    }
}
