package com.example.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

// 7-Segment mapping: [top, topRight, bottomRight, bottom, bottomLeft, topLeft, middle]
private val SEVEN_SEGMENT_MAP: Map<Char, BooleanArray> = mapOf(
    '0' to booleanArrayOf(true, true, true, true, true, true, false),
    '1' to booleanArrayOf(false, true, true, false, false, false, false),
    '2' to booleanArrayOf(true, true, false, true, true, false, true),
    '3' to booleanArrayOf(true, true, true, true, false, false, true),
    '4' to booleanArrayOf(false, true, true, false, false, true, true),
    '5' to booleanArrayOf(true, false, true, true, false, true, true),
    '6' to booleanArrayOf(true, false, true, true, true, true, true),
    '7' to booleanArrayOf(true, true, true, false, false, false, false),
    '8' to booleanArrayOf(true, true, true, true, true, true, true),
    '9' to booleanArrayOf(true, true, true, true, false, true, true),
    ' ' to booleanArrayOf(false, false, false, false, false, false, false)
)

/**
 * Renders the crisp pure-white 7-segment LED digits ("10:28") for both the numerical clock and stopwatch.
 */
@Composable
fun WhiteSevenSegmentClock(
    leftText: String,
    rightText: String,
    subRightText: String? = null,
    padLeftWithZero: Boolean = false,
    blinkColon: Boolean = true,
    digitBrightness: Float,
    digitHeight: Dp,
    modifier: Modifier = Modifier
) {
    var colonAlpha by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(blinkColon) {
        if (blinkColon) {
            while (isActive) {
                val ms = System.currentTimeMillis() % 1600L
                val wave = 0.5f + 0.5f * cos((ms / 1600.0) * 2.0 * PI).toFloat()
                colonAlpha = 0.35f + 0.65f * wave
                delay(32L)
            }
        } else {
            colonAlpha = 1f
        }
    }

    val digitWidth = digitHeight * 0.54f
    val digitSpacing = digitHeight * 0.085f
    val colonWidth = digitHeight * 0.18f
    val clampedBrightness = digitBrightness.coerceIn(0.10f, 1.0f)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center
    ) {
        val formattedLeft = leftText.padStart(2, if (padLeftWithZero) '0' else ' ')
        formattedLeft.forEachIndexed { index, ch ->
            WhiteSevenSegmentDigit(
                digit = ch,
                brightness = clampedBrightness,
                width = digitWidth,
                height = digitHeight
            )
            if (index == 0) {
                Spacer(modifier = Modifier.width(digitSpacing))
            }
        }

        Spacer(modifier = Modifier.width(digitSpacing * 0.85f))

        WhiteSevenSegmentColon(
            brightness = clampedBrightness * colonAlpha,
            width = colonWidth,
            height = digitHeight
        )

        Spacer(modifier = Modifier.width(digitSpacing * 0.85f))

        val formattedRight = rightText.padStart(2, '0')
        formattedRight.forEachIndexed { index, ch ->
            WhiteSevenSegmentDigit(
                digit = ch,
                brightness = clampedBrightness,
                width = digitWidth,
                height = digitHeight
            )
            if (index == 0) {
                Spacer(modifier = Modifier.width(digitSpacing))
            }
        }

        if (subRightText != null) {
            Spacer(modifier = Modifier.width(digitSpacing * 0.9f))
            val secHeight = digitHeight * 0.48f
            val secWidth = secHeight * 0.54f
            subRightText.padStart(2, '0').forEachIndexed { index, ch ->
                WhiteSevenSegmentDigit(
                    digit = ch,
                    brightness = clampedBrightness * 0.9f,
                    width = secWidth,
                    height = secHeight
                )
                if (index == 0) {
                    Spacer(modifier = Modifier.width(4.dp))
                }
            }
        }
    }
}

/**
 * Glowing White LED Analog Clock Dial matching the exact glossy black & white LED aesthetic.
 */
