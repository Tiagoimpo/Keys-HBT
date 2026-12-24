@file:OptIn(ExperimentalFoundationApi::class)
package com.keyshbt.app.piano
import com.keyshbt.app.knobs_faders.KnobFaderSlotCard
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import com.keyshbt.app.piano.PianoTimbreSlot
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.keyshbt.app.settings.audio_midi.MidiHardwareBridge
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Switch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keyshbt.app.KeysHbtSyncHub
import com.keyshbt.app.soundlibrary.SoundLibraryStore
import com.keyshbt.app.soundlibrary.TimbreIconBadge
import java.io.File
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.Orientation
private val WHITE_SEMITONES = listOf(0, 2, 4, 5, 7, 9, 11)

@Composable
fun PianoModule(
    config: PianoConfig,
    onConfigChange: (PianoConfig) -> Unit,
    sharedActiveSlotId: String = "",
    onSharedActiveSlotChange: (String) -> Unit = {},
    onSharedSlotsChange: (List<PianoTimbreSlot>) -> Unit = {},
    faderKnobState: com.keyshbt.app.fadersknobs.FaderKnobState = com.keyshbt.app.fadersknobs.FaderKnobState(),
    onFaderKnobStateChange: (com.keyshbt.app.fadersknobs.FaderKnobState) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var invertSustain by remember { mutableStateOf(false) }
    var showGeneralSettingsSheet by remember { mutableStateOf(false) }

    var secondKeyboardExpanded by rememberSaveable { mutableStateOf(false) }
    val ctx = LocalContext.current
    var slots by remember { mutableStateOf(PianoSlotStore.loadSlots(ctx)) }
    var keysHbtMutedSlots by remember { mutableStateOf(setOf<Int>()) }
    var showKeysHbtHub by remember { mutableStateOf(false) }
    var showOrganizedLibrary by remember { mutableStateOf(false) }
    var activeSlotId by remember {
        mutableStateOf(PianoSlotStore.loadActiveId(ctx) ?: slots.firstOrNull()?.id.orEmpty())
    }
    var editingSlot by remember { mutableStateOf<PianoTimbreSlot?>(null) }
    var customName by remember { mutableStateOf("") }
    var litNotes by remember { mutableStateOf(setOf<Int>()) }
    val syncSnap by KeysHbtSyncHub.state.collectAsState()
    val activeSlot = slots.firstOrNull { it.id == activeSlotId } ?: slots.firstOrNull()
    val activeSlotIdx = slots.indexOfFirst { it.id == activeSlotId }.coerceAtLeast(0)
    var showLibraryModal by remember { mutableStateOf(false) }
    var showKeyControls by rememberSaveable { mutableStateOf(false) }
    var showCentralOled by rememberSaveable { mutableStateOf(true) }
    var oledMode by rememberSaveable { mutableStateOf(0) }
    var keyWidthDp by rememberSaveable { mutableStateOf(38) }
    var keyHeightDp by rememberSaveable { mutableStateOf(132) }
    var visibleWhiteKeys by rememberSaveable { mutableStateOf(14) }
    var showNoteLabels by rememberSaveable { mutableStateOf(true) }


    val keyboardTheme = syncSnap.keyboardTheme
    val knobTheme = syncSnap.knobTheme
    var showCustomizationSheet by remember { mutableStateOf(false) }
    var panelStyle by remember { mutableStateOf(WorkstationPanelPrefs.load(ctx)) }
    var keysHbtActiveKnobIndex by remember { mutableIntStateOf(0) }
    var keysHbtSecondKeyboardExpanded by remember { mutableStateOf(false) }
    var keysHbtOctaveShift by remember { mutableIntStateOf(0) }
    var keysHbtRgbMode by remember { mutableStateOf(KeyboardRgbMode.RGB_FAIXA) }
    var keysHbtGlowPercent by remember { mutableFloatStateOf(0.75f) }

    val audioPlayer = remember { PianoAudioPlayer() }
    val activeLayerIndices by rememberUpdatedState(
        keysHbtActiveLayerIndices(slots, activeSlotIdx, keysHbtMutedSlots)
    )
    val engine = remember {
        PianoNoteEngine(
            onNoteOn = { note, vel ->
                litNotes = litNotes + note
                activeLayerIndices.forEach { layerIdx ->
                    AudioEngineAdapter.noteOn(layerIdx, note, vel, audioPlayer)
                }
            },
            onNoteOff = { note ->
                litNotes = litNotes - note
                activeLayerIndices.forEach { layerIdx ->
                    AudioEngineAdapter.noteOff(layerIdx, note, audioPlayer)
                }
            }
        )
    }

    DisposableEffect(Unit) {
        AudioEngineAdapter.startEngine()
            AudioEngineAdapter.setLimiterEnabled(true)
            AudioEngineAdapter.setMasterEq(-1.5f, 1.5f)
            audioPlayer.start()
        onDispose {
            engine.allNotesOff()
            audioPlayer.release()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val target = editingSlot ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            val importedFile = importSoundToLibrary(ctx, uri)
            val displayName = importedFile?.nameWithoutExtension?.replace('_', ' ')
                ?: (uri.lastPathSegment?.substringAfterLast('/') ?: target.label)
            val updated = slots.map {
                if (it.id == activeSlot?.id) {
                    it.copy(
                        label = displayName.take(18),
                        sourceUri = uri.toString(),
                        localPath = importedFile?.absolutePath
                    )
                } else it
            }
            slots = updated
            PianoSlotStore.saveSlots(ctx, updated)
            activeSlotId = target.id
            PianoSlotStore.saveActiveId(ctx, target.id)
        }
        editingSlot = null
    }

    val keysHbtContext = androidx.compose.ui.platform.LocalContext.current

    DisposableEffect(Unit) {

        val midiCtx = keysHbtContext

        MidiHardwareBridge.connect(

            context = midiCtx,

            onNoteOn = { channel: Int, note: Int, vel: Float ->
                val pointerId = Long.MIN_VALUE + (channel.coerceIn(0, 15) * 128L) + note.coerceIn(0, 127)
                runCatching { engine.press(pointerId, note, vel) }
            },

            onNoteOff = { channel: Int, note: Int ->
                val pointerId = Long.MIN_VALUE + (channel.coerceIn(0, 15) * 128L) + note.coerceIn(0, 127)
                runCatching { engine.releasePointer(pointerId) }
            },

            onSustain = { down ->
                    runCatching {
                        val effectiveDown = if (invertSustain) !down else down
                        AudioEngineAdapter.setSustain(effectiveDown, audioPlayer)
                        onConfigChange(config.copy(sustainEnabled = effectiveDown))
                    }
                }

        )

        onDispose { MidiHardwareBridge.disconnect() }

    }

    LaunchedEffect(activeSlot?.label, activeSlot?.presetIndex, activeSlot?.localPath, faderKnobState, config.sustainEnabled, syncSnap.faderKnobState) {
        val fk = syncSnap.faderKnobState
        val faderVal = fk.faders.getOrElse(activeSlotIdx) { 0.8f }
        val knobOn = fk.knobEnabled.getOrElse(activeSlotIdx) { true }
        val knobVal = if (knobOn) fk.knobs.getOrElse(activeSlotIdx) { 0.5f } else 0.25f
        val sf2Path = activeSlot?.localPath
        val presetIdx = activeSlot?.presetIndex ?: 0
        AudioEngineAdapter.syncSlotSoundFont(activeSlotIdx, sf2Path, presetIdx, audioPlayer)
        audioPlayer.timbrePreset = activeSlot?.label ?: "Piano"
        AudioEngineAdapter.setSlotVolume(activeSlotIdx, faderVal, audioPlayer, isActiveSlot = true)
        slots.indices.forEach { idx ->
            val layerVol = if (idx in keysHbtMutedSlots) 0f else (fk.faders.getOrElse(idx) { 0.8f })
            AudioEngineAdapter.setSlotVolume(idx, layerVol, audioPlayer, isActiveSlot = idx == activeSlotIdx)
        }
        audioPlayer.brightness = knobVal
        AudioEngineAdapter.setSustain(config.sustainEnabled, audioPlayer)
    }
    val glowColor = Color(activeSlot?.accentHex ?: 0xFF00E5FF)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF080E15))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Faders e knobs sincronizados logo acima do nome do instrumento
        PianoStripControls(
            slots = slots,
            activeSlotId = activeSlotId,
            faderKnobState = faderKnobState,
            knobTheme = knobTheme,
            onKnobThemeChange = { style ->
                KeysHbtSyncHub.setKnobTheme(ctx, style)
            },
            onSelectSlot = { id ->
                activeSlotId = id
                PianoSlotStore.saveActiveId(ctx, id)
                onSharedActiveSlotChange(id)
            },
            onStateChange = onFaderKnobStateChange,
            panelCornerDp = panelStyle.cornerDp
        )

        // Controles de performance Stage: oitava, sustain, seleção e pânico
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedButton(
                onClick = { showCustomizationSheet = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) { Text("CUSTOM", fontSize = 10.sp, maxLines = 1) }

            OutlinedButton(
                onClick = { onConfigChange(config.copy(octaveShift = (config.octaveShift - 1).coerceAtLeast(-3))) },
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) { Text("−", fontSize = 16.sp) }
            Surface(
                color = Color(0xFF111D29),
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(1.dp, Color(0xFF00D9F5).copy(alpha = 0.45f))
            ) {
                Text(
                    "OCT ${if (config.octaveShift >= 0) "+" else ""}${config.octaveShift}",
                    color = Color(0xFF55E8FF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 8.dp)
                )
            }
            OutlinedButton(
                onClick = { onConfigChange(config.copy(octaveShift = (config.octaveShift + 1).coerceAtMost(3))) },
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) { Text("+", fontSize = 16.sp) }

            FilterChip(
                selected = config.sustainEnabled,
                onClick = { onConfigChange(config.copy(sustainEnabled = !config.sustainEnabled)) },
                label = { Text("SUST", fontSize = 10.sp, maxLines = 1) },
                modifier = Modifier.height(32.dp)
            )

            OutlinedButton(
                onClick = { showKeysHbtHub = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) { Text("HBT", fontSize = 10.sp) }

            Spacer(Modifier.weight(1f))
            FilledTonalButton(
                onClick = { engine.allNotesOff() },
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) { Text("PANIC", fontSize = 10.sp, maxLines = 1) }
        }

        // Seleção principal dos timbres fica no strip de canais acima.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    activeSlot?.label ?: "Nenhum timbre selecionado",
                    color = Color(0xFFEAF5FC),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "SF2 PERFORMANCE  •  ${slots.size} SLOTS",
                    color = Color(0xFF7893A8),
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = {
                    val palette = listOf(0xFF00E5FF, 0xFFB388FF, 0xFF2EE6A6, 0xFFFFB74D, 0xFFFF6E7F)
                    val next = PianoTimbreSlot(
                        label = "Slot ${slots.size + 1}",
                        accentHex = palette[slots.size % palette.size]
                    )
                    val updated = slots + next
                    slots = updated
                    PianoSlotStore.saveSlots(ctx, updated)
                    activeSlotId = next.id
                    PianoSlotStore.saveActiveId(ctx, next.id)
                    onSharedSlotsChange(updated)
                    onSharedActiveSlotChange(next.id)
                    editingSlot = next
                    customName = next.label
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier.height(30.dp)
            ) { Text("+ TIMBRE", fontSize = 10.sp, maxLines = 1) }
        }

                var visorHudTheme by remember { mutableStateOf(VisorHudTheme.CYBER_NEON) }
        var hudVolume by remember { mutableStateOf(0.82f) }
        var fxRev by remember { mutableStateOf(true) }
        var fxDly by remember { mutableStateOf(true) }
        var fxCho by remember { mutableStateOf(false) }
        var fxDrv by remember { mutableStateOf(false) }
        var fxEq by remember { mutableStateOf(true) }
        var fxRot by remember { mutableStateOf(false) }
        val activeSlotLabel = slots.firstOrNull { it.id == activeSlotId }?.label ?: "AEVOPianos"
        val activePresetLabel = slots.firstOrNull { it.id == activeSlotId }?.let { s ->
            val count = runCatching { AudioEngineAdapter.getPresetCount(0) }.getOrDefault(0)
            if (count > 0) {
                val pName = runCatching { AudioEngineAdapter.getPresetName(0, 0) }.getOrDefault("").trim()
                if (pName.isNotEmpty()) "[000] $pName" else s.label
            } else s.label
        } ?: activeSlotLabel

        VisorHudThreeColumnBar(
            theme = visorHudTheme,
            onSelectTheme = { visorHudTheme = it },
            slotIndex = slots.indexOfFirst { it.id == activeSlotId }.coerceAtLeast(0),
            slotTitle = activeSlotLabel,
            slots = slots,
            activeSlotId = activeSlotId,
            onSelectSlot = { id -> activeSlotId = id },
            presetTitle = activePresetLabel,
            volume = hudVolume,
            onVolumeChange = { v ->
                hudVolume = v
                runCatching {
                    val m = engine.javaClass.methods.firstOrNull {
                        it.name in listOf("setMasterGain", "setVolume", "setGain", "setMasterVolume") && it.parameterCount == 1
                    }
                    m?.invoke(engine, v)
                }
            },
            fxStates = listOf(
                "REV" to fxRev,
                "DLY" to fxDly,
                "CHO" to fxCho,
                "DRV" to fxDrv,
                "EQ" to fxEq,
                "ROT" to fxRot
            ),
            onToggleFx = { code ->
                when (code) {
                    "REV" -> fxRev = !fxRev
                    "DLY" -> fxDly = !fxDly
                    "CHO" -> fxCho = !fxCho
                    "DRV" -> fxDrv = !fxDrv
                    "EQ" -> fxEq = !fxEq
                    "ROT" -> fxRot = !fxRot
                }
            },
            onOpenLibrary = { showLibraryModal = true }
        )
        Spacer(Modifier.height(6.dp))
