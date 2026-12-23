@file:OptIn(ExperimentalFoundationApi::class)
package com.keyshbt.app.soundlibrary
import androidx.compose.foundation.ExperimentalFoundationApi

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import android.content.res.Configuration
import android.os.SystemClock
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keyshbt.app.piano.PianoSlotStore
import com.keyshbt.app.piano.PianoTimbreSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.sp
import com.keyshbt.app.piano.AudioEngineAdapter
import com.keyshbt.app.piano.PianoAudioPlayer
@Composable
fun SoundLibraryModule(
    onDoubleTapClose: () -> Unit = {},
    selectedTheme: AppThemeId,
    onThemeChange: (AppThemeId) -> Unit,
    onSoundActivated: (LibrarySoundItem) -> Unit = {},
    onSoundDoubleTap: (LibrarySoundItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var displayMode by remember { mutableStateOf(SoundLibraryCatalogStore.loadMode(ctx)) }
    var items by remember { mutableStateOf(SoundLibraryCatalogStore.loadItems(ctx)) }
    var activeId by remember {
        mutableStateOf(SoundLibraryCatalogStore.loadActiveId(ctx) ?: items.firstOrNull()?.id.orEmpty())
    }
    var isImporting by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Pronto • Toque em um timbre para ativar ao vivo") }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImporting = true
        statusText = "Importando SF2/som..."
        scope.launch {
            val imported = importSoundItem(ctx, uri, items.size)
            if (imported != null) {
                val updated = listOf(imported) + items.filterNot { it.filePath == imported.filePath }
                items = updated
                SoundLibraryCatalogStore.saveItems(ctx, updated)
                activeId = imported.id
                SoundLibraryCatalogStore.saveActiveId(ctx, imported.id)
                syncActiveSoundToPianoSlot(ctx, imported)
                onSoundActivated(imported)
                statusText = "Salvo e ativo: ${imported.name} (${imported.format})"
            } else {
                statusText = "Falha ao importar o arquivo selecionado."
            }
            isImporting = false
        }
    }

    fun activateItem(item: LibrarySoundItem) {
        activeId = item.id
        SoundLibraryCatalogStore.saveActiveId(ctx, item.id)
        syncActiveSoundToPianoSlot(ctx, item)
        onSoundActivated(item)
        statusText = "Ativo em tempo real: ${item.name}"
    }

    // O banco de fábrica é copiado do APK para a biblioteca privada na primeira abertura.
    // Depois disso, ele continua disponível offline e aparece junto aos SF2 importados.
    LaunchedEffect(ctx) {
        val factoryFile = withContext(Dispatchers.IO) {
            FactorySoundFontInstaller.installBundled(ctx)
        }
        if (factoryFile != null) {
            val stored = SoundLibraryCatalogStore.loadItems(ctx)
            val factoryItem = stored.firstOrNull { it.filePath == factoryFile.absolutePath }
                ?: LibrarySoundItem(
                    id = "factory-generaluser-gs-2.0.3",
                    name = "GeneralUser GS • Factory",
                    fileName = factoryFile.name,
                    filePath = factoryFile.absolutePath,
                    format = "SF2",
                    accentHex = 0xFF00E5FF
                )
            val merged = listOf(factoryItem) + stored.filterNot { it.filePath == factoryFile.absolutePath }
            SoundLibraryCatalogStore.saveItems(ctx, merged)
            items = merged
            if (activeId.isBlank()) {
                activeId = factoryItem.id
                SoundLibraryCatalogStore.saveActiveId(ctx, factoryItem.id)
                syncActiveSoundToPianoSlot(ctx, factoryItem)
                onSoundActivated(factoryItem)
                statusText = "Factory Sounds pronto • disponível offline"
            } else {
                statusText = "Factory Sounds instalado • disponível offline"
            }
        } else {
            statusText = "Banco Factory ausente neste APK • importe um SF2"
        }
    }

    val activeItem = items.firstOrNull { it.id == activeId } ?: items.firstOrNull()
    val accent = Color(activeItem?.accentHex ?: MaterialTheme.colorScheme.primary.value.toLong())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Visor OLED superior estilo teclado/workstation
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF070A10),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF090D16), accent.copy(alpha = 0.16f), Color(0xFF090D16))
                        )
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    @OptIn(ExperimentalFoundationApi::class)
                    Box(
                        modifier = Modifier
                            .combinedClickable(
                                onDoubleClick = onDoubleTapClose,
                                onClick = {}
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                    Text(
                        text = "LIVRARIA DE SONS • ${displayMode.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    }
                    Button(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        enabled = !isImporting,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(if (isImporting) "Importando..." else "+ Importar SF2")
                    }
                OutlinedButton(onClick = onDoubleTapClose) { Text("← Voltar", maxLines = 1) }
                }
                Text(
                    text = (activeItem?.let { "${TimbreVisuals.resolve(it.name).icon}  ${it.name}" }) ?: "Nenhum timbre carregado",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB8C7D9),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Seletor de versão do visor (3 estilos inspirados em teclados/synths/mesas)
        // Área principal de sons salvos (muda conforme a versão escolhida)
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    if (items.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                                Text("Preparando o banco Factory Sounds ou toque em + Importar SF2.")
                            }
                        }
                    } else {
                        when (displayMode) {
                            LibraryDisplayMode.WORKSTATION_OLED -> WorkstationOledView(items, activeId, ::activateItem)
                            LibraryDisplayMode.SYNTH_MATRIX -> SynthMatrixView(items, activeId, ::activateItem)
                            LibraryDisplayMode.MIXER_STRIP -> MixerOledView(items, activeId, ::activateItem)
                        }
                    }
                }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE) {
                Text("Versão do visor", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(LibraryDisplayMode.entries) { _, mode ->
                    FilterChip(
                        selected = displayMode == mode,
                        onClick = {
                            displayMode = mode
                            SoundLibraryCatalogStore.saveMode(ctx, mode)
                        },
                        label = { Text(mode.label, maxLines = 1) }
                    )
                }
            }
        }

        // Temas globais do aplicativo
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Tema global do app", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(AppThemeId.entries) { _, theme ->
                    FilterChip(
                        selected = selectedTheme == theme,
                        onClick = { onThemeChange(theme) },
                        label = { Text(theme.label, maxLines = 1) }
                    )
                }
                }
            }
        }


    }
}

