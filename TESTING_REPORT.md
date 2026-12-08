# TESTING REPORT — ANIS 2.0

## Verified Automated Checks (Executed in Workspace)

### 1. Android Build & Kotlin/Compose Compilation
- **Command**: `compile_applet`
- **Result**: **PASSED** (`Build succeeded - the applet is compiled`)
- **Scope Verified**: All Kotlin packages (`core`, `brain`, `voice`, `memory`, `body`, `ui`), Material 3 resources, `AndroidManifest.xml`, Firebase configuration, custom `.ttf` fonts, and generated adaptive icon bitmaps compiled without errors.

### 2. Firebase Firestore Security Rules & Emulator Suite
- **Command**: `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
- **Result**: **4 / 4 Tests PASSED**
- **Verified Behaviors**:
  - Unauthenticated reads/writes rejected (`PERMISSION_DENIED`).
  - Cross-user document read/write isolation enforced (`PERMISSION_DENIED`).
  - Owner CRUD operations accepted when matching schema (`userId`, enum values, valid lengths, server timestamps).
  - Tampered/invalid schema writes rejected by `firestore.rules`.
- **Live Rules Deployment**: `fax.DeployRules` RPC completed with success (`{}`).

### 3. Security Static Pattern Scan
- **Command**: `grep -rnE "signInAnonymously|signInWithEmailAndPassword|\.apps\.googleusercontent\.com|FirebaseFirestore\.getInstance\(\)|Firebase\.firestore" app/src/main/`
- **Result**: **PASSED (0 matches)** — Confirms no anonymous auth, no client-side plaintext secret leaks, and no unconfigured default Firestore instance calls.

### 4. JVM Unit Tests (`ExampleUnitTest`)
- **Command**: `gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"`
- **Result**: **4 / 4 Tests PASSED** (`BUILD SUCCESSFUL` in 4s)
- **Covered Suites**:
  - `ScientificCalculator`: arithmetic, powers, trig (`sin(90)`), `log(100)`, division-by-zero & empty input failures.
  - `OfflineCommandEngine`: legacy `Hey Jarvis, YouTube kholo` app launch, `Hey Anis` calculation, Hindi flashlight, alarm/timer extraction, confirmation-gated calls, memory capture, Assamese wake greeting.
  - `SensitiveDataGuard`: blocking passwords, OTPs, API keys while allowing regular personal facts.
  - `PluginRegistry`: built-in modules, enable/disable toggle, and custom skill registration.

### 5. Known Test Runner Environment Limitation
- **Command**: `gradle :app:testDebugUnitTest` (full suite including `ExampleRobolectricTest`)
- **Observed Output**: `ExampleUnitTest` passed (`4/4`); `ExampleRobolectricTest` failed during Robolectric SDK 36 sandbox download (`MavenArtifactFetcher` `IOException` at `HttpURLConnection`) because the offline container blocks outbound Maven Central downloads at test runtime. Run on a connected developer workstation to execute Robolectric tests end-to-end.

---

## Hardware & Manual QA Checklist (Pending Physical Android 10–15 / Moto G35 5G Device)
Because the build container has no physical Android emulator/ADB access, the following hardware flows must be verified manually on your Motorola Moto G35 5G (Android 15):
1. Google Sign-In flow via `CredentialManager` and real-time Firestore cloud sync across app restarts.
2. Live **Firebase AI Logic** (`gemini-4-hydrogen`) streaming response + **Run Deep AI Ping** in Self-Diagnostics.
3. `RECORD_AUDIO` SpeechRecognizer + `TextToSpeech` playback in English, Hindi, and Assamese (`as-IN` availability check).
4. Front-camera CameraX `HandGestureAnalyzer` wave/open-palm triggers with live sensitivity calibration.
5. ML Kit QR/OCR scanning, Photo Picker Gemini Vision Q&A, PDF `PdfRenderer` summary, and Flashlight/Volume/Alarm/App Launch intents.
6. Biometric fingerprint/face prompt unlock and Confirmation Dialog gate before Dial/SMS/WhatsApp handoffs.
