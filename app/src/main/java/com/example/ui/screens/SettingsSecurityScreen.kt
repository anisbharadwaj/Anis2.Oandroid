package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.AiPersonality
import com.example.core.AnisLanguage
import com.example.core.AnisThemeMode
import com.example.core.GeminiSpeedTier
import com.example.core.SecureVault
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.ui.components.AnisGlassCard
import com.example.ui.components.StatusHudChip
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.AnisViewModel

@Composable
fun SettingsSecurityScreen(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val plugins by viewModel.plugins.collectAsStateWithLifecycle()
    val speedTier by viewModel.speedTier.collectAsStateWithLifecycle()
    val assameseSupported by viewModel.voiceEngine.assameseVoiceSupported.collectAsStateWithLifecycle()
    val floatingOrbEnabled by viewModel.floatingMiniOrbEnabled.collectAsStateWithLifecycle()
    val notifLive by viewModel.notificationAccessLive.collectAsStateWithLifecycle()
    val a11yLive by viewModel.accessibilityLive.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    var voiceSpeedSlider by remember(profile.voiceSpeed) { mutableFloatStateOf(profile.voiceSpeed.toFloat()) }

    var selectedProvider by remember { mutableStateOf(viewModel.secureVault.getSelectedProviderId()) }
    var geminiKeyInput by remember { mutableStateOf("") }
    var hasActiveGeminiKey by remember { mutableStateOf(viewModel.secureVault.hasActiveGeminiApiKey()) }
    var customEndpoint by remember { mutableStateOf(viewModel.secureVault.getCustomEndpointUrl()) }
    var customModel by remember { mutableStateOf(viewModel.secureVault.getCustomModelName()) }
    var customApiKey by remember { mutableStateOf("") }
    var customSystemPrompt by remember { mutableStateOf(viewModel.secureVault.getCustomSystemInstruction()) }

    var biometricEnabled by remember { mutableStateOf(viewModel.secureVault.isBiometricLockEnabled()) }
    var newPin by remember { mutableStateOf("") }
    var skillName by remember { mutableStateOf("") }
    var skillDesc by remember { mutableStateOf("") }

    val multiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.runDiagnostics(testCloudAi = false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SETTINGS, GEMINI KEY & SECURITY", style = MaterialTheme.typography.titleLarge, color = CyberCyan)

        // Direct Gemini API Key & Speed Engine
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DIRECT GEMINI API KEY ENGINE", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                val isGeminiOnline by viewModel.isGeminiOnline.collectAsStateWithLifecycle()
                StatusHudChip(
                    label = if (isGeminiOnline) "🟢 ONLINE (Gemini 3.5)" else "🔴 OFFLINE / KEY NEEDED",
                    color = if (isGeminiOnline) EmeraldOnline else AmberWarning
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("Response Speed Tier", style = MaterialTheme.typography.labelSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GeminiSpeedTier.entries.forEach { tier ->
                    FilterChip(
                        selected = speedTier == tier,
                        onClick = { viewModel.setSpeedTier(tier) },
                        label = { Text(tier.label) }
                    )
                }
            }
            Text(speedTier.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = selectedProvider == SecureVault.PROVIDER_GEMINI_API_KEY,
                    onClick = {
                        selectedProvider = SecureVault.PROVIDER_GEMINI_API_KEY
                        viewModel.secureVault.setSelectedProviderId(selectedProvider)
                    },
                    label = { Text("Gemini API Key (Direct)") }
                )
                FilterChip(
                    selected = selectedProvider == SecureVault.PROVIDER_CUSTOM_OPENAI,
                    onClick = {
                        selectedProvider = SecureVault.PROVIDER_CUSTOM_OPENAI
                        viewModel.secureVault.setSelectedProviderId(selectedProvider)
                    },
                    label = { Text("Custom OpenAI") }
                )
                FilterChip(
                    selected = selectedProvider == SecureVault.PROVIDER_OFFLINE_CORE,
                    onClick = {
                        selectedProvider = SecureVault.PROVIDER_OFFLINE_CORE
                        viewModel.secureVault.setSelectedProviderId(selectedProvider)
                    },
                    label = { Text("Offline Only") }
                )
            }

            if (selectedProvider == SecureVault.PROVIDER_GEMINI_API_KEY) {
                val doctorStatus by viewModel.geminiDoctorStatus.collectAsStateWithLifecycle()
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = { geminiKeyInput = it },
                    label = { Text("Gemini API Key (e.g. AIzaSy...)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        viewModel.verifyGeminiApiKeyDoctor(geminiKeyInput)
                        if (geminiKeyInput.isNotBlank()) {
                            geminiKeyInput = ""
                        }
                        hasActiveGeminiKey = viewModel.secureVault.hasActiveGeminiApiKey()
                    }) {
                        Text("🩺 Doctor Verify API Key")
                    }
                    OutlinedButton(onClick = {
                        viewModel.secureVault.clearSecret(SecureVault.KEY_GEMINI_API_KEY_OVERRIDE)
                        hasActiveGeminiKey = viewModel.secureVault.hasActiveGeminiApiKey()
                        viewModel.postBanner("Keystore override cleared; using .env Default.")
                    }) {
                        Text("Reset Default")
                    }
                    OutlinedButton(onClick = { viewModel.clearAiCache() }) {
                        Text("Clear Cache")
                    }
                }

                Spacer(Modifier.height(6.dp))
                AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("🩺 Gemini Doctor Health Report", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                    Spacer(Modifier.height(4.dp))
                    when (val st = doctorStatus) {
                        is UiState.Loading -> Text("Analyzing API key connection with Gemini brain...", color = AmberWarning)
                        is UiState.Success -> Text(st.data.ifBlank { "API Key ready. Tap Doctor Verify to test." }, color = EmeraldOnline)
                        is UiState.Error -> Text(st.message, color = AmberWarning)
                    }
                }
            } else if (selectedProvider == SecureVault.PROVIDER_CUSTOM_OPENAI) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = customEndpoint, onValueChange = { customEndpoint = it }, label = { Text("Endpoint URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = customModel, onValueChange = { customModel = it }, label = { Text("Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = customApiKey, onValueChange = { customApiKey = it }, label = { Text("API Key (AES-256 Keystore)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(onClick = {
                    viewModel.secureVault.setCustomEndpointUrl(customEndpoint)
                    viewModel.secureVault.setCustomModelName(customModel)
                    if (customApiKey.isNotBlank()) {
                        viewModel.secureVault.saveSecret(SecureVault.KEY_CUSTOM_AI_API_KEY, customApiKey)
                        customApiKey = ""
                    }
                    viewModel.postBanner("Custom AI settings encrypted in Keystore.")
                }) {
                    Text("Save Encrypted Provider")
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = customSystemPrompt,
                onValueChange = { customSystemPrompt = it },
                label = { Text("Custom System Instructions") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = {
                viewModel.secureVault.setCustomSystemInstruction(customSystemPrompt)
                viewModel.postBanner("System instructions updated.")
            }) {
                Text("Save System Instructions")
            }
        }

        // Voice & Multilingual Settings
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("VOICE & MULTILINGUAL ENGINE", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AnisLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = profile.preferredLanguage == lang.code,
                        onClick = { viewModel.updateLanguage(lang) },
                        label = { Text("${lang.label} (${lang.nativeLabel})") }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (assameseSupported) "Assamese TTS pack detected on device." else "Assamese TTS pack not installed on device; text & Gemini Assamese active with EN/HI voice fallback.",
                style = MaterialTheme.typography.labelSmall,
                color = if (assameseSupported) EmeraldOnline else AmberWarning
            )
            Spacer(Modifier.height(8.dp))
            Text("Speech Speed: ${String.format("%.2fx", voiceSpeedSlider)}")
            Slider(
                value = voiceSpeedSlider,
                onValueChange = { voiceSpeedSlider = it },
                onValueChangeFinished = { viewModel.updateVoiceSpeed(voiceSpeedSlider) },
                valueRange = 0.5f..2.0f
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Floating Mini Assistant Orb")
                Switch(checked = floatingOrbEnabled, onCheckedChange = { viewModel.toggleFloatingMiniOrb(it) })
            }
        }

        // Theme & Personality
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("MULTI-THEME & AI PERSONALITY", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AnisThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = profile.themeMode == mode.name,
                        onClick = { viewModel.updateThemeMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AiPersonality.entries.forEach { p ->
                    FilterChip(
                        selected = profile.aiPersonality == p.name,
                        onClick = { viewModel.updatePersonality(p) },
                        label = { Text(p.label) }
                    )
                }
            }
        }

        // Security & Owner Verification
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("SECURITY & OWNER LOCK", style = MaterialTheme.typography.labelMedium, color = EmeraldOnline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Biometric Owner Verification on Launch")
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = {
                        biometricEnabled = it
                        viewModel.secureVault.setBiometricLockEnabled(it)
                    }
                )
            }
            OutlinedTextField(
                value = newPin,
                onValueChange = { if (it.length <= 8) newPin = it },
                label = { Text("Set / Update Owner PIN (4-8 digits)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    if (newPin.length >= 4) {
                        viewModel.secureVault.setOwnerPin(newPin)
                        newPin = ""
                        viewModel.postBanner("Owner PIN hashed & encrypted in Keystore.")
                    }
                }) {
                    Text("Save PIN")
                }
                OutlinedButton(onClick = {
                    viewModel.secureVault.clearSecret(SecureVault.KEY_PIN_HASH)
                    viewModel.postBanner("Owner PIN cleared.")
                }) {
                    Text("Clear PIN")
                }
            }
        }

        // Permissions Dashboard
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("PERMISSIONS DASHBOARD", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            val micOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            val camOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            val locOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val notifPermOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true

            Text("Mic: ${if (micOk) "Granted" else "Denied"} • Camera: ${if (camOk) "Granted" else "Denied"}")
            Text("Coarse Location: ${if (locOk) "Granted" else "Denied"} • Alerts: ${if (notifPermOk) "Granted" else "Denied"}")
            Text("Notification Reader: ${if (notifLive) "Enabled" else "Off"} • Accessibility: ${if (a11yLive) "Enabled" else "Off"}")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val perms = buildList {
                        add(Manifest.permission.RECORD_AUDIO)
                        add(Manifest.permission.CAMERA)
                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }.toTypedArray()
                    multiPermLauncher.launch(perms)
                }) {
                    Text("Grant Runtime Perms")
                }
                OutlinedButton(onClick = { onNavigate("diagnostics") }) {
                    Text("Diagnostics")
                }
            }
        }

        // Modular Plugin Registry
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("MODULAR PLUGINS & SKILLS (${plugins.size})", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
            Spacer(Modifier.height(6.dp))
            plugins.forEach { plugin ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(plugin.name, style = MaterialTheme.typography.labelLarge)
                        Text("${plugin.category} • ${plugin.permissionNote}", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = plugin.enabled, onCheckedChange = { viewModel.togglePlugin(plugin.id) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = skillName, onValueChange = { skillName = it }, label = { Text("New Skill") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = skillDesc, onValueChange = { skillDesc = it }, label = { Text("Purpose") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = {
                viewModel.addCustomSkill(skillName, skillDesc)
                skillName = ""
                skillDesc = ""
            }) {
                Text("Register Custom Skill")
            }
        }

        // About ANIS 2.0
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_anis_logo_1796452471918),
                    contentDescription = "ANIS 2.0",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, CyberCyan, CircleShape)
                )
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                    Text(stringResource(R.string.app_full_name), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.labelSmall, color = NeuralViolet)
                }
            }
            Spacer(Modifier.height(8.dp))
            StatusHudChip("v3.0 Turbo • Direct Gemini API + Room DB", EmeraldOnline)
        }
    }
}
