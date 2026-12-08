package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import java.lang.Math.abs
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeuralViolet
import com.example.ui.theme.SpaceObsidian
import com.example.ui.viewmodel.AnisViewModel
import kotlin.math.roundToInt

@Composable
fun AnisMiniSidebarOverlay(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    var posX by remember { mutableFloatStateOf(0f) }
    var posY by remember { mutableFloatStateOf(300f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // Floating Mini Dot / Sidebar Trigger on screen edge
        Box(
            modifier = Modifier
                .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                .size(if (isExpanded) 220.dp else 42.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        posX += dragAmount.x
                        posY += dragAmount.y
                    }
                }
                .clip(if (isExpanded) RoundedCornerShape(20.dp) else CircleShape)
                .background(
                    if (isExpanded) {
                        Brush.verticalGradient(listOf(SpaceObsidian.copy(alpha = 0.92f), CyberCyan.copy(alpha = 0.25f)))
                    } else {
                        Brush.radialGradient(listOf(CyberCyan, ElectricBlue))
                    }
                )
                .border(1.5.dp, if (isExpanded) CyberCyan else Color.White.copy(alpha = 0.6f), if (isExpanded) RoundedCornerShape(20.dp) else CircleShape)
                .clickable { isExpanded = !isExpanded },
            contentAlignment = Alignment.Center
        ) {
            if (!isExpanded) {
                // Rare-to-visible micro glowing dot with idle pulse
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            } else {
                // Expanded 5000-dot neural face HUD sidebar
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ANIS HUD", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                        IconButton(onClick = { isExpanded = false }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    QuantumDotNeuralFace(
                        size = 110.dp,
                        onClick = { viewModel.startVoiceCommand() }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IconButton(onClick = { viewModel.startVoiceCommand() }) {
                            Icon(Icons.Default.Mic, contentDescription = "Listen", tint = CyberCyan)
                        }
                        IconButton(onClick = { onNavigate("tools") }) {
                            Icon(Icons.Default.Settings, contentDescription = "Tools", tint = NeuralViolet)
                        }
                    }
                }
            }
        }
    }
}
