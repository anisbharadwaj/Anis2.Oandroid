# CHANGELOG — ANIS 2.0

## [2.0.0] — Major Transformation from JARVIS 0.2.1 Baseline
### Branding & Visual Identity
- Renamed application identity to **ANIS 2.0 (Advanced Neural Intelligence System)** with custom taglines and owner personalization (`Anis Bharadwaj`).
- Designed custom adaptive launcher icon (`mipmap-*`), brand logo, HUD artwork, and dark holographic color themes (`Cyber Cyan`, `Electric Blue`, `Neural Violet`) using bundled `Orbitron`, `Plus Jakarta Sans`, and `JetBrains Mono` typography.

### Architecture & Intelligence
- Implemented 5-module clean separation: `core/`, `brain/`, `voice/`, `memory/`, and `body/` plus adaptive Jetpack Compose presentation (`ui/`).
- Integrated **Firebase AI Logic** (`gemini-4-hydrogen` primary + `gemini-3.5-flash-lite` fallback) protected by **Firebase App Check**, plus multimodal photo analysis (`Analyze Image` / `Gemini Vision`).
- Added offline multilingual command intelligence (`OfflineCommandEngine`) preserving legacy `Hey Jarvis` commands alongside `Hey Anis` across English, Hindi/Hinglish, and Assamese.
- Built zero-network `ScientificCalculator` evaluator and expandable `PluginRegistry`.

### Cloud Memory, Security & Diagnostics
- Provisioned Firebase Auth (Google Sign-In via `CredentialManager`) and Cloud Firestore named database (`ai-studio-android-anis20-b0e51f6f-8eba-4657-92bf-d1b6b39c1dc5`) with zero-trust `firestore.rules`.
- Added Keystore AES-256-GCM `SecureVault`, biometric/PIN owner lock (`FragmentActivity` + `BiometricPrompt`), and `SensitiveDataGuard` OTP/password filtering.
- Added CameraX front-camera `HandGestureAnalyzer`, ML Kit QR & OCR scanning (`MlKitVisionHelper`), Android `PdfRenderer` document inspection, and 10-point `SelfDiagnosticEngine`.
