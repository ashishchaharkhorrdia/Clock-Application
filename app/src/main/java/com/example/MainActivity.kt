package com.example

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ClockPreferencesRepository
import com.example.ui.screens.ScreensaverLockScreen
import com.example.ui.theme.PrismClockTheme
import com.example.viewmodel.PrismClockViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableLockscreenAndWakeFlags()
        enableEdgeToEdge()
        hideSystemBars()

        val repository = ClockPreferencesRepository(applicationContext)

        setContent {
            val clockViewModel: PrismClockViewModel = viewModel(
                factory = PrismClockViewModel.Factory(application, repository)
            )
            val uiState by clockViewModel.uiState.collectAsState()

            LaunchedEffect(uiState.preferences.brightness) {
                val layoutParams = window.attributes
                layoutParams.screenBrightness = uiState.preferences.brightness.coerceIn(0.10f, 1.0f)
                window.attributes = layoutParams
            }

            PrismClockTheme {
                ScreensaverLockScreen(
                    uiState = uiState,
                    onSwipeUp = clockViewModel::onSwipeUp,
                    onSwipeDown = clockViewModel::onSwipeDown,
                    onSwipeRight = clockViewModel::onSwipeRight,
                    onSwipeLeft = clockViewModel::onSwipeLeft,
                    onTap = clockViewModel::onTapScreen,
                    onDoubleTap = clockViewModel::onDoubleTapScreen,
                    onSelectBorderMode = clockViewModel::setBorderLightMode,
                    onSelectClockFace = clockViewModel::setClockFaceType,
                    onToggle24Hour = clockViewModel::setUse24HourFormat,
                    onToggleSeconds = clockViewModel::setShowSeconds,
                    onChangeBrightness = clockViewModel::setBrightness,
                    onToggleStopwatch = clockViewModel::toggleStopwatch,
                    onResetStopwatch = clockViewModel::resetStopwatch,
                    onBackToClock = clockViewModel::navigateToClock
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun enableLockscreenAndWakeFlags() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }
}
