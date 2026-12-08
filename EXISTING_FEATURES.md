# EXISTING FEATURES AUDIT — JARVIS 0.2.1 Baseline to ANIS 2.0

## Audit Scope & Provenance Note
- **Baseline Reference**: Public repository architecture of `h4harshill/jarvis-android` (JARVIS 0.2.1) and the upgrade specification provided for ANIS 2.0.
- **Environment Observation**: Neither a `JARVIS-0.2.1-Android.apk` artifact nor an extracted binary directory existed in the build container; editable Android Kotlin/Compose modules were constructed and audited directly inside this workspace with full compatibility preservation for existing assistant workflows.
- **New Identity**: **ANIS 2.0 — Advanced Neural Intelligence System** (`com.aistudio.anisassistant.krmvtz`, version `2.0.0`, owner `Anis Bharadwaj`).

---

## Baseline JARVIS 0.2.1 Capabilities & ANIS 2.0 Preservation Matrix

| # | Baseline Capability | ANIS 2.0 Implementation | Offline / Online | Verification Status |
|---|---------------------|-------------------------|------------------|---------------------|
| 1 | Voice commands | `AnisVoiceEngine` using Android `SpeechRecognizer` with live RMS level telemetry & fallback prompts | Online / On-device STT | Compiled; unit-tested parser; requires device mic |
| 2 | Wake-word (`Hey Jarvis` → `Hey Anis`) | Normalized wake prefix stripping for both `Hey Anis` and legacy `Hey Jarvis` commands (`OfflineCommandEngineTest`) | Offline | **Verified (JVM Unit Test)** |
| 3 | Multilingual conversation | English (`en-IN`), Hindi (`hi-IN`), Hinglish, and Assamese (`as-IN`) voice/text selection & localized greetings | Offline + Gemini AI | **Verified (JVM Unit Test)** |
| 4 | Gemini AI integration | Firebase AI Logic (`Firebase.ai`) via `AiBrainRepository` (`gemini-4-hydrogen` / `gemini-3.5-flash-lite` fallback) with App Check | Online | Compiled & provisioned with Firebase App Check |
| 5 | App launching (`YouTube kholo`, `open Spotify`) | PackageManager launcher query & fuzzy app matcher (`DeviceControlManager.findAndLaunchApp`) | Offline | **Verified parser**; launcher intent requires Android device |
| 6 | Flashlight control | `CameraManager.setTorchMode` with explicit toggle & hardware check | Offline | **Verified parser**; hardware check on device |
| 7 | Volume control | `AudioManager.adjustStreamVolume` (`+1` / `-1`) | Offline | **Verified parser**; AudioManager on device |
| 8 | Battery & hardware telemetry | `BatteryManager`, `StatFs`, `ActivityManager`, `ConnectivityManager` real-time telemetry | Offline | Compiled (`DeviceControlManager`) |
| 9 | Alarms & Timers | `AlarmClock.ACTION_SET_ALARM` & `ACTION_SET_TIMER` intents with `SET_ALARM` permission | Offline | **Verified parser** (`SetAlarm`, `SetTimer`) |
| 10 | Reminders, Tasks & Voice Notes | Cloud-synced Firestore `tasks` collection (`REMINDER`, `TASK`, `ALARM`, `VOICE_NOTE`) | Offline cached + Firestore sync | Compiled; Firestore rules tested (`4/4` emulator) |
| 11 | Calls, SMS, WhatsApp | Explicit Confirmation Dialog gate before `ACTION_DIAL`, `ACTION_SENDTO (smsto:)`, and WhatsApp `ACTION_VIEW` | Offline intents | **Verified parser**; confirmation gate in `AnisViewModel` |
| 12 | Calendar & Email | `CalendarContract` `ACTION_INSERT` event composer & `mailto:` composer intents | Offline intents | **Verified parser**; compiled |
| 13 | YouTube & Navigation | YouTube search intent & `geo:0,0?q=` Maps navigation intent | Online | **Verified parser**; compiled |
| 14 | Notification reading | Optional `AnisNotificationListenerService` + `SensitiveDataGuard` filter blocking OTPs/PINs | Offline | Compiled; guard unit-tested |
| 15 | Screen reading / Accessibility | Optional `AnisAccessibilityService` (manual opt-in, global navigation shortcuts only) | Offline | Compiled; manifest & config verified |
| 16 | Floating assistant | In-app animated holographic Mini Orb (`HolographicComponents.kt`) + system overlay setting detection | Offline | Compiled UI |
| 17 | Persistent preferences & memories | Firebase Firestore owner-scoped collections (`users`, `memories`, `conversations`, `automations`, `tasks`) + Keystore `SecureVault` | Cloud Sync + Local Cache | **Verified Firestore Rules (`4/4` emulator tests)** |

---

## Legacy Components Intentionally Replaced or Hardened
1. **Unauthenticated / Anonymous Cloud Storage**: Replaced with mandatory Google Sign-In (`CredentialManager` + Firebase Auth) and strict Firestore per-UID rules (`request.auth.uid == userId`).
2. **Hardcoded / Client-Exposed AI API Keys**: Replaced with **Firebase AI Logic** (`Firebase.ai` + Firebase App Check). Optional custom provider keys are strictly user-entered and encrypted via Android Keystore AES-256-GCM (`SecureVault`).
3. **Unchecked Direct Action Execution**: Calls, SMS, WhatsApp messages, and system mutations now pause at an explicit confirmation card/dialog with cancel & proceed buttons.
4. **Heavy Unbundled ML Binaries (`Vosk` / `ONNX` / `MediaPipe .task`)**: Replaced with lightweight zero-bloat Android native `SpeechRecognizer`, Android `PdfRenderer`, ML Kit (`barcode-scanning`, `text-recognition`), recursive `ScientificCalculator`, and Moto G35-safe CameraX luma-centroid hand-gesture detection (`HandGestureAnalyzer`).
