package com.keyshbt.app.ui.stage.dialogs

import com.keyshbt.app.ui.stage.theme.StagePalette
import com.keyshbt.app.ui.stage.theme.StageThemes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun StageSystemSettingsDialog(
    currentThemeKey: String,
    bibliotecaSons: List<String>,
    midiStatusText: String,
    audioEngineText: String,
    onSelectTheme: (String) -> Unit,
    onImportSoundFont: (() -> Unit)? = null,
    onPanicResetAudio: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val activePalette = StageThemes.resolve(currentThemeKey)
    var selectedTab by remember { mutableStateOf("TEMA") }
    var showLibraryThemePicker by remember { mutableStateOf(false) }
    var masterGain by remember { mutableStateOf(0.85f) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
            colors = CardDefaults.cardColors(containerColor = activePalette.surface),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, activePalette.accent.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "CONFIGURAÇÕES DO SISTEMA",
                        color = activePalette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = activePalette.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val tabs = listOf("TEMA", "BIBLIOTECA", "ÁUDIO", "MIDI")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEach { tab ->
                        val selected = selectedTab == tab
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (selected) activePalette.accent else activePalette.surfaceAlt
                                )
                                .clickable { selectedTab = tab }
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                text = tab,
                                color = if (selected) Color.Black else activePalette.textPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedTab) {
                        "TEMA" -> {
                            Text(
                                text = "TEMA ATUAL: ${activePalette.label}",
                                color = activePalette.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )

                            StageThemes.presets.forEach { preset ->
                                val isChosen = currentThemeKey.equals(preset.id, ignoreCase = true) ||
                                    currentThemeKey.equals(preset.label, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isChosen) activePalette.surfaceAlt else activePalette.background.copy(alpha = 0.6f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isChosen) preset.accent else Color.White.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onSelectTheme(preset.id) }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(preset.accent)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            color = activePalette.textPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = preset.category,
                                            color = activePalette.textSecondary,
                                            fontSize = 8.sp
                                        )
                                    }
                                    Text(
                                        text = if (isChosen) "ATIVO" else "USAR",
                                        color = if (isChosen) preset.accent else activePalette.textSecondary,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(activePalette.accent.copy(alpha = 0.18f))
                                    .border(1.dp, activePalette.accent, RoundedCornerShape(8.dp))
                                    .clickable { showLibraryThemePicker = !showLibraryThemePicker }
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = if (showLibraryThemePicker) "OCULTAR TEMAS DA LIVRARIA" else "ESCOLHER TEMA DA LIVRARIA",
                                    color = activePalette.accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (showLibraryThemePicker) {
                                if (bibliotecaSons.isEmpty()) {
                                    Text(
                                        text = "Nenhum item na livraria ainda. Importe um arquivo SF2/SF3 na aba BIBLIOTECA.",
                                        color = activePalette.textSecondary,
                                        fontSize = 9.sp
                                    )
                                } else {
                                    bibliotecaSons.forEach { libItem ->
                                        val isSelectedLib = currentThemeKey.equals(libItem, ignoreCase = true)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (isSelectedLib) activePalette.accentSecondary.copy(alpha = 0.25f)
                                                    else activePalette.surfaceAlt.copy(alpha = 0.6f)
                                                )
                                                .clickable { onSelectTheme(libItem) }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = libItem,
                                                color = activePalette.textPrimary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (isSelectedLib) "SELECIONADO" else "APLICAR",
                                                color = activePalette.accent,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        "BIBLIOTECA" -> {
                            if (onImportSoundFont != null) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(activePalette.accent)
                                        .clickable { onImportSoundFont() }
                                        .padding(9.dp)
                                ) {
                                    Text(
                                        text = "+ IMPORTAR SF2 / SF3",
                                        color = Color.Black,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = "ITENS NA LIVRARIA (${bibliotecaSons.size})",
                                color = activePalette.textSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )

                            if (bibliotecaSons.isEmpty()) {
                                Text(
                                    text = "Nenhuma SoundFont carregada na lista.",
                                    color = activePalette.textSecondary,
                                    fontSize = 9.sp
                                )
                            } else {
                                bibliotecaSons.forEach { item ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(activePalette.surfaceAlt)
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = item,
                                            color = activePalette.textPrimary,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        "ÁUDIO" -> {
                            Text(
                                text = "MOTOR DE ÁUDIO: $audioEngineText",
                                color = activePalette.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "RESPOSTA / TRIM MASTER: ${(masterGain * 100).toInt()}%",
                                color = activePalette.textSecondary,
                                fontSize = 9.sp
                            )
                            Slider(
                                value = masterGain,
                                onValueChange = { masterGain = it },
                                colors = SliderDefaults.colors(
                                    thumbColor = activePalette.accent,
                                    activeTrackColor = activePalette.accent,
                                    inactiveTrackColor = activePalette.surfaceAlt
                                )
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(activePalette.muteColor.copy(alpha = 0.25f))
                                    .border(1.dp, activePalette.muteColor, RoundedCornerShape(8.dp))
                                    .clickable { onPanicResetAudio() }
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "RESETAR / PANIC ÁUDIO & NOTAS",
                                    color = activePalette.muteColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        "MIDI" -> {
                            Text(
                                text = "STATUS MIDI: $midiStatusText",
                                color = activePalette.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "DICA: Segure o fader vertical de qualquer slot por alguns instantes para abrir as opções de MIDI CC.",
                                color = activePalette.textSecondary,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
