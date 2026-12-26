package com.keyshbt.app.piano

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.keyshbt.app.KeysHbtSyncHub
import com.keyshbt.app.soundlibrary.KeysHbtAppTheme
import com.keyshbt.app.soundlibrary.SoundLibraryModule
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

@Composable
fun PianoLibraryModal(
    slot: PianoTimbreSlot,
    canRemoveSlot: Boolean,
    onDismiss: () -> Unit,
    onRenameSlot: (String) -> Unit,
    onRemoveSlot: () -> Unit,
    onAppliedSound: () -> Unit,
    onConfirmAndClose: () -> Unit = onDismiss
) {
    val ctx = LocalContext.current
    val sync by KeysHbtSyncHub.state.collectAsState()
    var slotName by remember(slot.id) { mutableStateOf(slot.label) }
    var showRenameBar by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        KeysHbtAppTheme(themeId = sync.appTheme) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.97f)
                    .fillMaxHeight(0.93f),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SLOT ATIVO: ${slot.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Livraria de Timbres",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { showRenameBar = !showRenameBar },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("Nome") }
                            if (canRemoveSlot) {
                                OutlinedButton(
                                    onClick = {
                                        onRemoveSlot()
                                        onDismiss()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Remover", color = Color(0xFFFF6E7F)) }
                            }
                            Button(
                                onClick = onDismiss,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text("Fechar") }
                        }
                    }

                    if (showRenameBar) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = slotName,
                                onValueChange = { slotName = it },
                                singleLine = true,
                                label = { Text("Nome do botão") },
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                onRenameSlot(slotName.trim().ifBlank { slot.label }.take(18))
                                showRenameBar = false
                            }) { Text("Salvar") }
                        }
                    }
                val slotIndexForPresets = remember(slot.id, sync.slots) {
                    sync.slots.indexOfFirst { it.id == slot.id }.coerceAtLeast(0)
                }
                var selectedPresetIdx by remember(slot.id, slot.localPath) { mutableStateOf(slot.presetIndex) }
                var presetsExpanded by remember(slot.id, slot.localPath) { mutableStateOf(true) }
                val sf2Presets = remember(slotIndexForPresets, slot.localPath) {
                    val count = runCatching { AudioEngineAdapter.getPresetCount(slotIndexForPresets) }.getOrDefault(0)
                    if (count <= 0) emptyList()
                    else (0 until count).map { idx ->
                        val raw = runCatching { AudioEngineAdapter.getPresetName(slotIndexForPresets, idx) }
                            .getOrDefault("")
                            .trim()
                        idx to (if (raw.isNotEmpty()) raw else "Preset ${idx + 1}")
                    }
                }
                if (sf2Presets.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF101826))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { presetsExpanded = !presetsExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Presets do SF2 (${sf2Presets.size} timbres)",
                                color = Color(0xFF7DD3FC),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (presetsExpanded) "Ocultar ▲" else "Abrir ▼",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                        if (presetsExpanded) {
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(sf2Presets, key = { it.first }) { entry ->
                                    val presetIdx = entry.first
                                    val presetName = entry.second
                                    val active = presetIdx == selectedPresetIdx
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) Color(0xFF1D4ED8) else Color(0xFF1E293B))
                                            .clickable {
                                                selectedPresetIdx = presetIdx
                                                val currentSlots = PianoSlotStore.loadSlots(ctx)
                                                val updatedSlots = currentSlots.map { current ->
                                                    if (current.id == slot.id) current.copy(
                                                        label = presetName.take(18),
                                                        presetIndex = presetIdx
                                                    ) else current
                                                }
                                                PianoSlotStore.saveSlots(ctx, updatedSlots)
                                                KeysHbtSyncHub.setSlots(ctx, updatedSlots)
                                                runCatching {
                                                    AudioEngineAdapter.syncSlotSoundFont(
                                                        slotIndex = slotIndexForPresets,
                                                        localPath = slot.localPath,
                                                        presetIndex = presetIdx,
                                                        fallback = PianoAudioPlayer()
                                                    )
                                                }
                                                onAppliedSound()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "[${presetIdx.toString().padStart(3, '0')}] $presetName",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }


                    SoundLibraryModule(
                        selectedTheme = sync.appTheme,
                        onThemeChange = { theme -> KeysHbtSyncHub.setAppTheme(ctx, theme) },
                        onSoundActivated = { item, destinationIndex ->
                            val current = PianoSlotStore.loadSlots(ctx)
                            val target = current.getOrNull(destinationIndex.coerceIn(0, 7))
                            if (target != null) {
                                val updated = current.map { s ->
                                    if (s.id == target.id) {
                                        s.copy(
                                            label = item.name.take(18),
                                            sourceUri = item.filePath,
                                            localPath = item.filePath,
                                            accentHex = item.accentHex,
                                            presetIndex = 0
                                        )
                                    } else s
                                }
                                // Persist and activate the exact FADER chosen in the library.
                                PianoSlotStore.saveSlots(ctx, updated)
                                PianoSlotStore.saveActiveId(ctx, target.id)
                                KeysHbtSyncHub.setSlots(ctx, updated)
                                KeysHbtSyncHub.setActiveSlot(ctx, target.id)
                                onAppliedSound()
                            }
                },
                        initialTargetSlot = PianoSlotStore.loadSlots(ctx)
                            .indexOfFirst { it.id == slot.id }.coerceAtLeast(0),
                onSoundDoubleTap = {
                    onConfirmAndClose()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }
}
