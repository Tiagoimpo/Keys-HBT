package com.keyshbt.app.settings.audio_midi

import com.keyshbt.app.midi.MidiControllerManager

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SettingsAudioMidiModule(
    config: AudioMidiConfig,
    onConfigChange: (AudioMidiConfig) -> Unit,
    midiConnectionStatus: String = "MIDI: aguardando teclado",
    onMidiDeviceSelected: (String?) -> Unit = {},
    onAudioDeviceSelected: (Int?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current

    var audioDevices by remember { mutableStateOf(AudioDeviceRouter.listOutputDevices(ctx)) }
    var selectedAudioKey by remember { mutableStateOf(AudioDeviceRouter.loadSelectedKey(ctx)) }
    var autoLockAudio by remember { mutableStateOf(AudioDeviceRouter.isAutoLockEnabled(ctx)) }

    var midiDevices by remember { mutableStateOf(MidiDeviceHub.listDevices(ctx)) }
    var selectedMidiId by remember { mutableStateOf(MidiMappingStore.loadSelectedMidiId(ctx)) }
    var rules by remember { mutableStateOf(MidiMappingStore.loadRules(ctx)) }
    var learningTarget by remember { mutableStateOf<MappableTarget?>(null) }

    LaunchedEffect(midiDevices, selectedMidiId) {
        if (selectedMidiId == null && midiDevices.isNotEmpty()) {
            val firstId = midiDevices.first().id
            selectedMidiId = firstId
            MidiMappingStore.saveSelectedMidiId(ctx, firstId)
            onMidiDeviceSelected(firstId)
        }
    }

    DisposableEffect(Unit) {
        onDispose { MidiLearnState.cancel() }
    }

    // Observa hot-plug de MIDI e atualiza placas de áudio conhecidas sem derrubar seleção
    DisposableEffect(ctx, onAudioDeviceSelected) {
        AudioDeviceRouter.rememberKnownDevices(ctx, audioDevices)
        val unregisterMidi = MidiDeviceHub.registerHotPlugCallback(ctx) { updatedMidi: List<MidiEndpointItem> ->
            midiDevices = updatedMidi
            if (selectedMidiId == null && updatedMidi.isNotEmpty()) {
                selectedMidiId = updatedMidi.first().id
                MidiMappingStore.saveSelectedMidiId(ctx, selectedMidiId)
            }
        }
        val am = ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val audioCb = object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                val fresh = AudioDeviceRouter.listOutputDevices(ctx)
                audioDevices = fresh
                AudioDeviceRouter.rememberKnownDevices(ctx, fresh)
                val resolved = AudioDeviceRouter.resolveAutoPreferredDevice(ctx, fresh)
                if (resolved != null && autoLockAudio && resolved.stableKey != selectedAudioKey) {
                    selectedAudioKey = resolved.stableKey
                    AudioDeviceRouter.saveSelectedKey(ctx, resolved.stableKey)
                    onAudioDeviceSelected(resolved.id)
                }
            }
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                val fresh = AudioDeviceRouter.listOutputDevices(ctx)
                audioDevices = fresh
                val selectedStillPresent = fresh.any { it.stableKey == selectedAudioKey }
                val resolved = if (autoLockAudio) AudioDeviceRouter.resolveAutoPreferredDevice(ctx, fresh) else AudioDeviceRouter.resolvePreferredDevice(ctx, fresh)
                if (resolved != null && (!selectedStillPresent || (autoLockAudio && resolved.stableKey != selectedAudioKey))) {
                    selectedAudioKey = resolved.stableKey
                    AudioDeviceRouter.saveSelectedKey(ctx, resolved.stableKey)
                    onAudioDeviceSelected(resolved.id)
                }
            }
        }
        am.registerAudioDeviceCallback(audioCb, handler)
        onDispose {
            unregisterMidi?.invoke()
            runCatching { am.unregisterAudioDeviceCallback(audioCb) }
        }
    }

    val activeAudioDevice = remember(audioDevices, selectedAudioKey, autoLockAudio) {
        AudioDeviceRouter.resolvePreferredDevice(ctx, audioDevices)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Configurações • Áudio e MIDI", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "Saída ativa: ${activeAudioDevice?.name ?: "Padrão do sistema"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (activeAudioDevice?.category == AudioRouteCategory.BLUETOOTH) {
                Text(
                    "Bluetooth costuma acrescentar latência. Para tocar ao vivo, prefira USB ou fone com fio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // Bloco de Áudio (Alto-falante, Bluetooth, Placa de áudio)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Saída de Áudio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            selectedAudioKey = null
                            AudioDeviceRouter.saveSelectedKey(ctx, null)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) { Text("Desmarcar") }
                    Button(
                        onClick = {
                            val fresh = AudioDeviceRouter.listOutputDevices(ctx)
                            audioDevices = fresh
                            AudioDeviceRouter.rememberKnownDevices(ctx, fresh)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) { Text("Atualizar") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = autoLockAudio,
                    onCheckedChange = {
                        autoLockAudio = it
                        AudioDeviceRouter.setAutoLockEnabled(ctx, it)
                    }
                )
                Spacer(Modifier.width(8.dp))
                Text("Manter placa/rota conhecida automaticamente ao conectar")
            }
        }

        items(audioDevices, key = { it.stableKey }) { dev ->
            val isSelected = dev.stableKey == (selectedAudioKey ?: activeAudioDevice?.stableKey)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth().clickable {
                    selectedAudioKey = dev.stableKey
                    AudioDeviceRouter.saveSelectedKey(ctx, dev.stableKey)
                    AudioDeviceRouter.rememberKnownDevices(ctx, listOf(dev))
                    onAudioDeviceSelected(dev.id)
                }
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dev.name, fontWeight = FontWeight.SemiBold)
                        Text(dev.category.label, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(if (isSelected) "PADRÃO" else "USAR", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Buffer / Sample Rate
        item {
            Text("Latência de Áudio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(128, 256, 512).forEach { buf ->
                    FilterChip(
                        selected = config.bufferFrames == buf,
                        onClick = { onConfigChange(config.copy(bufferFrames = buf)) },
                        label = { Text("Buffer $buf") }
                    )
                }
            }
        }

        // Bloco MIDI
        item {
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Controladores MIDI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(midiConnectionStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                OutlinedButton(
                    onClick = { midiDevices = MidiDeviceHub.listDevices(ctx) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) { Text("Buscar MIDI") }
            }
            if (midiDevices.isEmpty()) {
                Text("Nenhum controlador MIDI conectado no momento.", style = MaterialTheme.typography.bodySmall)
            }
        }

        items(midiDevices, key = { it.id }) { midi ->
            val isSelected = midi.id == selectedMidiId
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth().clickable {
                    selectedMidiId = midi.id
                    MidiMappingStore.saveSelectedMidiId(ctx, midi.id)
                    onConfigChange(config.copy(midiDeviceName = midi.name))
                    onMidiDeviceSelected(midi.id)
                }
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(midi.name, fontWeight = FontWeight.SemiBold)
                    Text(if (isSelected) "ATIVO" else "SELECIONAR", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Mapeamento MIDI (Knobs, Faders, Timbres, Panic)
        item {
            HorizontalDivider()
            Text("Mapeamento MIDI (Knobs, Faders e Timbres)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (learningTarget != null) "Aguardando sinal MIDI para ${learningTarget!!.label}..." else "Toque em Mapear para vincular um CC/Nota do controlador.",
                style = MaterialTheme.typography.bodySmall,
                color = if (learningTarget != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }

        items(MappableTarget.entries, key = { it.key }) { target ->
            val rule = rules.firstOrNull { it.targetKey == target.key }
            val isLearning = learningTarget == target
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isLearning) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(target.label, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = rule?.let { "${it.messageType} #${it.data1} (CH ${it.channel + 1})" } ?: "Não mapeado",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                if (isLearning) {
                                    MidiLearnState.cancel()
                                    learningTarget = null
                                } else {
                                    learningTarget = target
                                    MidiLearnState.begin(target.key) { newRule ->
                                        MidiMappingStore.saveRule(ctx, newRule)
                                        rules = MidiMappingStore.loadRules(ctx)
                                        MidiControllerManager.load(ctx)
                                        learningTarget = null
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) { Text(if (isLearning) "Cancelar" else "Mapear") }
                        if (rule != null) {
                            TextButton(
                                onClick = {
                                    MidiMappingStore.removeRule(ctx, target.key)
                                    rules = MidiMappingStore.loadRules(ctx)
                                    MidiControllerManager.load(ctx)
                                }
                            ) { Text("Limpar") }
                        }
                    }
                }
            }
        }
    }
}
