package com.christech.airtouch.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.christech.airtouch.camera.CameraMetrics
import com.christech.airtouch.settings.AirTouchSettings
import com.christech.airtouch.settings.ConfigurableAction
import com.christech.airtouch.settings.PerformanceProfile
import com.christech.airtouch.ui.components.AirTouchCard
import com.christech.airtouch.ui.components.AirTouchTopBar
import com.christech.airtouch.ui.components.MetricRow
import com.christech.airtouch.ui.theme.AccentCyan
import com.christech.airtouch.ui.theme.BgDark
import com.christech.airtouch.ui.theme.StatusSuccess
import com.christech.airtouch.ui.theme.TextPrimary
import com.christech.airtouch.ui.theme.TextSecondary
import com.christech.airtouch.vision.HandTrackingState

@Composable
fun GestureConfigScreen(
    settings: AirTouchSettings,
    onSaveActions: (ConfigurableAction, ConfigurableAction) -> Unit,
    onBack: () -> Unit
) {
    var openHandAction by remember { mutableStateOf(settings.openHandAction) }
    var fistAction by remember { mutableStateOf(settings.fistAction) }

    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Gesture Configuration", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AirTouchCard {
                Text("Fixed Core Gestures", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                Spacer(modifier = Modifier.height(6.dp))
                Text("• Point (Index Finger): Move Cursor / Scroll", color = TextPrimary)
                Text("• Pinch (Thumb + Index): Tap / Click", color = TextPrimary)
            }

            AirTouchCard {
                Text("Open Hand Action", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                ConfigurableAction.entries.forEach { action ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = openHandAction == action,
                            onClick = { openHandAction = action }
                        )
                        Text(action.label, color = TextPrimary)
                    }
                }
            }

            AirTouchCard {
                Text("Fist Action", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                ConfigurableAction.entries.forEach { action ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = fistAction == action,
                            onClick = { fistAction = action }
                        )
                        Text(action.label, color = TextPrimary)
                    }
                }
            }

            Button(
                onClick = {
                    onSaveActions(openHandAction, fistAction)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Gesture Mapping")
            }
        }
    }
}

@Composable
fun SensitivityScreen(
    settings: AirTouchSettings,
    onSaveSensitivity: (Float, Float, Float) -> Unit,
    onSavePinchThreshold: (Float) -> Unit,
    onBack: () -> Unit
) {
    var cursorSens by remember { mutableFloatStateOf(settings.cursorSensitivity) }
    var smoothing by remember { mutableFloatStateOf(settings.cursorSmoothing) }
    var scrollSens by remember { mutableFloatStateOf(settings.scrollSensitivity) }
    var pinchThresh by remember { mutableFloatStateOf(settings.pinchThreshold) }

    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Sensitivity & Smoothing", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AirTouchCard {
                Text("Cursor Sensitivity: ${String.format("%.2fx", cursorSens)}", color = TextPrimary)
                Slider(value = cursorSens, onValueChange = { cursorSens = it }, valueRange = 0.5f..3.0f)

                Text("Cursor Smoothing (EMA Alpha): ${String.format("%.2f", smoothing)}", color = TextPrimary)
                Slider(value = smoothing, onValueChange = { smoothing = it }, valueRange = 0.05f..0.9f)

                Text("Scroll Sensitivity: ${String.format("%.2fx", scrollSens)}", color = TextPrimary)
                Slider(value = scrollSens, onValueChange = { scrollSens = it }, valueRange = 0.5f..3.0f)

                Text("Pinch Threshold: ${String.format("%.3f", pinchThresh)}", color = TextPrimary)
                Slider(value = pinchThresh, onValueChange = { pinchThresh = it }, valueRange = 0.02f..0.12f)
            }

            Button(
                onClick = {
                    onSaveSensitivity(cursorSens, smoothing, scrollSens)
                    onSavePinchThreshold(pinchThresh)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Apply Settings")
            }
        }
    }
}

