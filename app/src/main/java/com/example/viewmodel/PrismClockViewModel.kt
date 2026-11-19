package com.example.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ClockPreferencesRepository
import com.example.model.BorderLightMode
import com.example.model.ClockFaceType
import com.example.model.ClockPreferences
import com.example.model.ScreenPage
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class LiveTimeState(
    val hours24: String = "10",
    val hours12: String = "10",
    val minutes: String = "28",
    val seconds: String = "00",
    val hourInt: Int = 10,
    val minuteInt: Int = 28,
    val secondInt: Int = 0,
    val millisInt: Int = 0,
    val oledOffsetX: Float = 0f,
    val oledOffsetY: Float = 0f
)

data class StopwatchState(
    val isRunning: Boolean = false,
    val elapsedMillis: Long = 0L
) {
    val minutesText: String
        get() {
            val totalSeconds = elapsedMillis / 1000L
            val mins = (totalSeconds / 60L) % 100L
            return String.format(Locale.US, "%02d", mins)
        }

    val secondsText: String
        get() {
            val totalSeconds = elapsedMillis / 1000L
            val secs = totalSeconds % 60L
            return String.format(Locale.US, "%02d", secs)
        }

    val centisecondsText: String
        get() {
            val centis = (elapsedMillis % 1000L) / 10L
            return String.format(Locale.US, "%02d", centis)
        }
}

data class PrismClockUiState(
    val preferences: ClockPreferences = ClockPreferences(),
    val timeState: LiveTimeState = LiveTimeState(),
    val currentPage: ScreenPage = ScreenPage.CLOCK,
    val stopwatchState: StopwatchState = StopwatchState(),
    val hudBannerText: String? = null
)

