package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.AnisLanguage
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.ui.components.AnisGlassCard
import com.example.ui.components.HolographicAiOrb
import com.example.ui.components.StatusHudChip
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeuralViolet
import com.example.ui.theme.SpaceObsidian
import com.example.ui.viewmodel.AnisViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnisHomeScreen(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceEngine.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceEngine.isSpeaking.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceEngine.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceEngine.partialTranscript.collectAsStateWithLifecycle()
    val aiState by viewModel.aiGenerationState.collectAsStateWithLifecycle()
    val gestureEnabled by viewModel.gestureEnabled.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    var quickInput by remember { mutableStateOf("") }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceCommand()
        } else {
            viewModel.postBanner("Microphone permission denied. Use text input or grant permission in Settings.")
        }
    }

    val triggerMic = {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            if (isListening || isSpeaking) viewModel.stopVoiceAndSpeech() else viewModel.startVoiceCommand()
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with ANIS 2.0 Logo & Live Network/AI Status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_anis_logo_1796452471918),
                    contentDescription = "ANIS 2.0 Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, CyberCyan.copy(alpha = 0.7f), CircleShape)
                )
                Column {
                    Text("ANIS 2.0", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                    Text(
                        "Owner: ${profile.ownerTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusHudChip(
                    label = if (telemetry.isOnline) "ONLINE" else "OFFLINE",
                    color = if (telemetry.isOnline) EmeraldOnline else AmberWarning
                )
                IconButton(
                    onClick = { onNavigate("settings") },
                    modifier = Modifier.size(48.dp).testTag("home_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings & Security", tint = CyberCyan)
                }
            }
        }

        // Holographic Neural Core Hero Card
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusHudChip(
                        label = when {
                            isListening -> "LISTENING (${AnisLanguage.fromCode(profile.preferredLanguage).label.uppercase()})"
                            isSpeaking -> "SPEAKING"
                            aiState is UiState.Loading -> "THINKING"
                            else -> "NEURAL CORE READY"
                        },
                        color = when {
                            isListening -> CyberCyan
                            isSpeaking -> NeuralViolet
                            aiState is UiState.Loading -> ElectricBlue
                            else -> EmeraldOnline
                        }
                    )
                    StatusHudChip(
                        label = if (gestureEnabled) "GESTURE CAM ON" else "CAM STANDBY",
                        color = if (gestureEnabled) CyberCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(14.dp))
                HolographicAiOrb(
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    isThinking = aiState is UiState.Loading,
                    rmsLevel = rmsLevel,
                    size = 186.dp,
                    onClick = triggerMic
                )
                Spacer(Modifier.height(10.dp))
                VoiceWaveformVisualizer(isActive = isListening || isSpeaking, rmsLevel = rmsLevel)

                if (partialTranscript.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "\"$partialTranscript\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberCyan
                    )
                }

                val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
                val latencyBadge by viewModel.lastLatencyBadge.collectAsStateWithLifecycle()
                val latestReply = when (val s = aiState) {
                    is UiState.Success -> s.data
                    is UiState.Error -> "Error: ${s.message}"
                    UiState.Loading -> streamingReply.ifBlank { "Streaming Gemini response..." }
                }
                if (latestReply.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = latestReply.take(240) + if (latestReply.length > 240) "..." else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = latencyBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldOnline
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = triggerMic,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("home_mic_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isListening || isSpeaking) NeuralViolet else CyberCyan,
                            contentColor = SpaceObsidian
                        )
                    ) {
                        Icon(
                            if (isListening || isSpeaking) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Microphone"
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isListening) "Stop Mic" else if (isSpeaking) "Interrupt" else "Hey Anis")
                    }
                    Button(
                        onClick = { onNavigate("holographic") },
                        modifier = Modifier.height(48.dp).testTag("home_holo_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Holo HUD")
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Wake-word \"Hey Anis\" (explicit opt-in)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = profile.wakeWordEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateTogglePreferences(wakeWordEnabled = enabled)
                        }
                    )
                }
            }
        }

        // Quick Text Command / AI Prompt Bar
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("DIRECT NEURAL INPUT", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quickInput,
                    onValueChange = { quickInput = it },
                    placeholder = { Text("Ask Gemini or try: \"convert 10 km to miles\", \"battery\"...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("home_quick_input")
                )
                FilledTonalIconButton(
                    onClick = {
                        if (quickInput.isNotBlank()) {
                            val cmd = quickInput
                            quickInput = ""
                            viewModel.submitPromptOrCommand(cmd, speakReply = false, onNavigateRoute = onNavigate)
                        }
                    },
                    modifier = Modifier.size(48.dp).testTag("home_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send command", tint = CyberCyan)
                }
            }
        }

        // Quick Actions Grid
        Text("COMMAND MODULES", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 3
        ) {
            QuickActionTile("100+ Tools", Icons.Default.Bolt, Modifier.weight(1f)) { onNavigate("tools") }
            QuickActionTile("AI Chat", Icons.AutoMirrored.Filled.Chat, Modifier.weight(1f)) { onNavigate("chat") }
            QuickActionTile("Dashboard", Icons.Default.Dashboard, Modifier.weight(1f)) { onNavigate("desktop") }
            QuickActionTile("Gestures", Icons.Default.PanTool, Modifier.weight(1f)) { onNavigate("gestures") }
            QuickActionTile("App Grid", Icons.Default.Apps, Modifier.weight(1f)) { onNavigate("apps") }
            QuickActionTile(
                if (telemetry.flashlightOn) "Torch ON" else "Torch",
                Icons.Default.FlashlightOn,
                Modifier.weight(1f)
            ) { viewModel.toggleFlashlight() }
            QuickActionTile("Memory", Icons.Default.Memory, Modifier.weight(1f)) { onNavigate("memory") }
            QuickActionTile("Automation", Icons.Default.Bolt, Modifier.weight(1f)) { onNavigate("automation") }
            QuickActionTile("Device HUD", Icons.Default.CameraAlt, Modifier.weight(1f)) { onNavigate("device") }
            QuickActionTile("Diagnostics", Icons.Default.HealthAndSafety, Modifier.weight(1f)) { onNavigate("diagnostics") }
            QuickActionTile("Settings", Icons.Default.Settings, Modifier.weight(1f)) { onNavigate("settings") }
        }

        // Live Telemetry Snapshot Strip
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TelemetryBadge("BATTERY", "${telemetry.batteryPercent}% ${if (telemetry.isCharging) "⚡" else ""}")
                TelemetryBadge("RAM", "${telemetry.usedRamMb}/${telemetry.totalRamMb}MB")
                TelemetryBadge("STORAGE", String.format("%.1f GB free", telemetry.freeStorageGb))
                TelemetryBadge("VOLUME", "${telemetry.mediaVolumePercent}%")
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AnisGlassCard(
        modifier = modifier.height(86.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = CyberCyan, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun TelemetryBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, color = CyberCyan, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HolographicModeScreen(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceEngine.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceEngine.isSpeaking.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceEngine.rmsLevel.collectAsStateWithLifecycle()
    val aiState by viewModel.aiGenerationState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val partial by viewModel.voiceEngine.partialTranscript.collectAsStateWithLifecycle()

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startVoiceCommand()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(ElectricBlue.copy(alpha = 0.22f), SpaceObsidian)))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_anis_hud_bg_1796452471203),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.35f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusHudChip("HOLOGRAPHIC HUD MODE", CyberCyan)
                StatusHudChip("${telemetry.batteryPercent}% • ${telemetry.networkLabel}", EmeraldOnline)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HolographicAiOrb(
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    isThinking = aiState is UiState.Loading,
                    rmsLevel = rmsLevel,
                    size = 250.dp,
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            if (isListening || isSpeaking) viewModel.stopVoiceAndSpeech() else viewModel.startVoiceCommand()
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                )
                Spacer(Modifier.height(18.dp))
                VoiceWaveformVisualizer(isActive = isListening || isSpeaking, rmsLevel = rmsLevel)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = when {
                        isListening -> partial.ifBlank { "Listening to Anis Bharadwaj..." }
                        isSpeaking -> "Speaking response..."
                        aiState is UiState.Loading -> streamingReply.ifBlank { "Streaming Gemini neural response..." }
                        aiState is UiState.Success -> (aiState as UiState.Success<String>).data.ifBlank { "Tap the Holographic Core to speak" }
                        aiState is UiState.Error -> (aiState as UiState.Error).message
                        else -> "Tap Core to activate"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onNavigate("chat") },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Open Chat")
                }
                Button(
                    onClick = { onNavigate("gestures") },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeuralViolet)
                ) {
                    Text("Gesture Cam")
                }
            }
        }
    }
}
