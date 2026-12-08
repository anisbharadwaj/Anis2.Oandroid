# SECURITY AUDIT — ANIS 2.0

## Audit Summary
ANIS 2.0 implements defense-in-depth security across authentication, cloud data rules, local secret storage, AI prompt hygiene, hardware permissions, and destructive-action confirmation gates.

**Automated Security Verification Result**:
- Forbidden client auth / unconfigured DB grep (`signInAnonymously`, `signInWithEmailAndPassword`, `.apps.googleusercontent.com`, `FirebaseFirestore.getInstance()`, `Firebase.firestore`) returned **0 matches** across `app/src/main/`.
- Firestore Security Rules Emulator Suite (`firestore.test.js`): **4/4 tests passed** (`127.0.0.1:8085`).
- `SensitiveDataGuard` unit tests: **Passed** (`ExampleUnitTest`).
- Live Firestore rules deployed via `fax.DeployRules` RPC: **Succeeded**.

---

## 1. Authentication & Session Security
- **Google Sign-In Only**: Uses Jetpack `CredentialManager` (`GetSignInWithGoogleOption` reading `R.string.default_web_client_id`) paired with Firebase Authentication (`GoogleAuthProvider`). Anonymous auth (`signInAnonymously()`) is completely excluded.
- **Biometric & PIN Owner Lock**: Optional owner lock inside `SettingsSecurityScreen` uses `androidx.biometric.BiometricPrompt` (supports fingerprint/face/device credential) backed by a SHA-256 salted owner PIN stored encrypted inside `SecureVault`.

## 2. Cloud Database Zero-Trust Rules (`firestore.rules`)
- **Default Deny**: Global `match /{document=**} { allow read, write: if false; }` safety net at root.
- **Strict Ownership**: Every document under `/users/{userId}` and subcollections (`memories`, `conversations`, `automations`, `tasks`) enforces `request.auth != null && request.auth.uid == userId && isValidId(docId)`.
- **Schema & Immutability Validation**:
  - Enforces strict `keys().hasAll(...)` and `keys().hasOnly(...)` allow-lists on create.
  - Prevents tampering with `userId` and `createdAt` on updates (`incoming().userId == existing().userId && incoming().createdAt == existing().createdAt`).
  - Disallows editing immutable conversation audit entries (`allow update: if false;`).
  - Validates enums, bounds (`content <= 8000`, `title <= 120`, `voiceSpeed` `0.5..2.0`), and server-enforced timestamps (`<= request.time`).

## 3. Local Secret Vault & Sensitive Memory Guard
- **Android Keystore AES-256-GCM (`SecureVault.kt`)**:
  - Generates a 256-bit AES GCM key inside `AndroidKeyStore` (`anis_2_0_master_aes_key`) with fresh random IV per encryption.
  - Encrypts optional user-supplied custom endpoint API keys, emergency contact numbers, and owner PIN hashes.
- **Sensitive Data Blocking (`SensitiveDataGuard`)**:
  - Actively rejects passwords, PINs, OTPs, CVVs, SSNs, API keys, and private keys before storing records into Firestore long-term memory OR buffering incoming notifications in `AnisNotificationListenerService`.

## 4. Firebase AI Logic & Key Hygiene
- **Zero Embedded Gemini API Keys**: `.env.example` keeps `GEMINI_API_KEY` absent/unbundled; all primary Gemini calls (`gemini-4-hydrogen` / `gemini-3.5-flash-lite`) go through **Firebase AI Logic** (`Firebase.ai`) authenticated via **Firebase App Check**.
- **Release Readiness Note**: `AppCheckHelper.kt` automatically uses `DebugAppCheckProviderFactory` in debug builds and `RecaptchaAppCheckProviderFactory` in release builds when `R.string.recaptcha_site_key` is populated. Configure a valid site key or Play Integrity before Play Store release distribution.

## 5. Google Play Policy & Least-Privilege Permissions
- **Zero Broad Media/Storage Permissions**: Does **NOT** declare `READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `MANAGE_EXTERNAL_STORAGE`, `CALL_PHONE`, `SEND_SMS`, `READ_CALL_LOG`, `QUERY_ALL_PACKAGES`, or `REQUEST_INSTALL_PACKAGES`.
- **Zero-Permission Android Pickers**: Image Q&A and PDF inspection use Android Photo Picker (`PickVisualMedia`) and Storage Access Framework (`OpenDocument`).
- **Safe Intent Handoff**: Calls (`ACTION_DIAL`), SMS (`smsto:`), and WhatsApp handoffs require explicit user confirmation via modal dialog and delegate final dispatch to the OS/messaging app rather than silent background execution.
- **No Unaudited Dynamic Code Loading**: All plugins in `PluginRegistry` are sandboxed Kotlin skills/capabilities—no remote `.dex`/`.jar`/`.so` execution.

## 6. Residual Considerations
- `android:allowBackup="true"` is enabled with Play `backup_rules.xml` / `data_extraction_rules.xml`; verify Keystore keys remain non-backupable (AndroidKeyStore keys are non-exportable across devices by OS design, meaning encrypted `SecureVault` blobs cannot decrypt on another device after cloud backup restore—graceful empty-string fallback prevents crashes).