@Composable
fun PerformanceMonitorScreen(
    settings: AirTouchSettings,
    cameraMetrics: CameraMetrics,
    handState: HandTrackingState,
    onSelectProfile: (PerformanceProfile) -> Unit,
    onBack: () -> Unit
) {
    val runtime = Runtime.getRuntime()
    val usedMemMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
    val maxMemMb = runtime.maxMemory() / (1024 * 1024)

    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Performance Monitor", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AirTouchCard {
                Text("Real-Time Telemetry", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                Spacer(modifier = Modifier.height(8.dp))
                MetricRow("Camera FPS", String.format("%.1f FPS", cameraMetrics.currentFps))
                MetricRow("Frame Latency", "${cameraMetrics.lastFrameLatencyMs} ms")
                MetricRow("MediaPipe Inference", "${handState.inferenceTimeMs} ms")
                MetricRow("Throttled Frames", "${cameraMetrics.droppedFrames}")
                MetricRow("JVM Heap Usage", "$usedMemMb MB / $maxMemMb MB")
            }

            AirTouchCard {
                Text("Performance Profile (2 GB RAM / ARMv7)", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                PerformanceProfile.entries.forEach { profile ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = settings.performanceProfile == profile,
                            onClick = { onSelectProfile(profile) }
                        )
                        Text(profile.label, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
fun UserGuideScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "User Guide & Gestures", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AirTouchCard {
                Text("1. The ~5 cm Air Zone", fontWeight = FontWeight.Bold, color = AccentCyan)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Hold your hand approximately 5 cm above the front-facing camera in even lighting. Run Guided Calibration once to match your natural hand size and reach.",
                    color = TextSecondary
                )
            }
            AirTouchCard {
                Text("2. Core Gestures", fontWeight = FontWeight.Bold, color = AccentCyan)
                Spacer(modifier = Modifier.height(6.dp))
                Text("• POINT (Index Finger): Move the virtual cursor. In Scroll Mode, move your finger up/down to scroll.", color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("• PINCH (Thumb + Index Tip): Tap / click at the cursor position. The cursor locks briefly during pinch to prevent mis-clicks.", color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("• OPEN HAND (All Fingers Extended): Triggers your configured action (default: Back Navigation).", color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("• FIST (Closed Hand): Triggers your configured action (default: Pause / Resume).", color = TextPrimary)
            }
            AirTouchCard {
                Text("3. Android 13+ Accessibility Setup", fontWeight = FontWeight.Bold, color = AccentCyan)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "If Accessibility is grayed out on a sideloaded APK: tap 'Open App Info' in Accessibility Setup → tap ⋮ (top-right) → 'Allow restricted settings' → then enable 'CHRISTECH AIRTOUCH Control' in Accessibility.",
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun TroubleshootingScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Troubleshooting", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AirTouchCard {
                Text("Hand Not Detected", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "• Ensure adequate front lighting.\n• Keep your hand ~5 cm above the front camera.\n• Avoid strong backlighting behind your hand.",
                    color = TextSecondary
                )
            }
            AirTouchCard {
                Text("Cursor Jitter or Drift", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "• Lower Cursor Smoothing alpha in Sensitivity Settings.\n• Re-run Guided Calibration for your natural hand position.",
                    color = TextSecondary
                )
            }
            AirTouchCard {
                Text("Taps / Scrolls Not Working", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "• Verify 'CHRISTECH AIRTOUCH Control' is enabled in Android Accessibility Settings.\n• Check that Emergency Stop is not active.",
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun PrivacyAboutScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Privacy & About", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AirTouchCard {
                Text("Privacy Guarantee", fontWeight = FontWeight.SemiBold, color = StatusSuccess)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "CHRISTECH AIRTOUCH operates 100% offline. Camera frames are processed in memory and immediately released. No video, images, or usage logs are stored or transmitted.",
                    color = TextSecondary
                )
            }
            AirTouchCard {
                Text("About CHRISTECH AIRTOUCH", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                Spacer(modifier = Modifier.height(6.dp))
                MetricRow("Version", "1.0.0")
                MetricRow("Target Architecture", "ARMv7 (armeabi-v7a) / Android 13")
                MetricRow("Vision Engine", "MediaPipe Hand Landmarker")
                MetricRow("Control API", "Android AccessibilityService")
            }
        }
    }
}
