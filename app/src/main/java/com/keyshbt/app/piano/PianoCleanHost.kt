package com.keyshbt.app.piano

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class CleanStageTab(val label: String) {
    PALCO("Palco"),
    TIMBRES("Timbres"),
    FX("FX"),
    VS_MIXER("VS")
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
            .padding(horizontal = 2.dp, vertical = 2.dp),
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
private fun CleanCompactVisor(
    activeTimbreLabel: String,
    octaveShift: Int,
    transposeSemitones: Int,
    lastNoteLabel: String,
    onOctaveDelta: (Int) -> Unit,
    onTransposeDelta: (Int) -> Unit
) {
    val pad = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeTimbreLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Nota: $lastNoteLabel",
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onOctaveDelta(-1) },
                    contentPadding = pad,
                    modifier = Modifier.weight(1f)
                ) { Text("Oct -", maxLines = 1, softWrap = false) }
                Text(
                    text = if (octaveShift >= 0) "+$octaveShift" else "$octaveShift",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false
                )
                OutlinedButton(
                    onClick = { onOctaveDelta(+1) },
                    contentPadding = pad,
                    modifier = Modifier.weight(1f)
                ) { Text("Oct +", maxLines = 1, softWrap = false) }
                OutlinedButton(
                    onClick = { onTransposeDelta(-1) },
                    contentPadding = pad,
                    modifier = Modifier.weight(1f)
                ) { Text("Tr -", maxLines = 1, softWrap = false) }
                Text(
                    text = if (transposeSemitones >= 0) "+$transposeSemitones" else "$transposeSemitones",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false
                )
                OutlinedButton(
                    onClick = { onTransposeDelta(+1) },
                    contentPadding = pad,
                    modifier = Modifier.weight(1f)
                ) { Text("Tr +", maxLines = 1, softWrap = false) }
            }
        }
    }
}

@Composable
private fun CleanTouchKeyboard(
    baseMidiNote: Int,
    activeNote: Int?,
    onNotePress: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val whiteNotes = listOf(
        0 to "C", 2 to "D", 4 to "E", 5 to "F",
        7 to "G", 9 to "A", 11 to "B", 12 to "C"
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            whiteNotes.forEach { (offset, label) ->
                val midi = (baseMidiNote + offset).coerceIn(0, 127)
                val pressed = activeNote == midi
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            color = if (pressed) MaterialTheme.colorScheme.primary else Color(0xFFF3F6F9),
                            shape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = Color(0xFF1E293B),
                            shape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)
                        )
                        .clickable { onNotePress(midi, label) },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = label,
                        color = if (pressed) MaterialTheme.colorScheme.onPrimary else Color(0xFF0F172A),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PianoCleanHost(
    activeTimbreLabel: String,
    onOpenLibrary: () -> Unit,
    onPanicAudio: () -> Unit,
    onToggleMediaMuted: (Boolean) -> Unit = {},
    onNoteDown: (Int) -> Unit = {},
    onNoteUp: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var mediaMuted by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(CleanStageTab.PALCO) }
    var octaveShift by remember { mutableIntStateOf(0) }
    var transposeSemitones by remember { mutableIntStateOf(0) }
    var activeNote by remember { mutableStateOf<Int?>(null) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { activeNote?.let { onNoteUp(it) } }
    }
    var lastNoteLabel by remember { mutableStateOf("--") }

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
                Button(onClick = {
                    activeNote?.let { onNoteUp(it) }
                    activeNote = null
                    onPanicAudio()
                }) {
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

            when (selectedTab) {
                CleanStageTab.PALCO -> {
                    CleanCompactVisor(
                        activeTimbreLabel = activeTimbreLabel,
                        octaveShift = octaveShift,
                        transposeSemitones = transposeSemitones,
                        lastNoteLabel = lastNoteLabel,
                        onOctaveDelta = { d -> octaveShift = (octaveShift + d).coerceIn(-2, 2) },
                        onTransposeDelta = { d -> transposeSemitones = (transposeSemitones + d).coerceIn(-12, 12) }
                    )
                    CleanTouchKeyboard(
                        baseMidiNote = 60 + (octaveShift * 12) + transposeSemitones,
                        activeNote = activeNote,
                        onNotePress = { midi, label ->
                            if (activeNote != null && activeNote != midi) {
                                onNoteUp(activeNote!!)
                            }
                            activeNote = midi
                            lastNoteLabel = "$label ($midi)"
                            onNoteDown(midi)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                }
                CleanStageTab.TIMBRES -> {
                    Text("A abrir livraria de timbres...", style = MaterialTheme.typography.bodyMedium)
                }
                CleanStageTab.FX -> {
                    Text("Camada FX pronta para ligacao aos efeitos do motor.", style = MaterialTheme.typography.bodyMedium)
                }
                CleanStageTab.VS_MIXER -> {
                    Text("VS / Mixer pronto para ligacao de faixas e volumes.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
