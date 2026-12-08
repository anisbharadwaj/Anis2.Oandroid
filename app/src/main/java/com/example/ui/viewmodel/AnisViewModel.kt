package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.body.AnisServiceBridge
import com.example.body.CapturedNotification
import com.example.body.DeviceControlManager
import com.example.body.DeviceTelemetry
import com.example.body.DiagnosticCheck
import com.example.body.GestureTelemetry
import com.example.body.HandGestureType
import com.example.body.InstalledAppInfo
import com.example.body.LiveSensorSnapshot
import com.example.body.MlKitVisionHelper
import com.example.body.SelfDiagnosticEngine
import com.example.brain.AiBrainRepository
import com.example.brain.BrainTaskMode
import com.example.brain.OfflineAction
import com.example.brain.OfflineCommandEngine
import com.example.core.ActionType
import com.example.core.AiPersonality
import com.example.core.AnisLanguage
import com.example.core.AnisPlugin
import com.example.core.AnisThemeMode
import com.example.core.AssistantTask
import com.example.core.AutomationRule
import com.example.core.ChatMessage
import com.example.core.ExpenseEntry
import com.example.core.FocusSessionLog
import com.example.core.GeminiSpeedTier
import com.example.core.HabitItem
import com.example.core.MemoryCategory
import com.example.core.MemoryEntry
import com.example.core.PluginRegistry
import com.example.core.SecureVault
import com.example.core.SnippetItem
import com.example.core.TaskCategory
import com.example.core.TriggerType
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.memory.LocalMemoryRepository
import com.example.voice.AnisVoiceEngine
import com.example.voice.VoiceNoteFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PendingSensitiveAction {
    val title: String
    val description: String

    data class PhoneCall(val target: String) : PendingSensitiveAction {
        override val title = "Confirm Phone Call"
        override val description = "ANIS 2.0 will open the Phone Dialer for \"$target\". You place the call manually."
    }

    data class SmsDraft(val target: String, val message: String) : PendingSensitiveAction {
        override val title = "Confirm SMS Draft"
        override val description = "Open SMS composer to \"$target\" with message: \"${message.ifBlank { "(blank)" }}\""
    }

    data class WhatsAppDraft(val target: String, val message: String) : PendingSensitiveAction {
        override val title = "Confirm WhatsApp Action"
        override val description = "Open WhatsApp for \"$target\" with message: \"${message.ifBlank { "(blank)" }}\""
    }

    data object ClearConversations : PendingSensitiveAction {
        override val title = "Confirm Clear History"
        override val description = "Permanently delete local conversation history from ANIS Room storage?"
    }
}

class AnisAppContainer(appContext: Context) {
    val secureVault = SecureVault(appContext)
    val pluginRegistry = PluginRegistry()
    val deviceManager = DeviceControlManager(appContext)
    val voiceEngine = AnisVoiceEngine(appContext)
    val brainRepository = AiBrainRepository(secureVault)
    val diagnosticEngine = SelfDiagnosticEngine(appContext, deviceManager, voiceEngine, brainRepository, secureVault)
    val memoryRepository = LocalMemoryRepository(appContext)
}

