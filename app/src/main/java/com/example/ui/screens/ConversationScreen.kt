package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.brain.BrainTaskMode
import com.example.core.AnisLanguage
import com.example.core.ChatMessage
import com.example.core.GeminiSpeedTier
import com.example.core.MemoryCategory
import com.example.core.PowerToolsEngine
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.ui.components.AnisGlassCard
import com.example.ui.components.StatusHudChip
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GlassPanelSurface
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.AnisViewModel

@Composable
fun ConversationScreen(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiGenerationState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val latencyBadge by viewModel.lastLatencyBadge.collectAsStateWithLifecycle()
    val activeMode by viewModel.activeBrainMode.collectAsStateWithLifecycle()
    val speedTier by viewModel.speedTier.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceEngine.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceEngine.isSpeaking.collectAsStateWithLifecycle()
    val visionState by viewModel.visionSummary.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val activeLang = AnisLanguage.fromCode(profile.preferredLanguage)

    var inputText by remember { mutableStateOf("") }
    var showVisionCard by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showVisionCard = true
            val bmp = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            } catch (_: Exception) {
                null
            }
            if (bmp != null) {
                viewModel.analyzeBitmapWithGemini(
                    bmp,
                    inputText.ifBlank { "Analyze this image thoroughly for Anis." }
                )
            } else {
                viewModel.postBanner("Unable to decode selected image.")
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            showVisionCard = true
            viewModel.processPdfUri(context, uri)
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startVoiceCommand()
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size, streamingReply.length) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("GEMINI TURBO CHAT", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                Text(latencyBadge, style = MaterialTheme.typography.labelSmall, color = EmeraldOnline)
            }
            Row {
                IconButton(onClick = { showTemplates = !showTemplates }) {
                    Icon(Icons.Default.Bolt, contentDescription = "Prompt Templates", tint = CyberCyan)
                }
                if (isSpeaking || aiState is UiState.Loading) {
                    IconButton(onClick = { viewModel.stopVoiceAndSpeech() }) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop", tint = NeuralViolet)
                    }
                }
                IconButton(
                    onClick = { viewModel.requestClearConversations() },
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear conversation", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Speed Tiers + Language + Mode Chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GeminiSpeedTier.entries.forEach { tier ->
                FilterChip(
                    selected = speedTier == tier,
                    onClick = { viewModel.setSpeedTier(tier) },
                    label = { Text(tier.label) }
                )
            }
            AnisLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = activeLang == lang,
                    onClick = { viewModel.updateLanguage(lang) },
                    label = { Text(lang.label) }
                )
            }
            BrainTaskMode.entries.forEach { mode ->
                FilterChip(
                    selected = activeMode == mode,
                    onClick = { viewModel.setBrainMode(mode) },
                    label = { Text(mode.label) }
                )
            }
        }

        if (showTemplates) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PowerToolsEngine.defaultPromptTemplates.forEach { (title, prefix) ->
                    OutlinedButton(onClick = {
                        inputText = prefix + inputText
                        showTemplates = false
                    }) {
                        Text(title)
                    }
                }
            }
        }

        if (showVisionCard) {
            AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusHudChip("MULTIMODAL / PDF ANALYSIS", NeuralViolet)
                    Surface(
                        onClick = { showVisionCard = false },
                        color = DeepNavySurface,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Hide", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(6.dp))
                when (val vs = visionState) {
                    UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = CyberCyan, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Analyzing document/image...", style = MaterialTheme.typography.bodyMedium)
                    }
                    is UiState.Success -> Text(vs.data, style = MaterialTheme.typography.bodyMedium)
                    is UiState.Error -> Text(vs.message, color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messagesState is UiState.Loading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = CyberCyan)
                    }
                }
            } else if (messages.isEmpty() && streamingReply.isBlank()) {
                item {
                    AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("ANIS 2.0 Direct Gemini Streaming Ready", style = MaterialTheme.typography.titleMedium, color = CyberCyan)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Sub-second SSE streaming with 0ms-thinking Hyper-Turbo mode, Room local memory, and 40+ instant offline commands (\"convert 10 km to miles\", \"sha256 test\", \"bmi 70 1.75\", \"YouTube kholo\").",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            items(messages, key = { it.id.ifBlank { "${it.role}_${it.createdAtMillis}_${it.content.hashCode()}" } }) { msg ->
                ChatBubble(
                    message = msg,
                    onCopy = { viewModel.copyText("ANIS Message", msg.content) },
                    onSaveMemory = {
                        viewModel.addMemory(
                            title = msg.content.take(40),
                            content = msg.content,
                            category = MemoryCategory.KNOWLEDGE,
                            tags = listOf("chat"),
                            pinned = false
                        )
                    },
                    onSpeak = {
                        viewModel.voiceEngine.speak(
                            msg.content,
                            AnisLanguage.fromCode(msg.language),
                            profile.voiceSpeed.toFloat()
                        )
                    }
                )
            }

            if (aiState is UiState.Loading) {
                item {
                    Surface(
                        color = GlassPanelSurface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(0.94f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyberCyan, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (streamingReply.isBlank()) "Connecting to ${speedTier.modelId}..." else "Streaming live • $latencyBadge",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan
                                )
                            }
                            if (streamingReply.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(streamingReply, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
        }

        // Attachment + Voice + Prompt Input Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.size(44.dp).testTag("chat_photo_button")
            ) {
                Icon(Icons.Default.Image, contentDescription = "Analyze photo", tint = CyberCyan)
            }
            IconButton(
                onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                modifier = Modifier.size(44.dp).testTag("chat_pdf_button")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = "Summarize PDF", tint = NeuralViolet)
            }
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask Gemini or run command...") },
                maxLines = 3,
                modifier = Modifier.weight(1f).testTag("chat_input_field")
            )
            IconButton(
                onClick = {
                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (hasMic) {
                        if (isListening) viewModel.stopVoiceAndSpeech() else viewModel.startVoiceCommand()
                    } else {
                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.size(46.dp).testTag("chat_mic_button")
            ) {
                Icon(
                    if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Voice input",
                    tint = if (isListening) NeuralViolet else CyberCyan
                )
            }
            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        val prompt = inputText
                        inputText = ""
                        viewModel.submitPromptOrCommand(prompt, speakReply = false, onNavigateRoute = onNavigate)
                    }
                },
                modifier = Modifier.size(46.dp).testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ElectricBlue)
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    onCopy: () -> Unit,
    onSaveMemory: () -> Unit,
    onSpeak: () -> Unit
) {
    val isUser = message.role == "USER"
    val isError = message.role == "SYSTEM"
    val containerColor = when {
        isUser -> ElectricBlue.copy(alpha = 0.24f)
        isError -> CrimsonAlert.copy(alpha = 0.2f)
        else -> GlassPanelSurface.copy(alpha = 0.92f)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.85f else 0.94f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val latencyTag = if (message.latencyMs > 0L) " • ${message.latencyMs}ms" else ""
                    Text(
                        text = if (isUser) "Anis" else "ANIS • ${message.provider}$latencyTag",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUser) CyberCyan else NeuralViolet
                    )
                    Row {
                        IconButton(onClick = onCopy, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = CyberCyan, modifier = Modifier.size(15.dp))
                        }
                        if (!isUser && !isError) {
                            IconButton(onClick = onSaveMemory, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to Memory", tint = EmeraldOnline, modifier = Modifier.size(15.dp))
                            }
                            IconButton(onClick = onSpeak, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Speak response",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(message.content, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
