package com.keyshbt.app.fadersknobs

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FaderKnobModule(
    state: FaderKnobState,
    onStateChange: (FaderKnobState) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Fader e Knob", style = MaterialTheme.typography.headlineSmall)
        val master = state.faders.firstOrNull() ?: 0.8f
        Text("Fader Master: ${(master * 100).toInt()}%")
        Slider(
            value = master,
            onValueChange = { v ->
                val updated = state.faders.toMutableList().also { if (it.isNotEmpty()) it[0] = v }
                onStateChange(state.copy(faders = updated))
            }
        )
        val tone = state.knobs.firstOrNull() ?: 0.5f
        Text("Knob Principal: ${(tone * 100).toInt()}%")
        Slider(
            value = tone,
            onValueChange = { v ->
                val updated = state.knobs.toMutableList().also { if (it.isNotEmpty()) it[0] = v }
                onStateChange(state.copy(knobs = updated))
            }
        )
    }
}
