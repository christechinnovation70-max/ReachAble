package com.christech.airtouch.ui.screens

import android.view.ViewGroup
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.christech.airtouch.camera.CameraMetrics
import com.christech.airtouch.gesture.GestureResult
import com.christech.airtouch.interaction.VirtualCursorState
import com.christech.airtouch.settings.CalibrationData
import com.christech.airtouch.ui.components.AirTouchCard
import com.christech.airtouch.ui.components.AirTouchTopBar
import com.christech.airtouch.ui.components.MetricRow
import com.christech.airtouch.ui.components.StatusPill
import com.christech.airtouch.ui.theme.AccentCyan
import com.christech.airtouch.ui.theme.AccentTeal
import com.christech.airtouch.ui.theme.BgDark
import com.christech.airtouch.ui.theme.StatusError
import com.christech.airtouch.ui.theme.StatusSuccess
import com.christech.airtouch.ui.theme.StatusWarning
import com.christech.airtouch.ui.theme.TextPrimary
import com.christech.airtouch.ui.theme.TextSecondary
import com.christech.airtouch.vision.HandTrackingState

@Composable
fun DashboardScreen(
    accessibilityConnected: Boolean,
    emergencyStopped: Boolean,
    cameraMetrics: CameraMetrics,
    handState: HandTrackingState,
    cursorState: VirtualCursorState,
    isPaused: Boolean,
    isScrollMode: Boolean,
    onTogglePause: () -> Unit,
    onToggleScrollMode: () -> Unit,
    onEmergencyStop: () -> Unit,
    onClearEmergencyStop: () -> Unit,
    onNavigate: (String) -> Unit
) {
    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "CHRISTECH AIRTOUCH") }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    label = if (accessibilityConnected) "Accessibility ON" else "Accessibility OFF",
                    color = if (accessibilityConnected) StatusSuccess else StatusError,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    label = if (cameraMetrics.isRunning) "Camera ${cameraMetrics.currentFps.toInt()} FPS" else "Camera Idle",
                    color = if (cameraMetrics.isRunning) AccentCyan else StatusWarning,
                    modifier = Modifier.weight(1f)
                )
            }

            if (emergencyStopped) {
                AirTouchCard {
                    Text("EMERGENCY STOP ACTIVE", color = StatusError, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("All gesture dispatches are blocked.", color = TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onClearEmergencyStop, modifier = Modifier.fillMaxWidth()) {
                        Text("Resume AIRTOUCH")
                    }
                }
            }

            AirTouchCard {
                Text("Live Status", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                Spacer(modifier = Modifier.height(8.dp))
                MetricRow("Hand Detected", if (handState.isHandDetected) "Yes (${(handState.confidence * 100).toInt()}%)" else "No")
                MetricRow("Active Gesture", cursorState.activeGesture.name)
                MetricRow("Proximity Zone", cursorState.proximityZone.label)
                MetricRow("Control State", if (isPaused) "Paused" else if (isScrollMode) "Scroll Mode" else "Cursor Mode")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onTogglePause, modifier = Modifier.weight(1f)) {
                    Text(if (isPaused) "Resume" else "Pause")
                }
                OutlinedButton(onClick = onToggleScrollMode, modifier = Modifier.weight(1f)) {
                    Text(if (isScrollMode) "Cursor Mode" else "Scroll Mode")
                }
            }

            Button(
                onClick = onEmergencyStop,
                colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("EMERGENCY STOP", color = Color.White, fontWeight = FontWeight.Bold)
            }

            AirTouchCard {
                Text("Quick Use-Case Presets", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onApplyPreset(1.2f, 0.30f, 1.6f) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Reading") }
                    OutlinedButton(
                        onClick = { onApplyPreset(1.6f, 0.40f, 1.4f) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Kitchen") }
                    OutlinedButton(
                        onClick = { onApplyPreset(1.0f, 0.25f, 1.0f) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Precision") }
                }
            }

            AirTouchCard {
                Text("Controls & Tools", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onNavigate("live_tracking") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Live Camera Tracking")
                    }
                    OutlinedButton(onClick = { onNavigate("calibration") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Guided Calibration (~5 cm Zone)")
                    }
                    OutlinedButton(onClick = { onNavigate("gesture_config") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Gesture Configuration")
                    }
                    OutlinedButton(onClick = { onNavigate("sensitivity") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Sensitivity & Smoothing")
                    }
                    OutlinedButton(onClick = { onNavigate("performance") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Performance Monitor")
                    }
                    OutlinedButton(onClick = { onNavigate("accessibility_setup") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Accessibility Setup")
                    }
                    OutlinedButton(onClick = { onNavigate("user_guide") }, modifier = Modifier.fillMaxWidth()) {
                        Text("User Guide & Gestures (README)")
                    }
                    OutlinedButton(onClick = { onNavigate("troubleshooting") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Troubleshooting")
                    }
                    OutlinedButton(onClick = { onNavigate("privacy_about") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Privacy & About")
                    }
                }
            }
        }
    }
}

@Composable
fun LiveTrackingScreen(
    handState: HandTrackingState,
    gestureResult: GestureResult,
    cameraMetrics: CameraMetrics,
    onStartCamera: (androidx.lifecycle.LifecycleOwner, PreviewView) -> Unit,
    onStopCamera: () -> Unit,
    onBack: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            onStopCamera()
        }
    }

    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Live Camera Tracking", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            scaleType = PreviewView.ScaleType.FIT_CENTER
                            previewViewRef = this
                            onStartCamera(lifecycleOwner, this)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Landmark overlay
                Canvas(modifier = Modifier.fillMaxSize()) {
                    handState.landmarks.forEachIndexed { index, pt ->
                        val color = if (index == 8) AccentCyan else if (index == 4) AccentTeal else Color.White
                        drawCircle(
                            color = color,
                            radius = if (index == 8 || index == 4) 10f else 5f,
                            center = Offset(pt.x * size.width, pt.y * size.height)
                        )
                    }
                }
            }

            AirTouchCard {
                MetricRow("FPS / Inference", "${cameraMetrics.currentFps.toInt()} FPS / ${handState.inferenceTimeMs} ms")
                MetricRow("Gesture", "${gestureResult.stableGesture.name} (raw: ${gestureResult.rawGesture.name})")
                MetricRow("Pinch Distance", String.format("%.3f", gestureResult.pinchDistance))
                MetricRow("Hand Scale (~5 cm)", String.format("%.3f", handState.handScale))
                if (handState.errorMessage != null) {
                    Text(handState.errorMessage, color = StatusError, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun CalibrationScreen(
    handState: HandTrackingState,
    currentCalibration: CalibrationData,
    onSaveCalibration: (CalibrationData) -> Unit,
    onResetCalibration: () -> Unit,
    onBack: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var minX by remember { mutableStateOf(currentCalibration.minX) }
    var maxX by remember { mutableStateOf(currentCalibration.maxX) }
    var minY by remember { mutableStateOf(currentCalibration.minY) }
    var maxY by remember { mutableStateOf(currentCalibration.maxY) }
    var refScale by remember { mutableStateOf(currentCalibration.referenceHandScale) }

    val prompts = listOf(
        "Step 1/4: Hold your index finger at the TOP-LEFT of your comfortable ~5 cm air zone.",
        "Step 2/4: Hold your index finger at the BOTTOM-RIGHT of your comfortable ~5 cm air zone.",
        "Step 3/4: Hold your open hand steady at ~5 cm above the screen to record reference scale.",
        "Calibration Complete! Review and save your adaptive mapping."
    )

    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Adaptive Calibration", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AirTouchCard {
                    Text("Guided ~5 cm Zone Calibration", fontWeight = FontWeight.Bold, color = AccentCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(prompts[step.coerceIn(0, 3)], color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Limitation: Monocular front cameras cannot measure exact metric distance. This calibration estimates your ~5 cm zone using relative hand bounding-box scale.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                AirTouchCard {
                    MetricRow("Hand Detected", if (handState.isHandDetected) "Yes" else "No")
                    MetricRow("Index Tip", handState.indexTip?.let { String.format("(%.2f, %.2f)", it.x, it.y) } ?: "N/A")
                    MetricRow("Current Scale", String.format("%.3f", handState.handScale))
                    MetricRow("Bounds X", String.format("%.2f .. %.2f", minX, maxX))
                    MetricRow("Bounds Y", String.format("%.2f .. %.2f", minY, maxY))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step < 3) {
                    Button(
                        onClick = {
                            val tip = handState.indexTip
                            when (step) {
                                0 -> if (tip != null) {
                                    minX = tip.x.coerceIn(0.05f, 0.45f)
                                    minY = tip.y.coerceIn(0.05f, 0.45f)
                                    step = 1
                                }
                                1 -> if (tip != null) {
                                    maxX = tip.x.coerceIn(0.55f, 0.95f)
                                    maxY = tip.y.coerceIn(0.55f, 0.95f)
                                    step = 2
                                }
                                2 -> {
                                    if (handState.handScale > 0.05f) {
                                        refScale = handState.handScale
                                    }
                                    step = 3
                                }
                            }
                        },
                        enabled = handState.isHandDetected,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Capture Step ${step + 1}")
                    }
                } else {
                    Button(
                        onClick = {
                            onSaveCalibration(
                                CalibrationData(
                                    minX = minX,
                                    maxX = maxX,
                                    minY = minY,
                                    maxY = maxY,
                                    referenceHandScale = refScale,
                                    isCalibrated = true
                                )
                            )
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Calibration")
                    }
                }
                OutlinedButton(
                    onClick = {
                        onResetCalibration()
                        step = 0
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset to Defaults")
                }
            }
        }
    }
}
