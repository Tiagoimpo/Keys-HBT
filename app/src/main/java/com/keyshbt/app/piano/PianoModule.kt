package com.keyshbt.app.piano

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PianoModule(
    config: PianoConfig,
    onConfigChange: (PianoConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Piano", style = MaterialTheme.typography.headlineSmall)
        Text("Oitava: ${config.octaveShift} | Sustain: ${if (config.sustainEnabled) "ON" else "OFF"}")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onConfigChange(config.copy(octaveShift = (config.octaveShift - 1).coerceIn(-3, 3))) }) {
                Text("Oit -")
            }
            Button(onClick = { onConfigChange(config.copy(octaveShift = (config.octaveShift + 1).coerceIn(-3, 3))) }) {
                Text("Oit +")
            }
            FilterChip(
                selected = config.sustainEnabled,
                onClick = { onConfigChange(config.copy(sustainEnabled = !config.sustainEnabled)) },
                label = { Text("Sustain") }
            )
        }
    }
}
