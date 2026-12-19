# HD Professional Camera

Android camera app prototype with a dark professional-camera interface.

## Features
- Camera preview with front/back switching
- Photo capture and video recording
- Zoom and exposure controls where supported by the device
- Pro, Photo, Video, Night and Timelapse interface modes
- Android WebView wrapper project

## Build APK
1. Open this repository in Android Studio.
2. Install Android SDK Platform 35 when prompted.
3. Wait for Gradle sync.
4. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

The debug APK is normally generated at `app/build/outputs/apk/debug/app-debug.apk`.

**Limitations:** Actual 4K/60 FPS, torch, zoom and exposure capabilities depend on the phone hardware and Android WebView. The app requests high-resolution capture but cannot force unsupported camera modes.