class PrismClockViewModel(
    application: Application,
    private val repository: ClockPreferencesRepository
) : AndroidViewModel(application) {

    private val _timeState = MutableStateFlow(computeCurrentTimeState())
    private val _currentPage = MutableStateFlow(ScreenPage.CLOCK)
    private val _stopwatchState = MutableStateFlow(StopwatchState())
    private val _hudBannerText = MutableStateFlow<String?>(null)

    private var hudDismissJob: Job? = null
    private var stopwatchLastTickRealtime: Long = 0L

    val uiState: StateFlow<PrismClockUiState> = combine(
        repository.preferencesFlow,
        _timeState,
        _currentPage,
        _stopwatchState,
        _hudBannerText
    ) { prefs, time, page, stopwatch, banner ->
        PrismClockUiState(
            preferences = prefs,
            timeState = time,
            currentPage = page,
            stopwatchState = stopwatch,
            hudBannerText = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PrismClockUiState()
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                _timeState.value = computeCurrentTimeState()
                val sw = _stopwatchState.value
                if (sw.isRunning) {
                    val nowRealtime = SystemClock.elapsedRealtime()
                    val delta = (nowRealtime - stopwatchLastTickRealtime).coerceAtLeast(0L)
                    stopwatchLastTickRealtime = nowRealtime
                    _stopwatchState.value = sw.copy(elapsedMillis = sw.elapsedMillis + delta)
                }
                delay(33L)
            }
        }
    }

    private fun computeCurrentTimeState(): LiveTimeState {
        val now = Calendar.getInstance()
        val hour24 = now.get(Calendar.HOUR_OF_DAY)
        val hour12Raw = now.get(Calendar.HOUR)
        val hour12 = if (hour12Raw == 0) 12 else hour12Raw
        val minute = now.get(Calendar.MINUTE)
        val second = now.get(Calendar.SECOND)
        val millis = now.get(Calendar.MILLISECOND)

        val angleRad = ((minute % 60) / 60.0) * 2.0 * Math.PI
        val shiftX = (sin(angleRad) * 6.0).toFloat()
        val shiftY = (cos(angleRad) * 6.0).toFloat()

        return LiveTimeState(
            hours24 = String.format(Locale.US, "%02d", hour24),
            hours12 = String.format(Locale.US, "%d", hour12),
            minutes = String.format(Locale.US, "%02d", minute),
            seconds = String.format(Locale.US, "%02d", second),
            hourInt = hour24,
            minuteInt = minute,
            secondInt = second,
            millisInt = millis,
            oledOffsetX = shiftX,
            oledOffsetY = shiftY
        )
    }

    private fun showHudBanner(message: String) {
        _hudBannerText.value = message
        hudDismissJob?.cancel()
        hudDismissJob = viewModelScope.launch {
            delay(1200L)
            _hudBannerText.value = null
        }
    }

    /**
     * Swipe Up -> Increase Brightness
     */
    fun onSwipeUp() {
        val current = uiState.value.preferences.brightness
        val next = (current + 0.15f).coerceIn(0.10f, 1.0f)
        viewModelScope.launch {
            repository.setBrightness(next)
        }
        val pct = (next * 100f).roundToInt()
        showHudBanner("BRIGHTNESS $pct%")
    }

    /**
     * Swipe Down -> Decrease Brightness
     */
    fun onSwipeDown() {
        val current = uiState.value.preferences.brightness
        val next = (current - 0.15f).coerceIn(0.10f, 1.0f)
        viewModelScope.launch {
            repository.setBrightness(next)
        }
        val pct = (next * 100f).roundToInt()
        showHudBanner("BRIGHTNESS $pct%")
    }

    /**
     * Swipe Right:
     * - From Stopwatch -> returns to Middle Clock
     * - From Middle Clock -> opens Settings Page
     */
    fun onSwipeRight() {
        when (_currentPage.value) {
            ScreenPage.STOPWATCH -> {
                _currentPage.value = ScreenPage.CLOCK
            }
            ScreenPage.CLOCK -> {
                _currentPage.value = ScreenPage.SETTINGS
            }
            ScreenPage.SETTINGS -> {
                // Already on Settings page
            }
        }
    }

    /**
     * Swipe Left:
     * - From Settings -> returns to Middle Clock
     * - From Middle Clock -> opens LED Stopwatch Page
     */
    fun onSwipeLeft() {
        when (_currentPage.value) {
            ScreenPage.SETTINGS -> {
                _currentPage.value = ScreenPage.CLOCK
            }
            ScreenPage.CLOCK -> {
                _currentPage.value = ScreenPage.STOPWATCH
            }
            ScreenPage.STOPWATCH -> {
                // Already on Stopwatch page
            }
        }
    }

    fun navigateToClock() {
        _currentPage.value = ScreenPage.CLOCK
    }

    fun setBorderLightMode(mode: BorderLightMode) {
        viewModelScope.launch { repository.setBorderLightMode(mode) }
    }

    fun setClockFaceType(type: ClockFaceType) {
        viewModelScope.launch { repository.setClockFaceType(type) }
    }

    fun setUse24HourFormat(enabled: Boolean) {
        viewModelScope.launch { repository.setUse24HourFormat(enabled) }
    }

    fun setShowSeconds(enabled: Boolean) {
        viewModelScope.launch { repository.setShowSeconds(enabled) }
    }

    fun setBrightness(value: Float) {
        viewModelScope.launch { repository.setBrightness(value) }
    }

    fun toggleStopwatch() {
        val sw = _stopwatchState.value
        val nextRunning = !sw.isRunning
        if (nextRunning) {
            stopwatchLastTickRealtime = SystemClock.elapsedRealtime()
        }
        _stopwatchState.value = sw.copy(isRunning = nextRunning)
    }

    fun resetStopwatch() {
        _stopwatchState.value = StopwatchState(isRunning = false, elapsedMillis = 0L)
    }

    fun onTapScreen() {
        if (_currentPage.value == ScreenPage.STOPWATCH) {
            toggleStopwatch()
        }
    }

    fun onDoubleTapScreen() {
        if (_currentPage.value == ScreenPage.STOPWATCH) {
            resetStopwatch()
        }
    }

    class Factory(
        private val application: Application,
        private val repository: ClockPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PrismClockViewModel(application, repository) as T
        }
    }
}
