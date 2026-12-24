@file:OptIn(ExperimentalFoundationApi::class)
package com.keyshbt.app.soundlibrary
import androidx.compose.foundation.ExperimentalFoundationApi

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.sp
import com.keyshbt.app.piano.AudioEngineAdapter
import com.keyshbt.app.piano.PianoAudioPlayer
import com.keyshbt.app.settings.audio_midi.MidiHardwareBridge
@Composable
fun SoundLibraryModule(
    onDoubleTapClose: () -> Unit = {},
    selectedTheme: AppThemeId,
    onThemeChange: (AppThemeId) -> Unit,
    onSoundActivated: (LibrarySoundItem, Int) -> Unit = { _, _ -> },
    onSoundDoubleTap: (LibrarySoundItem) -> Unit = {},
    initialTargetSlot: Int = 0,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    BackHandler(enabled = true) { onDoubleTapClose() }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scope = rememberCoroutineScope()

    var displayMode by remember { mutableStateOf(SoundLibraryCatalogStore.loadMode(ctx)) }
    var libraryTheme by remember { mutableStateOf(LibraryThemeCatalog.load(ctx)) }
    var showLibraryThemes by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf(SoundLibraryCatalogStore.loadItems(ctx)) }
    var activeId by remember {
        mutableStateOf(SoundLibraryCatalogStore.loadActiveId(ctx) ?: items.firstOrNull()?.id.orEmpty())
    }
    var isImporting by remember { mutableStateOf(false) }
    var showStore by remember { mutableStateOf(false) }
    var targetSlot by remember(initialTargetSlot) { mutableStateOf(initialTargetSlot.coerceIn(0, 7)) }
    LaunchedEffect(targetSlot) { MidiHardwareBridge.setActiveSlot(ctx, targetSlot) }
    var searchQuery by remember { mutableStateOf("") }
    var favoriteIds by remember { mutableStateOf(SoundLibraryCatalogStore.loadFavoriteIds(ctx)) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("TODOS") }
    var showLicenses by remember { mutableStateOf(false) }
    val thirdPartyNotices = remember {
        runCatching {
            ctx.assets.open("licenses/THIRD_PARTY_NOTICES.txt").bufferedReader().use { it.readText() }
        }.getOrDefault("FluidSynth 2.6.4: LGPL-2.1. Os textos completos das licenças estão em assets/licenses/.")
    }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var loadingSoundId by remember { mutableStateOf<String?>(null) }
    var pendingConfirmId by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf("Pronto • toque para pré-visualizar; use APLICAR para enviar ao FADER") }

    fun activateItem(item: LibrarySoundItem, confirmSelection: Boolean = false) {
        val destinationSlot = targetSlot
        if (loadingSoundId != null) {
            // A double tap can arrive while the first-tap preview is still loading.
            // Queue the confirmation instead of dropping the second tap.
            if (confirmSelection) pendingConfirmId = item.id
            return
        }
        activeId = item.id
        loadingSoundId = item.id
        if (confirmSelection) pendingConfirmId = item.id
        statusText = if (confirmSelection) {
            "Confirmando ${item.name} na PART ${destinationSlot + 1}..."
        } else {
            "Prévia: carregando ${item.name} na PART ${destinationSlot + 1}..."
        }
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    AudioEngineAdapter.syncSlotSoundFont(
                        slotIndex = destinationSlot,
                        localPath = item.filePath,
                        presetIndex = 0,
                        fallback = PianoAudioPlayer()
                    )
                }.getOrDefault(false)
            }
            val shouldConfirm = loaded && (confirmSelection || pendingConfirmId == item.id)
            if (loaded && shouldConfirm) {
                val presetName = AudioEngineAdapter.getPresetName(destinationSlot, 0).ifBlank { item.name }
                SoundLibraryCatalogStore.saveActiveId(ctx, item.id)
                SoundLibraryCatalogStore.saveSlotSoundId(ctx, destinationSlot, item.id)
                SoundLibraryCatalogStore.saveSlotPreset(ctx, destinationSlot, 0, presetName)
                syncActiveSoundToPianoSlot(ctx, item, destinationSlot)
                onSoundActivated(item, destinationSlot)
                statusText = "${item.name} confirmado no FADER ${destinationSlot + 1}"
            } else if (loaded) {
                statusText = "Prévia ativa: ${item.name} • toque duas vezes para confirmar no FADER ${destinationSlot + 1}"
            } else {
                val detail = AudioEngineAdapter.lastLoadError ?: "Motivo não identificado pelo motor de áudio."
                statusText = "Falha ao carregar ${item.name}: $detail"
            }
            val queuedItem = pendingConfirmId
                ?.takeIf { it != item.id }
                ?.let { queuedId -> items.firstOrNull { it.id == queuedId } }
            if (pendingConfirmId == item.id) pendingConfirmId = null
            loadingSoundId = null
            if (shouldConfirm) onSoundDoubleTap(item)
            if (queuedItem != null) {
                pendingConfirmId = null
                activateItem(queuedItem, confirmSelection = true)
            }
        }
    }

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
                activateItem(imported)
            } else {
                statusText = "Falha ao importar o arquivo selecionado."
            }
            isImporting = false
        }
    }

    val activeItem = items.firstOrNull { it.id == activeId } ?: items.firstOrNull()
    val accent = libraryTheme.accent
    val categories = remember(items) { listOf("TODOS") + items.map { TimbreVisuals.resolve(it.name).tag }.distinct().sorted() }
    LaunchedEffect(categories) {
        if (selectedCategory !in categories) selectedCategory = "TODOS"
    }
    fun toggleFavorite(item: LibrarySoundItem) {
        favoriteIds = if (item.id in favoriteIds) favoriteIds - item.id else favoriteIds + item.id
        SoundLibraryCatalogStore.saveFavoriteIds(ctx, favoriteIds)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(libraryTheme.background)
            .padding(if (isLandscape) 4.dp else 7.dp),
        verticalArrangement = Arrangement.spacedBy(if (isLandscape) 3.dp else 5.dp)
    ) {
        // Visor OLED superior estilo teclado/workstation
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = libraryTheme.background,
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
                    .padding(if (isLandscape) 4.dp else 7.dp),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 2.dp else 3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BIBLIOTECA DE TIMBRES",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onDoubleTapClose,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
                    ) { Text("← VOLTAR", maxLines = 1) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showStore = !showStore },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
                    ) { Text(if (showStore) "FECHAR LOJA" else "ABRIR LOJA", maxLines = 1) }
                    Button(
                        onClick = { importLauncher.launch(arrayOf("application/octet-stream", "audio/x-soundfont", "*/*")) },
                        enabled = !isImporting && downloadingId == null,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(if (isImporting) "IMPORTANDO..." else "+ IMPORTAR SF2", maxLines = 1)
                    }
                }
                if (!isLandscape) {
                    Text("DESTINO: PART ${targetSlot + 1}  •  TOQUE DUAS VEZES PARA CARREGAR", style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                    Text(
                        text = (activeItem?.let { "${TimbreVisuals.resolve(it.name).icon}  ${it.name}" }) ?: "Nenhum timbre carregado",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (statusText.startsWith("Falha")) Color(0xFFFF8A80) else Color(0xFFB8C7D9),
                        maxLines = 4,
                        overflow = TextOverflow.Clip
                    )
                    activeItem?.let { selected ->
                        OutlinedButton(
                            onClick = { activateItem(selected, confirmSelection = true) },
                            enabled = loadingSoundId == null,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) { Text("APLICAR NO FADER ${targetSlot + 1}", maxLines = 1) }
                    }
                    TextButton(onClick = { showLicenses = true }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                        Text("LICENÇAS E CRÉDITOS")
                    }
                }
                if (showLicenses) {
                    AlertDialog(
                        onDismissRequest = { showLicenses = false },
                        title = { Text("Licenças e créditos") },
                        text = { Text(thirdPartyNotices, modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) },
                        confirmButton = {
                            TextButton(onClick = { showLicenses = false }) { Text("FECHAR") }
                        }
                    )
                }
            }
        }

        if (!isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("TEMA DA BIBLIOTECA", color = accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(libraryTheme.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(libraryTheme.description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = { showLibraryThemes = true }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text("TEMAS") }
            }
        }

        if (showLibraryThemes) {
            AlertDialog(
                onDismissRequest = { showLibraryThemes = false },
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("CENTRAL DE TEMAS")
                        Text("100 visuais • 10 inspirações • 10 variações por família",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                text = {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LibraryThemeCatalog.themes.groupBy { it.family }.forEach { (family, themes) ->
                            item(key = family) {
                                Text(family.uppercase(), color = libraryTheme.accent,
                                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                            }
                            itemsIndexed(themes, key = { _, theme -> theme.id }) { _, theme ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        libraryTheme = theme
                                        LibraryThemeCatalog.save(ctx, theme)
                                        showLibraryThemes = false
                                    },
                                    color = theme.panel,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        if (libraryTheme.id == theme.id) 2.dp else 1.dp,
                                        if (libraryTheme.id == theme.id) theme.accent else Color.White.copy(alpha = 0.10f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                                                .background(Brush.linearGradient(listOf(theme.accent, theme.background)))
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(theme.name, color = Color.White, fontWeight = FontWeight.Bold)
                                            Text(theme.description, color = Color(0xFFB5C2D0),
                                                style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (libraryTheme.id == theme.id) Text("ATIVO", color = theme.accent,
                                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showLibraryThemes = false }) { Text("FECHAR") }
                }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("PART DESTINO", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = if (isLandscape) Modifier.height(34.dp) else Modifier
            ) {
                itemsIndexed((0..7).toList()) { index, slot ->
                    FilterChip(
                        modifier = if (isLandscape) Modifier.height(32.dp) else Modifier,
                        selected = targetSlot == slot,
                        onClick = { targetSlot = slot },
                        label = { Text("P${slot + 1}") }
                    )
                }
            }
        }

        OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, modifier = Modifier.fillMaxWidth().height(if (isLandscape) 44.dp else 54.dp), singleLine = true, textStyle = MaterialTheme.typography.bodyMedium, label = { Text("Buscar timbre") }, placeholder = { Text("Piano, organ, strings...") })

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = if (isLandscape) Modifier.height(34.dp) else Modifier
        ) {
            item {
                FilterChip(
                    modifier = if (isLandscape) Modifier.height(32.dp) else Modifier,
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("★ FAVORITOS") }
                )
            }
            itemsIndexed(categories) { _, category ->
                FilterChip(
                    modifier = if (isLandscape) Modifier.height(32.dp) else Modifier,
                    selected = !favoritesOnly && selectedCategory == category,
                    onClick = { selectedCategory = category; favoritesOnly = false },
                    label = { Text(category) }
                )
            }
        }

        AnimatedVisibility(visible = showStore) {
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(max = if (isLandscape) 76.dp else 130.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(SoundStoreCatalog.items, key = { _, it -> it.id }) { _, entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.name, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text("${entry.description} • ${entry.sizeLabel} • ${entry.license}", style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                            Button(
                                enabled = downloadingId == null && !isImporting,
                                onClick = {
                                    downloadingId = entry.id
                                    statusText = "Baixando ${entry.name}..."
                                    scope.launch {
                                        val downloaded = downloadSoundFont(ctx, entry, items.size)
                                        if (downloaded != null) {
                                            val updated = listOf(downloaded) + items.filterNot { it.filePath == downloaded.filePath }
                                            items = updated
                                            SoundLibraryCatalogStore.saveItems(ctx, updated)
                                            activateItem(downloaded)
                                        } else {
                                            statusText = "Falha no download de ${entry.name}. Tente novamente."
                                        }
                                        downloadingId = null
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(if (downloadingId == entry.id) "BAIXANDO" else "BAIXAR")
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }

        // Seletor de versão do visor (3 estilos inspirados em teclados/synths/mesas)
        // Área principal de sons salvos (muda conforme a versão escolhida)
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    val visibleItems = items.filter { item ->
                        val matchesSearch = item.name.contains(searchQuery, ignoreCase = true) || item.fileName.contains(searchQuery, ignoreCase = true)
                        val matchesCategory = selectedCategory == "TODOS" || TimbreVisuals.resolve(item.name).tag == selectedCategory
                        val matchesFavorite = !favoritesOnly || item.id in favoriteIds
                        matchesSearch && matchesCategory && matchesFavorite
                    }
                    if (visibleItems.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                                Text(if (items.isEmpty()) "Baixe um timbre na Store ou importe um arquivo SF2 para começar." else "Nenhum timbre encontrado com esses filtros.")
                            }
                        }
                    } else {
                        when (displayMode) {
                            LibraryDisplayMode.WORKSTATION_OLED -> WorkstationOledView(visibleItems, activeId, favoriteIds, libraryTheme.panel, { activateItem(it, confirmSelection = false) }, { activateItem(it, confirmSelection = true) }, ::toggleFavorite)
                            LibraryDisplayMode.SYNTH_MATRIX -> SynthMatrixView(visibleItems, activeId, favoriteIds, libraryTheme.panel, { activateItem(it, confirmSelection = false) }, { activateItem(it, confirmSelection = true) }, ::toggleFavorite)
                            LibraryDisplayMode.MIXER_STRIP -> MixerOledView(visibleItems, activeId, favoriteIds, libraryTheme.panel, { activateItem(it, confirmSelection = false) }, { activateItem(it, confirmSelection = true) }, ::toggleFavorite)
                        }
                    }
                }




    }
}

@Composable
private fun WorkstationOledView(
    items: List<LibrarySoundItem>,
    activeId: String,
    favoriteIds: Set<String>,
    panelColor: Color,
    onActivate: (LibrarySoundItem) -> Unit,
    onSoundDoubleTap: (LibrarySoundItem) -> Unit,
    onToggleFavorite: (LibrarySoundItem) -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (isLandscape) 112.dp else 108.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = PaddingValues(bottom = 4.dp)
    ) {
        itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
            val isActive = item.id == activeId
            val accent = Color(item.accentHex)
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (isActive) accent.copy(alpha = 0.20f) else panelColor,
                border = BorderStroke(
                    if (isActive) 1.5.dp else 1.dp,
                    if (isActive) accent else Color.White.copy(alpha = 0.10f)
                ),
                modifier = Modifier
                    .height(if (isLandscape) 56.dp else 62.dp)
                    .combinedClickable(
                        onClick = { onActivate(item) },
                        onDoubleClick = { onSoundDoubleTap(item) }
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = String.format("%03d", index + 1) + "  •  " + item.format,
                            color = accent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        StylishTimbreLabel(name = item.name, accent = accent, badgeSize = 19.dp)
                        Text(
                            text = item.fileName,
                            color = Color.White.copy(alpha = 0.55f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = { onToggleFavorite(item) },
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                        modifier = Modifier.width(28.dp)
                    ) {
                        Text(
                            if (item.id in favoriteIds) "★" else "☆",
                            color = accent,
                            style = MaterialTheme.typography.titleMedium
                        )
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
    favoriteIds: Set<String>,
    panelColor: Color,
    onActivate: (LibrarySoundItem) -> Unit,
    onSoundDoubleTap: (LibrarySoundItem) -> Unit,
    onToggleFavorite: (LibrarySoundItem) -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (isLandscape) 112.dp else 108.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
            val isActive = item.id == activeId
            val color = Color(item.accentHex)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isActive) color.copy(alpha = 0.24f) else panelColor,
                border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) color else color.copy(0.3f)),
                modifier = Modifier.height(if (isLandscape) 58.dp else 66.dp).combinedClickable(
                    onClick = { onActivate(item) },
                    onDoubleClick = { onSoundDoubleTap(item) }
                )
            ) {
                Column(
                    modifier = Modifier.padding(6.dp).fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("P${idx + 1}", color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.format, color = Color.White.copy(0.75f), style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { onToggleFavorite(item) }, contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp)) {
                                Text(if (item.id in favoriteIds) "★" else "☆", color = color)
                            }
                        }
                    }
                    StylishTimbreLabel(name = item.name, accent = color, badgeSize = 21.dp)
                }
            }
        }
    }
}

