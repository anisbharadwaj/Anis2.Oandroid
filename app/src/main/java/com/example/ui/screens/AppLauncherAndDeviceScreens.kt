package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.body.DiagnosticStatus
import com.example.ui.components.AnisGlassCard
import com.example.ui.components.StatusHudChip
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.AnisViewModel

@Composable
fun AppLauncherScreen(
    viewModel: AnisViewModel
) {
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }

    val filtered = remember(apps, search) {
        if (search.isBlank()) apps
        else apps.filter {
            it.label.contains(search, ignoreCase = true) ||
                it.packageName.contains(search, ignoreCase = true)
        }
    }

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
                Text("SMART APP LAUNCHER", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                Text("${apps.size} launcher applications detected", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { viewModel.refreshApps() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh apps", modifier = Modifier.size(16.dp))
                Text(" Refresh")
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search installed apps...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("app_search_input")
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            contentPadding = PaddingValues(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                AnisGlassCard(
                    modifier = Modifier.height(112.dp),
                    onClick = { viewModel.launchApp(app.packageName) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val iconBmp = remember(app.packageName) {
                            try {
                                app.icon?.toBitmap(96, 96)?.asImageBitmap()
                            } catch (_: Exception) {
                                null
                            }
                        }
                        if (iconBmp != null) {
                            Image(
                                bitmap = iconBmp,
                                contentDescription = app.label,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceMonitorScreen(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val locationLabel by viewModel.locationLabel.collectAsStateWithLifecycle()
    val notifications by viewModel.notificationsState.collectAsStateWithLifecycle()
    val notifConnected by viewModel.notificationAccessLive.collectAsStateWithLifecycle()

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.refreshLocation()
        else viewModel.postBanner("Location permission denied.")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("DEVICE MONITOR & CONTROLS", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                Text("Moto G35 5G / Android 15 hardware telemetry", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { onNavigate("diagnostics") }) {
                Text("Diagnostics")
            }
        }

        // Battery, RAM, Storage Telemetry
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("SYSTEM HEALTH TELEMETRY", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(10.dp))

            Text("Battery: ${telemetry.batteryPercent}% (${telemetry.batteryHealthLabel}, ${telemetry.batteryTempC}°C)")
            LinearProgressIndicator(
                progress = { (telemetry.batteryPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                color = CyberCyan
            )

            val ramRatio = if (telemetry.totalRamMb > 0) telemetry.usedRamMb.toFloat() / telemetry.totalRamMb else 0f
            Text("RAM: ${telemetry.usedRamMb} MB / ${telemetry.totalRamMb} MB")
            LinearProgressIndicator(
                progress = { ramRatio.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                color = NeuralViolet
            )

            val usedStorage = (telemetry.totalStorageGb - telemetry.freeStorageGb).coerceAtLeast(0.0)
            val storageRatio = if (telemetry.totalStorageGb > 0) (usedStorage / telemetry.totalStorageGb).toFloat() else 0f
            Text(String.format("Storage: %.1f GB free of %.1f GB", telemetry.freeStorageGb, telemetry.totalStorageGb))
            LinearProgressIndicator(
                progress = { storageRatio.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                color = EmeraldOnline
            )

            Spacer(Modifier.height(6.dp))
            Text("Network: ${telemetry.networkLabel}", style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
        }

        // Hardware & Connectivity Controls
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("DEVICE CONTROLS", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(8.dp))
            Text("Media Volume: ${telemetry.mediaVolumePercent}%")
            Slider(
                value = telemetry.mediaVolumePercent.toFloat(),
                onValueChange = { viewModel.setVolumePercent(it.toInt()) },
                valueRange = 0f..100f
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.toggleFlashlight() },
                    modifier = Modifier.testTag("device_flashlight_button")
                ) {
                    Icon(Icons.Default.FlashlightOn, contentDescription = null)
                    Text(if (telemetry.flashlightOn) " Torch OFF" else " Torch ON")
                }
                OutlinedButton(onClick = { viewModel.openSettingsTarget("wifi") }) {
                    Icon(Icons.Default.Wifi, contentDescription = null)
                    Text(" Wi-Fi Panel")
                }
                OutlinedButton(onClick = { viewModel.openSettingsTarget("bluetooth") }) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null)
                    Text(" Bluetooth")
                }
            }
        }

        // Location Aware Card
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("COARSE LOCATION CONTEXT", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                OutlinedButton(onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) viewModel.refreshLocation()
                    else locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Refresh")
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(locationLabel, style = MaterialTheme.typography.bodyMedium)
        }

        // Intelligent Notification Summaries
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = NeuralViolet)
                    Text("NOTIFICATIONS (${notifications.size})", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
                }
                StatusHudChip(
                    label = if (notifConnected) "LISTENER ON" else "ACCESS OFF",
                    color = if (notifConnected) EmeraldOnline else AmberWarning
                )
            }
            Spacer(Modifier.height(8.dp))
            if (!notifConnected) {
                Text(
                    "Notification access is off. Enable ANIS 2.0 in Notification Access Settings to read and summarize incoming alerts.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { viewModel.openSettingsTarget("notifications") }) {
                    Text("Enable Notification Access")
                }
            } else if (notifications.isEmpty()) {
                Text("No non-sensitive notifications captured yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                notifications.take(5).forEach { n ->
                    Text("• ${n.title}: ${n.text}", style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    viewModel.summarizeNotificationsWithAi()
                    onNavigate("chat")
                }) {
                    Text("AI Summarize Notifications")
                }
            }
        }
    }
}

@Composable
fun DiagnosticsScreen(
    viewModel: AnisViewModel
) {
    val context = LocalContext.current
    val checks by viewModel.diagnostics.collectAsStateWithLifecycle()
    val running by viewModel.isRunningDiagnostics.collectAsStateWithLifecycle()

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.runDiagnostics(testCloudAi = false)
    }
    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.runDiagnostics(testCloudAi = false)
    }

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
                Text("SELF-DIAGNOSTIC ENGINE", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                Text("10-point live hardware, permission & AI check", style = MaterialTheme.typography.labelSmall)
            }
            Button(
                onClick = { viewModel.runDiagnostics(testCloudAi = true) },
                enabled = !running,
                modifier = Modifier.testTag("run_diagnostics_button")
            ) {
                if (running) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Run Deep Ping")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(checks, key = { it.errorId + it.title }) { item ->
                val color = when (item.status) {
                    DiagnosticStatus.OK -> EmeraldOnline
                    DiagnosticStatus.WARNING -> AmberWarning
                    DiagnosticStatus.ERROR -> CrimsonAlert
                }
                val icon = when (item.status) {
                    DiagnosticStatus.OK -> Icons.Default.CheckCircle
                    DiagnosticStatus.WARNING -> Icons.Default.Warning
                    DiagnosticStatus.ERROR -> Icons.Default.Error
                }

                AnisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = color) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null, tint = color)
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                        }
                        StatusHudChip(item.errorId, color)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.description, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Cause: ${item.probableCause}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Fix: ${item.safeSolution}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                    item.actionTarget?.let { target ->
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            when (target) {
                                "request_mic" -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                "request_cam" -> camLauncher.launch(Manifest.permission.CAMERA)
                                "retry_ai" -> viewModel.runDiagnostics(testCloudAi = true)
                                else -> viewModel.openSettingsTarget(target)
                            }
                        }) {
                            Text("Resolve / Retry")
                        }
                    }
                }
            }
        }
    }
}
