# Mijoappp: On-Device Android AI Agent

[![CI](https://github.com/zakmijo2-dotcom/Mijoappp/actions/workflows/ci.yml/badge.svg)](https://github.com/zakmijo2-dotcom/Mijoappp/actions/workflows/ci.yml)
![Platform: Android](https://img.shields.io/badge/Platform-Android%208.0+-3DDC84.svg)
![Language: Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF.svg)
![UI: Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg)
![Database: Room](https://img.shields.io/badge/Storage-Room%20SQLite-F4511E.svg)

An on-device Android intelligent agent application built with native **Kotlin** and **Jetpack Compose**. Executes device navigation, app launching, and system tasks securely and transparently using Android's `AccessibilityService` without requiring root permissions or cloud telemetry.

---

## 1. What It Is

Mijoappp is a native Android application designed to bridge AI agent decision-making with Android system actions. It translates user commands into structured action plans (such as clicking nodes, typing input, scrolling, and launching activities) that are carried out through an audited accessibility service.

Key architectural boundaries:
- **UI & State Layer (`ui/`)**: Built entirely with Jetpack Compose following unidirectional data flow (UDF) with `AgentViewModel`.
- **Action Execution Engine (`executor/`)**: Queues and sequentially dispatches UI actions with timeout handling and failure rollback.
- **Accessibility Bridge (`service/`)**: Android `AccessibilityService` implementation that inspects view hierarchies and performs simulated gesture dispatches.
- **Audit Persistence (`data/`)**: Local Room SQLite database recording executed actions, step results, and timestamps with automated credential redaction.

---

## 2. Why It Exists

Mobile automation tools typically require ADB tethering, root privileges, or transmit full-screen screenshots and keystrokes to third-party cloud servers. 

Mijoappp demonstrates an offline-first architecture where:
- User data and screen hierarchies never leave the handset.
- System actions operate within standard Android accessibility security boundaries.
- Sensitive actions require explicit human confirmation before execution.

---

## 3. Features

- **No Root Required**: Interacts with UI elements using standard Android `AccessibilityService` APIs.
- **Bilingual Command Parsing**: Interprets natural language device intents in Arabic and English.
- **Human-in-the-Loop Confirmation**: High-risk actions (messaging, deletions, financial screens) pause for mandatory user approval.
- **Emergency Kill-Switch**: One-tap floating control immediately aborts all running tasks and clears queued actions.
- **Encrypted Local Audit Log**: Room SQLite persistence records execution history with password field redaction.
- **Material Design 3 Interface**: Adaptive Light/Dark theming with real-time turn state visual indicators.

---

## 4. Architecture & Languages

```
com.example/
├── data/
│   ├── local/          # Room DB (AgentDatabase, TaskEntity, TaskDao)
│   └── repository/     # Task log repository
├── executor/           # Sequential ActionExecutor with timeout management
├── model/              # Domain models (ActionPlan, DeviceAction, ExecutionState)
├── service/            # PhoneAccessibilityService node dispatcher
└── ui/                 # Jetpack Compose UI (Chat, TaskCard, Settings)
```

- **Primary Language**: **Kotlin** (100% of codebase).
- **Tooling**: Android Gradle Plugin, Jetpack Compose, AndroidX Lifecycle, Kotlin Coroutines, Room DB.

---

## 5. Install and Run

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- Android SDK 34
- Android device or emulator running Android 8.0+ (API 26+)

### Building from Source

```bash
# Clone the repository
git clone https://github.com/zakmijo2-dotcom/Mijoappp.git
cd Mijoappp

# Build debug APK using Gradle
gradle assembleDebug
```

The compiled APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

### Installing via ADB

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 6. Usage Example

1. Open **Mijoappp** on your device.
2. Navigate to **System Settings > Accessibility > Installed Services** and enable **Mijoappp Accessibility Service**.
3. Return to the app and submit a task prompt:
   - *"Open Settings and check battery status"*
   - *"افتح الإعدادات واعرض نسبة البطارية"*
4. Review the generated action plan in the Compose UI:
   - `[Action 1]` Launch Intent `android.settings.SETTINGS`
   - `[Action 2]` Locate text node "Battery"
   - `[Action 3]` Dispatch click event
5. Tap **Confirm** or allow automated execution. Press the **Kill-Switch** button at any point to halt execution immediately.

---

## 7. Project Status

Active development. Accessibility event dispatching, Room task persistence, Compose chat UI, and local mock inference engine are complete. Ongoing work integrates on-device quantized SLM (Small Language Model) inference via ONNX Runtime Mobile.

---

## 8. Contributing

Contributions to action executors, UI localization, and security audits are welcomed. See [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).

---

## 9. License

This repository is pending explicit license selection (see project root).

---

## 📱 نظرة عامة بالعربية

تطبيق Android أصلي مبني بلغة **Kotlin** و **Jetpack Compose**، يعمل كوكيل ذكي محلي (On-Device AI Agent) للتحكم بجهاز Android وتنفيذ الأوامر بأمان وشفافية كاملة عبر `AccessibilityService` دون الحاجة إلى صلاحيات الروت أو إرسال أي بيانات لخوادم خارجية.
