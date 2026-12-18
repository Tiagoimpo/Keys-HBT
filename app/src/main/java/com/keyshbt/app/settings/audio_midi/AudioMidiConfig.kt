package com.keyshbt.app.settings.audio_midi

data class AudioMidiConfig(
    val midiDeviceName: String = "",
    val bufferFrames: Int = 256,
    val sampleRate: Int = 48000
)
