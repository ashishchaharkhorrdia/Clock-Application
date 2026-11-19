package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.model.BorderLightMode
import com.example.model.ClockFaceType
import com.example.model.ScreenPage
import com.example.ui.components.RgbDeskClockHousing
import com.example.ui.components.WhiteLedAnalogClock
import com.example.ui.components.WhiteSevenSegmentClock
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.viewmodel.PrismClockUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ScreensaverLockScreen(
    uiState: PrismClockUiState,
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    onSwipeRight: () -> Unit = {},
    onSwipeLeft: () -> Unit = {},
    onTap: () -> Unit = {},
    onDoubleTap: () -> Unit = {},
    onSelectBorderMode: (BorderLightMode) -> Unit = {},
    onSelectClockFace: (ClockFaceType) -> Unit = {},
    onToggle24Hour: (Boolean) -> Unit = {},
    onToggleSeconds: (Boolean) -> Unit = {},
    onChangeBrightness: (Float) -> Unit = {},
    onToggleStopwatch: () -> Unit = {},
    onResetStopwatch: () -> Unit = {},
    onBackToClock: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    val time = uiState.timeState
    val stopwatch = uiState.stopwatchState

    if (uiState.currentPage != ScreenPage.CLOCK) {
        BackHandler(onBack = onBackToClock)
    }

    val oledShiftX = if (prefs.oledBurnInProtection) time.oledOffsetX.dp else 0.dp
    val oledShiftY = if (prefs.oledBurnInProtection) time.oledOffsetY.dp else 0.dp

    var totalDragX by remember { mutableFloatStateOf(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030306))
            .testTag("rgb_desk_clock_root")
            .pointerInput(uiState.currentPage) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { onDoubleTap() }
                )
            }
            .pointerInput(uiState.currentPage) {
                val swipeThresholdPx = 56.dp.toPx()
                detectDragGestures(
                    onDragStart = {
                        totalDragX = 0f
                        totalDragY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDragX += dragAmount.x
                        totalDragY += dragAmount.y
                    },
                    onDragEnd = {
                        if (abs(totalDragX) > abs(totalDragY)) {
                            if (totalDragX > swipeThresholdPx) {
                                onSwipeRight()
                            } else if (totalDragX < -swipeThresholdPx) {
                                onSwipeLeft()
                            }
                        } else {
                            if (totalDragY < -swipeThresholdPx) {
                                onSwipeUp()
                            } else if (totalDragY > swipeThresholdPx) {
                                onSwipeDown()
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val digitHeight = min(maxHeight * 0.62f, maxWidth * 0.31f)
        val swDigitHeight = min(maxHeight * 0.56f, maxWidth * 0.25f)
        val analogDialSize = min(maxHeight * 0.78f, maxWidth * 0.62f)
        val previewDigitHeight = min(maxHeight * 0.28f, maxWidth * 0.14f)
        val previewAnalogSize = min(maxHeight * 0.42f, maxWidth * 0.26f)

        RgbDeskClockHousing(
            borderLightMode = prefs.borderLightMode,
            brightness = prefs.brightness,
            modifier = Modifier.fillMaxSize()
        ) {
            AnimatedContent(
                targetState = uiState.currentPage,
                label = "clockPageTransition"
            ) { page ->
                when (page) {
                    // MIDDLE PAGE: Pure Fullscreen Clock (Numerical or Analog)
                    ScreenPage.CLOCK -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .offset {
                                    IntOffset(
                                        x = oledShiftX.roundToPx(),
                                        y = oledShiftY.roundToPx()
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when (prefs.clockFaceType) {
                                ClockFaceType.NUMERICAL -> {
                                    WhiteSevenSegmentClock(
                                        leftText = if (prefs.use24HourFormat) time.hours24 else time.hours12,
                                        rightText = time.minutes,
                                        subRightText = if (prefs.showSeconds) time.seconds else null,
                                        padLeftWithZero = prefs.use24HourFormat,
                                        blinkColon = true,
                                        digitBrightness = prefs.brightness,
                                        digitHeight = if (prefs.showSeconds) swDigitHeight else digitHeight
                                    )
                                }

                                ClockFaceType.ANALOG -> {
                                    WhiteLedAnalogClock(
                                        hour = time.hourInt,
                                        minute = time.minuteInt,
                                        second = time.secondInt,
                                        millis = time.millisInt,
                                        brightness = prefs.brightness,
                                        dialSize = analogDialSize
                                    )
                                }
                            }
                        }
                    }

                    // SWIPE RIGHT PAGE: Clock Settings Page with Live Clock Preview in Middle/Left
                    ScreenPage.SETTINGS -> {
                        ClockSettingsPageContent(
                            uiState = uiState,
                            previewDigitHeight = previewDigitHeight,
                            previewAnalogSize = previewAnalogSize,
                            onSelectBorderMode = onSelectBorderMode,
                            onSelectClockFace = onSelectClockFace,
                            onToggle24Hour = onToggle24Hour,
                            onToggleSeconds = onToggleSeconds,
                            onChangeBrightness = onChangeBrightness,
                            onBackToClock = onBackToClock
                        )
                    }

                    // SWIPE LEFT PAGE: Fullscreen LED Stopwatch
                    ScreenPage.STOPWATCH -> {
                        StopwatchPageContent(
                            uiState = uiState,
                            swDigitHeight = swDigitHeight,
                            onToggleStopwatch = onToggleStopwatch,
                            onResetStopwatch = onResetStopwatch,
                            onBackToClock = onBackToClock
                        )
                    }
                }
            }

            // Minimal auto-fading brightness HUD pill
            AnimatedVisibility(
                visible = uiState.hudBannerText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 26.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xCC0A0B10))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = uiState.hudBannerText.orEmpty(),
                        fontFamily = ShareTechMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockSettingsPageContent(
    uiState: PrismClockUiState,
    previewDigitHeight: Dp,
    previewAnalogSize: Dp,
    onSelectBorderMode: (BorderLightMode) -> Unit,
    onSelectClockFace: (ClockFaceType) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleSeconds: (Boolean) -> Unit,
    onChangeBrightness: (Float) -> Unit,
    onBackToClock: () -> Unit
) {
    val prefs = uiState.preferences
    val time = uiState.timeState

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Left / Mid Column: Live Clock Preview + Return to Full Clock button
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "LIVE CLOCK PREVIEW",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.55f),
                letterSpacing = 1.5.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF07080E))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                when (prefs.clockFaceType) {
                    ClockFaceType.NUMERICAL -> {
                        WhiteSevenSegmentClock(
                            leftText = if (prefs.use24HourFormat) time.hours24 else time.hours12,
                            rightText = time.minutes,
                            subRightText = if (prefs.showSeconds) time.seconds else null,
                            padLeftWithZero = prefs.use24HourFormat,
                            blinkColon = true,
                            digitBrightness = prefs.brightness,
                            digitHeight = previewDigitHeight
                        )
                    }

                    ClockFaceType.ANALOG -> {
                        WhiteLedAnalogClock(
                            hour = time.hourInt,
                            minute = time.minuteInt,
                            second = time.secondInt,
                            millis = time.millisInt,
                            brightness = prefs.brightness,
                            dialSize = previewAnalogSize
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Back to Fullscreen Clock button (or Swipe Left)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .clickable(onClick = onBackToClock)
                    .padding(horizontal = 22.dp, vertical = 10.dp)
                    .testTag("settings_back_to_clock_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "DONE • SWIPE LEFT TO CLOCK",
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.White,
                    letterSpacing = 1.2.sp
                )
            }
        }

        // Right Column: All Clock Settings in the same dark LED glass theme
        Column(
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Text(
                text = "CLOCK SETTINGS",
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.White,
                letterSpacing = 1.8.sp
            )

            // 1. Edge Lighting Mode: RGB Rotating | White Glow | RGB Off
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "EDGE LIGHTING",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    letterSpacing = 1.2.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BorderLightMode.entries.forEach { mode ->
                        val selected = prefs.borderLightMode == mode
                        SettingOptionChip(
                            label = mode.label,
                            selected = selected,
                            onClick = { onSelectBorderMode(mode) },
                            modifier = Modifier.weight(1f),
                            testTag = "setting_border_${mode.name.lowercase()}"
                        )
                    }
                }
            }

            // 2. Clock Style: Numerical LED | Analog Dial
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "CLOCK DISPLAY STYLE",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    letterSpacing = 1.2.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClockFaceType.entries.forEach { face ->
                        val selected = prefs.clockFaceType == face
                        SettingOptionChip(
                            label = face.label,
                            selected = selected,
                            onClick = { onSelectClockFace(face) },
                            modifier = Modifier.weight(1f),
                            testTag = "setting_face_${face.name.lowercase()}"
                        )
                    }
                }
            }

            // 3. Time Format & Seconds
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "TIME FORMAT",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    letterSpacing = 1.2.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingOptionChip(
                        label = "12-HOUR",
                        selected = !prefs.use24HourFormat,
                        onClick = { onToggle24Hour(false) },
                        modifier = Modifier.weight(1f),
                        testTag = "setting_format_12h"
                    )
                    SettingOptionChip(
                        label = "24-HOUR",
                        selected = prefs.use24HourFormat,
                        onClick = { onToggle24Hour(true) },
                        modifier = Modifier.weight(1f),
                        testTag = "setting_format_24h"
                    )
                    SettingOptionChip(
                        label = if (prefs.showSeconds) "SECONDS: ON" else "SECONDS: OFF",
                        selected = prefs.showSeconds,
                        onClick = { onToggleSeconds(!prefs.showSeconds) },
                        modifier = Modifier.weight(1f),
                        testTag = "setting_toggle_seconds"
                    )
                }
            }

            // 4. Brightness Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "BRIGHTNESS (OR SWIPE UP / DOWN)",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.6f),
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "${(prefs.brightness * 100f).roundToInt()}%",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
                Slider(
                    value = prefs.brightness,
                    onValueChange = onChangeBrightness,
                    valueRange = 0.10f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                    )
                )
            }
        }
    }
}

