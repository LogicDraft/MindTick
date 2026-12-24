# MindTick

A native Android AI-powered reminder app built with **Kotlin**, **Jetpack Compose**, **Material 3 (Material You)**, **Jetpack Glance**, and **Room Database**.

Paste any text, message, email, or note—MindTick automatically analyzes it and converts it into clear, point-wise actionable reminders synced in real time with a resizable Android home screen widget.

## Features

- **Smart AI Text Analysis**
  - Supports **Google Gemini** (`gemini-2.5-flash` or custom model) and **OpenAI / OpenAI-compatible** endpoints (Groq, OpenRouter, custom base URL).
  - Built-in **On-Device Semantic Parser** fallback works offline with zero API key required (strips chat timestamps/greetings, splits compound actions, resolves relative dates, infers priorities, avoids inventing deadlines).
  - API keys are encrypted on-device using **Android Keystore (AES-256-GCM)** and excluded from cloud backups.
  - Auto-analyze on paste or typing pause, plus manual **Extract** trigger and Android Share Sheet (`ACTION_SEND`) support.
- **Resizable Glance Home Screen Widget**
  - Point-wise checklist with interactive rounded checkboxes.
  - Tap any task to toggle completed/not completed directly from the home screen (checkmark + strikethrough).
  - Live completion progress bar (`3/5 done`).
  - Bidirectional real-time sync with Room Database, plus reboot/upgrade re-sync via `BootCompletedReceiver`.
  - Material You dynamic colors (`GlanceTheme`), launcher preview layout, and 1-tap **Add to Home** pinning.
- **Material 3 (Material You) App UI**
  - **Capture:** Large input card, Paste/Clear actions, sample notes, pulsing AI loading state, recent note history, editable generated checklist (select, edit, delete, add, reorder), and **Save to Home Widget & List**.
  - **Reminders:** Animated progress ring/bar, filter chips (`All`, `Pending`, `Done`, `High`, `On Widget`), inline edit/delete with Undo snackbar, reorder mode, per-item widget pin toggle, and live Widget Preview card.
  - **Settings:** AI provider/model/key setup, auto-analyze toggle, widget display options, System/Light/Dark themes, and Material You dynamic colors toggle.
  - Adaptive app icon with Android 13+ monochrome themed icon support.

## Download APK

Grab the latest pre-built debug APK from the [Releases](../../releases) page (`MindTick-v1.0.0-debug.apk`).

## Tech Stack

- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose (BOM `2024.12.01`), Material 3
- **Widget:** Jetpack Glance `1.1.1`
- **Database:** Room `2.6.1` (KSP)
- **Preferences & Security:** DataStore Preferences + Android Keystore AES-GCM
- **Networking & Serialization:** OkHttp `4.12.0`, Kotlinx Serialization JSON `1.7.3`
- **SDK:** `minSdk 26`, `targetSdk 35`, `compileSdk 35`

## Build & Test

```bash
gradle :app:assembleDebug :app:testDebugUnitTest
```

### Optional: Pre-configure an AI API key at build time
Add to `local.properties` (never committed):
```properties
GEMINI_API_KEY=your_key_here
OPENAI_API_KEY=your_key_here
```
Or configure keys directly inside the app under **Settings → AI Text Analysis**.
