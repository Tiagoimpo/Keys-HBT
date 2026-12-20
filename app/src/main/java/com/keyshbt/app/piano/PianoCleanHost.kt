package com.keyshbt.app.piano

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class CleanStageTab(val label: String) {
    PALCO("Palco"),
    TIMBRES("Timbres"),
    FX("FX"),
    VS_MIXER("VS / Mixer")
}

@Composable
fun StageTabsCleanBar(
    selectedTab: CleanStageTab,
    onSelectTab: (CleanStageTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CleanStageTab.entries.forEach { tab ->
            FilterChip(
                selected = tab == selectedTab,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Composable
fun PianoCleanHost(
    activeTimbreLabel: String,
    onOpenLibrary: () -> Unit,
    onPanicAudio: () -> Unit,
    onToggleMediaMuted: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var mediaMuted by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(CleanStageTab.PALCO) }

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
            StageTabsCleanBar(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    selectedTab = tab
                    if (tab == CleanStageTab.TIMBRES) {
                        onOpenLibrary()
                    }
                }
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
                onClick = {
                    mediaMuted = !mediaMuted
                    onToggleMediaMuted(mediaMuted)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (mediaMuted) "Midia: Silenciada" else "Midia: Ativa")
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = when (selectedTab) {
                    CleanStageTab.PALCO -> "Palco limpo pronto para teclado e visor."
                    CleanStageTab.TIMBRES -> "A abrir livraria de timbres..."
                    CleanStageTab.FX -> "Camada FX reservada para reconstrucao."
                    CleanStageTab.VS_MIXER -> "VS / Mixer reservado para reconstrucao."
                },
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
