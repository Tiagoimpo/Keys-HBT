package com.keyshbt.app.piano

data class PianoConfig(
    val octaveShift: Int = 0,
    val sustainEnabled: Boolean = false,
    val velocityCurve: Float = 1.0f
)