// Teclado encaixado no restante da tela com luzes suaves e release imediato
        Box(modifier = Modifier.fillMaxWidth().height(keyHeightDp.dp)) {
            PianoKeyboardSurface(
                baseOctave = (4 + config.octaveShift).coerceIn(1, 7),
                litNotes = litNotes,
                keyboardTheme = keyboardTheme,
                engine = engine,
                modifier = Modifier
                    .fillMaxWidth()
                                        .clip(RoundedCornerShape(panelStyle.cornerDp.dp))
                    .background(Color(keyboardTheme.blackBase))
                    .border(1.5.dp, Color(keyboardTheme.frameBorder).copy(alpha = 0.55f), RoundedCornerShape(panelStyle.cornerDp.dp))
                )
            PianoKeyQuickControls(
                expanded = showKeyControls,
                onToggle = { showKeyControls = !showKeyControls },
                keyWidthDp = keyWidthDp,
                onKeyWidthChange = { keyWidthDp = it },
                keyHeightDp = keyHeightDp,
                onKeyHeightChange = { keyHeightDp = it },
                visibleWhiteKeys = visibleWhiteKeys,
                onVisibleWhiteKeysChange = { visibleWhiteKeys = it },
                showNoteLabels = showNoteLabels,
                onToggleLabels = { showNoteLabels = !showNoteLabels },
                onReset = {
                    keyWidthDp = 38
                    keyHeightDp = 132
                    visibleWhiteKeys = 14
                    showNoteLabels = true
                },
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
            if (showLibraryModal) {
                val currentSlot = slots.firstOrNull { it.id == activeSlotId } ?: slots.firstOrNull()
                if (currentSlot != null) {
                    PianoLibraryModal(
                        slot = currentSlot,
                        canRemoveSlot = slots.size > 1,
                        onDismiss = { showLibraryModal = false },
                        onRenameSlot = { newName ->
                            val updated = slots.map { if (it.id == currentSlot.id) it.copy(label = newName) else it }
                            slots = updated
                            KeysHbtSyncHub.setSlots(ctx, updated)
                        },
                        onRemoveSlot = {
                            val updated = slots.filterNot { it.id == currentSlot.id }
                            slots = updated
                            KeysHbtSyncHub.setSlots(ctx, updated)
                            val nextActive = updated.firstOrNull()?.id.orEmpty()
                            activeSlotId = nextActive
                            KeysHbtSyncHub.setActiveSlot(ctx, nextActive)
                        },
                onAppliedSound = {
                    engine.allNotesOff()
                    slots = PianoSlotStore.loadSlots(ctx)
                    activeSlotId = PianoSlotStore.loadActiveId(ctx) ?: activeSlotId
                }
                    )
                }
            }
        }


    if (showCustomizationSheet) {
        WorkstationCustomizationSheet(
            selectedAppTheme = syncSnap.appTheme,
            selectedKeyboardTheme = keyboardTheme,
            selectedKnobTheme = knobTheme,
            selectedPanelStyle = panelStyle,
            onAppThemeChange = { KeysHbtSyncHub.setAppTheme(ctx, it) },
            onKeyboardThemeChange = { KeysHbtSyncHub.setKeyboardTheme(ctx, it) },
            onKnobThemeChange = { KeysHbtSyncHub.setKnobTheme(ctx, it) },
            onPanelStyleChange = { panelStyle = it; WorkstationPanelPrefs.save(ctx, it) },
            onDismiss = { showCustomizationSheet = false }
        )
    }

    var showMediaAudioSheet by remember { mutableStateOf(false) }

    KeysHbtSettingsHubSheet(
        visible = showKeysHbtHub,
        activeInstrumentName = activeSlot?.label ?: "Slot ativo",
        onDismiss = { showKeysHbtHub = false },
        onOpenLibrary = {
                showKeysHbtHub = false
                showLibraryModal = true
            },
        onOpenKnobTheme = {
                showKeysHbtHub = false
                showCustomizationSheet = true
            },
        onOpenKeyboardTheme = {
            showKeysHbtHub = false
            showCustomizationSheet = true
        },
        onToggleSecondKeyboard = {
            keysHbtSecondKeyboardExpanded = !keysHbtSecondKeyboardExpanded
        },
            onOpenMediaAudio = {
                showKeysHbtHub = false
                showMediaAudioSheet = true
            },
            onOpenSettings = {
                showKeysHbtHub = false
                showGeneralSettingsSheet = true
            }
    )

    
    if (showGeneralSettingsSheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showGeneralSettingsSheet = false }
        ) {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                Text("Configurações & Diagnóstico", style = MaterialTheme.typography.titleMedium)
                androidx.compose.foundation.layout.Row(
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                ) {
                    Text("Inverter polaridade pedal CC 64")
                    androidx.compose.material3.Switch(
                        checked = invertSustain,
                        onCheckedChange = { invertSustain = it }
                    )
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        runCatching { AudioEngineAdapter.setSustain(false, audioPlayer) }
                        runCatching {
                            val m = AudioEngineAdapter::class.java.methods.firstOrNull {
                                it.name.contains("panic", ignoreCase = true) || it.name.contains("stopAll", ignoreCase = true)
                            }
                            if (m != null) {
                                if (m.parameterCount == 0) m.invoke(AudioEngineAdapter)
                                else if (m.parameterCount == 1) m.invoke(AudioEngineAdapter, audioPlayer)
                            }
                        }
                        showGeneralSettingsSheet = false
                    },
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                ) {
                    Text("Panic (cortar vozes)")
                }
            }
        }
    }

    if (showMediaAudioSheet) {
        MediaAudioSettingsSheet(
            midiConnectedCount = 0,
            onPanicAllNotesOff = {
                engine.allNotesOff()
                runCatching { audioPlayer.allNotesOff() }
            },
            onOpenMidiSettings = {
                showMediaAudioSheet = false
                showKeysHbtHub = true
            },
            onOpenLibrary = {
                showMediaAudioSheet = false
                showLibraryModal = true
            },
            onDismiss = { showMediaAudioSheet = false }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkstationCustomizationSheet(
    selectedAppTheme: com.keyshbt.app.soundlibrary.AppThemeId,
    selectedKeyboardTheme: KeyboardThemeStyle,
    selectedKnobTheme: KnobThemeStyle,
    selectedPanelStyle: WorkstationPanelStyle,
    onAppThemeChange: (com.keyshbt.app.soundlibrary.AppThemeId) -> Unit,
    onKeyboardThemeChange: (KeyboardThemeStyle) -> Unit,
    onKnobThemeChange: (KnobThemeStyle) -> Unit,
    onPanelStyleChange: (WorkstationPanelStyle) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column { Text("PERSONALIZAR WORKSTATION", fontWeight = FontWeight.Black); Text("A tela principal fica limpa durante a execução.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                TextButton(onClick = onDismiss) { Text("FECHAR") }
            }
            Text("COR DO TEMA", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(com.keyshbt.app.soundlibrary.AppThemeId.entries) { _, theme -> FilterChip(selected = selectedAppTheme == theme, onClick = { onAppThemeChange(theme) }, label = { Text(theme.label, maxLines = 1) }) }
            }
            HorizontalDivider()
            Text("ESTILO DO TECLADO", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            KeyboardThemeStyle.entries.chunked(2).forEach { rowStyles ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowStyles.forEach { style -> FilterChip(modifier = Modifier.weight(1f), selected = selectedKeyboardTheme == style, onClick = { onKeyboardThemeChange(style) }, label = { Text(style.label, maxLines = 1) }, border = BorderStroke(1.dp, Color(style.glow))) }
                    if (rowStyles.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            HorizontalDivider()
            Text("COR DOS KNOBS E FADERS", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(KnobThemeStyle.entries) { _, style -> FilterChip(selected = selectedKnobTheme == style, onClick = { onKnobThemeChange(style) }, label = { Text(style.label, maxLines = 1) }, border = BorderStroke(1.dp, Color(style.primary))) }
            }
            HorizontalDivider()
            Text("FORMATO DOS PAINÉIS", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkstationPanelStyle.entries.forEach { style -> FilterChip(modifier = Modifier.weight(1f), selected = selectedPanelStyle == style, onClick = { onPanelStyleChange(style) }, label = { Text(style.label, maxLines = 1) }) }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun Modifier.openLibraryOnDoubleTap(onOpen: () -> Unit): Modifier =
    this.pointerInput(Unit) {
        detectTapGestures(onDoubleTap = { onOpen() })
    }


@Composable
private fun CentralOledDisplay(
    visible: Boolean,
    onToggleVisible: (Boolean) -> Unit,
    mode: Int,
    onModeChange: (Int) -> Unit,
    slotLabel: String,
    soundName: String,
    octaveShift: Int,
    sustainEnabled: Boolean,
    activeNotesCount: Int,
    lastNoteLabel: String,
    keyboardTheme: KeyboardThemeStyle,
    modifier: Modifier = Modifier
) {
    val accent = Color(keyboardTheme.glow)
    val modes = listOf("OLED", "Ao Vivo", "MIDI", "Contraste")

    if (!visible) {
        Row(
            modifier = modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0C1017),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.clickable { onToggleVisible(true) }
            ) {
                Text(
                    text = "OLED ▾",
                    color = accent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        return
    }

    val isHighContrast = mode == 3
    val bgBrush = if (isHighContrast) {
        Brush.horizontalGradient(listOf(Color(0xFF050505), Color(0xFF111111)))
    } else {
        Brush.horizontalGradient(
            listOf(Color(0xFF0A0F18), Color(0xFF131B2A), Color(0xFF0A0F18))
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0B0F17),
        tonalElevation = 8.dp,
        border = BorderStroke(1.2.dp, accent.copy(alpha = if (isHighContrast) 0.9f else 0.55f)),
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .background(bgBrush)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (activeNotesCount > 0) accent else accent.copy(alpha = 0.25f))
                    )
                    Text(
                        text = slotLabel,
                        color = accent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "•",
                        color = Color.White.copy(alpha = 0.4f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = soundName,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    modifier = Modifier.clickable { onToggleVisible(false) }
                ) {
                    Text(
                        text = "Ocultar",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            when (mode) {
                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OCT ${if (octaveShift >= 0) "+$octaveShift" else "$octaveShift"}",
                            color = Color.White.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = if (sustainEnabled) "SUSTAIN ON" else "SUSTAIN OFF",
                            color = if (sustainEnabled) accent else Color.White.copy(alpha = 0.55f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "VOZES $activeNotesCount",
                            color = Color.White.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                2 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NOTA: $lastNoteLabel",
                            color = accent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ATIVAS: $activeNotesCount",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                3 -> {
                    Text(
                        text = "$slotLabel  |  $soundName  |  OCT ${if (octaveShift >= 0) "+$octaveShift" else "$octaveShift"}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Oitava ${if (octaveShift >= 0) "+$octaveShift" else "$octaveShift"} • ${if (sustainEnabled) "Sust" else "Dry"}",
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = if (activeNotesCount > 0) "Nota $lastNoteLabel" else "Pronto",
                            color = accent.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                modes.forEachIndexed { idx, label ->
                    val active = idx == mode
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(
                            1.dp,
                            if (active) accent else Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.clickable { onModeChange(idx) }
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable

private fun PianoKeyQuickControls(
    expanded: Boolean,
    onToggle: () -> Unit,
    keyWidthDp: Int,
    onKeyWidthChange: (Int) -> Unit,
    keyHeightDp: Int,
    onKeyHeightChange: (Int) -> Unit,
    visibleWhiteKeys: Int,
    onVisibleWhiteKeysChange: (Int) -> Unit,
    showNoteLabels: Boolean,
    onToggleLabels: () -> Unit,
    onReset: () -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    Column(
        modifier = modifier.padding(8.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
            androidx.compose.material3.FilledTonalButton(
                onClick = { onToggle() },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.padding(6.dp)
            ) { Text("Teclas", maxLines = 1, softWrap = false) }
            }
        }

@Composable
private fun PianoKeyboardSurface(
    baseOctave: Int,
    litNotes: Set<Int>,
    keyboardTheme: KeyboardThemeStyle,
    engine: PianoNoteEngine,
    whiteKeyWidthDp: Int = 38,
    visibleWhiteKeys: Int = 14,
    showNoteLabels: Boolean = true,
    modifier: Modifier = Modifier
) {
    val glowColor = Color(keyboardTheme.glow)
    val rainbowKeys = listOf(Color(0xFFFF647C), Color(0xFFFFB74D), Color(0xFFE8E85A), Color(0xFF4DDBA2), Color(0xFF45B9FF), Color(0xFF8C78FF), Color(0xFFD66BFF))
    val whiteCount = 14
    BoxWithConstraints(modifier = modifier) {
        val whiteWidthPx = maxWidth / whiteCount
        val blackWidthPx = whiteWidthPx * 0.62f
        val blackHeight = maxHeight * 0.60f

        Row(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until whiteCount) {
                val octave = baseOctave + (i / 7)
                val semitone = WHITE_SEMITONES[i % 7]
                val midi = (octave + 1) * 12 + semitone
                val isLit = midi in litNotes
                val keyBg by animateColorAsState(
                    targetValue = if (isLit) glowColor.copy(alpha = 0.45f) else if (keyboardTheme.rainbow) rainbowKeys[i % rainbowKeys.size] else Color(keyboardTheme.whiteTop),
                    animationSpec = tween(durationMillis = 70),
                    label = "whiteKeyGlow"
                )
                Box(
                    modifier = Modifier
                        .width(whiteWidthPx)
                        .fillMaxHeight()
                        .padding(horizontal = 1.dp)
                        .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(keyBg, if (isLit) glowColor.copy(alpha = 0.75f) else Color(keyboardTheme.whiteBottom))
                            )
                        )
                        .border(0.5.dp, Color(0xFF1A1F2B).copy(alpha = 0.35f), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                        .pointerInput(midi) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                engine.press(down.id.value, midi)
                                var upOrCancel = false
                                while (!upOrCancel) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        engine.releasePointer(down.id.value)
                                        upOrCancel = true
                                    }
                                }
                            }
                        }
                )
            }
        }

        // Teclas pretas sobrepostas com release independente
        for (i in 0 until whiteCount - 1) {
            val semitone = WHITE_SEMITONES[i % 7]
            if (semitone in listOf(0, 2, 5, 7, 9)) {
                val octave = baseOctave + (i / 7)
                val midi = (octave + 1) * 12 + semitone + 1
                val isLit = midi in litNotes
                val offsetX = whiteWidthPx * (i + 1) - (blackWidthPx / 2f)
                val blackBg by animateColorAsState(
                    targetValue = if (isLit) glowColor else if (keyboardTheme.rainbow) rainbowKeys[(i + 1) % rainbowKeys.size].copy(alpha = 0.48f) else Color(keyboardTheme.blackBase),
                    animationSpec = tween(durationMillis = 60),
                    label = "blackKeyGlow"
                )
                Box(
                    modifier = Modifier
                        .offset(x = offsetX)
                        .width(blackWidthPx)
                        .height(blackHeight)
                        .shadow(if (isLit) 10.dp else 4.dp, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                        .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                        .background(blackBg)
                        .pointerInput(midi) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                engine.press(down.id.value, midi)
                                var upOrCancel = false
                                while (!upOrCancel) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        engine.releasePointer(down.id.value)
                                        upOrCancel = true
                                    }
                                }
                            }
                        }
                )
            }
        }
    }
}

private fun importSoundToLibrary(context: android.content.Context, uri: Uri): File? {
    return runCatching {
        val dir = SoundLibraryStore.libraryDir(context)
        val rawName = uri.lastPathSegment?.substringAfterLast('/')?.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            ?: "timbre_${System.currentTimeMillis()}.bin"
        val out = File(dir, rawName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            out.outputStream().use { output -> input.copyTo(output) }
        }
        out
    }.getOrNull()
}


private fun rgbKeyColorForNote(
    midiNote: Int,
    minNote: Int,
    maxNote: Int,
    mode: KeyboardRgbMode
): Color {
    val span = (maxNote - minNote).coerceAtLeast(1).toFloat()
    val t = ((midiNote - minNote) / span).coerceIn(0f, 1f)
    return when (mode) {
        KeyboardRgbMode.RGB_FAIXA -> {
            val hue = (275f - t * 255f + 360f) % 360f
            Color.hsv(hue = hue, saturation = 0.85f, value = 1f)
        }
        KeyboardRgbMode.SPLIT_ZONAS -> {
            if (midiNote < 60) Color(0xFF00E5FF) else Color(0xFFFF4081)
        }
        KeyboardRgbMode.REATIVO_NOTA -> {
            val hue = ((midiNote % 12) * 30f)
            Color.hsv(hue = hue, saturation = 0.75f, value = 1f)
        }
    }
}

@Composable
fun SecondKeyboardToggleChip(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (expanded) Color(0xFF1D4ED8) else Color(0xFF141821)
    val border = if (expanded) Color(0xFF60A5FA) else Color(0xFF2B3344)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (expanded) "2º Teclado ▴" else "2º Teclado",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
internal fun ExpandedSecondKeyboardSection(
    expanded: Boolean,
    baseOctaveOffset: Int = 12,
    keyWidthDp: Int = 38,
    rgbMode: KeyboardRgbMode = KeyboardRgbMode.RGB_FAIXA,
    onNoteDown: (Int) -> Unit = {},
    onNoteUp: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var octaveShift by rememberSaveable { mutableIntStateOf(baseOctaveOffset) }
    var activeNote by remember { mutableStateOf<Int?>(null) }
    val scrollState = rememberScrollState()

    AnimatedVisibility(visible = expanded) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0B0E14))
                .border(1.dp, Color(0xFF242C3D), RoundedCornerShape(14.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "2º Teclado • Expansão RGB",
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF161B26))
                            .clickable { octaveShift = (octaveShift - 12).coerceAtLeast(-24) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Oit -", color = Color(0xFF93C5FD), fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF161B26))
                            .clickable { octaveShift = (octaveShift + 12).coerceAtMost(24) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Oit +", color = Color(0xFF93C5FD), fontSize = 11.sp)
                    }
                }
            }

            // Faixa de luz superior no estilo da imagem
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFA855F7),
                                Color(0xFF38BDF8),
                                Color(0xFF22C55E),
                                Color(0xFFFACC15),
                                Color(0xFFFB7185)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val minNote = 48 + octaveShift
                val maxNote = 72 + octaveShift
                val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
                for (note in minNote..maxNote) {
                    val isBlack = (note % 12) in setOf(1, 3, 6, 8, 10)
                    val isPressed = activeNote == note
                    val rgbColor = rgbKeyColorForNote(note, minNote, maxNote, rgbMode)
                    val keyBrush = if (isBlack) {
                        Brush.verticalGradient(
                            listOf(
                                if (isPressed) rgbColor else Color(0xFF1A1F2B),
                                Color(0xFF0A0C10)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFF1F5F9),
                                rgbColor.copy(alpha = if (isPressed) 0.92f else 0.58f)
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(if (isBlack) (keyWidthDp * 0.68f).dp else keyWidthDp.dp)
                            .fillMaxHeight(if (isBlack) 0.62f else 1f)
                            .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                            .background(keyBrush)
                            .border(
                                1.dp,
                                if (isPressed) Color.White else Color(0xFF1E293B),
                                RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
                            )
                            .clickable {
                                activeNote = note
                                onNoteDown(note)
                                onNoteUp(note)
                            }
                            .padding(bottom = 6.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (!isBlack && (note % 12 == 0 || note % 12 == 5)) {
                            Text(
                                text = "${noteNames[note % 12]}${(note / 12) - 1}",
                                color = Color(0xFF0F172A),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CentralOledTelemetryVisor(
    activeInstrumentName: String,
    activeKnobLabel: String,
    activeKnobPercent: Int,
    accentColor: Color,
    onOpenHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF0A0F18), Color(0xFF131C2B), Color(0xFF0A0F18))
                )
            )
            .border(1.dp, accentColor.copy(alpha = 0.75f), RoundedCornerShape(999.dp))
            .clickable(onClick = onOpenHub)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Text(
            text = activeInstrumentName,
            color = Color(0xFFF8FAFC),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Text(
            text = "$activeKnobLabel $activeKnobPercent%",
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
internal fun TeclasInsideControlsPanel(
    expanded: Boolean,
    octave: Int,
    sustainEnabled: Boolean,
    rgbMode: KeyboardRgbMode,
    glowPercent: Float,
    secondKeyboardExpanded: Boolean,
    onOctaveDown: () -> Unit,
    onOctaveUp: () -> Unit,
    onToggleSustain: () -> Unit,
    onOpenKeyboardTheme: () -> Unit,
    onSelectRgbMode: (KeyboardRgbMode) -> Unit,
    onGlowChange: (Float) -> Unit,
    onToggleSecondKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = expanded) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0D131D))
                .border(1.dp, Color(0xFF263248), RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF172030))
                        .clickable(onClick = onOctaveDown)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("Oct-", color = Color.White, fontSize = 12.sp, maxLines = 1) }

                Text(
                    text = "$octave",
                    color = Color(0xFF93C5FD),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF172030))
                        .clickable(onClick = onOctaveUp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("Oct+", color = Color.White, fontSize = 12.sp, maxLines = 1) }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sustainEnabled) Color(0xFF1D4ED8) else Color(0xFF172030))
                        .clickable(onClick = onToggleSustain)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("Sus", color = Color.White, fontSize = 12.sp, maxLines = 1) }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF172030))
                        .clickable(onClick = onOpenKeyboardTheme)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("Tema KB", fontSize = 12.sp, maxLines = 1, softWrap = false) }

                SecondKeyboardToggleChip(
                    expanded = secondKeyboardExpanded,
                    onToggle = onToggleSecondKeyboard
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeyboardRgbMode.entries.forEach { mode ->
                    val selected = mode == rgbMode
                    val label = when (mode) {
                        KeyboardRgbMode.RGB_FAIXA -> "RGB Faixa"
                        KeyboardRgbMode.SPLIT_ZONAS -> "Split"
                        KeyboardRgbMode.REATIVO_NOTA -> "Reativo"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) Color(0xFF0EA5E9) else Color(0xFF151C28))
                            .clickable { onSelectRgbMode(mode) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Glow", color = Color(0xFFCBD5E1), fontSize = 11.sp, maxLines = 1)
                Slider(
                    value = glowPercent,
                    onValueChange = onGlowChange,
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f)
                )
                Text("${glowPercent.toInt()}%", color = Color(0xFF38BDF8), fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeysHbtSettingsHubSheet(
    visible: Boolean,
    activeInstrumentName: String,
    onDismiss: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenKnobTheme: () -> Unit,
    onOpenKeyboardTheme: () -> Unit,
    onToggleSecondKeyboard: () -> Unit
,
    onOpenMediaAudio: () -> Unit = {},
    onPanicAllNotesOff: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0C111A),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Keys-HBT • Central", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("Ativo: $activeInstrumentName", color = Color(0xFF94A3B8), fontSize = 12.sp)
            var expandedSection by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

            @Composable
            fun HubSection(
                key: String,
                title: String,
                subtitle: String,
                content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
            ) {
                val isOpen = expandedSection == key
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .background(Color(0xFF151E2E))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedSection = if (isOpen) null else key }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                            Text(subtitle, fontSize = 11.sp, color = Color(0xFF94A3B8))
                        }
                        Text(if (isOpen) "▲" else "▼", fontSize = 12.sp, color = Color(0xFF38BDF8))
                    }
                    AnimatedVisibility(visible = isOpen) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                            content = content
                        )
                    }
                }
            }

            HubSection("audio_midi", "Áudio & MIDI", "Saída, USB/OTG, pedal CC 64 e Panic") {
                androidx.compose.material3.OutlinedButton(
                    onClick = { onPanicAllNotesOff() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Panic (Cortar Todas as Notas)") }
                androidx.compose.material3.OutlinedButton(
                    onClick = { onDismiss(); onOpenMediaAudio() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Abrir Painel Completo de Mídia & Áudio") }
            }

            HubSection("library", "Biblioteca de Timbres", "Slots .sf2, presets e ações do slot") {
                androidx.compose.material3.OutlinedButton(
                    onClick = { onDismiss(); onOpenLibrary() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Abrir Livraria / Importar .sf2") }
            }

            HubSection("themes", "Temas & Visual", "Tema KB, RGB e aparência dos knobs") {
                androidx.compose.material3.OutlinedButton(
                    onClick = { onDismiss(); onOpenKeyboardTheme() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Abrir Tema KB & RGB") }
                androidx.compose.material3.OutlinedButton(
                    onClick = { onDismiss(); onOpenKnobTheme() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Abrir Tema dos Knobs") }
            }

            HubSection("stage", "Palco & Teclado", "2º teclado expansível e oitavas") {
                androidx.compose.material3.OutlinedButton(
                    onClick = { onToggleSecondKeyboard(); onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Alternar 2º Teclado Expansível") }
            }

            HubSection("settings", "Configurações & Diagnóstico", "Central geral e rotas") {
                androidx.compose.material3.OutlinedButton(
                    onClick = { onDismiss(); onOpenSettings() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Abrir Configurações Gerais") }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

data class LibraryThemeCategory(
    val id: String,
    val title: String,
    val accentHex: Long,
    val items: List<String>
)



private val keysHbtDefaultCategories = listOf(
    LibraryThemeCategory("worship", "Palco & Worship", 0xFF38BDF8, listOf("Grand Piano Stage", "Nord Rhodes", "Warm Worship Pad", "Shimmer Bell")),
    LibraryThemeCategory("pads", "Pads & Atmosfera", 0xFFA855F7, listOf("Heaven Choir", "Glass Pad", "Sub Drone", "Analog Strings")),
    LibraryThemeCategory("leads", "Leads & Synth", 0xFFF97316, listOf("Brasileirinho Lead", "Saw Brass", "Crystal Pluck", "Mono Synth")),
    LibraryThemeCategory("rgb", "RGB & Neon", 0xFF22C55E, listOf("Cyber Arp", "Laser Keys", "Pulse Bass", "Stage Vox"))
)

private fun keysHbtActiveLayerIndices(slots: List<Any>, activeSlotIdx: Int, mutedSlots: Set<Int> = emptySet()): List<Int> {
    if (slots.isEmpty()) return listOf(activeSlotIdx.coerceAtLeast(0))
    val indices = slots.mapIndexedNotNull { idx, slot ->
        val enabledFlag = runCatching {
            val m = slot?.javaClass?.methods?.firstOrNull { it.name in listOf("isEnabled", "getEnabled", "getActive") && it.parameterCount == 0 }
            (m?.invoke(slot) as? Boolean) ?: true
        }.getOrDefault(true)
        if (enabledFlag && idx !in mutedSlots) idx else null
    }
    return indices
}

@Composable
fun StageKnobMuteCard(
    slotIndex: Int,
    title: String,
    valuePercent: Int,
    enabled: Boolean,
    accentColor: Color,
    onValueChange: (Int) -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectSlot: () -> Unit,
    ccNumber: Int = 7,
    midiLearning: Boolean = false,
    onRequestMidiLearn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeBorder = if (enabled) accentColor else Color(0xFF334155)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) Color(0xFF0E1624) else Color(0xFF0A0D14))
            .border(1.5.dp, activeBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onSelectSlot)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${slotIndex + 1}. $title",
                color = if (enabled) Color.White else Color(0xFF64748B),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (enabled) Color(0xFF14532D) else Color(0xFF3F1D24))
                    .clickable { onToggleEnabled(!enabled) }
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (enabled) "ON" else "OFF",
                    color = if (enabled) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            var draggingKnob by remember { androidx.compose.runtime.mutableStateOf(false) }
        val knobScale by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (draggingKnob) 1.75f else 1f,
            label = "stageKnobScale"
        )
        Box(
            modifier = Modifier
                .size(46.dp)
                .graphicsLayer {
                    scaleX = knobScale
                    scaleY = knobScale
                }
                .clip(CircleShape)
                .background(if (midiLearning) Color(0xFF3A1D00) else Color(0xFF152033))
                .border(
                    width = if (draggingKnob || midiLearning) 2.5.dp else 2.dp,
                    color = when {
                        midiLearning -> Color(0xFFFFB74D)
                        draggingKnob -> Color.White
                        else -> activeBorder
                    },
                    shape = CircleShape
                )
                .draggable(
                    orientation = androidx.compose.foundation.gestures.Orientation.Vertical,
                    enabled = enabled,
                    state = androidx.compose.foundation.gestures.rememberDraggableState { dragAmount: Float ->
                        val delta = (-dragAmount * 0.7f).toInt()
                        if (delta != 0) {
                            onValueChange((valuePercent + delta).coerceIn(0, 100))
                        }
                    },
                    onDragStarted = { draggingKnob = true },
                    onDragStopped = { draggingKnob = false }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (enabled) "$valuePercent%" else "MUTE",
                color = if (enabled) accentColor else Color(0xFF94A3B8),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (midiLearning) Color(0xFFFF9800) else Color(0xFF1E293B))
                .clickable(onClick = onRequestMidiLearn)
                .padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (midiLearning) "CC..." else "CC$ccNumber",
                color = if (midiLearning) Color.Black else Color(0xFFCBD5E1),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
            Slider(
                value = valuePercent.toFloat(),
                onValueChange = { onValueChange(it.toInt().coerceIn(0, 100)) },
                valueRange = 0f..100f,
                enabled = enabled,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
data class Sf2PresetEntry(
    val index: Int,
    val name: String
)

internal fun loadSf2PresetsForSlot(slotIndex: Int): List<Sf2PresetEntry> {
    val count = runCatching { AudioEngineAdapter.getPresetCount(slotIndex) }.getOrDefault(0)
    if (count <= 0) return emptyList()
    return (0 until count).map { idx ->
        val rawName = runCatching { AudioEngineAdapter.getPresetName(slotIndex, idx) }
            .getOrDefault("")
            .trim()
        val label = if (rawName.isNotEmpty()) rawName else "Preset ${idx + 1}"
        Sf2PresetEntry(index = idx, name = "[${idx.toString().padStart(3, '0')}] $label")
    }
}

@Composable
fun OrganizedLibrarySheetContent(
    categories: List<LibraryThemeCategory>,
    activeSlotIndex: Int,
    activeLayerCount: Int,
    onSingleTapPreview: (String) -> Unit,
    onDoubleTapApplyAndReturn: (String) -> Unit,
    sf2Presets: List<Sf2PresetEntry> = emptyList(),
    activePresetIndex: Int = -1,
    onSelectSf2Preset: (Int, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id ?: "all") }
    val visibleCategories = remember(categories, selectedCategoryId) {
        if (selectedCategoryId == "all") categories
        else categories.filter { it.id == selectedCategoryId }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Livraria • Slot ${activeSlotIndex + 1} (${activeLayerCount} ativos)",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        Text(
            text = "1 toque: ativa e ouve na hora • 2 toques: aplica e volta ao piano",
            color = Color(0xFF94A3B8),
            fontSize = 11.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("all" to "Todos") + categories.map { it.id to it.title }
            val chips = listOf("all" to "Todos") + categories.map { it.id to it.title }
            chips.forEach { (id, label) ->
                val isSelected = selectedCategoryId == id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSelected) Color(0xFF0284C7) else Color(0xFF151E2E))
                        .clickable { selectedCategoryId = id }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        item(key = "sf2_presets_section") {
            var sf2Expanded by remember(sf2Presets.size) { mutableStateOf(true) }
            if (sf2Presets.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF101826))
                        .border(1.dp, Color(0xFF293B56), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { sf2Expanded = !sf2Expanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SF2 atual • ${sf2Presets.size} timbres",
                            color = Color(0xFF7DD3FC),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (sf2Expanded) "Recolher ▲" else "Abrir ▼",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                    if (sf2Expanded) {
                        sf2Presets.forEach { entry ->
                            val isCurrent = entry.index == activePresetIndex
                            var lastTapMs by remember { mutableStateOf(0L) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isCurrent) Color(0xFF1D3557) else Color(0xFF172233))
                                    .clickable {
                                        val now = android.os.SystemClock.elapsedRealtime()
                                        val isDouble = (now - lastTapMs) in 1..380
                                        lastTapMs = now
                                        onSelectSf2Preset(entry.index, isDouble)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.name,
                                    color = if (isCurrent) Color.White else Color(0xFFE2E8F0),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "ATIVO",
                                        color = Color(0xFF38BDF8),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
            items(visibleCategories, key = { it.id }) { cat ->
                val accent = Color(cat.accentHex)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = cat.title,
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    cat.items.forEach { timbre ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF131B2A))
                                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    onClick = { onSingleTapPreview(timbre) },
                                    onDoubleClick = { onDoubleTapApplyAndReturn(timbre) }
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(timbre, color = Color(0xFFF1F5F9), fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}


// onDeleteSlot hook: long-press menu to remove slot & layer

// SlotActionMenuDialog: Abrir (livraria), Mover (1..size + atalho 2), Configurações, Apagar
@androidx.compose.runtime.Composable
internal fun SlotActionMenuDialog(
    slotLabel: String,
    currentIndex: Int,
    totalSlots: Int,
    onDismiss: () -> Unit,
    onOpenLibrary: () -> Unit,
    onRequestMove: () -> Unit,
    onOpenSettings: () -> Unit,
    onDeleteSlot: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { androidx.compose.material3.Text("$slotLabel (#${currentIndex + 1}/$totalSlots)") },
        text = {
            androidx.compose.foundation.layout.Column(
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.OutlinedButton(onClick = { onDismiss(); onOpenLibrary() }, modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Text("Abrir livraria")
                }
                androidx.compose.material3.OutlinedButton(onClick = { onDismiss(); onRequestMove() }, modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Text("Mover posição")
                }
                androidx.compose.material3.OutlinedButton(onClick = { onDismiss(); onOpenSettings() }, modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Text("Configurações")
                }
                androidx.compose.material3.Button(
                    onClick = { onDismiss(); onDeleteSlot() },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.error
                    ),
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                ) {
                    androidx.compose.material3.Text("Apagar slot")
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                androidx.compose.material3.Text("Fechar")
            }
        }
    )
}

// Central única: Mídia e Áudio (saída, buffer/latência, MIDI USB/OTG, Panic)
@androidx.compose.runtime.Composable
internal fun MediaAudioSettingsSheet(
    midiConnectedCount: Int,
    onPanicAllNotesOff: () -> Unit,
    onOpenMidiSettings: () -> Unit,
    onOpenLibrary: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { androidx.compose.material3.Text("Mídia e Áudio") },
        text = {
            androidx.compose.foundation.layout.Column(
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.Text("Dispositivos MIDI USB/OTG ativos: $midiConnectedCount")
                androidx.compose.material3.OutlinedButton(
                    onClick = { onDismiss(); onOpenMidiSettings() },
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                ) {
                    androidx.compose.material3.Text("Entrada MIDI / USB-OTG")
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = { onDismiss(); onOpenLibrary() },
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                ) {
                    androidx.compose.material3.Text("Timbres e SF2")
                }
                androidx.compose.material3.Button(
                    onClick = { onPanicAllNotesOff() },
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                ) {
                    androidx.compose.material3.Text("Panic / Cortar notas presas")
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                androidx.compose.material3.Text("Fechar")
            }
        }
    )
}


@Composable
private fun VisorHudThreeColumnBar(
    theme: VisorHudTheme,
    onSelectTheme: (VisorHudTheme) -> Unit,
    slotIndex: Int,
    slotTitle: String,
    slots: List<PianoTimbreSlot> = emptyList(),
    activeSlotId: String = "",
    onSelectSlot: (String) -> Unit = {},
    onMuteToggle: () -> Unit = {},
    presetTitle: String,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    fxStates: List<Pair<String, Boolean>>,
    onToggleFx: (String) -> Unit,
    onOpenLibrary: () -> Unit
) {
    val dbApprox = if (volume <= 0.001f) "-inf" else {
        val db = 20f * kotlin.math.log10(volume.coerceIn(0.001f, 1.5f))
        String.format(java.util.Locale.US, "%+.1f dB", db)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp, max = 110.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, theme.border.copy(alpha = 0.8f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom)))
                .padding(7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Esquerda: Volume / Fader
            Column(
                modifier = Modifier
                    .width(74.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("VOL", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1.25f,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(dbApprox, color = Color.White, fontSize = 10.sp, maxLines = 1, softWrap = false)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(theme.accent.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("CC 07", color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }

            // Centro: Visor de timbres + seletor de temas
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.44f))
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SLOT ${String.format(java.util.Locale.US, "%02d", slotIndex + 1)} • $slotTitle",
                        color = theme.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = theme.secondary.copy(alpha = 0.2f),
                        modifier = Modifier.clickable { onOpenLibrary() }
                    ) {
                        Text(
                            text = "LIVRARIA",
                            color = theme.secondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }


                Text(
                    text = "SF2 • X-Fade • ${theme.label}",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(VisorHudTheme.entries, key = { it.name }) { itemTheme ->
                        val active = itemTheme == theme
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) itemTheme.border.copy(alpha = 0.30f) else Color(0xFF111827))
                                .clickable { onSelectTheme(itemTheme) }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = itemTheme.label,
                                color = if (active) Color.White else Color(0xFF94A3B8),
                                fontSize = 9.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                    }
                }
                    // === WIRED_TIMBRE_SLOTS ===
                    if (slots.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            slots.take(3).forEachIndexed { i, slot ->
                                val isAct = slot.id == activeSlotId || (activeSlotId.isBlank() && i == slotIndex)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isAct) theme.accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                        .clickable { onSelectSlot(slot.id) }
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${i + 1}. ${slot.label}",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 10.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
            }
                    }
                }
            }

            // Direita: Botões de efeito
            Column(
                modifier = Modifier
                    .width(108.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("FX", color = theme.secondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                fxStates.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowItems.forEach { (code, isOn) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isOn) theme.accent.copy(alpha = 0.28f) else Color(0xFF1E293B))
                                    .clickable { onToggleFx(code) }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isOn) theme.secondary else Color(0xFF64748B))
                                    )
                                    Text(
                                        text = code,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
}