@Composable
fun WhiteLedAnalogClock(
    hour: Int,
    minute: Int,
    second: Int,
    millis: Int,
    brightness: Float,
    dialSize: Dp,
    modifier: Modifier = Modifier
) {
    val clampedBrightness = brightness.coerceIn(0.10f, 1.0f)

    Canvas(modifier = modifier.size(dialSize)) {
        val radius = size.minDimension * 0.46f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)

        // Outer glowing LED ring
        drawCircle(
            color = Color(0xFFD8F0FF).copy(alpha = 0.16f * clampedBrightness),
            radius = radius * 1.03f,
            center = center,
            style = Stroke(width = 8.dp.toPx())
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.35f * clampedBrightness),
            radius = radius * 1.03f,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        // 60 LED perimeter markers (12 bold hour LED bars + 48 minute LED dots)
        for (i in 0 until 60) {
            val angleRad = (i * 6.0 - 90.0) * (PI / 180.0)
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()
            if (i % 5 == 0) {
                val outerR = radius * 0.95f
                val innerR = radius * 0.81f
                val start = Offset(center.x + cosA * innerR, center.y + sinA * innerR)
                val end = Offset(center.x + cosA * outerR, center.y + sinA * outerR)
                drawLine(
                    color = Color(0xFFD8F0FF).copy(alpha = 0.35f * clampedBrightness),
                    start = start,
                    end = end,
                    strokeWidth = 9.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = clampedBrightness),
                    start = start,
                    end = end,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                val dotPos = Offset(center.x + cosA * (radius * 0.90f), center.y + sinA * (radius * 0.90f))
                drawCircle(
                    color = Color.White.copy(alpha = 0.38f * clampedBrightness),
                    radius = 2.dp.toPx(),
                    center = dotPos
                )
            }
        }

        val exactSeconds = second + (millis / 1000f)
        val exactMinutes = minute + (exactSeconds / 60f)
        val exactHours = (hour % 12) + (exactMinutes / 60f)

        val hourAngleRad = (exactHours * 30.0 - 90.0) * (PI / 180.0)
        val minAngleRad = (exactMinutes * 6.0 - 90.0) * (PI / 180.0)
        val secAngleRad = (exactSeconds * 6.0 - 90.0) * (PI / 180.0)

        // Hour LED Hand
        val hourEnd = Offset(
            center.x + cos(hourAngleRad).toFloat() * (radius * 0.52f),
            center.y + sin(hourAngleRad).toFloat() * (radius * 0.52f)
        )
        drawLine(
            color = Color(0xFFD8F0FF).copy(alpha = 0.42f * clampedBrightness),
            start = center,
            end = hourEnd,
            strokeWidth = 14.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = clampedBrightness),
            start = center,
            end = hourEnd,
            strokeWidth = 7.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Minute LED Hand
        val minEnd = Offset(
            center.x + cos(minAngleRad).toFloat() * (radius * 0.74f),
            center.y + sin(minAngleRad).toFloat() * (radius * 0.74f)
        )
        drawLine(
            color = Color(0xFFD8F0FF).copy(alpha = 0.40f * clampedBrightness),
            start = center,
            end = minEnd,
            strokeWidth = 11.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = clampedBrightness),
            start = center,
            end = minEnd,
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Second Sweeping LED Hand
        val secStart = Offset(
            center.x - cos(secAngleRad).toFloat() * (radius * 0.14f),
            center.y - sin(secAngleRad).toFloat() * (radius * 0.14f)
        )
        val secEnd = Offset(
            center.x + cos(secAngleRad).toFloat() * (radius * 0.84f),
            center.y + sin(secAngleRad).toFloat() * (radius * 0.84f)
        )
        drawLine(
            color = Color(0xFF00F0FF).copy(alpha = 0.45f * clampedBrightness),
            start = secStart,
            end = secEnd,
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = clampedBrightness),
            start = secStart,
            end = secEnd,
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Center glowing LED hub cap
        drawCircle(
            color = Color.White.copy(alpha = clampedBrightness),
            radius = 7.dp.toPx(),
            center = center
        )
        drawCircle(
            color = Color(0xFF030305),
            radius = 3.dp.toPx(),
            center = center
        )
    }
}

