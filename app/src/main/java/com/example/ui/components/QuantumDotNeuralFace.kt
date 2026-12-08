package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeuralViolet
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class NeuralDot(
    val baseX: Float,
    val baseY: Float,
    val radius: Float,
    val speed: Float,
    val phaseOffset: Float,
    val colorType: Int
)

@Composable
fun QuantumDotNeuralFace(
    modifier: Modifier = Modifier,
    size: Dp = 240.dp,
    isListening: Boolean = false,
    isSpeaking: Boolean = false,
    rmsLevel: Float = 0f,
    onClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "quantum_face")
    val timeAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )

    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    // Generate 5000+ procedural neural dots structured around a face/orb geometry once
    val dots = remember {
        val list = mutableListOf<NeuralDot>()
        val rnd = Random(42)
        // 5200 dots for rich neural face mesh
        repeat(5200) { i ->
            val angle = rnd.nextFloat() * 6.283185f
            // Distribute across circular head and neural facial grid
            val rNorm = rnd.nextFloat()
            val radius = rNorm * 110f
            val x = 120f + radius * cos(angle)
            val y = 120f + radius * sin(angle) * 1.15f // slight oval face shape
            list.add(
                NeuralDot(
                    baseX = x,
                    baseY = y,
                    radius = if (rNorm < 0.2f) 1.8f else 1.1f,
                    speed = 0.5f + rnd.nextFloat() * 2.5f,
                    phaseOffset = rnd.nextFloat() * 6.28f,
                    colorType = rnd.nextInt(3)
                )
            )
        }
        list
    }

    Box(
        modifier = modifier
            .size(size)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasW = size.toPx()
            val canvasH = size.toPx()
            val cx = canvasW / 2f + offsetX
            val cy = canvasH / 2f + offsetY
            val scale = canvasW / 240f

            val audioBoost = (rmsLevel * 25f).coerceIn(0f, 35f)
            val pulse = if (isListening || isSpeaking) sin(timeAnim * 4f) * 8f + audioBoost else sin(timeAnim) * 3f

            // Draw background quantum aura glow rings
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyberCyan.copy(alpha = 0.35f + rmsLevel * 0.2f),
                        ElectricBlue.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    radius = (115f + pulse) * scale
                ),
                center = Offset(cx, cy),
                radius = (115f + pulse) * scale
            )

            // Render 5000+ neural dots
            dots.forEach { dot ->
                val t = timeAnim * dot.speed + dot.phaseOffset
                val dx = dot.baseX + sin(t) * (2f + rmsLevel * 4f)
                val dy = dot.baseY + cos(t) * (2f + rmsLevel * 4f)

                val drawX = cx + (dx - 120f) * scale
                val drawY = cy + (dy - 120f) * scale

                val dotColor = when (dot.colorType) {
                    0 -> CyberCyan
                    1 -> ElectricBlue
                    else -> NeuralViolet
                }.copy(alpha = if (isListening || isSpeaking) 0.85f else 0.55f)

                drawCircle(
                    color = dotColor,
                    radius = dot.radius * scale * if (isSpeaking) 1.3f else 1.0f,
                    center = Offset(drawX, drawY)
                )
            }

            // Draw glowing sentient core eyes & neural smile / wave
            val eyePulse = sin(timeAnim * 3f) * 3f
            drawCircle(
                color = CyberCyan,
                radius = (6f + eyePulse * 0.3f) * scale,
                center = Offset(cx - 32f * scale, cy - 15f * scale)
            )
            drawCircle(
                color = CyberCyan,
                radius = (6f + eyePulse * 0.3f) * scale,
                center = Offset(cx + 32f * scale, cy - 15f * scale)
            )

            // Dynamic talking wave mouth
            val mouthW = 45f * scale
            val mouthY = cy + 30f * scale
            val waveHeight = if (isSpeaking || isListening) (rmsLevel * 40f + 6f) else 3f * sin(timeAnim * 2f)
            
            drawCircle(
                color = NeuralViolet,
                radius = 3f * scale,
                center = Offset(cx - mouthW / 2f, mouthY)
            )
            drawCircle(
                color = NeuralViolet,
                radius = 3f * scale,
                center = Offset(cx + mouthW / 2f, mouthY)
            )
        }
    }
}
