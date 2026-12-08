package com.example.body

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import kotlin.math.abs

enum class HandGestureType(val label: String, val defaultActionHint: String) {
    NONE("Scanning...", "Show hand inside frame"),
    OPEN_PALM("Open Palm", "Open ANIS Dashboard"),
    CLOSED_FIST("Closed Fist", "Pause Gesture Actions"),
    TWO_FINGERS("Two Fingers", "Switch Panel"),
    INDEX_POINT("Index Point", "Select Item"),
    SWIPE_LEFT("Swipe Left", "Previous Screen"),
    SWIPE_RIGHT("Swipe Right", "Next Screen"),
    THUMB_UP("Thumb Up", "Confirm Action"),
    THUMB_DOWN("Thumb Down", "Cancel / Back"),
    PINCH("Pinch / Focus", "Zoom / Quick Action")
}

data class GestureTelemetry(
    val detectedGesture: HandGestureType = HandGestureType.NONE,
    val confidence: Float = 0f,
    val centroidX: Float = 0.5f,
    val centroidY: Float = 0.5f,
    val coveragePercent: Float = 0f,
    val calibrated: Boolean = false
)

/**
 * Battery-efficient real-time CameraX YUV frame analyzer for front-camera hand gesture control.
 * Subsamples 32x24 grid in <2ms per frame (safe for 4 GB RAM devices like Moto G35 5G).
 */
class HandGestureAnalyzer(
    private val onTelemetry: (GestureTelemetry) -> Unit,
    private val onGestureTriggered: (HandGestureType) -> Unit
) : ImageAnalysis.Analyzer {

    @Volatile
    var sensitivity: Float = 1.0f

    @Volatile
    var paused: Boolean = false

    private var baselineLuma: Float = 0f
    private var hasBaseline: Boolean = false
    private var prevCentroidX: Float = 0.5f
    private var prevCentroidY: Float = 0.5f
    private var lastTriggerMillis: Long = 0L
    private var lastAnalyzedMillis: Long = 0L

    fun calibrateNow() {
        hasBaseline = false
    }

    override fun analyze(image: ImageProxy) {
        try {
            val now = System.currentTimeMillis()
            // Cap to ~12 FPS for low battery & thermal efficiency
            if (now - lastAnalyzedMillis < 80L) return
            lastAnalyzedMillis = now

            val yPlane = image.planes.firstOrNull() ?: return
            val buffer = yPlane.buffer
            val rowStride = yPlane.rowStride
            val width = image.width
            val height = image.height
            if (width <= 0 || height <= 0) return

            val gridW = 32
            val gridH = 24
            val stepX = (width / gridW).coerceAtLeast(1)
            val stepY = (height / gridH).coerceAtLeast(1)

            var sumLuma = 0L
            var totalSamples = 0
            val lumas = FloatArray(gridW * gridH)

            for (gy in 0 until gridH) {
                val py = gy * stepY
                val rowOffset = py * rowStride
                for (gx in 0 until gridW) {
                    val px = gx * stepX
                    val idx = rowOffset + px
                    val luma = if (idx < buffer.limit()) (buffer.get(idx).toInt() and 0xFF).toFloat() else 0f
                    lumas[gy * gridW + gx] = luma
                    sumLuma += luma.toLong()
                    totalSamples++
                }
            }

            val avgFrameLuma = if (totalSamples > 0) sumLuma.toFloat() / totalSamples else 128f
            if (!hasBaseline) {
                baselineLuma = avgFrameLuma
                hasBaseline = true
            }

            // Detect foreground hand/subject pixels brighter or contrasted against background baseline
            val threshold = (22f / sensitivity.coerceIn(0.4f, 1.8f))
            var activeCount = 0
            var sumX = 0f
            var sumY = 0f
            var topHalfCount = 0
            var bottomHalfCount = 0
            var minX = gridW
            var maxX = 0
            var minY = gridH
            var maxY = 0

            for (gy in 0 until gridH) {
                for (gx in 0 until gridW) {
                    val v = lumas[gy * gridW + gx]
                    if (abs(v - baselineLuma) > threshold || v > baselineLuma + threshold * 0.7f) {
                        activeCount++
                        sumX += gx.toFloat() / gridW
                        sumY += gy.toFloat() / gridH
                        if (gy < gridH / 2) topHalfCount++ else bottomHalfCount++
                        if (gx < minX) minX = gx
                        if (gx > maxX) maxX = gx
                        if (gy < minY) minY = gy
                        if (gy > maxY) maxY = gy
                    }
                }
            }

            val coverage = activeCount.toFloat() / (gridW * gridH).toFloat()
            if (activeCount < 18) {
                onTelemetry(
                    GestureTelemetry(
                        detectedGesture = HandGestureType.NONE,
                        confidence = 0f,
                        coveragePercent = coverage * 100f,
                        calibrated = hasBaseline
                    )
                )
                return
            }

            val cx = (sumX / activeCount).coerceIn(0f, 1f)
            val cy = (sumY / activeCount).coerceIn(0f, 1f)
            val dx = cx - prevCentroidX
            val dy = cy - prevCentroidY
            prevCentroidX = cx
            prevCentroidY = cy

            val boxW = ((maxX - minX + 1).toFloat() / gridW).coerceAtLeast(0.05f)
            val boxH = ((maxY - minY + 1).toFloat() / gridH).coerceAtLeast(0.05f)
            val aspect = boxW / boxH

            val gesture = when {
                dx < -0.11f -> HandGestureType.SWIPE_LEFT
                dx > 0.11f -> HandGestureType.SWIPE_RIGHT
                dy < -0.11f && topHalfCount > bottomHalfCount -> HandGestureType.THUMB_UP
                dy > 0.11f && bottomHalfCount > topHalfCount -> HandGestureType.THUMB_DOWN
                coverage > 0.36f && aspect > 0.75f -> HandGestureType.OPEN_PALM
                coverage in 0.14f..0.28f && aspect in 0.65f..1.15f -> HandGestureType.CLOSED_FIST
                coverage in 0.10f..0.22f && boxH > boxW * 1.25f -> HandGestureType.TWO_FINGERS
                coverage in 0.04f..0.11f && boxH > boxW * 1.1f -> HandGestureType.INDEX_POINT
                coverage in 0.03f..0.09f -> HandGestureType.PINCH
                else -> HandGestureType.NONE
            }

            val confidence = if (gesture == HandGestureType.NONE) 0f else (0.65f + (coverage.coerceAtMost(0.35f))).coerceIn(0f, 0.98f)
            onTelemetry(
                GestureTelemetry(
                    detectedGesture = gesture,
                    confidence = confidence,
                    centroidX = cx,
                    centroidY = cy,
                    coveragePercent = coverage * 100f,
                    calibrated = hasBaseline
                )
            )

            if (gesture != HandGestureType.NONE && now - lastTriggerMillis > 1100L) {
                if (!paused || gesture == HandGestureType.OPEN_PALM) {
                    lastTriggerMillis = now
                    onGestureTriggered(gesture)
                }
            }
        } finally {
            image.close()
        }
    }
}
