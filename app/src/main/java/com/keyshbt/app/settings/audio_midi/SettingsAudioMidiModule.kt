package com.keyshbt.app.settings.audio_midi

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsAudioMidiModule(
    config: AudioMidiConfig,
    onConfigChange: (AudioMidiConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Configurações • Áudio e MIDI", style = MaterialTheme.typography.headlineSmall)
        Text("Sample Rate: ${config.sampleRate} Hz | Buffer: ${config.bufferFrames}")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(128, 256, 512).forEach { buf ->
                FilterChip(
                    selected = config.bufferFrames == buf,
                    onClick = { onConfigChange(config.copy(bufferFrames = buf)) },
                    label = { Text("$buf") }
                )
            }
        }
    }
}
