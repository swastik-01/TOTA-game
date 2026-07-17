# TOTA (Think Out of the App)

TOTA is a minimalist, premium Android puzzle game where levels cannot be solved by tapping or interacting with the screen. Instead, players must solve puzzles by modifying their device's physical/system state outside the application. 

The game reads hardware sensors and OS signals—such as system brightness, Airplane mode, volume, dark mode, device charging state, accelerometer shake, system date, orientation, and rotation lock—to validate level-completion rules.

---

## 📥 Direct APK Download

You can download the compiled and signed release APK directly from the GitHub releases:
👉 **[Download TOTA APK (v0.1.0)](https://github.com/swastik-01/TOTA-game/releases/download/v0.1.0/TOTA-android-v0.1.0-signed.apk)**

*(Or browse all releases and version history in the [GitHub Releases](https://github.com/swastik-01/TOTA-game/releases) page).*

---


## 🎮 Concept & Gameplay Mechanics

The core philosophy of TOTA is **out-of-the-app execution**. The game operates on a minimalist layout, presenting a cryptic clue for each level. The player must deduce which physical setting on their phone matches the clue and modify it.

### Puzzles & System Signals Matrix

The game ships with **16 levels** (Level 7 is conditionally loaded only if an accelerometer is available on the device). Below is the complete catalog of levels, clues, required states, and hints:

| Level | Clue | Target State / Condition Type | Clue Interpretation & Solution |
| :---: | :--- | :--- | :--- |
| **1** | *"It's too bright in here."* | `BRIGHTNESS_LOW` | Lower system brightness to its absolute minimum (≤ 5%). |
| **2** | *"Cut the signal."* | `AIRPLANE_ON` | Turn on Airplane mode. |
| **3** | *"I'm starving."* | `CHARGING` | Plug the device into a charger. |
| **4** | *"Look away. Give me some privacy."* | `APP_RETURNED` | Press Home/Recents, leave the app for > 650ms, then return. |
| **5** | *"Turn it up to 11."* | `VOLUME_MAX` | Raise system media volume to maximum. |
| **6** | *"We need to go back."* | `DATE_YESTERDAY` | Set the system date to yesterday (or earlier) relative to first launch. |
| **7** | *"Shake it off."* | `SHAKE` | Shake the physical device sharply. *(Automatically skipped if no accelerometer exists)* |
| **8** | *"Join the dark side."* | `DARK_MODE` | Turn on system-wide Dark Mode. |
| **9** | *"Total silence."* | `VOLUME_MIN` | Lower media volume to zero. |
| **10** | *"Sideways thinking."* | `LANDSCAPE` | Rotate the device into landscape orientation. |
| **11** | *"Hold that thought."* | `ROTATION_LOCK_ON` | Turn system rotation lock ON. |
| **12** | *"Let the world move again."* | `ROTATION_LOCK_OFF` | Turn system rotation lock OFF. |
| **13** | *"Show me everything."* | `BRIGHTNESS_HIGH` | Raise system brightness to maximum (≥ 95%). |
| **14** | *"Come back online."* | `AIRPLANE_OFF` | Turn Airplane mode OFF. |
| **15** | *"Face forward."* | `PORTRAIT` | Rotate the device back into portrait orientation. |
| **16** | *"Bring back the light."* | `LIGHT_MODE` | Turn system-wide Dark Mode OFF. |

---

## 🏗️ Architecture & Component Design

The project is a native Android application built in Java, using a single-activity architecture, a custom Canvas UI, and no heavy external game engines or frameworks.

```mermaid
graph TD
    MA[MainActivity] --> SR[SystemSignalReader]
    MA --> GC[GameController]
    MA --> GV[GameView]
    GC --> GP[GameProgress]
    GC --> PC[PuzzleCatalog]
    GC --> RG[RewardGateway]
    SR --> DS[DeviceSignals]
    MA -.-> PE[PuzzleEvaluator]
```

### 1. The Controller & State Management
*   **[MainActivity](file:///d:/Games_mobile_app/app/src/main/java/com/outofbounds/MainActivity.java)**:
    *   Acts as the central orchestrator, managing the lifecycle and hardware events.
    *   Runs a high-precision periodic polling handler task every **250ms** to read hardware status and evaluate the active level rules.
    *   Intercepts physical volume button clicks (`dispatchKeyEvent`) to refresh signals instantly instead of waiting for the next polling interval.
    *   Tracks application focus and background intervals using `SystemClock.elapsedRealtime()` during `onPause`/`onResume` transitions.
*   **[GameController](file:///d:/Games_mobile_app/app/src/main/java/com/outofbounds/GameController.java)**:
    *   Coordinates level transitions (`previous()`, `next()`), manages hint state, tracks developer-mode overrides, and triggers solves.
*   **[GameProgress](file:///d:/Games_mobile_app/app/src/main/java/com/outofbounds/GameProgress.java)**:
    *   Persists completed levels, unlocked hints, developer mode state, and first-launch timestamps using private `SharedPreferences` ("out_of_bounds_progress").

### 2. The Logic Engine
*   **[SystemSignalReader](file:///d:/Games_mobile_app/app/src/main/java/com/outofbounds/SystemSignalReader.java)**:
    *   Bridges the OS API surfaces into a unified struct.
    *   Reads display brightness (`Settings.System.SCREEN_BRIGHTNESS`), Airplane mode (`Settings.Global.AIRPLANE_MODE_ON`), audio streams (`AudioManager.STREAM_MUSIC`), screen orientation, system date, and rotation lock configurations (`Settings.System.ACCELEROMETER_ROTATION`).
    *   Uses a dynamic `BroadcastReceiver` tracking `Intent.ACTION_BATTERY_CHANGED` to retrieve charger insertion status.
    *   Catches security exceptions gracefully if an OEM policy blocks specific global read operations.
*   **[PuzzleEvaluator](file:///d:/Games_mobile_app/app/src/main/java/com/outofbounds/PuzzleEvaluator.java)**:
    *   Decouples puzzle definitions from execution.
    *   Contains pure function checks to evaluate if the fields in `DeviceSignals` satisfy the active puzzle's `ConditionType`.

### 3. High-Performance Canvas Rendering
*   **[GameView](file:///d:/Games_mobile_app/app/src/main/java/com/outofbounds/GameView.java)**:
    *   A custom `View` rendering directly onto the screen `Canvas`.
    *   Implements smooth gradients, glowing radial center auras, solved-state flash animations, and high-fidelity tech corner brackets.
    *   Contains built-in density-aware (`dp` / `scaled`) text and spacing layout tools.
    *   Calculates vector boundary overlays and handles manual touch events (`onTouchEvent`) to map user taps directly onto dynamic canvas buttons (`PREV`, `HINT`, `NEXT`, `RESET`).
*   **Accessibility (`GameAccessibilityNodeProvider`)**:
    *   An override of `AccessibilityNodeProvider` creating virtual view nodes for screen readers (like TalkBack) and automated test drivers (like UIAutomator), ensuring buttons on the canvas are accessible.

### 4. Build Variants & Reward System
TOTA uses Android's build variant directories (`src/debug` vs `src/release`) to compile different versions of the helper [BuildMode](file:///d:/Games_mobile_app/app/src/release/java/com/outofbounds/BuildMode.java) class:
*   **Debug Build (`src/debug`)**:
    *   Provides developer override utilities.
    *   Injects a `DebugRewardGateway` allowing players to reveal hints instantly without verification.
*   **Release Build (`src/release`)**:
    *   Injects a `FreeHintRewardGateway` simulating standard rewarded gateways. This abstraction makes it trivial to plug in real Google Play Billing or Google AdMob SDK configurations for store deployment.

---

## 🛠️ Compilation & Local Build Instructions

### Prerequisites
*   Java Development Kit (JDK) 17
*   Android SDK 36 (configured path in `local.properties` or `$env:ANDROID_HOME`)

### Command-Line Compilation
TOTA uses Gradle. Windows and UNIX wrappers are included.

```powershell
# Run Unit Tests
.\gradlew.bat test

# Run Lint Analysis
.\gradlew.bat lintDebug

# Build Debug APK (outputs to app/build/outputs/apk/debug/app-debug.apk)
.\gradlew.bat assembleDebug

# Build Unsigned Release APK & AAB
.\gradlew.bat assembleRelease bundleRelease
```

### Automation Distribution Signing
To compile, sign, and build release-ready artifacts, a helper PowerShell script is located under `scripts/build-distribution.ps1`:

```powershell
.\scripts\build-distribution.ps1 -VersionName "0.1.0"
```

*   **Behavior**: Generates a secure release keystore (`private/tota-release.keystore`) if missing, builds the release variant, signs the resulting APK using `apksigner`, signs the Android App Bundle (AAB) using `jarsigner`, and places the final outputs inside the `/dist` directory.

---

## 📋 Release Checklist & Testing Guidelines

Before pushing to production or releasing updates via the Google Play Console:

1.  **Version Validation**: Update the `versionCode` and `versionName` variables inside [app/build.gradle](file:///d:/Games_mobile_app/app/build.gradle).
2.  **Lint Check**: Run `.\gradlew.bat lintDebug` to verify no new API violations or layout constraints are introduced.
3.  **Unit Tests**: Run `.\gradlew.bat test` to verify catalog consistency, solved condition boundary logic, and progress reset functionality.
4.  **Hardware Verification**: Verify sensor readings across multiple hardware brands (e.g., Samsung OneUI, Google Pixel, Xiaomi MIUI) because system signals like Airplane Mode and Auto-Rotate lock can vary by OEM.
5.  **TalkBack Compliance**: Navigate through the canvas controls using Android's TalkBack service to confirm accessibility titles and content descriptions are correctly read.
