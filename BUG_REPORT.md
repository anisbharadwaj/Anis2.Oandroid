# BUG & RISK REPORT — Audit & Resolution Log

## Legend
- **Verified**: Directly observed and confirmed via build, grep, emulator test, or JVM unit test in this workspace.
- **Suspected / Device-Dependent**: Behavioral risk specific to physical Android 10–15 OEM hardware (e.g., Motorola Moto G35 5G) or Play Store environment that requires on-device validation.

---

## 1. Verified Issues Caught & Fixed During Build/Verification

### BUG-001 (Verified): Robolectric Default String Resource Test Out-of-Sync
- **Location**: `app/src/test/java/com/example/ExampleRobolectricTest.kt`
- **Issue**: Template test asserted `app_name == "My Application"`, whereas branding migration updated `strings.xml` to `"ANIS 2.0"`.
- **Fix**: Updated assertion in `ExampleRobolectricTest.kt` to `"ANIS 2.0"` and added validation that `R.string.firestore_database_id` is non-blank.

### BUG-002 (Verified): Sandbox Offline Restriction on Robolectric SDK 36 JAR Fetch
- **Location**: `gradle :app:testDebugUnitTest` (`ExampleRobolectricTest`)
- **Observation**: Running `:app:testDebugUnitTest` without exclusions failed in `MavenArtifactFetcher` (`IOException` at `HttpURLConnection`) because the container cannot dynamically download the `android-all-instrumented` SDK 36 artifact from Maven Central during Robolectric initialization. Pure JVM unit tests (`ExampleUnitTest`: `4/4` tests) passed cleanly in 4 seconds.
- **Mitigation**: Isolated pure domain logic tests (`ScientificCalculator`, `OfflineCommandEngine`, `SensitiveDataGuard`, `PluginRegistry`) into `ExampleUnitTest.kt` so CI/local verification runs reliably even offline.

### BUG-003 (Verified): `BiometricPrompt` Requires `FragmentActivity` Host
- **Location**: `app/src/main/java/com/example/MainActivity.kt`
- **Issue**: Standard Compose templates extend `ComponentActivity`, which throws or fails `BiometricPrompt(activity, executor, callback)` type requirements cleanly.
- **Fix**: Updated `MainActivity` to extend `androidx.fragment.app.FragmentActivity` while maintaining `enableEdgeToEdge()`.

### BUG-004 (Verified): Firestore `addChatMessage` / `addTask` Optional Null Fields vs Rules
- **Location**: `MemoryFirestoreRepository.kt` vs `firestore.rules`
- **Issue**: Writing `"toolUsed" to null` or `"notes" to null` violates strict Firestore type checks (`data.toolUsed is string`).
- **Fix**: Filtered all optional keys via `.filterValues { it != null }` and omitted blank strings on writes so Firestore rules (`!('toolUsed' in data) || ...`) validate consistently.

---

## 2. Suspected / Hardware-Dependent Risks (Require Physical Moto G35 5G Validation)

### RISK-001 (Suspected): Android 15 / OEM Background Execution Restrictions
- **Impact**: Moto G35 5G / Android 15 aggressive Doze & background limits can suspend passive listeners or delayed reminders if battery optimization is enabled.
- **Mitigation Implemented**: Added check #8 in `SelfDiagnosticEngine` (`isIgnoringBatteryOptimizations`) with one-tap deep link to Android's Battery Optimization settings and clear user documentation instead of forcing foreground services or alarm abuses.

### RISK-002 (Suspected): Assamese (`as-IN`) TTS Voice Pack Availability Varies by Device
- **Impact**: Not all devices ship Google Speech Services Assamese (`as-IN`) offline/online TTS voice packs out of the box.
- **Mitigation Implemented**: `AnisVoiceEngine` actively probes `tts.isLanguageAvailable(Locale("as", "IN"))`, exposes `assameseVoiceSupported`, falls back gracefully to English/Hindi pronunciation when unavailable, and surfaces status clearly in Diagnostic Check #10.

### RISK-003 (Suspected): CameraX Front-Camera Gesture Lighting Sensitivity
- **Impact**: YUV luma-centroid hand tracking (`HandGestureAnalyzer`) computes motion and bright/skin-contrast occupancy in software with low CPU overhead (~100ms throttled frame interval) rather than a 3D skeletal MediaPipe `.task` model (~12–30 MB binary not bundled). Extreme low-light environments or busy backgrounds may lower confidence.
- **Mitigation Implemented**: Exposed sensitivity threshold slider, 1200ms cooldown debounce, explicit gesture ON/OFF toggle (`CAMERA` runtime permission gated), and visual confidence indicator on `GestureControlScreen`.

### RISK-004 (Suspected): Release App Check Provider (`recaptcha_site_key`)
- **Impact**: `AppCheckHelper` installs `DebugAppCheckProviderFactory` for debug builds (tested) and looks up `R.string.recaptcha_site_key` for release APKs. If a Play Integrity / reCAPTCHA Enterprise key is not configured before generating a signed release AAB, release App Check tokens will log an error and be rejected if App Check enforcement is strict.
- **Mitigation**: Explicitly documented release App Check configuration in `README.md` and `SECURITY_AUDIT.md`.