@Composable
private fun WorkstationOledView(
    items: List<LibrarySoundItem>,
    activeId: String,
    onActivate: (LibrarySoundItem) -> Unit
,
    onSoundDoubleTap: (LibrarySoundItem) -> Unit = {}) {
    val expandedSf2Ids = remember { mutableStateListOf<String>() }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
            val isActive = item.id == activeId
            val color = Color(item.accentHex)
            val bg by animateColorAsState(
                if (isActive) color.copy(alpha = 0.22f) else Color(0xFF101520),
                label = "wsBg"
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) color else Color.White.copy(0.12f)),
                modifier = Modifier.fillMaxWidth().combinedClickable(
                    onClick = { onActivate(item) },
                    onDoubleClick = { onSoundDoubleTap(item) }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = String.format("%03d", idx + 1),
                        style = MaterialTheme.typography.titleMedium,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        StylishTimbreLabel(name = item.name, accent = color, badgeSize = 32.dp)
                        Text("${item.format} • ${item.fileName}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        text = if (isActive) "ATIVO" else "TOCAR",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActive) color else MaterialTheme.colorScheme.onSurface.copy(0.7f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        
            val isSf2 = item.filePath.endsWith(".sf2", ignoreCase = true)
            val isExpanded = expandedSf2Ids.contains(item.id)
            if (isSf2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF132238))
                        .clickable {
                            if (isExpanded) expandedSf2Ids.remove(item.id)
                            else expandedSf2Ids.add(item.id)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isExpanded) "Ocultar presets do SF2 ▲" else "Abrir presets do SF2 ▼",
                        color = Color(0xFF7DD3FC),
                        fontSize = 11.sp
                    )
                }
                AnimatedVisibility(visible = isExpanded) {
                    val slotIdx = 0
                    val count = runCatching { AudioEngineAdapter.getPresetCount(slotIdx) }.getOrDefault(0)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0C1524))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (count <= 0) {
                            Text(
                                text = "Carregue o SF2 no slot para listar presets.",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        } else {
                            for (pIdx in 0 until count) {
                                val raw = runCatching { AudioEngineAdapter.getPresetName(slotIdx, pIdx) }
                                    .getOrDefault("")
                                    .trim()
                                val label = if (raw.isNotEmpty()) raw else "Preset ${pIdx + 1}"
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF17253B))
                                        .clickable {
                                            runCatching {
                                                AudioEngineAdapter.syncSlotSoundFont(
                                                    slotIndex = slotIdx,
                                                    localPath = item.filePath,
                                                    presetIndex = pIdx,
                                                    fallback = PianoAudioPlayer()
                                                )
                                            }
                                            onActivate(item.copy(name = "${item.name} • [$pIdx] $label"))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "[${pIdx.toString().padStart(3, '0')}] $label",
                                        color = Color.White,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
}
    }
}

