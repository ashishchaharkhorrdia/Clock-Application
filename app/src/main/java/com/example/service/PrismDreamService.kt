package com.example.service

import android.service.dreams.DreamService
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.ClockPreferencesRepository
import com.example.ui.screens.ScreensaverLockScreen
import com.example.ui.theme.PrismClockTheme
import com.example.viewmodel.PrismClockViewModel

class PrismDreamService : DreamService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = false

        val repository = ClockPreferencesRepository(applicationContext)
        val vm = PrismClockViewModel(application, repository)

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@PrismDreamService)
            setViewTreeViewModelStoreOwner(this@PrismDreamService)
            setViewTreeSavedStateRegistryOwner(this@PrismDreamService)
            setContent {
                val state by vm.uiState.collectAsState()
                PrismClockTheme {
                    ScreensaverLockScreen(
                        uiState = state,
                        onSwipeUp = vm::onSwipeUp,
                        onSwipeDown = vm::onSwipeDown,
                        onSwipeRight = vm::onSwipeRight,
                        onSwipeLeft = vm::onSwipeLeft,
                        onTap = vm::onTapScreen,
                        onDoubleTap = vm::onDoubleTapScreen,
                        onSelectBorderMode = vm::setBorderLightMode,
                        onSelectClockFace = vm::setClockFaceType,
                        onToggle24Hour = vm::setUse24HourFormat,
                        onToggleSeconds = vm::setShowSeconds,
                        onChangeBrightness = vm::setBrightness,
                        onToggleStopwatch = vm::toggleStopwatch,
                        onResetStopwatch = vm::resetStopwatch,
                        onBackToClock = vm::navigateToClock
                    )
                }
            }
        }
        setContentView(composeView)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onDetachedFromWindow() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onDetachedFromWindow()
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }
}
