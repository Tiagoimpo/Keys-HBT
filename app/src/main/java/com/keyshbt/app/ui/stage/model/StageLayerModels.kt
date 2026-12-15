package com.keyshbt.app.ui.stage.model

data class TimbreLayer(
    val id: Int,
    val name: String,
    val isActive: Boolean = true,
    val volume: Float = 0.8f,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val octave: Int = 0,
    val pan: Float = 0.5f,
    val effectType: String = "REVERB",
    val effectDepth: Float = 0.78f,
    val effectPreset: String = "HALL 1"
)