@Composable
private fun MixerOledView(
    items: List<LibrarySoundItem>,
    activeId: String,
    favoriteIds: Set<String>,
    panelColor: Color,
    onActivate: (LibrarySoundItem) -> Unit,
    onSoundDoubleTap: (LibrarySoundItem) -> Unit,
    onToggleFavorite: (LibrarySoundItem) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
            val isActive = item.id == activeId
            val color = Color(item.accentHex)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = panelColor,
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TimbreIconBadge(name = item.name, accent = color, size = 30.dp)
                        Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                        TextButton(onClick = { onToggleFavorite(item) }, contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp)) {
                            Text(if (item.id in favoriteIds) "★ FAVORITO" else "☆ FAVORITAR", color = color)
                        }
                    }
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
    val dir = SoundLibraryStore.libraryDir(context)
    val originalName = queryDisplayName(context, uri)
        ?: uri.lastPathSegment?.substringAfterLast('/')
        ?: "sound_${System.currentTimeMillis()}.sf2"
    val safeName = originalName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    val requested = File(dir, safeName)
    val extension = requested.extension
    val stem = requested.nameWithoutExtension.ifBlank { "soundfont" }
    var destination = requested
    var suffix = 2
    while (destination.exists()) {
        destination = File(dir, "${stem}_${suffix}.${extension}")
        suffix++
    }
    val temporary = File(dir, ".${destination.name}.${UUID.randomUUID()}.part")
    val imported = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            temporary.outputStream().use { output -> input.copyTo(output) }
        } ?: return@runCatching null

        require(destination.extension.equals("sf2", ignoreCase = true))
        require(temporary.length() in 1024L..250_000_000L)
        val header = ByteArray(12)
        temporary.inputStream().use { input -> require(input.read(header) == 12) }
        require(String(header, 0, 4, Charsets.US_ASCII) == "RIFF")
        require(String(header, 8, 4, Charsets.US_ASCII) == "sfbk")
        require(temporary.renameTo(destination)) { "Não foi possível finalizar a cópia do SF2." }

        val palette = listOf(0xFF00E5FF, 0xFFB388FF, 0xFF2EE6A6, 0xFFFFB74D)
        LibrarySoundItem(
            id = UUID.randomUUID().toString(),
            name = destination.nameWithoutExtension.replace('_', ' ').take(26),
            fileName = destination.name,
            filePath = destination.absolutePath,
            format = "SF2",
            accentHex = palette[index % palette.size]
        )
    }.getOrNull()

    if (imported == null) temporary.delete()
    imported
}