class AnisViewModel(
    private val container: AnisAppContainer
) : ViewModel() {

    private val memoryRepo = container.memoryRepository
    private val brainRepo = container.brainRepository
    private val deviceManager = container.deviceManager
    val voiceEngine = container.voiceEngine
    val secureVault = container.secureVault
    private val pluginRegistry = container.pluginRegistry
    private val diagnosticEngine = container.diagnosticEngine

    val profileState: StateFlow<UiState<UserProfile?>> = memoryRepo.observeProfile()
        .wrapUiState("Failed to load profile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val memoriesState: StateFlow<UiState<List<MemoryEntry>>> = memoryRepo.observeMemories()
        .wrapUiState("Failed to load memories")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = memoryRepo.observeConversations()
        .wrapUiState("Failed to load conversation history")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val automationsState: StateFlow<UiState<List<AutomationRule>>> = memoryRepo.observeAutomations()
        .wrapUiState("Failed to load automation rules")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val tasksState: StateFlow<UiState<List<AssistantTask>>> = memoryRepo.observeTasks()
        .wrapUiState("Failed to load tasks & reminders")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val habitsState: StateFlow<List<HabitItem>> = memoryRepo.observeHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val expensesState: StateFlow<List<ExpenseEntry>> = memoryRepo.observeExpenses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val focusSessionsState: StateFlow<List<FocusSessionLog>> = memoryRepo.observeFocusSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val snippetsState: StateFlow<List<SnippetItem>> = memoryRepo.observeSnippets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notificationsState: StateFlow<List<CapturedNotification>> = AnisServiceBridge.notifications
    val notificationAccessLive: StateFlow<Boolean> = AnisServiceBridge.notificationListenerConnected
    val accessibilityLive: StateFlow<Boolean> = AnisServiceBridge.accessibilityConnected
    val activeScreenPackage: StateFlow<String> = AnisServiceBridge.lastScreenPackage
    val sensorSnapshot: StateFlow<LiveSensorSnapshot> = deviceManager.sensorSnapshot

    private val _telemetry = MutableStateFlow(deviceManager.readTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _locationLabel = MutableStateFlow("Tap refresh to query coarse location")
    val locationLabel: StateFlow<String> = _locationLabel.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _voiceNotes = MutableStateFlow<List<VoiceNoteFile>>(emptyList())
    val voiceNotes: StateFlow<List<VoiceNoteFile>> = _voiceNotes.asStateFlow()

    private val _plugins = MutableStateFlow(pluginRegistry.listPlugins())
    val plugins: StateFlow<List<AnisPlugin>> = _plugins.asStateFlow()

    private val _diagnostics = MutableStateFlow<List<DiagnosticCheck>>(emptyList())
    val diagnostics: StateFlow<List<DiagnosticCheck>> = _diagnostics.asStateFlow()

    private val _isRunningDiagnostics = MutableStateFlow(false)
    val isRunningDiagnostics: StateFlow<Boolean> = _isRunningDiagnostics.asStateFlow()

    private val _aiGenerationState = MutableStateFlow<UiState<String>>(UiState.Success(""))
    val aiGenerationState: StateFlow<UiState<String>> = _aiGenerationState.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _lastLatencyBadge = MutableStateFlow("Ready • 0ms local")
    val lastLatencyBadge: StateFlow<String> = _lastLatencyBadge.asStateFlow()

    private val _geminiPingResult = MutableStateFlow("Tap Ping to benchmark HTTP/2 RTT")
    val geminiPingResult: StateFlow<String> = _geminiPingResult.asStateFlow()

    private val _activeBrainMode = MutableStateFlow(BrainTaskMode.TURBO)
    val activeBrainMode: StateFlow<BrainTaskMode> = _activeBrainMode.asStateFlow()

    private val _geminiDoctorStatus = MutableStateFlow<UiState<String>>(UiState.Success("Not tested yet. Enter your API key and tap Doctor Verify."))
    val geminiDoctorStatus: StateFlow<UiState<String>> = _geminiDoctorStatus.asStateFlow()

    private val _speedTier = MutableStateFlow(secureVault.getSelectedSpeedTier())
    val speedTier: StateFlow<GeminiSpeedTier> = _speedTier.asStateFlow()

    private val _isGeminiOnline = MutableStateFlow(secureVault.hasActiveGeminiApiKey())
    val isGeminiOnline: StateFlow<Boolean> = _isGeminiOnline.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingSensitiveAction?>(null)
    val pendingAction: StateFlow<PendingSensitiveAction?> = _pendingAction.asStateFlow()

    private val _gestureEnabled = MutableStateFlow(false)
    val gestureEnabled: StateFlow<Boolean> = _gestureEnabled.asStateFlow()

    private val _gestureSensitivity = MutableStateFlow(1.0f)
    val gestureSensitivity: StateFlow<Float> = _gestureSensitivity.asStateFlow()

    private val _gestureTelemetry = MutableStateFlow(GestureTelemetry())
    val gestureTelemetry: StateFlow<GestureTelemetry> = _gestureTelemetry.asStateFlow()

    private val _lastGestureAction = MutableStateFlow("Gesture camera idle")
    val lastGestureAction: StateFlow<String> = _lastGestureAction.asStateFlow()

    private val _floatingMiniOrbEnabled = MutableStateFlow(true)
    val floatingMiniOrbEnabled: StateFlow<Boolean> = _floatingMiniOrbEnabled.asStateFlow()

    private val _visionSummary = MutableStateFlow<UiState<String>>(UiState.Success("Select a photo, PDF, or QR image to analyze."))
    val visionSummary: StateFlow<UiState<String>> = _visionSummary.asStateFlow()

    private val _pdfPreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val pdfPreviewBitmap: StateFlow<Bitmap?> = _pdfPreviewBitmap.asStateFlow()

    private val _ownerVerified = MutableStateFlow(!secureVault.hasOwnerPin() && !secureVault.isBiometricLockEnabled())
    val ownerVerified: StateFlow<Boolean> = _ownerVerified.asStateFlow()

    private var telemetryJob: Job? = null
    private var activeAiJob: Job? = null

    init {
        viewModelScope.launch {
            memoryRepo.ensureDefaultProfile()
            launch(Dispatchers.IO) { brainRepo.prewarmConnection() }
            refreshApps()
            refreshVoiceNotes()
            runDiagnostics(testCloudAi = false)
        }
        telemetryJob = viewModelScope.launch {
            while (true) {
                _telemetry.value = deviceManager.readTelemetry()
                delay(4000L)
            }
        }
    }

    private fun currentProfile(): UserProfile =
        (profileState.value as? UiState.Success)?.data ?: UserProfile()

    fun setOwnerVerified(verified: Boolean) {
        _ownerVerified.value = verified
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun postBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun setBrainMode(mode: BrainTaskMode) {
        _activeBrainMode.value = mode
    }

    fun setSpeedTier(tier: GeminiSpeedTier) {
        _speedTier.value = tier
        secureVault.setSelectedSpeedTier(tier)
        viewModelScope.launch {
            memoryRepo.updateProfile { it.copy(speedTier = tier.name) }
        }
    }

    fun clearAiCache() {
        brainRepo.clearResponseCache()
        _statusBanner.value = "AI response cache cleared."
    }

    fun toggleFloatingMiniOrb(enabled: Boolean) {
        _floatingMiniOrbEnabled.value = enabled
    }

    fun refreshTelemetry() {
        _telemetry.value = deviceManager.readTelemetry()
    }

    fun refreshLocation() {
        viewModelScope.launch {
            _locationLabel.value = deviceManager.getApproximateLocationLabel()
        }
    }

    fun refreshApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = deviceManager.getInstalledLauncherApps()
        }
    }

    fun refreshVoiceNotes() {
        _voiceNotes.value = voiceEngine.listVoiceNotes()
    }

    fun startVoiceCommand(preferOffline: Boolean = false) {
        val profile = currentProfile()
        val lang = AnisLanguage.fromCode(profile.preferredLanguage)
        voiceEngine.startListening(
            language = lang,
            preferOffline = preferOffline || !deviceManager.isOnline(),
            onFinalResult = { transcript ->
                submitPromptOrCommand(transcript, speakReply = true)
            },
            onError = { err ->
                _statusBanner.value = err
            }
        )
    }

    fun stopVoiceAndSpeech() {
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()
        activeAiJob?.cancel()
    }

    fun submitPromptOrCommand(
        rawText: String,
        speakReply: Boolean = false,
        bypassCache: Boolean = false,
        onNavigateRoute: ((String) -> Unit)? = null
    ) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return

        val profile = currentProfile()
        val language = AnisLanguage.fromCode(profile.preferredLanguage)
        val personality = AiPersonality.fromName(profile.aiPersonality)

        // Check custom voice automation rules first
        val rules = (automationsState.value as? UiState.Success)?.data.orEmpty()
        val matchedRule = rules.firstOrNull {
            it.enabled &&
                it.triggerType == TriggerType.VOICE.name &&
                clean.contains(it.triggerValue, ignoreCase = true)
        }
        if (matchedRule != null) {
            executeAutomationRule(matchedRule, onNavigateRoute)
            return
        }

        // Log user turn immediately to Room
        viewModelScope.launch {
            memoryRepo.addChatMessage("USER", clean, language.code, "Owner")
        }

        // Try sub-millisecond offline / local device / converter / dev command first
        val t0 = System.nanoTime()
        val offlineAction = OfflineCommandEngine.parseCommand(clean, language)
        if (offlineAction != null) {
            val elapsedMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            _lastLatencyBadge.value = "Instant Local Core • ${elapsedMs}ms"
            handleOfflineAction(offlineAction, language, speakReply, elapsedMs, onNavigateRoute)
            return
        }

        // Otherwise stream directly from Gemini REST SSE using GEMINI_API_KEY
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _aiGenerationState.value = UiState.Loading
            _streamingReply.value = ""
            try {
                val memories = if (profile.memoryEnabled) {
                    (memoriesState.value as? UiState.Success)?.data.orEmpty()
                } else emptyList()
                val history = (messagesState.value as? UiState.Success)?.data.orEmpty()
                    .map { it.role to it.content }

                var finalReply = ""
                var providerUsed = _speedTier.value.modelId
                var totalMs = 0L
                var firstTokenMs = 0L

                brainRepo.streamChatReply(
                    userPrompt = clean,
                    historyPairs = history,
                    language = language,
                    personality = personality,
                    memories = memories,
                    mode = _activeBrainMode.value,
                    isOnline = deviceManager.isOnline(),
                    speedTier = _speedTier.value,
                    bypassCache = bypassCache
                ).collect { chunk ->
                    finalReply = chunk.text
                    providerUsed = chunk.providerUsed
                    totalMs = chunk.totalMs
                    firstTokenMs = chunk.firstTokenMs
                    _streamingReply.value = chunk.text
                    if (!chunk.isFinal && chunk.firstTokenMs > 0L) {
                        _lastLatencyBadge.value = "$providerUsed • 1st token ${chunk.firstTokenMs}ms"
                    }
                }

                _streamingReply.value = ""
                _aiGenerationState.value = UiState.Success(finalReply)
                _lastLatencyBadge.value = "$providerUsed • ${firstTokenMs}ms→${totalMs}ms"
                memoryRepo.addChatMessage(
                    role = "ASSISTANT",
                    content = finalReply,
                    languageCode = language.code,
                    provider = providerUsed,
                    latencyMs = totalMs
                )
                if (speakReply) {
                    voiceEngine.speak(finalReply, language, profile.voiceSpeed.toFloat())
                }
            } catch (e: CancellationException) {
                _streamingReply.value = ""
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI reply failed", e)
                _streamingReply.value = ""
                val errMsg = e.localizedMessage ?: "Gemini API error occurred."
                _aiGenerationState.value = UiState.Error(errMsg)
                _statusBanner.value = errMsg
                memoryRepo.addChatMessage("SYSTEM", "Error: $errMsg", language.code, "Diagnostics")
            }
        }
    }

    private fun handleOfflineAction(
        action: OfflineAction,
        language: AnisLanguage,
        speakReply: Boolean,
        elapsedMs: Long,
        onNavigateRoute: ((String) -> Unit)?
    ) {
        val profile = currentProfile()
        var replyText = ""
        var toolName = "offline_core"

        when (action) {
            is OfflineAction.ReplyOnly -> {
                replyText = action.text
                toolName = action.toolName
            }
            is OfflineAction.LaunchApp -> {
                val res = deviceManager.launchAppByQuery(action.appQuery)
                replyText = res.fold(
                    onSuccess = { "Launched $it." },
                    onFailure = { it.localizedMessage ?: "App not found." }
                )
                toolName = "app_launcher"
            }
            is OfflineAction.ToggleFlashlight -> {
                val res = deviceManager.setFlashlight(action.turnOn)
                replyText = res.fold(
                    onSuccess = { on -> if (on) "Flashlight turned ON." else "Flashlight turned OFF." },
                    onFailure = { "Flashlight error: ${it.localizedMessage}" }
                )
                refreshTelemetry()
                toolName = "flashlight"
            }
            is OfflineAction.AdjustVolume -> {
                val pct = deviceManager.stepMediaVolume(action.direction)
                replyText = "Media volume adjusted to $pct%."
                refreshTelemetry()
                toolName = "volume_control"
            }
            is OfflineAction.SetVolumePercent -> {
                val pct = deviceManager.setMediaVolumePercent(action.percent)
                replyText = "Media volume set to $pct%."
                refreshTelemetry()
                toolName = "volume_control"
            }
            is OfflineAction.OpenSettingsPanel -> {
                val res = deviceManager.openSystemSettings(action.target)
                replyText = if (res.isSuccess) action.reply else "Unable to open settings: ${res.exceptionOrNull()?.localizedMessage}"
                toolName = "settings_panel"
            }
            is OfflineAction.SetAlarm -> {
                val res = deviceManager.openAlarm(action.hour, action.minute, action.label)
                replyText = if (res.isSuccess) action.reply else "Alarm intent unavailable."
                toolName = "alarm_clock"
            }
            is OfflineAction.SetTimer -> {
                val res = deviceManager.openTimer(action.seconds, action.label)
                replyText = if (res.isSuccess) action.reply else "Timer intent unavailable."
                toolName = "timer"
            }
            is OfflineAction.AddReminder -> {
                viewModelScope.launch {
                    memoryRepo.addTask(action.title, TaskCategory.REMINDER, "Reminder")
                }
                deviceManager.postReminderNotification("Reminder Saved", action.title)
                replyText = action.reply
                toolName = "reminders"
            }
            is OfflineAction.AddMemory -> {
                viewModelScope.launch {
                    val res = memoryRepo.addMemory(
                        title = action.content.take(40),
                        content = action.content,
                        category = MemoryCategory.FACT
                    )
                    _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                }
                replyText = "Saved to Room Memory: \"${action.content}\"."
                toolName = "memory_save"
            }
            is OfflineAction.ConfirmCall -> {
                _pendingAction.value = PendingSensitiveAction.PhoneCall(action.target)
                replyText = action.reply
                toolName = "call_confirm"
            }
            is OfflineAction.ConfirmSms -> {
                _pendingAction.value = PendingSensitiveAction.SmsDraft(action.target, action.message)
                replyText = action.reply
                toolName = "sms_confirm"
            }
            is OfflineAction.ConfirmWhatsApp -> {
                _pendingAction.value = PendingSensitiveAction.WhatsAppDraft(action.target, action.message)
                replyText = action.reply
                toolName = "whatsapp_confirm"
            }
            is OfflineAction.OpenEmail -> {
                val res = deviceManager.openEmailComposer(action.recipient, action.subject)
                replyText = if (res.isSuccess) action.reply else "No email client available."
                toolName = "email_composer"
            }
            is OfflineAction.OpenCalendarEvent -> {
                val res = deviceManager.openCalendarInsert(action.title)
                replyText = if (res.isSuccess) action.reply else "Calendar app unavailable."
                toolName = "calendar"
            }
            is OfflineAction.OpenYouTube -> {
                val res = deviceManager.openYouTubeSearch(action.query)
                replyText = if (res.isSuccess) action.reply else "Unable to open YouTube."
                toolName = "youtube"
            }
            is OfflineAction.OpenNavigation -> {
                val res = deviceManager.openNavigation(action.destination)
                replyText = if (res.isSuccess) action.reply else "No maps application available."
                toolName = "navigation"
            }
            is OfflineAction.DeviceStatusCheck -> {
                val t = deviceManager.readTelemetry()
                replyText = "Battery ${t.batteryPercent}% (${if (t.isCharging) "Charging" else "Discharging"}, ${t.batteryTempC}°C), " +
                    "RAM ${t.usedRamMb}/${t.totalRamMb} MB, Storage %.1f/%.1f GB free, Network: ${t.networkLabel}."
                        .format(t.freeStorageGb, t.totalStorageGb)
                toolName = "device_telemetry"
            }
            is OfflineAction.NavigateScreen -> {
                onNavigateRoute?.invoke(action.route)
                replyText = action.reply
                toolName = "navigation_shortcut"
            }
            OfflineAction.OpenCamera -> {
                val res = deviceManager.openCameraApp()
                replyText = if (res.isSuccess) "Opening camera." else "Camera unavailable."
                toolName = "camera_launch"
            }
            OfflineAction.OpenDiagnostics -> {
                onNavigateRoute?.invoke("diagnostics")
                runDiagnostics(testCloudAi = true)
                replyText = "Running ANIS 2.0 full system diagnostics."
                toolName = "self_diagnostics"
            }
        }

        viewModelScope.launch {
            memoryRepo.addChatMessage("ASSISTANT", replyText, language.code, "Offline Core", toolName, elapsedMs)
        }
        _aiGenerationState.value = UiState.Success(replyText)
        if (speakReply) {
            voiceEngine.speak(replyText, language, profile.voiceSpeed.toFloat())
        }
    }

    fun confirmPendingSensitiveAction() {
        val pending = _pendingAction.value ?: return
        _pendingAction.value = null
        when (pending) {
            is PendingSensitiveAction.PhoneCall -> {
                val res = deviceManager.openDialer(pending.target)
                _statusBanner.value = if (res.isSuccess) "Dialer opened for ${pending.target}" else "Unable to open dialer"
            }
            is PendingSensitiveAction.SmsDraft -> {
                val res = deviceManager.openSmsComposer(pending.target, pending.message)
                _statusBanner.value = if (res.isSuccess) "SMS composer opened" else "No SMS app found"
            }
            is PendingSensitiveAction.WhatsAppDraft -> {
                val res = deviceManager.openWhatsApp(pending.target, pending.message)
                _statusBanner.value = if (res.isSuccess) "WhatsApp opened for confirmation" else "WhatsApp unavailable"
            }
            PendingSensitiveAction.ClearConversations -> {
                viewModelScope.launch {
                    memoryRepo.clearConversations()
                    _statusBanner.value = "Conversation history cleared."
                }
            }
        }
    }

    fun dismissPendingAction() {
        _pendingAction.value = null
    }

    fun requestClearConversations() {
        _pendingAction.value = PendingSensitiveAction.ClearConversations
    }

    // Profile & Preferences
    fun updateLanguage(language: AnisLanguage) {
        viewModelScope.launch {
            memoryRepo.updateProfile { it.copy(preferredLanguage = language.code) }
            voiceEngine.applyLanguageAndSpeed(language, currentProfile().voiceSpeed.toFloat())
        }
    }

    fun updatePersonality(personality: AiPersonality) {
        viewModelScope.launch {
            memoryRepo.updateProfile { it.copy(aiPersonality = personality.name) }
        }
    }

    fun updateThemeMode(themeMode: AnisThemeMode) {
        viewModelScope.launch {
            memoryRepo.updateProfile { it.copy(themeMode = themeMode.name) }
        }
    }

    fun updateVoiceSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        viewModelScope.launch {
            memoryRepo.updateProfile { it.copy(voiceSpeed = clamped.toDouble()) }
            voiceEngine.applyLanguageAndSpeed(AnisLanguage.fromCode(currentProfile().preferredLanguage), clamped)
        }
    }

    fun updateTogglePreferences(
        wakeWordEnabled: Boolean? = null,
        continuousListening: Boolean? = null,
        memoryEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            memoryRepo.updateProfile { cur ->
                cur.copy(
                    wakeWordEnabled = wakeWordEnabled ?: cur.wakeWordEnabled,
                    continuousListening = continuousListening ?: cur.continuousListening,
                    memoryEnabled = memoryEnabled ?: cur.memoryEnabled
                )
            }
        }
    }

    // Memory, Tasks, Automations, Habits, Expenses, Focus, Snippets
    fun addMemory(title: String, content: String, category: MemoryCategory, tags: List<String>, pinned: Boolean) {
        viewModelScope.launch {
            val res = memoryRepo.addMemory(title, content, category, tags, pinned)
            _statusBanner.value = res.fold(
                onSuccess = { "Saved to ANIS Memory." },
                onFailure = { it.localizedMessage ?: "Failed to save memory." }
            )
        }
    }

    fun toggleMemoryPin(entry: MemoryEntry) {
        viewModelScope.launch {
            memoryRepo.updateMemory(
                memoryId = entry.id,
                title = entry.title,
                content = entry.content,
                category = MemoryCategory.fromName(entry.category),
                pinned = !entry.pinned
            )
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch { memoryRepo.deleteMemory(memoryId) }
    }

    fun addTask(title: String, category: TaskCategory, dueLabel: String, notes: String? = null) {
        viewModelScope.launch {
            val res = memoryRepo.addTask(title, category, dueLabel, notes)
            if (res.isSuccess && category == TaskCategory.REMINDER) {
                deviceManager.postReminderNotification("Reminder Active", "$title • $dueLabel")
            }
            _statusBanner.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun toggleTask(task: AssistantTask) {
        viewModelScope.launch { memoryRepo.toggleTaskCompleted(task.id, !task.completed) }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch { memoryRepo.deleteTask(taskId) }
    }

    fun addHabit(title: String, target: String = "Daily") {
        viewModelScope.launch { memoryRepo.addHabit(title, target) }
    }

    fun toggleHabit(habit: HabitItem) {
        viewModelScope.launch { memoryRepo.toggleHabitToday(habit) }
    }

    fun deleteHabit(id: String) {
        viewModelScope.launch { memoryRepo.deleteHabit(id) }
    }

    fun addExpense(title: String, amount: Double, category: String) {
        viewModelScope.launch { memoryRepo.addExpense(title, amount, category) }
    }

    fun deleteExpense(id: String) {
        viewModelScope.launch { memoryRepo.deleteExpense(id) }
    }

    fun logFocusSession(label: String, minutes: Int) {
        viewModelScope.launch {
            memoryRepo.logFocusSession(label, minutes)
            deviceManager.postReminderNotification("Focus Complete", "$label ($minutes min) logged!")
        }
    }

    fun saveSnippet(title: String, content: String, category: String = "Prompt") {
        viewModelScope.launch {
            memoryRepo.saveSnippet(title, content, category)
            _statusBanner.value = "Snippet saved."
        }
    }

    fun deleteSnippet(id: String) {
        viewModelScope.launch { memoryRepo.deleteSnippet(id) }
    }

    fun addAutomationRule(
        name: String,
        triggerType: TriggerType,
        triggerValue: String,
        actionType: ActionType,
        actionPayload: String
    ) {
        viewModelScope.launch {
            val res = memoryRepo.addAutomation(name, triggerType, triggerValue, actionType, actionPayload)
            _statusBanner.value = res.fold(
                onSuccess = { "Automation rule \"$name\" added." },
                onFailure = { it.localizedMessage ?: "Failed to create rule." }
            )
        }
    }

    fun toggleAutomation(rule: AutomationRule) {
        viewModelScope.launch { memoryRepo.toggleAutomation(rule.id, !rule.enabled) }
    }

    fun deleteAutomation(ruleId: String) {
        viewModelScope.launch { memoryRepo.deleteAutomation(ruleId) }
    }

    fun executeAutomationRule(rule: AutomationRule, onNavigateRoute: ((String) -> Unit)? = null) {
        viewModelScope.launch { memoryRepo.incrementAutomationRunCount(rule.id) }
        when (ActionType.fromName(rule.actionType)) {
            ActionType.OPEN_APP -> {
                val res = deviceManager.launchAppByQuery(rule.actionPayload)
                _statusBanner.value = res.fold({ "Opened $it" }, { it.localizedMessage })
            }
            ActionType.FLASHLIGHT -> {
                deviceManager.setFlashlight(!_telemetry.value.flashlightOn)
                refreshTelemetry()
            }
            ActionType.VOLUME -> {
                val pct = rule.actionPayload.toIntOrNull() ?: 60
                deviceManager.setMediaVolumePercent(pct)
                refreshTelemetry()
            }
            ActionType.REMINDER -> {
                addTask(rule.actionPayload.ifBlank { rule.name }, TaskCategory.REMINDER, "Automated")
            }
            ActionType.AI_PROMPT -> {
                submitPromptOrCommand(rule.actionPayload.ifBlank { rule.name }, speakReply = true)
            }
            ActionType.NAVIGATE -> {
                if (rule.actionPayload.startsWith("screen:")) {
                    onNavigateRoute?.invoke(rule.actionPayload.removePrefix("screen:"))
                } else {
                    deviceManager.openNavigation(rule.actionPayload)
                }
            }
            ActionType.SETTINGS -> {
                deviceManager.openSystemSettings(rule.actionPayload.lowercase())
            }
        }
    }

    // Gesture Controls
    fun setGestureEnabled(enabled: Boolean) {
        _gestureEnabled.value = enabled
        if (!enabled) {
            _lastGestureAction.value = "Camera gesture tracking disabled (battery saved)"
        }
    }

    fun setGestureSensitivity(value: Float) {
        _gestureSensitivity.value = value.coerceIn(0.4f, 1.8f)
    }

    fun updateGestureTelemetry(telemetry: GestureTelemetry) {
        _gestureTelemetry.value = telemetry
    }

    fun handleDetectedGesture(gesture: HandGestureType, onNavigateRoute: (String) -> Unit) {
        val rules = (automationsState.value as? UiState.Success)?.data.orEmpty()
        val customRule = rules.firstOrNull {
            it.enabled &&
                it.triggerType == TriggerType.GESTURE.name &&
                it.triggerValue.equals(gesture.name, ignoreCase = true)
        }
        if (customRule != null) {
            _lastGestureAction.value = "Custom rule: ${customRule.name}"
            executeAutomationRule(customRule, onNavigateRoute)
            return
        }

        when (gesture) {
            HandGestureType.OPEN_PALM -> {
                _lastGestureAction.value = "Open Palm -> Dashboard"
                onNavigateRoute("desktop")
            }
            HandGestureType.CLOSED_FIST -> _lastGestureAction.value = "Closed Fist -> Paused"
            HandGestureType.TWO_FINGERS -> {
                _lastGestureAction.value = "Two Fingers -> Holographic Mode"
                onNavigateRoute("holographic")
            }
            HandGestureType.SWIPE_LEFT -> {
                _lastGestureAction.value = "Swipe Left -> Chat"
                onNavigateRoute("chat")
            }
            HandGestureType.SWIPE_RIGHT -> {
                _lastGestureAction.value = "Swipe Right -> Device Monitor"
                onNavigateRoute("device")
            }
            HandGestureType.THUMB_UP -> {
                val pct = deviceManager.stepMediaVolume(+1)
                _lastGestureAction.value = "Thumb Up -> Volume $pct%"
            }
            HandGestureType.THUMB_DOWN -> {
                val pct = deviceManager.stepMediaVolume(-1)
                _lastGestureAction.value = "Thumb Down -> Volume $pct%"
            }
            HandGestureType.INDEX_POINT -> _lastGestureAction.value = "Index Point -> Quick Focus"
            HandGestureType.PINCH -> {
                _lastGestureAction.value = "Pinch -> Power Suite"
                onNavigateRoute("tools")
            }
            HandGestureType.NONE -> Unit
        }
    }

    // Vision, QR, OCR, PDF
    fun analyzeBitmapWithGemini(bitmap: Bitmap, prompt: String) {
        viewModelScope.launch {
            _visionSummary.value = UiState.Loading
            try {
                val p = currentProfile()
                val result = brainRepo.analyzeImage(
                    bitmap = bitmap,
                    prompt = prompt,
                    language = AnisLanguage.fromCode(p.preferredLanguage),
                    personality = AiPersonality.fromName(p.aiPersonality)
                )
                _visionSummary.value = UiState.Success("[${result.providerUsed}]\n${result.text}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _visionSummary.value = UiState.Error(e.localizedMessage ?: "Image analysis failed.")
            }
        }
    }

    fun scanQrFromBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _visionSummary.value = UiState.Loading
            val res = MlKitVisionHelper.scanBarcodes(bitmap)
            _visionSummary.value = res.fold(
                onSuccess = { codes ->
                    if (codes.isEmpty()) UiState.Success("No QR or barcode detected in the selected image.")
                    else UiState.Success("QR / Barcode Detected:\n" + codes.joinToString("\n• ", prefix = "• "))
                },
                onFailure = { UiState.Error(it.localizedMessage ?: "QR scan failed.") }
            )
        }
    }

    fun extractOcrFromBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _visionSummary.value = UiState.Loading
            val res = MlKitVisionHelper.extractTextOcr(bitmap)
            _visionSummary.value = res.fold(
                onSuccess = { txt ->
                    if (txt.isBlank()) UiState.Success("No readable text detected.")
                    else UiState.Success("OCR Extracted Text:\n\n$txt")
                },
                onFailure = { UiState.Error(it.localizedMessage ?: "OCR failed.") }
            )
        }
    }

    fun processPdfUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _visionSummary.value = UiState.Loading
            val loadRes = MlKitVisionHelper.loadPdfAndExtractText(context, uri)
            if (loadRes.isFailure) {
                _visionSummary.value = UiState.Error(loadRes.exceptionOrNull()?.localizedMessage ?: "Failed to read PDF.")
                return@launch
            }
            val pdf = loadRes.getOrThrow()
            _pdfPreviewBitmap.value = pdf.firstPageBitmap
            if (pdf.extractedText.isBlank()) {
                _visionSummary.value = UiState.Success("Loaded ${pdf.fileName} (${pdf.pageCount} pages). No OCR text detected on first pages.")
                return@launch
            }
            if (!deviceManager.isOnline() || !secureVault.hasActiveGeminiApiKey()) {
                _visionSummary.value = UiState.Success("Offline PDF OCR (${pdf.fileName}, ${pdf.pageCount} pages):\n\n${pdf.extractedText.take(2500)}")
                return@launch
            }
            try {
                val summary = brainRepo.summarizeDocumentText(
                    pdf.fileName,
                    pdf.extractedText,
                    AnisLanguage.fromCode(currentProfile().preferredLanguage)
                )
                _visionSummary.value = UiState.Success("${pdf.fileName} (${pdf.pageCount} pages) • ${summary.providerUsed}\n\n${summary.text}\n\n--- Extracted Text Preview ---\n${pdf.extractedText.take(1200)}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _visionSummary.value = UiState.Success("OCR succeeded (${pdf.fileName}), Gemini summary failed (${e.localizedMessage}):\n\n${pdf.extractedText.take(1500)}")
            }
        }
    }

    // Hardware Lab, Sensors, Clipboard, Morse, Latency
    fun startSensors() = deviceManager.startSensorMonitoring()
    fun stopSensors() = deviceManager.stopSensorMonitoring()
    fun triggerHaptic(pattern: Int = 0) = deviceManager.triggerHapticPulse(pattern)
    fun playBeep() = deviceManager.playTestTone()

    fun copyText(label: String, text: String) {
        deviceManager.copyToClipboard(label, text)
        _statusBanner.value = "$label copied to clipboard."
    }

    fun readClipboard(): String = deviceManager.readClipboardText()

    fun blinkMorseTorch(msg: String) {
        viewModelScope.launch {
            _statusBanner.value = "Transmitting Morse via torch: ${msg.ifBlank { "SOS" }}"
            deviceManager.blinkMorseWithTorch(msg)
        }
    }

    fun benchmarkGeminiLatency() {
        viewModelScope.launch {
            _geminiPingResult.value = "Measuring HTTP/2 RTT..."
            val res = brainRepo.measureNetworkPingMs()
            _geminiPingResult.value = res.fold(
                onSuccess = { ms -> "Gemini Endpoint RTT: ${ms}ms (HTTP/2 pooled)" },
                onFailure = { "Ping failed: ${it.localizedMessage}" }
            )
        }
    }

    fun verifyGeminiApiKeyDoctor(keyInput: String) {
        val key = keyInput.trim()
        if (key.isNotBlank()) {
            secureVault.saveSecret(SecureVault.KEY_GEMINI_API_KEY_OVERRIDE, key)
        }
        if (!secureVault.hasActiveGeminiApiKey()) {
            _geminiDoctorStatus.value = UiState.Error("🔴 No active Gemini API key found. Please enter a valid API key.")
            return
        }
        viewModelScope.launch {
            _geminiDoctorStatus.value = UiState.Loading
            val res = brainRepo.testGeminiConnectivity()
            _geminiDoctorStatus.value = res.fold(
                onSuccess = { msg ->
                    _isGeminiOnline.value = true
                    UiState.Success("🟢 ONLINE & VERIFIED (Gemini 3.5 Flash Brain Active)\n$msg")
                },
                onFailure = { err ->
                    _isGeminiOnline.value = false
                    UiState.Error("🔴 Verification Failed: ${err.localizedMessage ?: "Invalid API key or network unreachable."}")
                }
            )
        }
    }

    // Backup & Restore
    fun buildBackupJson(): String {
        val mem = (memoriesState.value as? UiState.Success)?.data.orEmpty()
        val tsk = (tasksState.value as? UiState.Success)?.data.orEmpty()
        val aut = (automationsState.value as? UiState.Success)?.data.orEmpty()
        val msg = (messagesState.value as? UiState.Success)?.data.orEmpty()
        return memoryRepo.exportBackupJson(mem, tsk, aut, msg, habitsState.value, expensesState.value)
    }

    fun restoreBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                }
                val res = memoryRepo.restoreBackupJson(json)
                _statusBanner.value = res.fold(
                    onSuccess = { count -> "Restored $count items from backup." },
                    onFailure = { "Restore failed: ${it.localizedMessage}" }
                )
            } catch (e: Exception) {
                _statusBanner.value = "Unable to read backup file: ${e.localizedMessage}"
            }
        }
    }

    // Plugins & Diagnostics
    fun togglePlugin(id: String) {
        _plugins.value = pluginRegistry.togglePlugin(id)
    }

    fun addCustomSkill(name: String, description: String) {
        if (name.isBlank() || description.isBlank()) return
        _plugins.value = pluginRegistry.registerCustomSkill(name, description)
    }

    fun runDiagnostics(testCloudAi: Boolean) {
        viewModelScope.launch {
            _isRunningDiagnostics.value = true
            try {
                _diagnostics.value = diagnosticEngine.runFullDiagnostics(testCloudAi)
            } finally {
                _isRunningDiagnostics.value = false
            }
        }
    }

    // Device quick helpers
    fun toggleFlashlight() {
        val res = deviceManager.setFlashlight(!_telemetry.value.flashlightOn)
        if (res.isFailure) {
            _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Flashlight unavailable"
        }
        refreshTelemetry()
    }

    fun setVolumePercent(pct: Int) {
        deviceManager.setMediaVolumePercent(pct)
        refreshTelemetry()
    }

    fun launchApp(packageName: String) {
        val res = deviceManager.openPackage(packageName)
        if (res.isFailure) {
            _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Unable to open app"
        }
    }

    fun openSettingsTarget(target: String) {
        deviceManager.openSystemSettings(target)
    }

    fun startOrStopVoiceNoteRecording() {
        if (voiceEngine.isRecordingNote.value) {
            voiceEngine.stopVoiceNoteRecording()
            refreshVoiceNotes()
            _statusBanner.value = "Voice note saved."
        } else {
            val res = voiceEngine.startVoiceNoteRecording()
            _statusBanner.value = res.fold(
                onSuccess = { "Recording voice note: $it" },
                onFailure = { "Recording error: ${it.localizedMessage}" }
            )
        }
    }

    fun playVoiceNote(path: String) {
        val res = voiceEngine.playVoiceNote(path)
        if (res.isFailure) {
            _statusBanner.value = "Playback error: ${res.exceptionOrNull()?.localizedMessage}"
        }
    }

    fun deleteVoiceNote(path: String) {
        voiceEngine.deleteVoiceNote(path)
        refreshVoiceNotes()
    }

    fun summarizeNotificationsWithAi() {
        val notifs = notificationsState.value
        if (notifs.isEmpty()) {
            _statusBanner.value = "No captured notifications to summarize."
            return
        }
        val text = notifs.take(12).joinToString("\n") { "- [${it.appPackage}] ${it.title}: ${it.text}" }
        submitPromptOrCommand("Summarize these notifications by priority and suggest quick actions:\n$text", speakReply = false)
    }

    private fun <T> Flow<T>.wrapUiState(fallbackError: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, fallbackError, error)
                emit(UiState.Error(error.message ?: fallbackError))
            }

    override fun onCleared() {
        telemetryJob?.cancel()
        activeAiJob?.cancel()
        deviceManager.stopSensorMonitoring()
        voiceEngine.release()
        super.onCleared()
    }

    companion object {
        private const val TAG = "AnisViewModel"
    }
}
