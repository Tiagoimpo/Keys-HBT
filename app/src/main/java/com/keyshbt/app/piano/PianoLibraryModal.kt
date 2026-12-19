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

                    SoundLibraryModule(
                        selectedTheme = sync.appTheme,
                        onThemeChange = { theme -> KeysHbtSyncHub.setAppTheme(ctx, theme) },
                        onSoundActivated = { item ->
                            val current = PianoSlotStore.loadSlots(ctx)
                            val updated = current.map { s ->
                                if (s.id == slot.id) {
                                    s.copy(
                                        label = item.name.take(18),
                                        sourceUri = item.filePath,
                                        localPath = item.filePath,
                                        accentHex = item.accentHex
                                    )
                                } else s
                            }
                            KeysHbtSyncHub.setSlots(ctx, updated)
                            KeysHbtSyncHub.setActiveSlot(ctx, slot.id)
                            onAppliedSound()
                },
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
