package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanelSurface
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.PendingSensitiveAction
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AnisGlassCard(
    modifier: Modifier = Modifier,
    glowColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(20.dp)
    val baseModifier = modifier
        .clip(cardShape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    GlassPanelSurface.copy(alpha = 0.88f),
                    DeepNavySurface.copy(alpha = 0.94f)
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    glowColor.copy(alpha = 0.45f),
                    GlassBorder.copy(alpha = 0.7f),
                    NeuralViolet.copy(alpha = 0.3f)
                )
            ),
            shape = cardShape
        )
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Column(
        modifier = baseModifier.padding(16.dp),
        content = content
    )
}

@Composable
fun StatusHudChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun HolographicAiOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    rmsLevel: Float,
    size: Dp = 196.dp,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "holo_orb")
    val outerAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 3500 else 11000, easing = LinearEasing)
        ),
        label = "outer_angle"
    )
    val innerAngle by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 4000 else 8500, easing = LinearEasing)
        ),
        label = "inner_angle"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = when {
        isListening -> CyberCyan
        isSpeaking -> NeuralViolet
        isThinking -> ElectricBlue
        else -> primaryColor
    }
    val dynamicBoost = if (isListening || isSpeaking) (1f + rmsLevel * 0.16f) else pulse

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("holographic_orb_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.34f),
                        ElectricBlue.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * dynamicBoost
                ),
                radius = radius * dynamicBoost,
                center = center
            )

            rotate(outerAngle, pivot = center) {
                val r1 = radius * 0.92f
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(accentColor, ElectricBlue, NeuralViolet, Color.Transparent, accentColor)
                    ),
                    startAngle = 0f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(center.x - r1, center.y - r1),
                    size = Size(r1 * 2f, r1 * 2f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            rotate(innerAngle, pivot = center) {
                val r2 = radius * 0.78f
                drawArc(
                    color = NeuralViolet.copy(alpha = 0.85f),
                    startAngle = 30f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(center.x - r2, center.y - r2),
                    size = Size(r2 * 2f, r2 * 2f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = CyberCyan.copy(alpha = 0.85f),
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(center.x - r2, center.y - r2),
                    size = Size(r2 * 2f, r2 * 2f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Image(
            painter = painterResource(id = R.drawable.img_anis_logo_1796452471918),
            contentDescription = "ANIS 2.0 Neural Core",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size * 0.56f)
                .clip(CircleShape)
                .border(1.5.dp, accentColor.copy(alpha = 0.7f), CircleShape)
        )
    }
}

@Composable
fun VoiceWaveformVisualizer(
    isActive: Boolean,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "wave_phase"
    )
    val primary = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
    ) {
        val barCount = 28
        val spacing = size.width / barCount
        val centerY = size.height / 2f
        val amplitude = if (isActive) (0.28f + rmsLevel * 0.72f) else 0.14f

        for (i in 0 until barCount) {
            val wave = sin(phase + i * 0.45f)
            val barHalf = ((0.2f + kotlin.math.abs(wave) * 0.8f) * amplitude * (size.height / 2f))
                .coerceAtLeast(3.dp.toPx())
            val x = i * spacing + spacing / 2f
            val barColor = if (i % 3 == 0) NeuralViolet else primary
            drawLine(
                color = barColor.copy(alpha = if (isActive) 0.95f else 0.45f),
                start = Offset(x, centerY - barHalf),
                end = Offset(x, centerY + barHalf),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun FloatingMiniAssistantOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    onMicClick: () -> Unit,
    onStopClick: () -> Unit,
    onOpenHolo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            },
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(visible = expanded) {
            AnisGlassCard(modifier = Modifier.width(210.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MINI ANIS", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                    IconButton(onClick = { expanded = false }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Collapse mini orb", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (isListening || isSpeaking) onStopClick() else onMicClick() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isListening) NeuralViolet else CyberCyan,
                            contentColor = DeepNavySurface
                        )
                    ) {
                        Icon(
                            imageVector = if (isListening || isSpeaking) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Voice toggle",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isListening) "Stop" else "Speak", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = {
                    expanded = false
                    onOpenHolo()
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Holo Core")
                }
            }
        }

        Surface(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .clickable { expanded = !expanded }
                .testTag("floating_mini_orb"),
            shape = CircleShape,
            color = GlassPanelSurface,
            border = BorderStroke(
                2.dp,
                if (isListening) CyberCyan else ElectricBlue
            ),
            shadowElevation = 10.dp
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_anis_logo_1796452471918),
                contentDescription = "Floating ANIS Mini Assistant",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(4.dp).clip(CircleShape)
            )
        }
    }
}

@Composable
fun SensitiveActionConfirmDialog(
    action: PendingSensitiveAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepNavySurface,
        icon = {
            Icon(Icons.Default.Security, contentDescription = null, tint = CyberCyan)
        },
        title = {
            Text(action.title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(action.description, style = MaterialTheme.typography.bodyLarge)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_sensitive_action")
            ) {
                Text("Confirm & Proceed")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
