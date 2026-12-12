# iOS 26 Launcher & System Suite

Kotlin / Jetpack Compose Android app: launcher, lock screen + AOD, Dynamic Island,
Control Center, Notification Center, gesture overlays and an iOS-style customizer.

## Build (no Android Studio needed)
Push this folder to a GitHub repository (branch `main` or `master`). The workflow in
`.github/workflows/build-apk.yml` builds and uploads `ios26-suite-apk` containing
`app-debug.apk` and `app-release.apk` (release is signed with the debug key so it installs).

Local build: `gradle assembleDebug` with Gradle 8.9 and JDK 17. `gradle-wrapper.properties` is
included, but the binary `gradle-wrapper.jar` is not; run `gradle wrapper` once to create it.

## First run on the phone
1. Open **iOS Customizer** > **Permission Wizard** and work through the list.
2. Sideloaded APK on Android 13+: App info > three-dot menu > **Allow restricted settings**,
   then enable Accessibility and Notification Access.
3. Xiaomi / Redmi / HyperOS: allow "Display pop-up windows while running in the background" and
   "Show on lock screen" for this app (the wizard has a shortcut).
4. Set the system screen lock to None or Swipe (the suite draws its own lock screen above the keyguard).
5. Set the system navigation to gestures with the gesture line hidden, then enable the suite's
   home indicator under Gestures & Lock.
6. Set **iOS 26 Suite** as the default home app.

## Known platform limits
- Wi-Fi, mobile data, Bluetooth and airplane capsules open the system settings panels
  (Android blocks direct toggling for normal apps). Brightness, volume, flashlight, screen
  record, lock and timer are real controls.
- The island waveform is an animation, not audio analysis (Visualizer needs RECORD_AUDIO).
- Raise-to-wake on the AOD is an accelerometer heuristic and untuned.
- Island defaults are generic; calibrate X/Y/width/height/radius for your cutout.
- Weather uses the Open-Meteo public API and needs approximate location.
