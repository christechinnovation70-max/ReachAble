# CHRISTECH AIRTOUCH

Native Android touchless mid-air interaction application built with **Kotlin**, **Jetpack Compose**, **CameraX**, **MediaPipe Hand Landmarker**, **DataStore**, and **Android AccessibilityService**.

## Core Capabilities

- **100% Offline**: All camera frames are processed locally in memory and immediately released.
- **Virtual Cursor**: Index finger tracking with EMA smoothing, adaptive calibration, and sensitivity controls.
- **Core Gestures**:
  - **Point**: Move virtual cursor / vertical scroll (in Scroll Mode).
  - **Pinch**: Tap / click at cursor position.
  - **Open Hand**: Configurable action (default: Back Navigation).
  - **Fist**: Configurable action (default: Pause / Resume).
- **Accessibility Integration**: Uses `AirTouchAccessibilityService` (`dispatchGesture` & `GLOBAL_ACTION_BACK`) with explicit user enablement and an **Emergency Stop**.
- **Target Hardware**: Optimized for **ARMv7 (`armeabi-v7a`)**, **2 GB RAM**, **Android 13** (320×240 CameraX `STRATEGY_KEEP_ONLY_LATEST`, configurable 12/15/20 FPS profiles).

## Project Structure

- `app/src/main/java/com/christech/airtouch/camera/` — `CameraFrameController` (CameraX)
- `app/src/main/java/com/christech/airtouch/vision/` — `HandLandmarkerEngine` (MediaPipe Tasks Vision)
- `app/src/main/java/com/christech/airtouch/gesture/` — `GestureClassifier` (debounced state machine & cooldown)
- `app/src/main/java/com/christech/airtouch/calibration/` — `CoordinateMapper` (adaptive mapping & ~5 cm proximity heuristic)
- `app/src/main/java/com/christech/airtouch/interaction/` — `CursorController` (smoothing, scroll, pause)
- `app/src/main/java/com/christech/airtouch/accessibility/` — `AirTouchAccessibilityService`
- `app/src/main/java/com/christech/airtouch/settings/` — `SettingsRepository` (Jetpack DataStore)
- `app/src/main/java/com/christech/airtouch/ui/` — Jetpack Compose dark theme & all 12 screens
- `app/src/test/java/com/christech/airtouch/` — Unit tests for gesture classification, coordinate mapping, and cursor control

## Prerequisites & Model Asset

1. **Android Studio** (Koala / Ladybug or newer) with **JDK 17** and **Android SDK 34** (`targetSdk 33`, `minSdk 26`).
2. Download MediaPipe's `hand_landmarker.task` model from Google MediaPipe Solutions and place it at:
   `app/src/main/assets/hand_landmarker.task`

## Build & Test Commands

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build Release APK (configure signingConfig in app/build.gradle.kts)
./gradlew assembleRelease
```

## Known Limitations

1. **Monocular ~5 cm Depth Estimation**: A single front-facing RGB camera cannot measure true metric distance. The ~5 cm zone is estimated heuristically using relative hand bounding-box scale against the user's calibrated reference.
2. **ARMv7 / 2 GB RAM**: Continuous camera + MediaPipe inference can cause thermal throttling; use the **Balanced (15 FPS)** or **Low Power (12 FPS)** profile in Performance Monitor.
3. **Android Security Boundaries**: `AccessibilityService` cannot interact with protected system dialogs or secure windows (`FLAG_SECURE`).
