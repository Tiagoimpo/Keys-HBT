package com.keyshbt.app.piano

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Base limpa para recomecar o palco:
 * mantem apenas acesso a livraria de timbres e acoes essenciais de audio/midia.
 */
@Composable
fun PianoCleanHost(
    activeTimbreLabel: String,
    onOpenLibrary: () -> Unit,
    onPanicAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mediaMuted by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Keys-HBT • Base Limpa",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Timbre ativo: $activeTimbreLabel",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(onClick = onOpenLibrary, modifier = Modifier.weight(1f)) {
                    Text("Livraria de Timbres")
                }
                Button(onClick = onPanicAudio) {
                    Text("Panic")
                }
            }
            Button(
                onClick = { mediaMuted = !mediaMuted },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (mediaMuted) "Midia: Silenciada" else "Midia: Ativa")
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Area reservada para reconstruir abas, visor e teclado.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