private suspend fun downloadSoundFont(
    context: Context,
    entry: DownloadableSoundFont,
    index: Int
): LibrarySoundItem? = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    val dir = SoundLibraryStore.libraryDir(context)
    val requested = File(dir, entry.fileName)
    val stem = requested.nameWithoutExtension
    val extension = requested.extension
    var destination = requested
    var suffix = 2
    while (destination.exists()) {
        destination = File(dir, "${stem}_${suffix}.${extension}")
        suffix++
    }
    val partial = File(dir, destination.name + ".part")
    try {
        val url = URL(entry.downloadUrl)
        require(url.host == "simplesoundbank.com" && url.protocol == "https")
        connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "KEYS-HBT-Android/1.0")
        }
        connection.connect()
        require(connection.responseCode in 200..299)
        require(connection.url.protocol.equals("https", ignoreCase = true))
        require(connection.url.host.equals("simplesoundbank.com", ignoreCase = true))
        val declaredLength = connection.contentLengthLong
        require(declaredLength == -1L || declaredLength in 1024L..250_000_000L)
        connection.inputStream.use { input ->
            partial.outputStream().buffered().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    require(total <= 250_000_000L)
                    output.write(buffer, 0, read)
                }
                require(total >= 1024L)
                if (declaredLength > 0) require(total == declaredLength)
            }
        }
        val header = ByteArray(12)
        partial.inputStream().use { input -> require(input.read(header) == 12) }
        require(String(header, 0, 4, Charsets.US_ASCII) == "RIFF")
        require(String(header, 8, 4, Charsets.US_ASCII) == "sfbk")
        require(partial.renameTo(destination))
        val palette = listOf(0xFF00E5FF, 0xFFB388FF, 0xFF2EE6A6, 0xFFFFB74D)
        LibrarySoundItem(
            id = "store-${entry.id}",
            name = entry.name,
            fileName = destination.name,
            filePath = destination.absolutePath,
            format = "SF2",
            accentHex = palette[index % palette.size]
        )
    } catch (_: Exception) {
        partial.delete()
        null
    } finally {
        connection?.disconnect()
        if (partial.exists()) partial.delete()
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}

private fun syncActiveSoundToPianoSlot(context: Context, item: LibrarySoundItem, targetSlot: Int) {
    val slots = PianoSlotStore.loadSlots(context).toMutableList()
    val index = targetSlot.coerceIn(0, 7)
    val current = slots[index]
    slots[index] = current.copy(
        label = item.name.take(18),
        sourceUri = item.filePath,
        localPath = item.filePath,
        accentHex = item.accentHex
    )
    PianoSlotStore.saveSlots(context, slots)
    PianoSlotStore.saveActiveId(context, slots[index].id)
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
