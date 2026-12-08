# ANIS 2.0 — Advanced Neural Intelligence System

> *"Your Intelligence. Your World. Your ANIS."*

**ANIS 2.0** is an AI-powered, multilingual, privacy-first personal assistant for Android 10+ (optimized for Android 15 / Motorola Moto G35 5G), upgraded from the JARVIS 0.2.1 baseline with a holographic neural interface, CameraX hand-gesture detection, Firebase AI Logic, and zero-trust Firebase Firestore cloud memory sync.

---

## Core Highlights
- **Multilingual Neural Voice & Chat**: Supports **English (`en-IN`)**, **Hindi / Hinglish (`hi-IN`)**, and **Assamese (`as-IN`)**, preserving legacy `"Hey Jarvis"` triggers alongside `"Hey Anis"`.
- **Firebase AI Logic (Gemini 4 Hydrogen & 3.5 Flash-Lite)**: Streaming conversational AI, coding/debugging help, study tutoring, translation, and multimodal Photo Picker image Q&A secured via **Firebase App Check** (no bundled Gemini API keys).
- **Offline Core Capabilities**: Zero-network app launching, flashlight, volume control, alarms/timers, calendar/email/navigation intents, and recursive `ScientificCalculator`.
- **Holographic Futuristic UI & Desktop Telemetry Mode**: Pulsing animated Neural Orb, reactive audio visualizer, adaptive `NavigationRail` desktop console for wide displays, and movable in-app Mini Orb.
- **Vision & CameraX Gestures**: Front-camera gesture wave/open-palm control (`HandGestureAnalyzer`), on-device ML Kit QR/OCR scanning (`MlKitVisionHelper`), and native `PdfRenderer` inspection.
- **Security-First Architecture**: Google Sign-In via Jetpack `CredentialManager`, strict per-UID Firestore security rules, `AndroidKeyStore` AES-256-GCM vault (`SecureVault`), optional biometric/PIN owner lock, `SensitiveDataGuard` secret blocking, and explicit confirmation gates before Calls/SMS/WhatsApp actions.
- **10-Point Self-Diagnostics & Modular Plugins**: Real-time system/permission health checks with deep AI connectivity testing plus expandable skills (`PluginRegistry`).

---

## Permissions Summary
| Permission | Usage | Type |
|------------|-------|------|
| `INTERNET`, `ACCESS_NETWORK_STATE` | Firebase AI Logic, Firestore cloud sync | Normal (install-time) |
| `VIBRATE`, `SET_ALARM` | Haptics and system alarm/timer creation | Normal (install-time) |
| `RECORD_AUDIO` | Voice commands & voice notes | Runtime (requested on mic tap) |
| `CAMERA` | Front-camera Hand Gestures & Torch | Runtime (requested on opt-in toggle) |
| `ACCESS_COARSE_LOCATION` | Contextual location awareness | Runtime (requested when enabled) |
| `POST_NOTIFICATIONS` | Assistant reminders & updates (Android 13+) | Runtime |

Zero broad storage permissions (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`) are used; photos and PDFs use the privacy-preserving Android Photo Picker and Storage Access Framework.

---

## Build & Installation
1. Open or export the project in Android Studio (AGP + Kotlin DSL).
2. Ensure `/app/google-services.json` matches your Firebase project (`gen-lang-client-0716465814`) and SHA-1 fingerprint for Google Sign-In & App Check.
3. For **release** APKs/AABs, configure `recaptcha_site_key` (or Play Integrity App Check) in `strings.xml` / Firebase Console.
4. Build debug APK:
   ```bash
   gradle :app:assembleDebug
   ```
5. Run JVM unit tests:
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
   ```
6. Inspect the full audit & engineering suite in:
   - `EXISTING_FEATURES.md`
   - `APPLICATION_ARCHITECTURE.md`
   - `BUG_REPORT.md`
   - `SECURITY_AUDIT.md`
   - `UPGRADE_ROADMAP.md`
   - `TESTING_REPORT.md`
   - `CHANGELOG.md`
