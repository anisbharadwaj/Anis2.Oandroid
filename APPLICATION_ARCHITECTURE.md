# APPLICATION ARCHITECTURE — ANIS 2.0

## Package & Runtime Overview
- **Namespace**: `com.example` (preserved for Android `R` resource generation stability)
- **Application ID**: `com.aistudio.anisassistant.krmvtz`
- **Minimum / Target SDK**: Min SDK `24` (Android 7.0) → Target/Compile SDK `36` (optimized for Android 15 / Motorola Moto G35 5G 4 GB RAM)
- **Language & UI**: 100% Kotlin + Jetpack Compose (Material Design 3) + Type-safe state management (`ViewModel` + `StateFlow`)
- **Activity Host**: `MainActivity` extends `androidx.fragment.app.FragmentActivity` (required by `androidx.biometric.BiometricPrompt`) and calls `configureAppCheck(this, intent)` first in `onCreate()` followed by `enableEdgeToEdge()`.

---

## 5-Layer Modular Architecture

### 1. `core/` — **ANIS CORE**
- `AppCheckHelper.kt`: Initializes Firebase App and selects `DebugAppCheckProviderFactory` in debug builds (reading `FIREBASE_APPCHECK_DEBUG_TOKEN` intent extra when launched via test harness) or `RecaptchaAppCheckProviderFactory` in release builds.
- `SecureVault.kt`: Hardware-backed `AndroidKeyStore` AES-256-GCM cipher (`aes/gcm/nopadding`) encrypting owner PIN SHA-256 hashes, optional custom AI API keys, and emergency contact numbers. Also provides `SensitiveDataGuard` to block OTPs, passwords, PINs, and secrets from being stored in cloud memory or notification buffers.
- `ScientificCalculator.kt`: Zero-network recursive-descent math expression parser (`+`, `-`, `*`, `/`, `%`, `^`, parentheses, `pi`, `e`, `sin`, `cos`, `tan`, `sqrt`, `log`, `ln`, `abs`).
- `PluginSystem.kt`: `PluginRegistry` supporting 8 built-in modular skills (Voice, Gemini AI, CameraX Gesture, ML Kit QR/OCR, Body Device Controller, PDF Analyzer, Scientific Calculator, Keystore Vault) plus user-registered custom skills.
- `AnisModels.kt`: `@Keep @IgnoreExtraProperties` Firestore models (`UserProfile`, `MemoryEntry`, `ChatMessage`, `AutomationRule`, `AssistantTask`), navigation enum `AnisRoute`, confirmation action models, and `DeviceTelemetry`.

### 2. `brain/` — **ANIS BRAIN**
- `OfflineCommandEngine.kt`: Instant local intent parser supporting English, Hindi, Hinglish, and Assamese greetings, legacy `Hey Jarvis` / new `Hey Anis` wake prefixes, scientific calculations, flashlight, volume, alarms/timers, reminders, memories, app launch queries, YouTube/navigation, and confirmation-gated communications.
- `AiBrainRepository.kt`: Multi-provider neural router:
  - **Primary**: Firebase AI Logic (`Firebase.ai(backend = GenerativeBackend.googleAI())`) using `gemini-4-hydrogen` with automatic fallback to `gemini-3.5-flash-lite` on transient model unavailability, system instructions injecting owner identity (`Anis Bharadwaj`), active personality, multilingual target (`en-IN` / `hi-IN` / `as-IN`), and top pinned/recent cloud memories.
  - **Multimodal Vision**: `analyzeImage()` passing JPEG bitmaps + user prompt to Gemini for image/document/homework understanding and Q&A.
  - **Optional Custom OpenAI-Compatible Provider**: Uses user-entered endpoint + Keystore-decrypted key over `OkHttp` when manually selected in Settings.
  - **Offline Core**: Graceful fallback via `OfflineCommandEngine`.

### 3. `voice/` — **ANIS VOICE**
- `AnisVoiceEngine.kt`: Manages Android `SpeechRecognizer` lifecycle cleanly on the main looper with real-time RMS audio level `StateFlow` for holographic orb waveform animation, paired with Android `TextToSpeech` supporting rate adjustment (`0.5x–2.0x`) and automatic Assamese locale probe + EN/HI fallback detection.

### 4. `memory/` — **ANIS MEMORY**
- `MemoryFirestoreRepository.kt`: Uses named Firestore database (`R.string.firestore_database_id`), `ServerTimestampBehavior.ESTIMATE` on snapshots, `FieldValue.serverTimestamp()` on writes, `FieldValue.increment(1L)` for automation run counters, `SensitiveDataGuard` validation before writing memories, and full JSON backup export / validated restore.
- `FirestoreErrorHandler.kt`: Structured diagnostic error mapper avoiding raw exception leaks to the UI while logging actionable permission/network context.

### 5. `body/` — **ANIS BODY**
- `DeviceControlManager.kt`: Battery health/temperature/level, RAM & storage telemetry, `CameraManager` torch toggle, `AudioManager` stream volume, `PackageManager` installed app indexing & launch, Alarms/Timers, Calendar/Email/SMS/Dial/WhatsApp/YouTube intents, `PdfRenderer` document inspection, and system settings panels (Wi-Fi, Bluetooth, Overlay, Notification Access, Accessibility, Battery Optimization).
- `HandGestureAnalyzer.kt`: CameraX `ImageAnalysis` pipeline calibrated for front-camera YUV luminance centroid & horizontal swipe/wave velocity + open-palm hold ratio (zero large `.task` model downloads, safe on 4 GB RAM).
- `MlKitVisionHelper.kt`: On-device ML Kit Barcode/QR scanner + Latin Text Recognition (OCR) usable via Photo Picker images (zero storage permission needed).
- `AnisServices.kt`: Optional `AnisNotificationListenerService` & `AnisAccessibilityService` bridged via `AnisServiceBridge` (`StateFlow` state, strict OTP filtering).
- `SelfDiagnosticEngine.kt`: 10-point live hardware, permission, voice, storage, connectivity, and optional live Firebase AI Logic ping suite returning structured `DiagnosticCheck` items with direct fix actions.

### 6. `ui/` — **Holographic Compose Presentation**
- **Theme**: Custom dark space obsidian palette (`#050A18` background, `#00E5FF` Cyan, `#3B82F6` Electric Blue, `#A855F7` Neural Violet, `#10B981` Mint, `#F59E0B` Amber) paired with bundled `Orbitron`, `Plus Jakarta Sans`, and `JetBrains Mono` local `.ttf` fonts.
- **Navigation & Responsive Layout**: Adaptive `NavigationRail` on expanded screens (`>= 600dp` width / tablet / desktop mode) and compact bottom bar + floating draggable/tappable Mini Orb on phones, plus full system `BackHandler` support and dedicated **Desktop Telemetry & Workspace Mode**.
