package com.keyshbt.app.settings.audio_midi

data class AudioMidiConfig(
    val midiDeviceName: String = "",
    val bufferFrames: Int = 256,
    val sampleRate: Int = 48000
)

object AudioMidiConfigStore {
    private const val PREFS = "keys_hbt_audio_midi_config"

    fun load(context: android.content.Context): AudioMidiConfig {
        val prefs = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        return AudioMidiConfig(
            midiDeviceName = prefs.getString("midi_device_name", "").orEmpty(),
            bufferFrames = prefs.getInt("buffer_frames", 256).let { value ->
                if (value in setOf(128, 256, 512)) value else 256
            },
            sampleRate = prefs.getInt("sample_rate", 48000)
        )
    }

    fun save(context: android.content.Context, config: AudioMidiConfig) {
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString("midi_device_name", config.midiDeviceName)
            .putInt("buffer_frames", config.bufferFrames)
            .putInt("sample_rate", config.sampleRate)
            .apply()
    }
}
