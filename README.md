# VEXARA AI 3.0

Futuristic Bengali-first personal Android AI Control System built with Kotlin, Jetpack Compose (Material 3 Dark Navy & Cyan/Blue/Green/Orange/Purple Neon HUD), CameraX, Android `MediaProjection`, Room, DataStore, Android Keystore encryption, and Google Gemini API.

## Key Features

- **Owner-First Identity**: Built for **Numan** and addresses you as **"Numan boss"**.
- **Futuristic VEXARA 3.0 HUD**: Dark black/deep navy glassmorphism interface with subtle HUD grid, live top telemetry (connection status, battery %, current time, voice mode, Settings shortcut), and a large animated futuristic female VEXARA AI avatar with distinct Idle, Listening, Thinking, and Speaking states.
- **8 Dedicated Control Panels**:
  - **CHAT**: Core AI avatar, Start/Stop AI & Mic controls, live voice waveform, continuous loop toggle, and text/voice conversation.
  - **TRANSCRIPT**: Real-time recognized user speech monitor clearly separated from verified Gemini AI responses.
  - **LIVE CAMERA**: Permission-gated CameraX live viewfinder with front/back switch and Gemini multimodal photo analysis.
  - **SCREEN SHARE**: Android `MediaProjection` foreground service with explicit user consent, active status bar indicator, instant stop, and on-demand screen frame analysis.
  - **TASKS**: Pending, Completed, Reminders, progress bar, Today's Activity summary, and AI-generated step-by-step plans.
  - **MEMORY**: View, search, add, edit, delete saved memories, clear conversation history, and automatic blocking of passwords/OTPs/API keys/PINs.
  - **SOUL**: Configure VEXARA's persona profile, Gemini creativity (temperature), owner title, and custom directives.
  - **SETTINGS**: Android Keystore-encrypted Gemini API key (with 1-tap clipboard Paste), live model verification, Bangla/English TTS controls, and live Android permissions status.

## Version & Package Details

- **App Name**: `VEXARA AI 3.0`
- **Package / Application ID**: `com.maya.ai`
- **Version**: `3.0.0` (`versionCode = 30`)
- **Min SDK**: 26 (Android 8.0+) • **Target SDK**: 36 (Android 15/16 compatible)

## Building & Downloading APK via GitHub Actions

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

When pushed to GitHub (`main` or `master`), **Build VEXARA AI 3.0 APK** runs automatically and uploads **`VEXARA-AI-3.0-APK`** (`app/build/outputs/apk/debug/app-debug.apk`) in the workflow run's **Artifacts** section.
