package com.keyshbt.app.fadersknobs

data class FaderKnobState(
    val faders: List<Float> = List(8) { 0.8f },
    val knobs: List<Float> = List(8) { 0.5f }
)
