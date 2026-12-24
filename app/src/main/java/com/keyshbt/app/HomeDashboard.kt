package com.keyshbt.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keyshbt.app.soundlibrary.AppThemeId

enum class HomeAction { PIANO, MIXER, SOUNDS, AUDIO_MIDI, TM_WEB, THEME_STAGE, THEME_AMBER, THEME_OCEAN }

@Deprecated("Legacy dashboard; the active app screen is TMWebWorkstationScreen.")
@Composable
fun HomeDashboard(
    activeTimbre: String,
    selectedTheme: AppThemeId,
    onAction: (HomeAction) -> Unit,
    onThemeChange: (AppThemeId) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    var themeMenu by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("KEYS HBT", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("LIVE WORKSTATION  •  CONTROL CENTER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    OutlinedButton(onClick = { themeMenu = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("◈  ${selectedTheme.label}")
                    }
                    DropdownMenu(expanded = themeMenu, onDismissRequest = { themeMenu = false }) {
                        AppThemeId.entries.forEach { theme ->
                            DropdownMenuItem(text = { Text(theme.label) }, onClick = {
                                onThemeChange(theme)
                                themeMenu = false
                            })
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                tonalElevation = 3.dp
            ) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("INSTRUMENTO ATIVO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.4.sp)
                        Text(activeTimbre.ifBlank { "Nenhum timbre selecionado" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Banco de sons • Slot selecionado", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalButton(onClick = { onAction(HomeAction.PIANO) }) { Text("ABRIR PIANO  ›") }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("CONTROLES RÁPIDOS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("8 PADS", style = MaterialTheme.typography.labelSmall, color = accent)
            }

            val pads = listOf(
                Triple("01", "PIANO", HomeAction.PIANO),
                Triple("02", "MIXER", HomeAction.MIXER),
                Triple("03", "TIMBRES", HomeAction.SOUNDS),
                Triple("04", "ÁUDIO / MIDI", HomeAction.AUDIO_MIDI),
                Triple("05", "TM WEB", HomeAction.TM_WEB),
                Triple("06", "STAGE NEON", HomeAction.THEME_STAGE),
                Triple("07", "STUDIO ÂMBAR", HomeAction.THEME_AMBER),
                Triple("08", "OCEAN PRO", HomeAction.THEME_OCEAN)
            )
            val columns = if (wide) 4 else 2
            pads.chunked(columns).forEach { rowPads ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowPads.forEach { (number, label, action) ->
                        val active = when (action) {
                            HomeAction.THEME_STAGE -> selectedTheme == AppThemeId.STAGE_NEON
                            HomeAction.THEME_AMBER -> selectedTheme == AppThemeId.STUDIO_AMBER
                            HomeAction.THEME_OCEAN -> selectedTheme == AppThemeId.OCEAN_PRO
                            else -> false
                        }
                        Surface(
                            modifier = Modifier.weight(1f).height(if (wide) 112.dp else 92.dp).clickable { onAction(action) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = androidx.compose.foundation.BorderStroke(if (active) 2.dp else 1.dp, if (active) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            tonalElevation = if (active) 5.dp else 1.dp
                        ) {
                            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Text(number, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                                Box(Modifier.fillMaxWidth().height(4.dp).background(if (active) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(8.dp)))
                            }
                        }
                    }
                }
            }

            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CONFIGURAÇÃO DO PALCO", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("A interface se adapta ao modo retrato e paisagem. Os controles de mixer, teclado, biblioteca e áudio ficam separados por módulos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Tema atual", style = MaterialTheme.typography.labelMedium)
                        Text(selectedTheme.label, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
