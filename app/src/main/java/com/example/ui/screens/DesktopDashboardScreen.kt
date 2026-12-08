package com.example.ui.screens

import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ScientificCalculator
import com.example.core.UiState
import com.example.ui.components.AnisGlassCard
import com.example.ui.components.StatusHudChip
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.AnisViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopDashboardScreen(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val visionState by viewModel.visionSummary.collectAsStateWithLifecycle()
    val pdfPreview by viewModel.pdfPreviewBitmap.collectAsStateWithLifecycle()

    var showCalcWidget by remember { mutableStateOf(true) }
    var showVisionWidget by remember { mutableStateOf(true) }
    var showSummaryWidget by remember { mutableStateOf(true) }

    var calcExpr by remember { mutableStateOf("sqrt(144) + sin(30) * 10") }
    var calcOutput by remember { mutableStateOf("17") }

    var pendingVisionAction by remember { mutableStateOf("GEMINI") }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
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
                when (pendingVisionAction) {
                    "QR" -> viewModel.scanQrFromBitmap(bmp)
                    "OCR" -> viewModel.extractOcrFromBitmap(bmp)
                    else -> viewModel.analyzeBitmapWithGemini(bmp, "Explain what is in this image.")
                }
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.processPdfUri(context, uri)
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
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("DESKTOP COMMAND CENTER", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                Text("Multi-panel workspace & productivity studio", style = MaterialTheme.typography.labelSmall)
            }
            StatusHudChip("LIVE HUD", EmeraldOnline)
        }

        // Customizable Widget Toggles
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = showSummaryWidget, onClick = { showSummaryWidget = !showSummaryWidget }, label = { Text("Productivity") })
            FilterChip(selected = showCalcWidget, onClick = { showCalcWidget = !showCalcWidget }, label = { Text("Calculator") })
            FilterChip(selected = showVisionWidget, onClick = { showVisionWidget = !showVisionWidget }, label = { Text("QR / OCR / PDF") })
        }

        if (showSummaryWidget) {
            val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
            val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
            val openTasks = tasks.count { !it.completed }

            AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("PERSONAL PRODUCTIVITY DASHBOARD", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("${memories.size}", style = MaterialTheme.typography.headlineMedium, color = CyberCyan)
                        Text("Memories", style = MaterialTheme.typography.labelSmall)
                    }
                    Column {
                        Text("$openTasks", style = MaterialTheme.typography.headlineMedium, color = NeuralViolet)
                        Text("Open Tasks", style = MaterialTheme.typography.labelSmall)
                    }
                    Column {
                        Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.headlineMedium, color = EmeraldOnline)
                        Text("Battery", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onNavigate("memory") }, modifier = Modifier.weight(1f)) {
                        Text("Open Memory")
                    }
                    OutlinedButton(onClick = { onNavigate("automation") }, modifier = Modifier.weight(1f)) {
                        Text("Tasks & Rules")
                    }
                }
            }
        }

        if (showCalcWidget) {
            AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Calculate, contentDescription = null, tint = CyberCyan)
                    Text("SCIENTIFIC CALCULATOR (OFFLINE)", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = calcExpr,
                    onValueChange = { calcExpr = it },
                    label = { Text("Expression (+, -, *, /, ^, sin, cos, sqrt, log, pi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("calc_expression_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Result: $calcOutput", style = MaterialTheme.typography.titleMedium, color = CyberCyan)
                    Button(
                        onClick = {
                            val res = ScientificCalculator.evaluate(calcExpr)
                            calcOutput = res.fold(
                                onSuccess = { ScientificCalculator.formatResult(it) },
                                onFailure = { "Error: ${it.localizedMessage}" }
                            )
                        },
                        modifier = Modifier.testTag("calc_evaluate_button")
                    ) {
                        Text("Evaluate")
                    }
                }
            }
        }

        if (showVisionWidget) {
            AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("QR SCANNER • OCR • PDF DOCUMENT STUDIO", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            pendingVisionAction = "QR"
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("vision_qr_button")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                        Text(" Scan QR")
                    }
                    Button(
                        onClick = {
                            pendingVisionAction = "OCR"
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("vision_ocr_button")
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null)
                        Text(" Extract OCR")
                    }
                    Button(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.testTag("vision_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Text(" Read & Summarize PDF")
                    }
                }
                pdfPreview?.let { bmp ->
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "PDF Page 1 Preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(170.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                when (val s = visionState) {
                    UiState.Loading -> Text("Processing document/image...", color = CyberCyan)
                    is UiState.Success -> Text(s.data, style = MaterialTheme.typography.bodyMedium)
                    is UiState.Error -> Text(s.message, color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
