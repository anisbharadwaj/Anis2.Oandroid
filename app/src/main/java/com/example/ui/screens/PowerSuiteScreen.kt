package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.PowerToolsEngine
import com.example.ui.components.AnisGlassCard
import com.example.ui.components.StatusHudChip
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.AnisViewModel

@Composable
fun PowerSuiteScreen(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("100+ Catalog", "Math & Dev", "Focus & Trackers", "Sensors & Lab")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("POWER SUITE 100+", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                Text("Sub-millisecond local tools & direct Gemini macros", style = MaterialTheme.typography.labelSmall)
            }
            StatusHudChip("TURBO x100", EmeraldOnline)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    label = { Text(label) },
                    modifier = Modifier.testTag("power_tab_$idx")
                )
            }
        }

        when (activeTab) {
            0 -> CatalogAndMacrosTab(viewModel, onNavigate)
            1 -> PowerToolsMathDevTab(viewModel)
            2 -> PowerToolsFocusTrackersTab(viewModel, onNavigate)
            3 -> SensorsAndLabTab(viewModel, onNavigate)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogAndMacrosTab(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val catalog = remember { PowerToolsEngine.featureCatalog }
    val categories = remember { listOf("All") + catalog.map { it.category }.distinct() }

    val filtered = remember(search, selectedCategory) {
        catalog.filter { item ->
            val catOk = selectedCategory == "All" || item.category == selectedCategory
            val qOk = search.isBlank() ||
                item.title.contains(search, true) ||
                item.description.contains(search, true) ||
                item.category.contains(search, true)
            catOk && qOk
        }
    }

    val quickMacros = remember {
        listOf(
            "Morning Briefing" to "Give me a fast 5-bullet morning productivity briefing and mindset boost.",
            "Coin Flip" to "flip coin",
            "Roll d20" to "roll d20",
            "Gen 16-char Password" to "password",
            "Gen UUID" to "uuid",
            "System Time" to "time",
            "Device Health" to "battery",
            "10 km -> miles" to "convert 10 km to miles",
            "BMI 70kg 1.75m" to "bmi 70 1.75",
            "EMI 5L 8.5% 60m" to "emi 500000 8.5 60"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = CyberCyan)
                Text("1-TAP TURBO MACROS", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickMacros.forEach { (label, cmd) ->
                    OutlinedButton(onClick = {
                        viewModel.submitPromptOrCommand(cmd, speakReply = false, onNavigateRoute = onNavigate)
                        onNavigate("chat")
                    }) {
                        Text(label)
                    }
                }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search ${catalog.size}+ ANIS tools & features...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("power_catalog_search")
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) }
                )
            }
        }

        filtered.forEach { item ->
            AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusHudChip(item.category, NeuralViolet)
                        Spacer(Modifier.height(4.dp))
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = CyberCyan)
                        Text(item.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    Button(onClick = {
                        if (item.commandHint != null) {
                            viewModel.submitPromptOrCommand(item.commandHint, speakReply = false, onNavigateRoute = onNavigate)
                            onNavigate("chat")
                        } else {
                            onNavigate(item.route)
                        }
                    }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Run ${item.title}")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SensorsAndLabTab(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val sensorSnapshot by viewModel.sensorSnapshot.collectAsStateWithLifecycle()
    val pingResult by viewModel.geminiPingResult.collectAsStateWithLifecycle()
    var morseText by remember { mutableStateOf("SOS") }
    var clipboardPreview by remember { mutableStateOf("") }

    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.blinkMorseTorch(morseText)
        else viewModel.postBanner("Camera permission required for Torch blinker.")
    }

    DisposableEffect(Unit) {
        viewModel.startSensors()
        onDispose { viewModel.stopSensors() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Speed, contentDescription = null, tint = EmeraldOnline)
                Text("GEMINI API LATENCY BENCHMARK", style = MaterialTheme.typography.labelMedium, color = EmeraldOnline)
            }
            Spacer(Modifier.height(6.dp))
            Text(pingResult, style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { viewModel.benchmarkGeminiLatency() }) {
                Text("Ping Gemini Endpoint (HTTP/2)")
            }
        }

        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Sensors, contentDescription = null, tint = CyberCyan)
                Text("LIVE 5-SENSOR HARDWARE LAB", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            }
            Spacer(Modifier.height(8.dp))
            Text("Accelerometer: ${sensorSnapshot.accelText}", style = MaterialTheme.typography.bodyMedium)
            Text("Gyroscope: ${sensorSnapshot.gyroText}", style = MaterialTheme.typography.bodyMedium)
            Text("Magnetometer: ${sensorSnapshot.compassDegrees}", style = MaterialTheme.typography.bodyMedium)
            Text("Ambient Light: ${sensorSnapshot.lightLux}", style = MaterialTheme.typography.bodyMedium)
            Text("Proximity: ${sensorSnapshot.proximityCm}", style = MaterialTheme.typography.bodyMedium)
        }

        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.FlashlightOn, contentDescription = null, tint = NeuralViolet)
                Text("MORSE CODE TORCH SIGNALER", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = morseText,
                onValueChange = { morseText = it },
                label = { Text("Message to blink (e.g. SOS)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text("Morse: ${PowerToolsEngine.toMorse(morseText)}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                if (hasCam) viewModel.blinkMorseTorch(morseText)
                else camLauncher.launch(Manifest.permission.CAMERA)
            }) {
                Text("Transmit Morse via Torch")
            }
        }

        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("HAPTICS & ACOUSTIC DIAGNOSTICS", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.triggerHaptic(0) }) {
                    Icon(Icons.Default.Vibration, contentDescription = null)
                    Text(" Pulse")
                }
                OutlinedButton(onClick = { viewModel.triggerHaptic(1) }) {
                    Text("Triple Tap")
                }
                OutlinedButton(onClick = { viewModel.triggerHaptic(2) }) {
                    Text("Alert Pattern")
                }
                Button(onClick = { viewModel.playBeep() }) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null)
                    Text(" Acoustic Tone")
                }
            }
        }

        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, tint = CyberCyan)
                Text("CLIPBOARD CAPTURE & AI ACTION", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            }
            Spacer(Modifier.height(6.dp))
            if (clipboardPreview.isNotBlank()) {
                Text(clipboardPreview.take(400), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { clipboardPreview = viewModel.readClipboard().ifBlank { "(Clipboard empty)" } }) {
                    Text("Read Clipboard")
                }
                Button(onClick = {
                    val txt = viewModel.readClipboard()
                    if (txt.isNotBlank()) {
                        viewModel.submitPromptOrCommand("Summarize & extract action items:\n$txt")
                        onNavigate("chat")
                    } else {
                        viewModel.postBanner("Clipboard is empty.")
                    }
                }) {
                    Text("AI Summarize")
                }
            }
        }
    }
}
