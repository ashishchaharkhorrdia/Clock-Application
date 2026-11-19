package com.example.model

enum class BorderLightMode(val label: String) {
    RGB("RGB Rotating"),
    WHITE("White Glow"),
    OFF("RGB Off")
}

enum class ClockFaceType(val label: String) {
    NUMERICAL("Numerical LED"),
    ANALOG("Analog Dial")
}

enum class ScreenPage {
    SETTINGS,  // Reached by Swiping Right from the middle Clock
    CLOCK,     // Middle main screen
    STOPWATCH  // Reached by Swiping Left from the middle Clock
}

data class ClockPreferences(
    val borderLightMode: BorderLightMode = BorderLightMode.RGB,
    val clockFaceType: ClockFaceType = ClockFaceType.NUMERICAL,
    val use24HourFormat: Boolean = false,
    val showSeconds: Boolean = false,
    val brightness: Float = 1.0f,
    val oledBurnInProtection: Boolean = true
)
