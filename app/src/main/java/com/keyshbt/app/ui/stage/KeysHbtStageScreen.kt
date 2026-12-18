package com.keyshbt.app.ui.stage

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.keyshbt.app.TmTimbresKnobsHost
import com.keyshbt.app.data.PersistedLayerSnapshot
import com.keyshbt.app.data.SoundFontLibraryItem
import com.keyshbt.app.data.SoundFontRepository
import com.keyshbt.app.data.TmTimbresStagePersistence
import com.keyshbt.app.ui.stage.components.StageModuleCard
import com.keyshbt.app.ui.stage.dialogs.LivrariaTimbresDialog
import com.keyshbt.app.ui.stage.dialogs.StageSystemSettingsDialog
import com.keyshbt.app.ui.stage.model.TimbreLayer
import com.keyshbt.app.ui.stage.theme.StageThemeBackdrop
import com.keyshbt.app.ui.stage.theme.StageThemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val WHITE_KEY_SEMITONES = intArrayOf(0, 2, 4, 5, 7, 9, 11)

private fun whiteKeyIndexToMidi(index: Int, baseOctave: Int = 2, transpose: Int = 0): Int {
    val octaveOffset = index / 7
    val degree = index % 7
    return ((baseOctave + 1 + octaveOffset) * 12 + WHITE_KEY_SEMITONES[degree] + transpose)
        .coerceIn(0, 127)
}

