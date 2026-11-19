package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.model.BorderLightMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val RGB_WHEEL = listOf(
    Color(0xFFFF00E5), // Vivid Magenta
    Color(0xFF7B2CBF), // Electric Purple
    Color(0xFF0066FF), // Royal Blue
    Color(0xFF00F5FF), // Neon Cyan
    Color(0xFF00FF66), // Neon Green
    Color(0xFFFFEA00), // Cyber Yellow
    Color(0xFFFF5500), // Neon Orange
    Color(0xFFFF006E)  // Hot Pink
)

private fun sampleRgbWheel(position: Float, brightness: Float): Color {
    val wrapped = ((position % 1f) + 1f) % 1f
    val scaled = wrapped * RGB_WHEEL.size
    val indexA = scaled.toInt() % RGB_WHEEL.size
    val indexB = (indexA + 1) % RGB_WHEEL.size
    val fraction = scaled - scaled.toInt()
    return lerp(RGB_WHEEL[indexA], RGB_WHEEL[indexB], fraction).copy(alpha = brightness)
}

/**
 * Full-screen landscape RGB Desk Clock frame supporting:
 * - BorderLightMode.RGB (smooth 60fps rotating RGB neon light bar)
 * - BorderLightMode.WHITE (pure glowing white LED light bar)
 * - BorderLightMode.OFF (pitch-black minimalist borderless mode)
 */
@Composable
fun RgbDeskClockHousing(
    borderLightMode: BorderLightMode,
    brightness: Float = 1.0f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(borderLightMode) {
        if (borderLightMode == BorderLightMode.RGB) {
            val cycleDurationMs = 3200L
            while (isActive) {
                val now = System.currentTimeMillis()
                phase = ((now % cycleDurationMs).toFloat() / cycleDurationMs.toFloat())
                delay(16L)
            }
        }
    }

    val clampedBrightness = brightness.coerceIn(0.10f, 1.0f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val edgeInset = 14.dp.toPx()
            val left = edgeInset
            val top = edgeInset
            val clockWidth = (w - edgeInset * 2f).coerceAtLeast(10f)
            val clockHeight = (h - edgeInset * 2f).coerceAtLeast(10f)
            val right = left + clockWidth
            val bottom = top + clockHeight
            val cornerRadius = 42.dp.toPx()

            // Pitch-Black Glossy Acrylic Screen Interior
            drawRoundRect(
                color = Color(0xFF030305),
                topLeft = Offset(left, top),
                size = Size(clockWidth, clockHeight),
                cornerRadius = CornerRadius(cornerRadius, cornerRadius)
            )

            // Subtle Diagonal Glass Specular Sheen
            val glassPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(left, top, right, bottom),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                    )
                )
            }
            drawPath(
                path = glassPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.032f * clampedBrightness),
                        Color.White.copy(alpha = 0.01f * clampedBrightness),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.016f * clampedBrightness)
                    ),
                    start = Offset(left, top),
                    end = Offset(right, bottom)
                )
            )

            val tubeStrokeWidth = 12.dp.toPx()

            when (borderLightMode) {
                BorderLightMode.RGB -> {
                    val numStops = 32
                    val rotatingColors = ArrayList<Color>(numStops + 1)
                    for (i in 0..numStops) {
                        val angleFraction = i.toFloat() / numStops.toFloat()
                        rotatingColors.add(sampleRgbWheel(angleFraction - phase, clampedBrightness))
                    }

                    val rotatingRgbBrush = Brush.sweepGradient(
                        colors = rotatingColors,
                        center = Offset(w * 0.5f, h * 0.5f)
                    )

                    // Outer soft RGB neon bloom
                    drawRoundRect(
                        brush = rotatingRgbBrush,
                        topLeft = Offset(left, top),
                        size = Size(clockWidth, clockHeight),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                        alpha = 0.40f * clampedBrightness,
                        style = Stroke(width = tubeStrokeWidth * 2.8f)
                    )

                    // Mid RGB diffuser glow
                    drawRoundRect(
                        brush = rotatingRgbBrush,
                        topLeft = Offset(left, top),
                        size = Size(clockWidth, clockHeight),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                        alpha = 0.72f * clampedBrightness,
                        style = Stroke(width = tubeStrokeWidth * 1.55f)
                    )

                    // Main saturated rotating RGB light bar on the edges
                    drawRoundRect(
                        brush = rotatingRgbBrush,
                        topLeft = Offset(left, top),
                        size = Size(clockWidth, clockHeight),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                        alpha = clampedBrightness,
                        style = Stroke(width = tubeStrokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Bright inner core highlight
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.45f * clampedBrightness),
                        topLeft = Offset(left, top),
                        size = Size(clockWidth, clockHeight),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                        style = Stroke(width = tubeStrokeWidth * 0.30f)
                    )
                }

                BorderLightMode.WHITE -> {
                    val whiteGlowColor = Color(0xFFEAF6FF)
                    // Outer soft white LED bloom
                    drawRoundRect(
                        color = whiteGlowColor.copy(alpha = 0.32f * clampedBrightness),
                        topLeft = Offset(left, top),
                        size = Size(clockWidth, clockHeight),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                        style = Stroke(width = tubeStrokeWidth * 2.6f)
                    )

                    // Mid white LED diffuser glow
                    drawRoundRect(
                        color = whiteGlowColor.copy(alpha = 0.65f * clampedBrightness),
                        topLeft = Offset(left, top),
                        size = Size(clockWidth, clockHeight),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                        style = Stroke(width = tubeStrokeWidth * 1.45f)
                    )

                    // Crisp pure white LED light bar on the edges
                    drawRoundRect(
                        color = Color.White.copy(alpha = clampedBrightness),
                        topLeft = Offset(left, top),
                        size = Size(clockWidth, clockHeight),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                        style = Stroke(width = tubeStrokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                BorderLightMode.OFF -> {
                    // Subtle dark glass rim when border light is switched off
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.05f * clampedBrightness),
                        topLeft = Offset(left, top),
                        size = Size(clockWidth, clockHeight),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }

        // Center the clock/stopwatch inside the black screen face
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
