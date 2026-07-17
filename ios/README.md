# TOTA iPhone Readiness

This Android repository cannot directly produce an iPhone `.ipa`. iOS needs a native Swift/SwiftUI target or a cross-platform rewrite, plus Xcode signing and distribution. The game design can move to iPhone, but a few OS-manipulation puzzles need platform-specific replacements because iOS exposes different public APIs.

## Recommended Port Strategy

Use a shared game-content layer and platform-specific signal readers:

- Shared: puzzle catalog, solve-state rules, hint stages, completion quotes, progress model.
- Android: keep the current Java `SystemSignalReader`.
- iOS: implement a Swift `DeviceSignalReader` using UIKit, CoreMotion, Network, and AVFoundation where public APIs allow it.

## iOS Capability Matrix

| Puzzle mechanic | iOS readiness | Notes |
| --- | --- | --- |
| Brightness low/high | Good | `UIScreen.main.brightness` can read brightness. |
| Charging / battery | Good | `UIDevice.isBatteryMonitoringEnabled`, `batteryLevel`, and `batteryState`. |
| App leave and return | Good | Use scene lifecycle foreground/background transitions. |
| Shake | Good | Use Core Motion accelerometer data or UIKit motion events. |
| Dark / light mode | Good | Use trait collection `userInterfaceStyle`. |
| Physical orientation | Good | Use `UIDevice.orientation` and view geometry changes. |
| Media volume | Partial | `AVAudioSession.outputVolume` can read current volume, but the user controls system volume. |
| System date changed | Partial | The app can compare current `Date()` against the first-launch baseline. Store-review wording should avoid encouraging harmful device changes. |
| Airplane mode exact toggle | Redesign | iOS public APIs do not expose a direct Airplane Mode flag. Use a no-network puzzle based on `NWPathMonitor`, or replace with Focus Mode / silent interaction if needed. |
| Rotation lock exact toggle | Redesign | iOS does not expose a direct rotation-lock state to normal apps. Use physical orientation, face-up/face-down, or a timed rotate-hold puzzle instead. |

## iOS Build Requirements

- macOS with Xcode.
- Apple Developer account for TestFlight/App Store distribution.
- Bundle ID suggestion: `com.tota.game`.
- App name: `TOTA`.
- Subtitle/marketing line: `Think Out of the App`.
- Icon: reuse the Android icon concept as a 1024x1024 App Store icon and app icon set.

## First iOS Milestone

1. Create SwiftUI single-screen prototype matching the current Android layout.
2. Port `PuzzleCatalog`, `PuzzleEvaluator`, and `CompletionQuotes` into Swift.
3. Implement iOS signal readers for brightness, battery, app return, shake, dark mode, orientation, volume, and date.
4. Replace Airplane Mode and rotation-lock levels with iOS-safe equivalents.
5. Test through TestFlight on at least three iPhone sizes before store submission.
