package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.body.HandGestureAnalyzer
import com.example.body.HandGestureType
import com.example.ui.components.AnisGlassCard
import com.example.ui.components.StatusHudChip
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.AnisViewModel
import java.util.concurrent.Executors

@Composable
fun GestureControlScreen(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val gestureEnabled by viewModel.gestureEnabled.collectAsStateWithLifecycle()
    val sensitivity by viewModel.gestureSensitivity.collectAsStateWithLifecycle()
    val telemetry by viewModel.gestureTelemetry.collectAsStateWithLifecycle()
    val lastAction by viewModel.lastGestureAction.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            viewModel.setGestureEnabled(true)
        } else {
            viewModel.setGestureEnabled(false)
            cameraError = "Camera permission denied. Gesture tracking remains off."
        }
    }

    val analyzer = remember {
        HandGestureAnalyzer(
            onTelemetry = { t -> viewModel.updateGestureTelemetry(t) },
            onGestureTriggered = { gesture -> viewModel.handleDetectedGesture(gesture, onNavigate) }
        )
    }
    analyzer.sensitivity = sensitivity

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
                Text("HAND GESTURE CONTROL", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                Text("Front-camera real-time motion & posture HUD", style = MaterialTheme.typography.labelSmall)
            }
            StatusHudChip(
                label = if (gestureEnabled && hasCameraPermission) "CAM ACTIVE" else "CAM OFF",
                color = if (gestureEnabled && hasCameraPermission) EmeraldOnline else AmberWarning
            )
        }

        // Master Enable / Privacy Switch
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Camera Gesture Tracking", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Processed locally in memory. Zero frames saved or transmitted; disable anytime to save battery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = gestureEnabled,
                    modifier = Modifier.testTag("gesture_enable_switch"),
                    onCheckedChange = { enable ->
                        if (enable && !hasCameraPermission) {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        } else {
                            viewModel.setGestureEnabled(enable)
                        }
                    }
                )
            }
        }

        if (gestureEnabled && hasCameraPermission) {
            AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusHudChip("PRIVACY: FRONT CAMERA IN USE", CyberCyan)
                    StatusHudChip("${(telemetry.confidence * 100).toInt()}% CONF", NeuralViolet)
                }
                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    val executor = remember { Executors.newSingleThreadExecutor() }
                    DisposableEffect(Unit) {
                        onDispose { executor.shutdown() }
                    }

                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                try {
                                    val provider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .also { it.setAnalyzer(executor, analyzer) }

                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_FRONT_CAMERA,
                                        preview,
                                        analysis
                                    )
                                    cameraError = null
                                } catch (e: Exception) {
                                    cameraError = "Front camera unavailable: ${e.localizedMessage}"
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        }
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val px = (1f - telemetry.centroidX) * size.width
                        val py = telemetry.centroidY * size.height
                        drawCircle(
                            color = CyberCyan,
                            radius = 28.dp.toPx(),
                            center = Offset(px, py),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "Detected: ${telemetry.detectedGesture.label}  •  Last Action: $lastAction",
                    style = MaterialTheme.typography.titleMedium,
                    color = CyberCyan
                )
            }
        } else {
            AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = CyberCyan)
                    Text(
                        cameraError ?: "Camera is currently off for maximum privacy and battery efficiency.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Calibration & Sensitivity
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("CALIBRATION & SENSITIVITY", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            Text("Sensitivity: ${String.format("%.2fx", sensitivity)}", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = sensitivity,
                onValueChange = { viewModel.setGestureSensitivity(it) },
                valueRange = 0.4f..1.8f
            )
            Button(
                onClick = {
                    analyzer.calibrateNow()
                    viewModel.postBanner("Gesture baseline calibrated to current lighting.")
                },
                modifier = Modifier.fillMaxWidth().testTag("calibrate_gesture_button")
            ) {
                Icon(Icons.Default.CenterFocusStrong, contentDescription = null)
                Spacer(Modifier.height(0.dp))
                Text("  Calibrate Background Baseline")
            }
        }

        // Gesture Map Legend
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("SUPPORTED GESTURE MAPPINGS", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(8.dp))
            HandGestureType.entries.filter { it != HandGestureType.NONE }.forEach { gesture ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(gesture.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(gesture.defaultActionHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