@Composable
fun WhiteSevenSegmentDigit(
    digit: Char,
    brightness: Float,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val activeSegments = SEVEN_SEGMENT_MAP[digit] ?: SEVEN_SEGMENT_MAP[' ']!!

    Canvas(modifier = modifier.size(width = width, height = height)) {
        val w = size.width
        val h = size.height
        val thickness = (w * 0.19f).coerceAtLeast(4f)
        val gap = thickness * 0.24f
        val slant = w * 0.085f

        fun horizSegmentPath(yCenter: Float, xShift: Float): Path {
            val left = thickness * 0.62f + xShift
            val right = w - thickness * 0.62f - slant + xShift
            val halfT = thickness * 0.48f
            return Path().apply {
                moveTo(left + gap, yCenter)
                lineTo(left + gap + halfT, yCenter - halfT)
                lineTo(right - gap - halfT, yCenter - halfT)
                lineTo(right - gap, yCenter)
                lineTo(right - gap - halfT, yCenter + halfT)
                lineTo(left + gap + halfT, yCenter + halfT)
                close()
            }
        }

        fun vertSegmentPath(xBase: Float, yTop: Float, yBottom: Float, shiftTop: Float, shiftBot: Float): Path {
            val halfT = thickness * 0.48f
            val topX = xBase + shiftTop
            val botX = xBase + shiftBot
            return Path().apply {
                moveTo(topX, yTop + gap)
                lineTo(topX + halfT, yTop + gap + halfT)
                lineTo(botX + halfT, yBottom - gap - halfT)
                lineTo(botX, yBottom - gap)
                lineTo(botX - halfT, yBottom - gap - halfT)
                lineTo(topX - halfT, yTop + gap + halfT)
                close()
            }
        }

        val midY = h * 0.5f
        val topY = thickness * 0.55f
        val botY = h - thickness * 0.55f
        val leftX = thickness * 0.55f
        val rightX = w - thickness * 0.55f - slant

        val paths = arrayOf(
            horizSegmentPath(topY, slant),                           // 0: Top
            vertSegmentPath(rightX, topY, midY, slant, slant * 0.5f), // 1: Top-Right
            vertSegmentPath(rightX, midY, botY, slant * 0.5f, 0f),    // 2: Bottom-Right
            horizSegmentPath(botY, 0f),                              // 3: Bottom
            vertSegmentPath(leftX, midY, botY, slant * 0.5f, 0f),     // 4: Bottom-Left
            vertSegmentPath(leftX, topY, midY, slant, slant * 0.5f),  // 5: Top-Left
            horizSegmentPath(midY, slant * 0.5f)                     // 6: Middle
        )

        for (i in paths.indices) {
            drawWhiteLedSegment(
                path = paths[i],
                isLit = activeSegments[i],
                brightness = brightness,
                glowRadius = thickness * 1.15f
            )
        }
    }
}

private fun DrawScope.drawWhiteLedSegment(
    path: Path,
    isLit: Boolean,
    brightness: Float,
    glowRadius: Float
) {
    if (isLit) {
        drawIntoCanvas { canvas ->
            val glowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = Color(0xFFD8F0FF).copy(alpha = 0.55f * brightness).toArgb()
                maskFilter = BlurMaskFilter(glowRadius.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.nativeCanvas.drawPath(path.asAndroidPath(), glowPaint)
        }
        drawPath(
            path = path,
            color = Color.White.copy(alpha = brightness)
        )
    } else {
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.022f * brightness)
        )
    }
}

@Composable
private fun WhiteSevenSegmentColon(
    brightness: Float,
    width: Dp,
    height: Dp
) {
    Canvas(modifier = Modifier.size(width = width, height = height)) {
        val dotSize = (size.width * 0.52f).coerceAtLeast(4f)
        val half = dotSize * 0.5f
        val slantOffset = size.width * 0.14f

        val topCenterX = size.width * 0.5f + slantOffset
        val topCenterY = size.height * 0.35f

        val botCenterX = size.width * 0.5f - slantOffset
        val botCenterY = size.height * 0.65f

        fun dotPath(cx: Float, cy: Float): Path = Path().apply {
            moveTo(cx - half + 2f, cy - half)
            lineTo(cx + half + 2f, cy - half)
            lineTo(cx + half - 2f, cy + half)
            lineTo(cx - half - 2f, cy + half)
            close()
        }

        val topDot = dotPath(topCenterX, topCenterY)
        val botDot = dotPath(botCenterX, botCenterY)

        drawWhiteLedSegment(topDot, isLit = true, brightness = brightness, glowRadius = dotSize * 1.2f)
        drawWhiteLedSegment(botDot, isLit = true, brightness = brightness, glowRadius = dotSize * 1.2f)
    }
}
