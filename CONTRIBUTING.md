# Contributing to Mijoappp

Thank you for contributing to Mijoappp, an on-device Android AI agent built with Kotlin and Jetpack Compose.

## Development Setup

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17
- Android SDK 34+
- Android device or emulator running Android 8.0+ (API 26+)

### Building from Command Line
```bash
# Clone the repository
git clone https://github.com/zakmijo2-dotcom/Mijoappp.git
cd Mijoappp

# Assemble debug APK
gradle assembleDebug
```

## Pull Request Guidelines

1. Create a feature branch: `git checkout -b feature/my-feature`.
2. Follow standard Kotlin coding conventions and Android Architecture Guidelines (MVVM, UDF).
3. Do not add unvetted third-party SDKs or telemetry libraries.
4. Ensure all sensitive accessibility interactions include explicit human confirmation gates.
5. Submit your PR with a concise description of UI changes and testing steps on actual hardware or emulators.

## Reporting Issues

Use our issue templates for [Bug Reports](.github/ISSUE_TEMPLATE/bug_report.md) and [Feature Requests](.github/ISSUE_TEMPLATE/feature_request.md).