@Composable
fun KeysHbtStageScreen(
    modifier: Modifier = Modifier,
    sustainActive: Boolean = false,
    pianoOnlyStart: Boolean = false,
    onToggleSustain: () -> Unit = {},
    onPanic: () -> Unit = {},
    onOpenSoundfontPicker: (Int) -> Unit = {},
    onNavigate: (String) -> Unit = {},
    onNoteOn: (midiNote: Int, velocity: Int) -> Unit = { _, _ -> },
    onNoteOff: (midiNote: Int) -> Unit = {}
) {
    val context = LocalContext.current
    var isPianoOnly by remember { mutableStateOf(pianoOnlyStart) }
    var isKeyboardExpanded by remember { mutableStateOf(false) }
    var showKnobsStrip by remember { mutableStateOf(false) }
    var activeBottomTab by remember { mutableStateOf("MIXER") }
    var panicPulse by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val isCompactPortrait = configuration.screenWidthDp < 500
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var layers by remember {
        mutableStateOf(
            listOf(
                TimbreLayer(1, "SLOT 1", effectType = "REVERB", volume = 0.85f),
                TimbreLayer(2, "SLOT 2", effectType = "DELAY", volume = 0.75f),
                TimbreLayer(3, "SLOT 3", effectType = "CHORUS", volume = 0.70f)
            )
        )
    }
    var libraryItems by remember {
        mutableStateOf(SoundFontRepository.loadLibraryItems(context))
    }
    var showLivrariaDialogForId by remember { mutableStateOf<Int?>(null) }
    var showEfeitoDialogForId by remember { mutableStateOf<Int?>(null) }
    var nextId by remember { mutableStateOf(4) }
    var currentThemeKey by remember { mutableStateOf("montage_motion") }
    var showSystemSettingsDialog by remember { mutableStateOf(false) }
    var activePulseLayerId by remember { mutableStateOf<Int?>(null) }
    val activePalette = StageThemes.resolve(currentThemeKey)

    var hasLoadedSavedLayers by remember { mutableStateOf(false) }
    var skipNextSave by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val savedList: List<PersistedLayerSnapshot> = withContext(Dispatchers.IO) {
            TmTimbresStagePersistence.loadLayersState(context)
        }
        if (savedList.isNotEmpty()) {
            layers = savedList.mapIndexed { idx, snap ->
                TimbreLayer(
                    id = if (snap.layerId > 0) snap.layerId else (idx + 1),
                    name = snap.slotName.ifBlank { "SLOT ${idx + 1}" },
                    effectType = layers.getOrNull(idx)?.effectType ?: "REVERB",
                    volume = snap.volume,
                    isMuted = snap.muted,
                    isSolo = snap.solo,
                    octave = snap.octave
                )
            }
            nextId = (layers.maxOfOrNull { it.id } ?: layers.size) + 1
            skipNextSave = true
        }
        hasLoadedSavedLayers = true
    }

    LaunchedEffect(layers, hasLoadedSavedLayers) {
        if (!hasLoadedSavedLayers) return@LaunchedEffect
        if (skipNextSave) {
            skipNextSave = false
            return@LaunchedEffect
        }
        val snapshot = layers.map { layer ->
            PersistedLayerSnapshot(
                layerId = layer.id,
                slotName = layer.name,
                volume = layer.volume,
                octave = layer.octave,
                muted = layer.isMuted,
                solo = layer.isSolo,
                soundFontId = null,
                soundFontName = layer.name
            )
        }
        withContext(Dispatchers.IO) {
            TmTimbresStagePersistence.saveLayersState(context, snapshot)
        }
    }

    LaunchedEffect(showLivrariaDialogForId, showSystemSettingsDialog) {
        libraryItems = SoundFontRepository.loadLibraryItems(context)
    }

    val bibliotecaSons = remember(libraryItems) { libraryItems.map { it.displayName } }
    val anySolo = remember(layers) { layers.any { it.isActive && it.isSolo } }
    val activeLayersCount = remember(layers, anySolo) {
        layers.count { layer -> layer.isActive && (if (anySolo) layer.isSolo else !layer.isMuted) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (isPianoOnly) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (sustainActive) Color(0xFF00E5FF) else Color(0xFF1B2232))
                                .clickable { onToggleSustain() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "SUS",
                                color = if (sustainActive) Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF3A1F26))
                                .clickable { onPanic() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("PANIC", color = Color(0xFFFF6B81), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF151C2A))
                                .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .clickable { isPianoOnly = false }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("PALCO", color = Color(0xFF00E5FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                StageKeyboardSection(
                    activeLayersCount = activeLayersCount,
                    activePaletteAccent = activePalette.accent,
                    activePaletteGlow = activePalette.glow,
                    sustainActive = sustainActive,
                    isKeyboardExpanded = true,
                    onToggleSustain = onToggleSustain,
                    onToggleExpand = { isPianoOnly = false },
                    onPanic = onPanic,
                    onNoteOn = { note: Int, vel: Int ->
                        activePulseLayerId = layers.firstOrNull { layer ->
                            layer.isActive && (if (anySolo) layer.isSolo else !layer.isMuted)
                        }?.id
                        onNoteOn(note, vel)
                    },
                    onNoteOff = { note: Int ->
                        activePulseLayerId = null
                        onNoteOff(note)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            return@Box
        }

        StageThemeBackdrop(palette = activePalette)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0B1220).copy(alpha = 0.88f))
                    .border(
                        1.dp,
                        Brush.horizontalGradient(
                            listOf(
                                activePalette.accent.copy(alpha = 0.55f),
                                Color(0xFF1E293B),
                                activePalette.glow.copy(alpha = 0.45f)
                            )
                        ),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(activePalette.accent))
                    Text(
                        text = if (isLandscape) "SLOTS • PAISAGEM" else activePalette.label.uppercase(),
                        color = activePalette.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF151C2A))
                        .border(1.dp, activePalette.accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .clickable { isPianoOnly = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("SÓ PIANO", color = activePalette.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(activePalette.accent)
                        .clickable {
                            val id = nextId
                            nextId += 1
                            val defaultName = libraryItems
                                .getOrNull((id - 1) % (libraryItems.size.coerceAtLeast(1)))
                                ?.displayName ?: "SLOT $id"
                            layers = layers + TimbreLayer(id = id, name = defaultName, effectType = "REVERB", volume = 0.8f)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("+ SLOT", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (showKnobsStrip) activePalette.surfaceAlt else Color(0xFF101726))
                        .border(1.dp, activePalette.accent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .clickable { showKnobsStrip = !showKnobsStrip }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "KNOBS",
                        color = if (showKnobsStrip) activePalette.accent else Color.Gray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(activePalette.surfaceAlt)
                        .border(1.dp, activePalette.accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .clickable { showSystemSettingsDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("CONFIG", color = activePalette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            if (!isKeyboardExpanded) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isLandscape) 4 else 2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(layers, key = { layer -> layer.id }) { layer ->
                        StageModuleCard(
                            layer = layer,
                            onToggleActive = {
                                layers = layers.map { item ->
                                    if (item.id == layer.id) item.copy(isActive = !item.isActive) else item
                                }
                            },
                            onDelete = { layers = layers.filter { item -> item.id != layer.id } },
                            onOpenLivraria = {
                                libraryItems = SoundFontRepository.loadLibraryItems(context)
                                showLivrariaDialogForId = layer.id
                            },
                            onOpenEfeito = { showEfeitoDialogForId = layer.id },
                            onUpdateVolume = { vol: Float ->
                                layers = layers.map { item ->
                                    if (item.id == layer.id) item.copy(volume = vol) else item
                                }
                            },
                            onToggleMute = {
                                layers = layers.map { item ->
                                    if (item.id == layer.id) item.copy(isMuted = !item.isMuted) else item
                                }
                            },
                            onToggleSolo = {
                                layers = layers.map { item ->
                                    if (item.id == layer.id) item.copy(isSolo = !item.isSolo) else item
                                }
                            },
                            onUpdateOctave = { oct: Int ->
                                layers = layers.map { item ->
                                    if (item.id == layer.id) item.copy(octave = oct) else item
                                }
                            },
                            onUpdatePan = { pan: Float ->
                                layers = layers.map { item ->
                                    if (item.id == layer.id) item.copy(pan = pan) else item
                                }
                            }
                        )
                    }

                    if (layers.size < 8) {
                        item(key = "add_slot") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isCompactPortrait) 96.dp else 105.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0F1522).copy(alpha = 0.88f))
                                    .border(
                                        BorderStroke(1.dp, Brush.sweepGradient(listOf(Color(0xFF1E293B), Color(0xFF25334A)))),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        val nextNum = layers.size + 1
                                        layers = layers + TimbreLayer(id = nextId, name = "SLOT $nextNum", effectType = "REVERB")
                                        nextId++
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Add", tint = Color(0xFF00E5FF).copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text("ADICIONAR", color = Color(0xFF00E5FF).copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0F1522).copy(alpha = 0.9f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    layers.filter { layer -> layer.isActive }.forEach { layer ->
                        Text(
                            text = if (layer.isMuted) "${layer.name} (M)" else layer.name,
                            color = if (layer.isMuted) Color.Gray else activePalette.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF162033))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (showKnobsStrip && !isKeyboardExpanded) {
                TmTimbresKnobsHost(
                    layerNames = layers.map { layer -> layer.name },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            StageKeyboardSection(
                activeLayersCount = activeLayersCount,
                activePaletteAccent = activePalette.accent,
                activePaletteGlow = activePalette.glow,
                sustainActive = sustainActive,
                isKeyboardExpanded = isKeyboardExpanded,
                onToggleSustain = onToggleSustain,
                onToggleExpand = { isKeyboardExpanded = !isKeyboardExpanded },
                onPanic = onPanic,
                onNoteOn = onNoteOn,
                onNoteOff = onNoteOff,
                modifier = if (isKeyboardExpanded) Modifier.weight(1f) else Modifier
            )

            Row(modifier = Modifier.fillMaxWidth().height(36.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val tabs = listOf(
                    "MIXER" to Icons.Default.Tune,
                    "LAYERS" to Icons.Default.Layers,
                    "MIDI" to Icons.Default.Piano,
                    "SETLIST" to Icons.Default.List,
                    "DSP" to Icons.Default.GraphicEq
                )
                tabs.forEach { (title, icon) ->
                    val isSelected = activeBottomTab == title
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isSelected) Color(0xFF00E5FF) else Color(0xFF101726))
                            .clickable {
                                activeBottomTab = title
                                onNavigate(title)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = title, tint = if (isSelected) Color.Black else Color.Gray, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(title, color = if (isSelected) Color.Black else Color.Gray, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        showLivrariaDialogForId?.let { id ->
            val targetLayer = layers.find { layer -> layer.id == id }
            LivrariaTimbresDialog(
                layerId = id,
                currentName = targetLayer?.name,
                bibliotecaSons = bibliotecaSons,
                libraryItems = libraryItems,
                onRenameItem = { item: SoundFontLibraryItem, newName: String ->
                    val oldName = item.displayName
                    libraryItems = SoundFontRepository.renameSoundFontItem(context, item.id, newName)
                    val updatedName = libraryItems.find { lib -> lib.id == item.id }?.displayName ?: newName.trim()
                    layers = layers.map { layer -> if (layer.name == oldName) layer.copy(name = updatedName) else layer }
                },
                onSelectTimbre = { som: String ->
                    layers = layers.map { layer -> if (layer.id == id) layer.copy(name = som) else layer }
                },
                onImportTimbre = { showLivrariaDialogForId = null; onOpenSoundfontPicker(id) },
                onDismiss = { showLivrariaDialogForId = null }
            )
        }

        showEfeitoDialogForId?.let { id ->
            val layer = layers.find { item -> item.id == id } ?: return@let
            var fxType by remember(id) { mutableStateOf(layer.effectType) }
            var fxDepth by remember(id) { mutableStateOf(layer.effectDepth) }
            var fxPreset by remember(id) { mutableStateOf(layer.effectPreset.ifBlank { "STAGE" }) }

            Dialog(onDismissRequest = { showEfeitoDialogForId = null }) {
                Card(
                    modifier = Modifier.fillMaxWidth(0.92f).height(312.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0B101D)),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF))
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("AJUSTE DE EFEITO • ${layer.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            IconButton(onClick = {
                                layers = layers.map { item ->
                                    if (item.id == id) item.copy(effectType = fxType, effectDepth = fxDepth, effectPreset = fxPreset) else item
                                }
                                showEfeitoDialogForId = null
                            }) { Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White) }
                        }
                        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            Column(modifier = Modifier.weight(0.45f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("REVERB", "DELAY", "CHORUS", "PHASER", "FLANGER", "EQUALIZADOR").forEach { t ->
                                    val isSel = fxType == t
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth().height(26.dp)
                                            .background(if (isSel) Color(0xFF142B3B) else Color(0xFF151C2A), RoundedCornerShape(6.dp))
                                            .border(1.dp, if (isSel) Color(0xFF00E5FF) else Color(0xFF222C3E), RoundedCornerShape(6.dp))
                                            .clickable { fxType = t }.padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) { Text(t, color = if (isSel) Color(0xFF00E5FF) else Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(0.55f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text("$fxType • $fxPreset", color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(modifier = Modifier.size(90.dp).clip(CircleShape).background(Color(0xFF0A0F1A)).border(2.dp, Color(0xFF1B263B), CircleShape), contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawArc(
                                            brush = Brush.sweepGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF9800), Color(0xFF00E5FF))),
                                            startAngle = 130f, sweepAngle = fxDepth * 280f, useCenter = false,
                                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp).clip(CircleShape)
                                            .background(Brush.radialGradient(listOf(Color(0xFF28354D), Color(0xFF141A26))))
                                            .border(1.dp, Color(0xFF384A6A), CircleShape)
                                            .clickable { fxDepth = if (fxDepth >= 1.0f) 0.1f else fxDepth + 0.1f },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize().graphicsLayer(rotationZ = -140f + (fxDepth * 280f))) {
                                            Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(5.dp).background(Color(0xFF00E5FF), CircleShape))
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("${(fxDepth * 100).toInt()}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("DEPTH", color = Color(0xFF00E5FF), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("STAGE", "HALL", "WARM", "BRIGHT").forEach { preset ->
                                val active = fxPreset == preset
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) Color(0xFF00E5FF) else Color(0xFF151C2A))
                                        .clickable { fxPreset = preset }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(preset, color = if (active) Color.Black else Color.LightGray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                layers = layers.map { item ->
                                    if (item.id == id) item.copy(effectType = fxType, effectDepth = fxDepth, effectPreset = fxPreset) else item
                                }
                                showEfeitoDialogForId = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth().height(30.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("CONFIRMAR EFEITO", color = Color.Black, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        if (showSystemSettingsDialog) {
            StageSystemSettingsDialog(
                currentThemeKey = currentThemeKey,
                bibliotecaSons = bibliotecaSons,
                midiStatusText = "USB OTG / BLE MIDI Pronto",
                audioEngineText = "Audio Evolution / SoundFont SF2",
                onSelectTheme = { newThemeKey: String -> currentThemeKey = newThemeKey },
                onImportSoundFont = {
                    showSystemSettingsDialog = false
                    onOpenSoundfontPicker(layers.firstOrNull()?.id ?: 1)
                },
                onPanicResetAudio = {
                    activePulseLayerId = null
                    panicPulse = !panicPulse
                    onPanic()
                },
                onDismiss = { showSystemSettingsDialog = false }
            )
        }
    }
}

@Composable
fun StageKeyboardSection(
    activeLayersCount: Int,
    activePaletteAccent: Color,
    activePaletteGlow: Color,
    sustainActive: Boolean,
    isKeyboardExpanded: Boolean,
    baseOctave: Int = 2,
    transposeSemitones: Int = 0,
    onToggleSustain: () -> Unit,
    onToggleExpand: () -> Unit,
    onPanic: () -> Unit,
    onNoteOn: (midiNote: Int, velocity: Int) -> Unit = { _, _ -> },
    onNoteOff: (midiNote: Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pressedMidiNotes = remember { mutableStateListOf<Int>() }
    val whiteKeys = 29

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0F1522).copy(alpha = 0.92f), RoundedCornerShape(8.dp))
            .border(
                1.dp,
                if (pressedMidiNotes.isNotEmpty()) activePaletteAccent.copy(alpha = 0.75f) else Color(0xFF1E2838),
                RoundedCornerShape(8.dp)
            )
            .padding(4.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "C2-C6 • $activeLayersCount ATIVOS",
                    color = Color(0xFF00E5FF),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sustainActive) Color(0xFF00E5FF) else Color(0xFF1B2232))
                            .clickable { onToggleSustain() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "SUS",
                            color = if (sustainActive) Color.Black else Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF3A1F26))
                            .clickable {
                                pressedMidiNotes.toList().forEach { note -> onNoteOff(note) }
                                pressedMidiNotes.clear()
                                onPanic()
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text("PANIC", color = Color(0xFFFF6B81), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF00E5FF))
                            .clickable { onToggleExpand() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isKeyboardExpanded) "REDUZIR" else "EXPANDIR",
                            color = Color.Black,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isKeyboardExpanded) Modifier.weight(1f) else Modifier.height(74.dp))
                    .background(Color.Black)
                    .padding(1.dp)
            ) {
                for (i in 0 until whiteKeys) {
                    val midiNote = whiteKeyIndexToMidi(i, baseOctave, transposeSemitones)
                    val isPressed = pressedMidiNotes.contains(midiNote)
                    val label = when (i) {
                        0 -> "C2"; 7 -> "C3"; 14 -> "C4"; 21 -> "C5"; 28 -> "C6"; else -> ""
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                if (isPressed) activePaletteAccent else Color.White,
                                RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp)
                            )
                            .border(
                                width = if (isPressed) 1.5.dp else 0.5.dp,
                                color = if (isPressed) activePaletteGlow else Color.LightGray
                            )
                            .pointerInput(midiNote) {
                                detectTapGestures(
                                    onPress = {
                                        if (!pressedMidiNotes.contains(midiNote)) {
                                            pressedMidiNotes.add(midiNote)
                                        }
                                        onNoteOn(midiNote, 100)
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            pressedMidiNotes.remove(midiNote)
                                            onNoteOff(midiNote)
                                        }
                                    }
                                )
                            }
                            .padding(bottom = 2.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (label.isNotEmpty()) {
                            Text(label, color = Color.Black, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (i < whiteKeys - 1) Spacer(modifier = Modifier.width(1.dp))
                }
            }
        }
    }
}