@Composable
private fun StopwatchPageContent(
    uiState: PrismClockUiState,
    swDigitHeight: Dp,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onBackToClock: () -> Unit
) {
    val prefs = uiState.preferences
    val stopwatch = uiState.stopwatchState

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Large LED Stopwatch digits in center
        WhiteSevenSegmentClock(
            leftText = stopwatch.minutesText,
            rightText = stopwatch.secondsText,
            subRightText = stopwatch.centisecondsText,
            padLeftWithZero = true,
            blinkColon = stopwatch.isRunning,
            digitBrightness = prefs.brightness,
            digitHeight = swDigitHeight,
            modifier = Modifier.offset(y = (-14).dp)
        )

        // Minimal Stopwatch Control Row at Bottom
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingOptionChip(
                label = if (stopwatch.isRunning) "PAUSE" else "START",
                selected = stopwatch.isRunning,
                onClick = onToggleStopwatch,
                modifier = Modifier.width(120.dp),
                testTag = "stopwatch_start_pause_button"
            )
            SettingOptionChip(
                label = "RESET",
                selected = false,
                onClick = onResetStopwatch,
                modifier = Modifier.width(110.dp),
                testTag = "stopwatch_reset_button"
            )
            SettingOptionChip(
                label = "CLOCK >",
                selected = false,
                onClick = onBackToClock,
                modifier = Modifier.width(120.dp),
                testTag = "stopwatch_back_to_clock_button"
            )
        }
    }
}

@Composable
private fun SettingOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = ShareTechMonoFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 12.sp,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
            letterSpacing = 1.sp
        )
    }
}
