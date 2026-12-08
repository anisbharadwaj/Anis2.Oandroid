package com.example.body

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.brain.AiBrainRepository
import com.example.core.SecureVault
import com.example.voice.AnisVoiceEngine

enum class DiagnosticStatus { OK, WARNING, ERROR }

data class DiagnosticCheck(
    val errorId: String,
    val title: String,
    val status: DiagnosticStatus,
    val description: String,
    val probableCause: String,
    val safeSolution: String,
    val actionTarget: String? = null
)

class SelfDiagnosticEngine(
    private val context: Context,
    private val deviceManager: DeviceControlManager,
    private val voiceEngine: AnisVoiceEngine,
    private val brainRepository: AiBrainRepository,
    private val secureVault: SecureVault
) {
    suspend fun runFullDiagnostics(testCloudAi: Boolean): List<DiagnosticCheck> {
        val telemetry = deviceManager.readTelemetry()
        val checks = mutableListOf<DiagnosticCheck>()

        // 1. Internet Connectivity
        checks += if (telemetry.isOnline) {
            DiagnosticCheck(
                errorId = "NET_OK",
                title = "Internet Connectivity",
                status = DiagnosticStatus.OK,
                description = "Active link: ${telemetry.networkLabel}",
                probableCause = "Network transport healthy.",
                safeSolution = "No action needed."
            )
        } else {
            DiagnosticCheck(
                errorId = "ERR_NET_OFFLINE",
                title = "Internet Connectivity",
                status = DiagnosticStatus.ERROR,
                description = "Device appears offline.",
                probableCause = "Wi-Fi or mobile data is disabled or out of range.",
                safeSolution = "Enable Wi-Fi or 5G data; Offline Core & 40+ local tools remain active.",
                actionTarget = "wifi"
            )
        }

        // 2. Direct Gemini API Key & Streaming Engine
        val hasKey = secureVault.hasActiveGeminiApiKey()
        checks += if (!hasKey) {
            DiagnosticCheck(
                errorId = "WARN_GEMINI_KEY",
                title = "Direct Gemini API Key",
                status = DiagnosticStatus.WARNING,
                description = "GEMINI_API_KEY not configured yet.",
                probableCause = "Set GEMINI_API_KEY in AI Studio Secrets or enter your key in Settings -> Encrypted Vault.",
                safeSolution = "Add your Gemini API key in AI Studio Secrets or Settings.",
                actionTarget = "settings"
            )
        } else if (!testCloudAi) {
            DiagnosticCheck(
                errorId = "AI_TURBO_READY",
                title = "Gemini API Direct SSE (${secureVault.getSelectedSpeedTier().label})",
                status = if (telemetry.isOnline) DiagnosticStatus.OK else DiagnosticStatus.WARNING,
                description = "Model ${secureVault.getSelectedSpeedTier().modelId} pre-warmed & ready (0 Firebase overhead).",
                probableCause = "Tap 'Run Deep Ping' to benchmark real HTTP/2 latency.",
                safeSolution = "Run diagnostic ping when online."
            )
        } else {
            val res = brainRepository.testGeminiConnectivity()
            if (res.isSuccess) {
                DiagnosticCheck(
                    errorId = "AI_OK",
                    title = "Gemini API Direct SSE",
                    status = DiagnosticStatus.OK,
                    description = res.getOrThrow(),
                    probableCause = "Direct Gemini REST API key verified with HTTP/2 pooling.",
                    safeSolution = "No action needed."
                )
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "Unknown AI failure"
                DiagnosticCheck(
                    errorId = "ERR_AI_PROVIDER",
                    title = "Gemini API Direct SSE",
                    status = DiagnosticStatus.ERROR,
                    description = "Gemini check failed: $err",
                    probableCause = "Invalid API key, offline network, or temporary quota limit.",
                    safeSolution = "Verify GEMINI_API_KEY and internet connectivity, then retry.",
                    actionTarget = "retry_ai"
                )
            }
        }

        // 3. Microphone Permission
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        checks += DiagnosticCheck(
            errorId = if (micGranted) "PERM_MIC_OK" else "ERR_PERM_MIC",
            title = "Microphone Permission",
            status = if (micGranted) DiagnosticStatus.OK else DiagnosticStatus.ERROR,
            description = if (micGranted) "RECORD_AUDIO granted for voice & wake word." else "Microphone access not granted.",
            probableCause = if (micGranted) "User approved microphone." else "Runtime permission denied or not yet requested.",
            safeSolution = "Grant microphone permission in Permissions screen.",
            actionTarget = if (micGranted) null else "request_mic"
        )

        // 4. Camera Permission (Gesture / QR / OCR)
        val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        checks += DiagnosticCheck(
            errorId = if (camGranted) "PERM_CAM_OK" else "WARN_PERM_CAM",
            title = "Camera Permission (Gestures & Vision)",
            status = if (camGranted) DiagnosticStatus.OK else DiagnosticStatus.WARNING,
            description = if (camGranted) "CAMERA granted for front-camera hand gestures & OCR." else "Camera permission not granted yet.",
            probableCause = "Optional until Gesture Control or Camera Vision is opened.",
            safeSolution = "Grant camera permission when enabling Gesture Control.",
            actionTarget = if (camGranted) null else "request_cam"
        )

        // 5. Notification Listener Access
        val notifEnabled = deviceManager.isNotificationAccessEnabled()
        checks += DiagnosticCheck(
            errorId = if (notifEnabled) "SRV_NOTIF_OK" else "WARN_NOTIF_ACCESS",
            title = "Notification Reader Service",
            status = if (notifEnabled) DiagnosticStatus.OK else DiagnosticStatus.WARNING,
            description = if (notifEnabled) "Notification access enabled by owner." else "Notification access is currently disabled.",
            probableCause = "Android restricts notification reading until explicitly enabled in Settings.",
            safeSolution = "Open Notification Access Settings and enable ANIS 2.0.",
            actionTarget = if (notifEnabled) null else "notifications"
        )

        // 6. Accessibility Service
        val a11yEnabled = deviceManager.isAccessibilityEnabled()
        checks += DiagnosticCheck(
            errorId = if (a11yEnabled) "SRV_A11Y_OK" else "WARN_A11Y_DISABLED",
            title = "Accessibility Screen Assistant",
            status = if (a11yEnabled) DiagnosticStatus.OK else DiagnosticStatus.WARNING,
            description = if (a11yEnabled) "Accessibility service connected." else "Accessibility service is off.",
            probableCause = "Requires manual user opt-in in Android Accessibility Settings.",
            safeSolution = "Enable ANIS 2.0 in Accessibility only if you want global navigation shortcuts.",
            actionTarget = if (a11yEnabled) null else "accessibility"
        )

        // 7. Floating Overlay Permission
        val overlayGranted = deviceManager.isOverlayPermissionGranted()
        checks += DiagnosticCheck(
            errorId = if (overlayGranted) "PERM_OVERLAY_OK" else "WARN_OVERLAY",
            title = "System Overlay Permission",
            status = if (overlayGranted) DiagnosticStatus.OK else DiagnosticStatus.WARNING,
            description = if (overlayGranted) "System overlay permitted; in-app mini orb active." else "System-wide draw-over-apps disabled; in-app floating mini orb remains active.",
            probableCause = "Android blocks external overlay windows by default.",
            safeSolution = "Optional: allow 'Display over other apps' in Settings.",
            actionTarget = if (overlayGranted) null else "overlay"
        )

        // 8. Battery Optimization Status
        val batteryUnrestricted = deviceManager.isIgnoringBatteryOptimizations()
        checks += DiagnosticCheck(
            errorId = if (batteryUnrestricted) "SYS_BATT_OK" else "WARN_BATT_OPT",
            title = "Battery Optimization (Background Reliability)",
            status = if (batteryUnrestricted) DiagnosticStatus.OK else DiagnosticStatus.WARNING,
            description = if (batteryUnrestricted) "Unrestricted background execution enabled." else "Android battery optimization may delay background wake-word/reminders.",
            probableCause = "Android 15 / OEM power saving restricts background listeners.",
            safeSolution = "Set ANIS 2.0 battery usage to Unrestricted if continuous listening is used.",
            actionTarget = if (batteryUnrestricted) null else "battery"
        )

        // 9. Local Room Storage & RAM Health
        val lowStorage = telemetry.freeStorageGb < 1.0
        checks += DiagnosticCheck(
            errorId = if (!lowStorage) "SYS_STORE_OK" else "ERR_LOW_STORAGE",
            title = "Room DB, Storage & RAM Health",
            status = if (!lowStorage) DiagnosticStatus.OK else DiagnosticStatus.ERROR,
            description = String.format(
                "%.1f GB free / %.1f GB total • RAM %d / %d MB",
                telemetry.freeStorageGb, telemetry.totalStorageGb, telemetry.usedRamMb, telemetry.totalRamMb
            ),
            probableCause = if (!lowStorage) "Local Room database & memory healthy." else "Low internal storage (<1 GB).",
            safeSolution = if (!lowStorage) "No action needed." else "Free up space for voice notes and caches."
        )

        // 10. Speech Engine & TTS Health
        val sttOk = voiceEngine.isSpeechRecognitionAvailable()
        val ttsOk = voiceEngine.ttsReady.value
        val asOk = voiceEngine.assameseVoiceSupported.value
        checks += DiagnosticCheck(
            errorId = if (sttOk && ttsOk) "VOICE_OK" else "WARN_VOICE_ENGINE",
            title = "Speech Recognition & TTS",
            status = if (sttOk && ttsOk) DiagnosticStatus.OK else DiagnosticStatus.WARNING,
            description = "STT=${if (sttOk) "Ready" else "Missing"}, TTS=${if (ttsOk) "Ready" else "Loading"}, Assamese TTS=${if (asOk) "Available" else "Fallback EN/HI"}",
            probableCause = if (asOk) "All voice subsystems ready." else "Device TTS may lack an Assamese voice pack.",
            safeSolution = "Install Google Speech Services voice packs in Android Language Settings if needed."
        )

        return checks
    }
}