@Composable
private fun SynthMatrixView(
    items: List<LibrarySoundItem>,
    activeId: String,
    onActivate: (LibrarySoundItem) -> Unit
,
    onSoundDoubleTap: (LibrarySoundItem) -> Unit = {}) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
            val isActive = item.id == activeId
            val color = Color(item.accentHex)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isActive) color.copy(alpha = 0.24f) else Color(0xFF0D111A),
                border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) color else color.copy(0.3f)),
                modifier = Modifier.height(92.dp).combinedClickable(
                    onClick = { onActivate(item) },
                    onDoubleClick = { onSoundDoubleTap(item) }
                )
            ) {
                Column(
                    modifier = Modifier.padding(10.dp).fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("P${idx + 1}", color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Text(item.format, color = Color.White.copy(0.75f), style = MaterialTheme.typography.labelSmall)
                    }
                    StylishTimbreLabel(name = item.name, accent = color, badgeSize = 28.dp)
                }
            }
        }
    }
}

@Composable
private fun MixerOledView(
    items: List<LibrarySoundItem>,
    activeId: String,
    onActivate: (LibrarySoundItem) -> Unit
,
    onSoundDoubleTap: (LibrarySoundItem) -> Unit = {}) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
            val isActive = item.id == activeId
            val color = Color(item.accentHex)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0E131D),
                border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) color else Color.White.copy(0.12f)),
                modifier = Modifier.width(104.dp).fillMaxHeight().combinedClickable(
                    onClick = { onActivate(item) },
                    onDoubleClick = { onSoundDoubleTap(item) }
                )
            ) {
                Column(
                    modifier = Modifier.padding(10.dp).fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("CH ${idx + 1}", color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .weight(1f)
                            .padding(vertical = 10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(0.08f))
                            .border(1.dp, color.copy(0.4f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(if (isActive) 0.85f else 0.35f)
                                .background(color.copy(alpha = if (isActive) 0.9f else 0.4f))
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { TimbreIconBadge(name = item.name, accent = color, size = 30.dp); Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
    }
}

private suspend fun importSoundItem(
    context: Context,
    uri: Uri,
    index: Int
): LibrarySoundItem? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = SoundLibraryStore.libraryDir(context)
        val originalName = queryDisplayName(context, uri)
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "sound_${System.currentTimeMillis()}.sf2"
        val safeName = originalName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val dest = File(dir, safeName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { out -> input.copyTo(out) }
        } ?: return@runCatching null
        val palette = listOf(0xFF00E5FF, 0xFFB388FF, 0xFF2EE6A6, 0xFFFFB74D)
        val ext = dest.extension.uppercase().ifBlank { "SF2" }
        LibrarySoundItem(
            id = UUID.randomUUID().toString(),
            name = dest.nameWithoutExtension.replace('_', ' ').take(26),
            fileName = dest.name,
            filePath = dest.absolutePath,
            format = ext,
            accentHex = palette[index % palette.size]
        )
    }.getOrNull()
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}

private fun syncActiveSoundToPianoSlot(context: Context, item: LibrarySoundItem) {
    val currentSlots = PianoSlotStore.loadSlots(context).toMutableList()
    val activeSlotId = PianoSlotStore.loadActiveId(context) ?: currentSlots.firstOrNull()?.id
    val updated = if (currentSlots.isEmpty()) {
        val slot = PianoTimbreSlot(
            id = "slot-1",
            label = item.name.take(18),
            sourceUri = item.filePath,
            localPath = item.filePath,
            accentHex = item.accentHex
        )
        PianoSlotStore.saveActiveId(context, slot.id)
        listOf(slot)
    } else {
        currentSlots.map { slot ->
            if (slot.id == activeSlotId) {
                slot.copy(
                    label = item.name.take(18),
                    sourceUri = item.filePath,
                    localPath = item.filePath,
                    accentHex = item.accentHex
                )
            } else slot
        }
    }
    PianoSlotStore.saveSlots(context, updated)
}


private fun handleSf2DoubleTapToClose(
    itemId: String,
    isAlreadyActive: Boolean,
    lastId: String?,
    lastMs: Long,
    onRecord: (String, Long) -> Unit,
    onClose: () -> Unit
) {
    val now = SystemClock.elapsedRealtime()
    if (isAlreadyActive && lastId == itemId && (now - lastMs) in 1..480) {
        onRecord("", 0L)
        onClose()
    } else {
        onRecord(itemId, now)
    }
}
