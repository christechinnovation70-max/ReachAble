package com.christech.airtouch.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.christech.airtouch.ui.components.AirTouchCard
import com.christech.airtouch.ui.components.AirTouchTopBar
import com.christech.airtouch.ui.components.StatusPill
import com.christech.airtouch.ui.theme.AccentCyan
import com.christech.airtouch.ui.theme.BgDark
import com.christech.airtouch.ui.theme.StatusError
import com.christech.airtouch.ui.theme.StatusSuccess
import com.christech.airtouch.ui.theme.StatusWarning
import com.christech.airtouch.ui.theme.TextPrimary
import com.christech.airtouch.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    onNavigateNext: (Boolean) -> Unit
) {
    LaunchedEffect(Unit) {
        delay(900L)
        onNavigateNext(onboardingCompleted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = null,
                tint = AccentCyan,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "CHRISTECH AIRTOUCH",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Offline Mid-Air Touchless Control",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun OnboardingScreen(onContinue: () -> Unit) {
    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Welcome to AIRTOUCH") }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AirTouchCard {
                    Text("How It Works (~5 cm Zone)", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Hold your index finger approximately 5 cm above the front camera. Move your finger to guide the virtual cursor.",
                        color = TextSecondary
                    )
                }
                AirTouchCard {
                    Text("Core Gestures", fontWeight = FontWeight.SemiBold, color = AccentCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("• Point: Move cursor / scroll", color = TextPrimary)
                    Text("• Pinch: Tap / click at cursor", color = TextPrimary)
                    Text("• Open Hand: Configurable action (e.g., Back)", color = TextPrimary)
                    Text("• Fist: Pause or Emergency Stop", color = TextPrimary)
                }
                AirTouchCard {
                    Text("100% Offline & Private", fontWeight = FontWeight.SemiBold, color = StatusSuccess)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "All camera frames are processed locally on your device. No video is recorded or uploaded.",
                        color = TextSecondary
                    )
                }
            }

            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue to Setup")
            }
        }
    }
}

@Composable
fun PermissionsScreen(onGranted: () -> Unit) {
    val context = LocalContext.current
    var hasCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCamera = granted
    }

    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Camera Permission") }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Front Camera Access Required",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "CHRISTECH AIRTOUCH uses your front camera locally to track your index finger and hand gestures. Frames are discarded immediately after inference.",
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                StatusPill(
                    label = if (hasCamera) "Camera Permission Granted" else "Camera Permission Required",
                    color = if (hasCamera) StatusSuccess else StatusWarning
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasCamera) {
                    Button(
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Camera Permission")
                    }
                }
                Button(
                    onClick = onGranted,
                    enabled = hasCamera,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Next: Accessibility Setup")
                }
            }
        }
    }
}

@Composable
fun AccessibilitySetupScreen(
    isConnected: Boolean,
    onContinue: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current

    Scaffold(
        containerColor = BgDark,
        topBar = { AirTouchTopBar(title = "Accessibility Service", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.AccessibilityNew,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Enable AIRTOUCH Control",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Android requires your explicit permission to dispatch tap, scroll, and back gestures. Open Accessibility Settings and enable 'CHRISTECH AIRTOUCH Control'.",
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                StatusPill(
                    label = if (isConnected) "Accessibility Service Connected" else "Service Disconnected",
                    color = if (isConnected) StatusSuccess else StatusError
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Android Accessibility Settings")
                }
                Button(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isConnected) "Go to Dashboard" else "Continue Anyway (View-Only)")
                }
            }
        }
    }
}
