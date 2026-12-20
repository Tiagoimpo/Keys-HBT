package com.keyshbt.app.piano
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.platform.LocalContext

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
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
        modifier = modifier.fillMaxWidth(),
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
    onTransposeDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pad = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false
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
                .padding(6.dp),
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
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var mediaMuted by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(CleanStageTab.PALCO) }
    var octaveShift by remember { mutableIntStateOf(0) }
    var transposeSemitones by remember { mutableIntStateOf(0) }
    var activeNote by remember { mutableStateOf<Int?>(null) }
    var lastNoteLabel by remember { mutableStateOf("--") }

    DisposableEffect(Unit) {
        onDispose { activeNote?.let { onNoteUp(it) } }
    }

    val btnPad = PaddingValues(horizontal = 10.dp, vertical = 4.dp)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = if (isLandscape) 12.dp else 16.dp, vertical = if (isLandscape) 8.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp)
        ) {
            if (isLandscape) {
                // Paisagem: abas + ações principais na mesma linha compacta
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StageTabsCleanBar(
                        selectedTab = selectedTab,
                        onSelectTab = { tab ->
                            selectedTab = tab
                            if (tab == CleanStageTab.TIMBRES) onOpenLibrary()
                        },
                        modifier = Modifier.weight(1.3f)
                    )
                    Button(
                        onClick = onOpenLibrary,
                        contentPadding = btnPad
                    ) { Text("Livraria", maxLines = 1, softWrap = false) }
                    Button(
                        onClick = {
                            activeNote?.let { onNoteUp(it) }
                            activeNote = null
                            onPanicAudio()
                        },
                        contentPadding = btnPad
                    ) { Text("Panic", maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        onClick = {
                            mediaMuted = !mediaMuted
                            onToggleMediaMuted(mediaMuted)
                        },
                        contentPadding = btnPad
                    ) { Text(if (mediaMuted) "Mídia OFF" else "Mídia ON", maxLines = 1, softWrap = false) }
                }
            } else {
                // Retrato: layout vertical confortável
                Text(
                    text = "Keys-HBT • Base Limpa",
                    style = MaterialTheme.typography.titleLarge
                )
                StageTabsCleanBar(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        selectedTab = tab
                        if (tab == CleanStageTab.TIMBRES) onOpenLibrary()
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(onClick = onOpenLibrary, modifier = Modifier.weight(1f)) {
                        Text("Livraria de Timbres", maxLines = 1, softWrap = false)
                    }
                    Button(onClick = {
                        activeNote?.let { onNoteUp(it) }
                        activeNote = null
                        onPanicAudio()
                    }) {
                        Text("Panic", maxLines = 1, softWrap = false)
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
                        modifier = if (isLandscape) {
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                        }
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

        val ctxHost = LocalContext.current
        val prefsHost: SharedPreferences = remember { ctxHost.getSharedPreferences("keys_hbt_layers", Context.MODE_PRIVATE) }
        val layerEnabled = remember {
            mutableStateListOf(
                prefsHost.getBoolean("l0_on", true),
                prefsHost.getBoolean("l1_on", false),
                prefsHost.getBoolean("l2_on", false)
            )
        }
        val layerVolumes = remember {
            mutableStateListOf(
                prefsHost.getFloat("l0_vol", 1f),
                prefsHost.getFloat("l1_vol", 0.8f),
                prefsHost.getFloat("l2_vol", 0.8f)
            )
        }
        LayerMixerBar(
            layerEnabled = BooleanArray(layerEnabled.size) { layerEnabled[it] },
            layerVolumes = FloatArray(layerVolumes.size) { layerVolumes[it] },
            onToggleLayer = { idx ->
                layerEnabled[idx] = !layerEnabled[idx]
                prefsHost.edit().putBoolean("l${idx}_on", layerEnabled[idx]).apply()
            },
            onChangeVolume = { idx, v ->
                layerVolumes[idx] = v.coerceIn(0f, 1f)
                prefsHost.edit().putFloat("l${idx}_vol", layerVolumes[idx]).apply()
            },
            onCreateLayer = {
                val nextOff = layerEnabled.indexOfFirst { !it }
                val targetIdx = if (nextOff >= 0) nextOff else 1
                layerEnabled[targetIdx] = true
                prefsHost.edit().putBoolean("l${targetIdx}_on", true).apply()
            }
        )

    }
}


@Composable
private fun LayerMixerBar(
    layerEnabled: BooleanArray,
    layerVolumes: FloatArray,
    onToggleLayer: (Int) -> Unit,
    onChangeVolume: (Int, Float) -> Unit,
    onCreateLayer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until layerEnabled.size) {
                val active = layerEnabled[i]
                OutlinedButton(
                    onClick = { onToggleLayer(i) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(if (active) "T${i + 1} ON" else "T${i + 1} OFF", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onCreateLayer,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("+ Timbre", maxLines = 1)
            }
        }
        for (i in 0 until layerVolumes.size) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Vol T${i + 1}", modifier = Modifier.width(56.dp), maxLines = 1)
                Slider(
                    value = layerVolumes[i],
                    onValueChange = { onChangeVolume(i, it) },
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f)
                )
                Text("${(layerVolumes[i] * 100).toInt()}%", modifier = Modifier.width(42.dp), maxLines = 1)
            }
        }
    }
}
