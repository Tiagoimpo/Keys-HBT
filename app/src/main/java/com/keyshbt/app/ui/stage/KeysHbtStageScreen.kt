package com.keyshbt.app.ui.stage
import androidx.compose.foundation.layout.heightIn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keyshbt.app.data.MidiRule
import com.keyshbt.app.data.StageScenePreset
import com.keyshbt.app.data.StageSlotState
import com.keyshbt.app.data.StageTab
import com.keyshbt.app.data.midiNoteToName
import com.keyshbt.app.ui.theme.StagePalette
import java.io.File

@Composable
fun KeysHbtStageScreen(
    sampleRate: Int,
    bufferFrames: Int,
    latencyMs: Float,
    cpuLoad: Float,
    peakL: Float,
    peakR: Float,
    exclusiveMode: Boolean,
    midiStatus: String,
    midiConnected: Boolean,
    lastMidiEvent: String,
    midiLearnArmed: Boolean,
    midiLearnAction: String,
    midiLearnSlot: Int,
    midiRules: List<MidiRule>,
    scenes: List<StageScenePreset>,
    activeSceneIndex: Int,
    slots: List<StageSlotState>,
    selectedSlotIndex: Int,
    installedSoundFonts: List<File>,
    masterVolume: Float,
    limiterEnabled: Boolean,
    reverbAmount: Float,
    chorusAmount: Float,
    masterEqLow: Float,
    masterEqHigh: Float,
    sustainDown: Boolean,
    onPanic: () -> Unit,
    onRefreshMidi: () -> Unit,
    onSelectScene: (Int) -> Unit,
    onSelectSlot: (Int) -> Unit,
    onOpenSoundfontLibraryForSlot: (Int) -> Unit,
    onCloseSoundfontLibrary: () -> Unit,
    onSelectDownloadedSoundfont: (slotIndex: Int, filePath: String, displayName: String) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeSlotPan: (Int, Float) -> Unit,
    onChangeSlotTranspose: (Int, Int) -> Unit,
    onChangeSlotRange: (Int, Int, Int) -> Unit,
    onChangeSlotVelocityCurve: (Int, Int) -> Unit,
    onChangeSlotParams: (Int, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
    onImportSoundFont: () -> Unit,
    onAssignSoundFontToSlot: (Int, File) -> Unit,
    onCycleSlotPreset: (Int, Int) -> Unit,
    onArmMidiLearn: (String, Int) -> Unit,
    onCancelMidiLearn: () -> Unit,
    onDeleteMidiRule: (String) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onToggleLimiter: (Boolean) -> Unit,
    onChangeReverb: (Float) -> Unit,
    onChangeChorus: (Float) -> Unit,
    onChangeMasterEq: (Float, Float) -> Unit,
    onToggleSustain: () -> Unit,
    onPlayNoteOn: (Int, Int) -> Unit,
    onPlayNoteOff: (Int) -> Unit,
    onRestartAudioEngine: (Boolean, Int) -> Unit,
    keyboardKeyCount: Int = 49,
    keyboardStartNote: Int = 36
) {
    var currentTab by remember { mutableStateOf(StageTab.MIXER) }
    var softTakeover by remember { mutableStateOf(true) }
    var preferredFrames by remember { mutableStateOf(bufferFrames.coerceIn(32, 512)) }
    var preferExclusive by remember { mutableStateOf(exclusiveMode) }

    val activeScene = scenes.getOrNull(activeSceneIndex) ?: scenes.firstOrNull()
    val selectedSlot = slots.getOrElse(selectedSlotIndex) { slots.first() }
    var showEffectsDesk by remember { mutableStateOf(false) }
    var expandedKnobId by remember { mutableStateOf<String?>(null) }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StagePalette.BgVoid)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        // 1. Top Brand & Engine Telemetry Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { showEffectsDesk = true },
                    color = StagePalette.SurfaceElevated,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "EFEITOS",
                        color = StagePalette.AccentCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StagePalette.AccentCyan.copy(alpha = 0.16f))
                        .border(1.dp, StagePalette.AccentCyan, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = StagePalette.AccentCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Keys-HBT",
                        color = StagePalette.TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "LIVE AUDIO WORKSTATION • SF2 ENGINE",
                        color = StagePalette.AccentCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Master Volume + Panic
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.width(92.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "MASTER ${(masterVolume * 100).toInt()}%",
                        color = StagePalette.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = masterVolume,
                        onValueChange = onChangeMasterVolume,
                        valueRange = 0f..1.25f,
                        modifier = Modifier.height(24.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = StagePalette.AccentCyan,
                            activeTrackColor = StagePalette.AccentCyan
                        )
                    )
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = onPanic,
                    colors = ButtonDefaults.buttonColors(containerColor = StagePalette.AccentRed),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Text(
                        text = "PANIC",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // 2. Oboe Telemetry + Peak Meter Strip
        Surface(
            color = StagePalette.BgPanel,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, StagePalette.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "OBOE ${if (exclusiveMode) "EXCL" else "LOW"} • ${sampleRate}Hz • ${bufferFrames}f • ${"%.1f".format(latencyMs)}ms • CPU ${cpuLoad.toInt()}%",
                    color = StagePalette.AccentGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                StereoLevelMeter(peakL = peakL, peakR = peakR, modifier = Modifier.width(72.dp).height(14.dp))
            }
        }

        Spacer(Modifier.height(4.dp))

        // 3. Novation Launchkey MK4 Status & Scene Selector Strip
        Surface(
            color = StagePalette.BgPanel,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(
                1.dp,
                if (midiConnected) StagePalette.AccentGreen.copy(alpha = 0.6f) else StagePalette.BorderSubtle
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (midiConnected) StagePalette.AccentGreen else StagePalette.AccentAmber)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = midiStatus,
                            color = if (midiConnected) StagePalette.TextPrimary else StagePalette.AccentAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = lastMidiEvent,
                        color = StagePalette.AccentCyan,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = onRefreshMidi, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Atualizar MIDI",
                            tint = StagePalette.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Quick Scene Pads (1..8)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    scenes.forEachIndexed { idx, scene ->
                        val selected = idx == activeSceneIndex
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) StagePalette.AccentBlue else StagePalette.BgCard)
                                .border(
                                    1.dp,
                                    if (selected) StagePalette.AccentCyan else StagePalette.BorderSubtle,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { onSelectScene(idx) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = scene.padLabel,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // 4. Main Workspace Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (currentTab) {
                StageTab.MIXER -> {
                    MixerSlotsView(
                        slots = slots,
                        selectedSlotIndex = selectedSlotIndex,
                        onSelectSlot = onSelectSlot,
                        onToggleMute = onToggleMute,
                        onToggleSolo = onToggleSolo,
                        onChangeVolume = onChangeSlotVolume,
                        onChangePan = onChangeSlotPan,
                        onChangeTranspose = onChangeSlotTranspose,
                        onCyclePreset = onCycleSlotPreset,
                        onOpenLayersForSlot = { idx ->
                            onSelectSlot(idx)
                            currentTab = StageTab.LAYERS
                        }
                    )
                }

                StageTab.LAYERS -> {
                    LayerDetailEditorView(
                        slot = selectedSlot,
                        installedSoundFonts = installedSoundFonts,
                        onImportSoundFont = onImportSoundFont,
                        onAssignSoundFont = { file -> onAssignSoundFontToSlot(selectedSlot.index, file) },
                        onCyclePreset = { delta -> onCycleSlotPreset(selectedSlot.index, delta) },
                        onChangeRange = { lo, hi -> onChangeSlotRange(selectedSlot.index, lo, hi) },
                        onChangeVelocityCurve = { c -> onChangeSlotVelocityCurve(selectedSlot.index, c) },
                        onChangeTranspose = { t -> onChangeSlotTranspose(selectedSlot.index, t) }
                    )
                }

                StageTab.MIDI_LEARN -> {
                    MidiLearnView(
                        selectedSlotIndex = selectedSlotIndex,
                        midiLearnArmed = midiLearnArmed,
                        midiLearnAction = midiLearnAction,
                        midiLearnSlot = midiLearnSlot,
                        softTakeover = softTakeover,
                        onToggleSoftTakeover = { softTakeover = it },
                        midiRules = midiRules,
                        onArmLearn = onArmMidiLearn,
                        onCancelLearn = onCancelMidiLearn,
                        onDeleteRule = onDeleteMidiRule
                    )
                }

                StageTab.SETLIST -> {
                    SetlistScenesView(
                        scenes = scenes,
                        activeSceneIndex = activeSceneIndex,
                        activeSceneTitle = activeScene?.name ?: "SCENE 01",
                        onSelectScene = onSelectScene
                    )
                }

                StageTab.DSP_FX -> {
                    DspEffectsView(
                        slot = selectedSlot,
                        limiterEnabled = limiterEnabled,
                        reverbAmount = reverbAmount,
                        chorusAmount = chorusAmount,
                        masterEqLow = masterEqLow,
                        masterEqHigh = masterEqHigh,
                        onToggleLimiter = onToggleLimiter,
                        onChangeReverb = onChangeReverb,
                        onChangeChorus = onChangeChorus,
                        onChangeMasterEq = onChangeMasterEq,
                        onChangeSlotParams = { cut, res, att, rel, rSend, cSend, eqL, eqH ->
                            onChangeSlotParams(selectedSlot.index, cut, res, att, rel, rSend, cSend, eqL, eqH)
                        }
                    )
                }

                StageTab.SETTINGS -> {
                    EngineSettingsView(
                        preferExclusive = preferExclusive,
                        preferredFrames = preferredFrames,
                        onToggleExclusive = { preferExclusive = it },
                        onSelectFrames = { preferredFrames = it },
                        onApplyAudioConfig = { onRestartAudioEngine(preferExclusive, preferredFrames) }
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // 5. Compact Live Keyboard Strip (Mod, Pitch, Sustain + 2 Octaves)
        LiveKeyboardStrip(
                    selectedSlotIndex = selectedSlotIndex,
                    slots = slots,
                    masterVolume = masterVolume,
                    sustainDown = sustainDown,
                    onToggleSustain = onToggleSustain,
                    onSelectSlot = onSelectSlot,
                    onToggleMute = onToggleMute,
                    onChangeSlotVolume = onChangeSlotVolume,
                    onChangeMasterVolume = onChangeMasterVolume,
                    onNoteOn = onPlayNoteOn,
                    onNoteOff = onPlayNoteOff,
                    keyCount = keyboardKeyCount,
                    startNote = keyboardStartNote
                )

        Spacer(Modifier.height(4.dp))

        // 6. Bottom Mode Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StageTab.entries.forEach { tab ->
                val active = tab == currentTab
                FilterChip(
                    selected = active,
                    onClick = { currentTab = tab },
                    label = {
                        Text(
                            text = tab.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = when (tab) {
                                StageTab.MIXER -> Icons.Default.Tune
                                StageTab.LAYERS -> Icons.Default.Layers
                                StageTab.MIDI_LEARN -> Icons.Default.MusicNote
                                StageTab.SETLIST -> Icons.Default.QueueMusic
                                StageTab.DSP_FX -> Icons.Default.AudioFile
                                StageTab.SETTINGS -> Icons.Default.Settings
                            },
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StagePalette.AccentCyan,
                        selectedLabelColor = StagePalette.BgVoid,
                        selectedLeadingIconColor = StagePalette.BgVoid,
                        containerColor = StagePalette.BgPanel,
                        labelColor = StagePalette.TextSecondary,
                        iconColor = StagePalette.TextSecondary
                    )
                )
            }
        }
    }
}

@Composable
private fun StereoLevelMeter(peakL: Float, peakR: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barH = (h - 2.dp.toPx()) / 2f
        drawRect(color = StagePalette.BgCard, size = Size(w, barH))
        drawRect(color = StagePalette.BgCard, topLeft = Offset(0f, barH + 2.dp.toPx()), size = Size(w, barH))

        val lW = (w * peakL.coerceIn(0f, 1f))
        val rW = (w * peakR.coerceIn(0f, 1f))
        drawRect(color = if (peakL > 0.92f) StagePalette.AccentRed else StagePalette.AccentGreen, size = Size(lW, barH))
        drawRect(
            color = if (peakR > 0.92f) StagePalette.AccentRed else StagePalette.AccentGreen,
            topLeft = Offset(0f, barH + 2.dp.toPx()),
            size = Size(rW, barH)
        )
    }
}

@Composable
private fun RotaryKnob(
    label: String,
    valueText: String,
    value01: Float,
    accentColor: Color = StagePalette.AccentCyan,
    onChange01: (Float) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(54.dp)
            .clickable {
                val next = if (value01 >= 0.95f) 0f else (value01 + 0.1f).coerceIn(0f, 1f)
                onChange01(next)
            }
    ) {
        Canvas(modifier = Modifier.size(30.dp)) {
            val stroke = 3.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = StagePalette.BorderSubtle,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = 135f,
                sweepAngle = 270f * value01.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(text = label, color = StagePalette.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(text = valueText, color = StagePalette.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun MixerSlotsView(
    slots: List<StageSlotState>,
    selectedSlotIndex: Int,
    onSelectSlot: (Int) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onChangeVolume: (Int, Float) -> Unit,
    onChangePan: (Int, Float) -> Unit,
    onChangeTranspose: (Int, Int) -> Unit,
    onCyclePreset: (Int, Int) -> Unit,
    onOpenLayersForSlot: (Int) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(slots, key = { _, slot -> slot.index }) { idx, slot ->
            val isSelected = idx == selectedSlotIndex
            val muted = !slot.isEnabled
            Surface(
                color = if (isSelected) StagePalette.BgCardSelected else StagePalette.BgCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (isSelected) StagePalette.AccentCyan else StagePalette.BorderSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSlot(idx) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Slot number badge
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(42.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (!muted) StagePalette.AccentBlue else StagePalette.BgPanel),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "%02d".format(idx + 1),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    // Title + SF2 + Preset + Range
                    Column(
                        modifier = Modifier
                            .weight(1.35f)
                            .clickable { onOpenLayersForSlot(idx) }
                    ) {
                        Text(
                            text = slot.title,
                            color = if (!muted) StagePalette.TextPrimary else StagePalette.TextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${slot.sf2FileName} • ${slot.presetName}",
                            color = StagePalette.TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Range: ${slot.rangeLabel}",
                                color = StagePalette.AccentCyan,
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "P:${slot.presetIndex + 1} [⇄]",
                                color = StagePalette.AccentAmber,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onCyclePreset(idx, 1) }
                            )
                        }
                    }

                    // Transpose +/-
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text("TRANS", color = StagePalette.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "-",
                                color = StagePalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { onChangeTranspose(idx, slot.transposeSemitones - 1) }
                                    .padding(horizontal = 4.dp)
                            )
                            Text(
                                text = if (slot.transposeSemitones > 0) "+${slot.transposeSemitones}" else "${slot.transposeSemitones}",
                                color = StagePalette.AccentAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "+",
                                color = StagePalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { onChangeTranspose(idx, slot.transposeSemitones + 1) }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }

                    // M / S buttons
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (muted) StagePalette.AccentOrange else StagePalette.BgPanel)
                                .border(1.dp, StagePalette.BorderSubtle, RoundedCornerShape(5.dp))
                                .clickable { onToggleMute(idx) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("M", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (slot.isSolo) StagePalette.AccentAmber else StagePalette.BgPanel)
                                .border(1.dp, StagePalette.BorderSubtle, RoundedCornerShape(5.dp))
                                .clickable { onToggleSolo(idx) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "S",
                                color = if (slot.isSolo) StagePalette.BgVoid else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    // Volume slider
                    Column(modifier = Modifier.width(86.dp)) {
                        Text(
                            text = "VOL ${(slot.volume * 100).toInt()}%",
                            color = StagePalette.TextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = slot.volume,
                            onValueChange = { onChangeVolume(idx, it) },
                            valueRange = 0f..1.25f,
                            modifier = Modifier.height(22.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = StagePalette.AccentGreen,
                                activeTrackColor = StagePalette.AccentGreen
                            )
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    // Pan knob
                    val pan01 = ((slot.pan + 1f) / 2f).coerceIn(0f, 1f)
                    val panText = when {
                        slot.pan < -0.05f -> "L${(slot.pan * -100).toInt()}"
                        slot.pan > 0.05f -> "R${(slot.pan * 100).toInt()}"
                        else -> "C"
                    }
                    RotaryKnob(
                        label = "PAN",
                        valueText = panText,
                        value01 = pan01,
                        accentColor = StagePalette.AccentCyan,
                        onChange01 = { norm -> onChangePan(idx, (norm * 2f - 1f).coerceIn(-1f, 1f)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LayerDetailEditorView(
    slot: StageSlotState,
    installedSoundFonts: List<File>,
    onImportSoundFont: () -> Unit,
    onAssignSoundFont: (File) -> Unit,
    onCyclePreset: (Int) -> Unit,
    onChangeRange: (Int, Int) -> Unit,
    onChangeVelocityCurve: (Int) -> Unit,
    onChangeTranspose: (Int) -> Unit
) {
    val curves = listOf("SOFT", "LINEAR", "HARD", "FIXED 100")
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = StagePalette.BgPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StagePalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LAYER ${slot.index + 1}: ${slot.title}",
                                color = StagePalette.AccentCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "SF2: ${slot.sf2FileName} • Preset ${slot.presetIndex + 1} (${slot.presetName})",
                                color = StagePalette.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = onImportSoundFont,
                            colors = ButtonDefaults.buttonColors(containerColor = StagePalette.AccentCyan),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("+ SF2 / SF3", color = StagePalette.BgVoid, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onCyclePreset(-1) },
                            colors = ButtonDefaults.buttonColors(containerColor = StagePalette.BgCard)
                        ) {
                            Text("◀ PRESET", color = StagePalette.TextPrimary, fontSize = 11.sp)
                        }
                        Button(
                            onClick = { onCyclePreset(1) },
                            colors = ButtonDefaults.buttonColors(containerColor = StagePalette.BgCard)
                        ) {
                            Text("PRESET ▶", color = StagePalette.TextPrimary, fontSize = 11.sp)
                        }
                        Text(
                            text = "Transpose: ${slot.transposeSemitones}",
                            color = StagePalette.AccentAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Button(
                            onClick = { onChangeTranspose(slot.transposeSemitones - 1) },
                            colors = ButtonDefaults.buttonColors(containerColor = StagePalette.BgCard),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) { Text("-", fontSize = 12.sp) }
                        Button(
                            onClick = { onChangeTranspose(slot.transposeSemitones + 1) },
                            colors = ButtonDefaults.buttonColors(containerColor = StagePalette.BgCard),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) { Text("+", fontSize = 12.sp) }
                    }

                    Text(
                        text = "Key Split Range: ${midiNoteToName(slot.minNote)} (${slot.minNote}) até ${midiNoteToName(slot.maxNote)} (${slot.maxNote})",
                        color = StagePalette.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = slot.minNote.toFloat(),
                        onValueChange = { newMin ->
                            val lo = newMin.toInt().coerceIn(0, slot.maxNote)
                            onChangeRange(lo, slot.maxNote)
                        },
                        valueRange = 0f..127f,
                        modifier = Modifier.height(24.dp)
                    )
                    Slider(
                        value = slot.maxNote.toFloat(),
                        onValueChange = { newMax ->
                            val hi = newMax.toInt().coerceIn(slot.minNote, 127)
                            onChangeRange(slot.minNote, hi)
                        },
                        valueRange = 0f..127f,
                        modifier = Modifier.height(24.dp)
                    )

                    Text("Velocity Curve:", color = StagePalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        curves.forEachIndexed { cIdx, label ->
                            FilterChip(
                                selected = slot.velocityCurve == cIdx,
                                onClick = { onChangeVelocityCurve(cIdx) },
                                label = { Text(label, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }
        }

        if (installedSoundFonts.isNotEmpty()) {
            item {
                Text(
                    text = "SOUNDFONTS IMPORTADOS (.SF2 / .SF3) — TOQUE PARA CARREGAR NO SLOT ${slot.index + 1}",
                    color = StagePalette.TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            itemsIndexed(installedSoundFonts) { _, file ->
                val active = slot.sf2FileName.equals(file.name, ignoreCase = true)
                Surface(
                    color = if (active) StagePalette.BgCardSelected else StagePalette.BgCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (active) StagePalette.AccentCyan else StagePalette.BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAssignSoundFont(file) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(file.name, color = StagePalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${file.length() / (1024 * 1024)} MB",
                            color = StagePalette.AccentCyan,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MidiLearnView(
    selectedSlotIndex: Int,
    midiLearnArmed: Boolean,
    midiLearnAction: String,
    midiLearnSlot: Int,
    softTakeover: Boolean,
    onToggleSoftTakeover: (Boolean) -> Unit,
    midiRules: List<MidiRule>,
    onArmLearn: (String, Int) -> Unit,
    onCancelLearn: () -> Unit,
    onDeleteRule: (String) -> Unit
) {
    val actions = listOf("SLOT_VOL", "SLOT_MUTE", "SLOT_SOLO", "SCENE_SELECT", "MASTER_VOL", "SUSTAIN", "PANIC")
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = StagePalette.BgPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StagePalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "NOVATION LAUNCHKEY MK4 • MIDI LEARN",
                        color = StagePalette.AccentCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Faders, encoders e pads do Launchkey MK4 podem ser atribuídos instantaneamente. Escolha a função e mova o controle físico no teclado.",
                        color = StagePalette.TextSecondary,
                        fontSize = 11.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Soft Takeover (evita salto de fader)", color = StagePalette.TextPrimary, fontSize = 12.sp)
                        Switch(checked = softTakeover, onCheckedChange = onToggleSoftTakeover)
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        actions.forEach { act ->
                            Button(
                                onClick = { onArmLearn(act, selectedSlotIndex) },
                                colors = ButtonDefaults.buttonColors(containerColor = StagePalette.BgCard),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("LEARN: $act (S${selectedSlotIndex + 1})", fontSize = 10.sp, color = StagePalette.AccentAmber)
                            }
                        }
                    }

                    if (midiLearnArmed) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AGUARDANDO SINAL MIDI -> $midiLearnAction (Slot ${midiLearnSlot + 1})",
                                color = StagePalette.AccentGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Button(
                                onClick = onCancelLearn,
                                colors = ButtonDefaults.buttonColors(containerColor = StagePalette.AccentRed),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Cancelar", fontSize = 10.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(midiRules, key = { _, rule -> rule.id }) { _, rule ->
            Surface(
                color = StagePalette.BgCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, StagePalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${rule.controlType} #${rule.controlNumber} (Ch ${if (rule.channel < 0) "ALL" else rule.channel + 1})",
                            color = StagePalette.AccentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "→ ${rule.action} (Slot ${rule.targetSlot + 1})",
                            color = StagePalette.TextPrimary,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "Remover",
                        color = StagePalette.AccentRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onDeleteRule(rule.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SetlistScenesView(
    scenes: List<StageScenePreset>,
    activeSceneIndex: Int,
    activeSceneTitle: String,
    onSelectScene: (Int) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "SETLIST ATIVA: $activeSceneTitle",
                color = StagePalette.AccentCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
        itemsIndexed(scenes) { idx, scene ->
            val active = idx == activeSceneIndex
            val activeLayers = scene.slots.count { it.isEnabled }
            Surface(
                color = if (active) StagePalette.BgCardSelected else StagePalette.BgCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (active) StagePalette.AccentCyan else StagePalette.BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectScene(idx) }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(scene.name, color = StagePalette.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Camadas ativas: $activeLayers/8 • Pad ${scene.padLabel}", color = StagePalette.TextSecondary, fontSize = 10.sp)
                    }
                    if (active) {
                        Text("ATIVO", color = StagePalette.AccentGreen, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DspEffectsView(
    slot: StageSlotState,
    limiterEnabled: Boolean,
    reverbAmount: Float,
    chorusAmount: Float,
    masterEqLow: Float,
    masterEqHigh: Float,
    onToggleLimiter: (Boolean) -> Unit,
    onChangeReverb: (Float) -> Unit,
    onChangeChorus: (Float) -> Unit,
    onChangeMasterEq: (Float, Float) -> Unit,
    onChangeSlotParams: (Float, Float, Float, Float, Float, Float, Float, Float) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = StagePalette.BgPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StagePalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("MASTER BUS & DSP", color = StagePalette.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Soft-Knee Limiter (Anti-Clip)", color = StagePalette.TextPrimary, fontSize = 12.sp)
                        Switch(checked = limiterEnabled, onCheckedChange = onToggleLimiter)
                    }
                    Text("Reverb Send Master: ${(reverbAmount * 100).toInt()}%", color = StagePalette.TextSecondary, fontSize = 11.sp)
                    Slider(value = reverbAmount, onValueChange = onChangeReverb, modifier = Modifier.height(22.dp))

                    Text("Chorus Send Master: ${(chorusAmount * 100).toInt()}%", color = StagePalette.TextSecondary, fontSize = 11.sp)
                    Slider(value = chorusAmount, onValueChange = onChangeChorus, modifier = Modifier.height(22.dp))

                    Text("Master EQ Low: ${"%.1f".format(masterEqLow)} dB", color = StagePalette.TextSecondary, fontSize = 11.sp)
                    Slider(
                        value = (masterEqLow + 12f) / 24f,
                        onValueChange = { onChangeMasterEq(it * 24f - 12f, masterEqHigh) },
                        modifier = Modifier.height(22.dp)
                    )

                    Text("Master EQ High: ${"%.1f".format(masterEqHigh)} dB", color = StagePalette.TextSecondary, fontSize = 11.sp)
                    Slider(
                        value = (masterEqHigh + 12f) / 24f,
                        onValueChange = { onChangeMasterEq(masterEqLow, it * 24f - 12f) },
                        modifier = Modifier.height(22.dp)
                    )
                }
            }
        }

        item {
            Surface(
                color = StagePalette.BgPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StagePalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SLOT ${slot.index + 1} (${slot.title}) • FILTER & SENDS", color = StagePalette.AccentAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Filter Cutoff: ${(slot.cutoff * 100).toInt()}%", color = StagePalette.TextSecondary, fontSize = 11.sp)
                    Slider(
                        value = slot.cutoff,
                        onValueChange = {
                            onChangeSlotParams(it, slot.resonance, slot.attack, slot.release, slot.reverbSend, slot.chorusSend, slot.eqLow, slot.eqHigh)
                        },
                        modifier = Modifier.height(22.dp)
                    )
                    Text("Slot Reverb Send: ${(slot.reverbSend * 100).toInt()}%", color = StagePalette.TextSecondary, fontSize = 11.sp)
                    Slider(
                        value = slot.reverbSend,
                        onValueChange = {
                            onChangeSlotParams(slot.cutoff, slot.resonance, slot.attack, slot.release, it, slot.chorusSend, slot.eqLow, slot.eqHigh)
                        },
                        modifier = Modifier.height(22.dp)
                    )
                    Text("Slot Chorus Send: ${(slot.chorusSend * 100).toInt()}%", color = StagePalette.TextSecondary, fontSize = 11.sp)
                    Slider(
                        value = slot.chorusSend,
                        onValueChange = {
                            onChangeSlotParams(slot.cutoff, slot.resonance, slot.attack, slot.release, slot.reverbSend, it, slot.eqLow, slot.eqHigh)
                        },
                        modifier = Modifier.height(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EngineSettingsView(
    preferExclusive: Boolean,
    preferredFrames: Int,
    onToggleExclusive: (Boolean) -> Unit,
    onSelectFrames: (Int) -> Unit,
    onApplyAudioConfig: () -> Unit
) {
    val frameOptions = listOf(48, 64, 96, 128, 256)
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(StagePalette.BgPanel, RoundedCornerShape(10.dp))
            .border(1.dp, StagePalette.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Text("OBOE LOW-LATENCY ENGINE CONFIG", color = StagePalette.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Preferir Modo Exclusivo (menor latência)", color = StagePalette.TextPrimary, fontSize = 12.sp)
            Switch(checked = preferExclusive, onCheckedChange = onToggleExclusive)
        }
        Text("Buffer Frames:", color = StagePalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            frameOptions.forEach { f ->
                FilterChip(
                    selected = preferredFrames == f,
                    onClick = { onSelectFrames(f) },
                    label = { Text("${f}f", fontSize = 11.sp) }
                )
            }
        }
        Button(
            onClick = onApplyAudioConfig,
            colors = ButtonDefaults.buttonColors(containerColor = StagePalette.AccentCyan)
        ) {
            Text("APLICAR & REINICIAR MOTOR", color = StagePalette.BgVoid, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun LiveKeyboardStrip(
    selectedSlotIndex: Int,
    slots: List<StageSlotState>,
    masterVolume: Float,
    sustainDown: Boolean,
    onToggleSustain: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onToggleMute: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onNoteOn: (Int, Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    keyCount: Int = 49,
    startNote: Int = 36
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun KeyboardSurface(
        modifier: Modifier,
        minKeyHeightDp: Int,
        showAllWhiteLabels: Boolean
    ) {
        val safeStart = startNote.coerceIn(12, 96)
        val safeCount = keyCount.coerceIn(12, 88)
        val endNote = (safeStart + safeCount - 1).coerceAtMost(127)
        val allNotes = (safeStart..endNote).toList()

        fun isBlackNote(note: Int): Boolean {
            return when (note % 12) {
                1, 3, 6, 8, 10 -> true
                else -> false
            }
        }

        val whiteNotes = allNotes.filter { !isBlackNote(it) }
        val whiteIndexByNote = whiteNotes.mapIndexed { idx, n -> n to idx }.toMap()

        BoxWithConstraints(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(StagePalette.BgVoid)
                .border(1.dp, StagePalette.BorderSubtle, RoundedCornerShape(8.dp))
        ) {
            val whiteCount = whiteNotes.size.coerceAtLeast(1)
            val whiteWidth = maxWidth / whiteCount
            val blackWidth = whiteWidth * 0.64f
            val blackHeight = maxHeight * 0.60f

            // Teclas brancas
            Row(modifier = Modifier.fillMaxSize()) {
                whiteNotes.forEach { note ->
                    var pressed by remember(note) { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .width(whiteWidth)
                            .fillMaxHeight()
                            .height(minKeyHeightDp.dp)
                            .padding(horizontal = 0.5.dp)
                            .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(
                                if (pressed) StagePalette.AccentCyan
                                else Color(0xFFF3F6FA)
                            )
                            .border(0.5.dp, StagePalette.BgVoid, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                            .pointerInput(note) {
                                detectTapGestures(
                                    onPress = {
                                        pressed = true
                                        onNoteOn(note, 105)
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            pressed = false
                                            onNoteOff(note)
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (showAllWhiteLabels || note % 12 == 0) {
                            Text(
                                text = midiNoteToName(note),
                                color = StagePalette.BgVoid,
                                fontSize = if (showAllWhiteLabels) 8.sp else 7.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                }
            }

            // Teclas pretas sobrepostas na posicao exata
            allNotes.filter { isBlackNote(it) }.forEach { note ->
                val prevWhite = (note - 1).coerceAtLeast(safeStart)
                val wIdx = whiteIndexByNote[prevWhite] ?: 0
                val offsetX = (whiteWidth * (wIdx + 1)) - (blackWidth / 2f)
                var pressed by remember(note) { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .offset(x = offsetX, y = 0.dp)
                        .width(blackWidth)
                        .height(blackHeight)
                        .zIndex(2f)
                        .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(
                            if (pressed) StagePalette.AccentAmber
                            else Color(0xFF141821)
                        )
                        .border(0.5.dp, StagePalette.BorderSubtle, RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                        .pointerInput(note) {
                            detectTapGestures(
                                onPress = {
                                    pressed = true
                                    onNoteOn(note, 112)
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        pressed = false
                                        onNoteOff(note)
                                    }
                                }
                            )
                        }
                )
            }
        }
    }

    // Faixa compacta na tela principal (49 teclas C2..C6 + Expandir)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StagePalette.BgPanel)
            .border(1.dp, StagePalette.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val activeSlot = slots.getOrElse(selectedSlotIndex) { slots.firstOrNull() }
            Text(
                text = "49 TECLAS (C2-C6) • ${activeSlot?.title ?: "Slot ${selectedSlotIndex + 1}"}",
                color = StagePalette.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (sustainDown) StagePalette.AccentAmber else StagePalette.BgCard)
                        .clickable { onToggleSustain() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (sustainDown) "SUS ON" else "SUS",
                        color = if (sustainDown) StagePalette.BgVoid else StagePalette.TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StagePalette.AccentCyan)
                        .clickable { expanded = true }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "EXPANDIR",
                        color = StagePalette.BgVoid,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        KeyboardSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            minKeyHeightDp = 64,
            showAllWhiteLabels = false
        )
    }

    // Modo Expandido em tela cheia: 49 teclas maiores + timbres/slots + volumes
    if (expanded) {
        Dialog(
            onDismissRequest = { expanded = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StagePalette.BgVoid)
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Topo: titulo, sustain e fechar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "TECLADO 49 TECLAS (C2-C6) • TIMBRES & VOLUME",
                        color = StagePalette.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sustainDown) StagePalette.AccentAmber else StagePalette.BgCard)
                                .clickable { onToggleSustain() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (sustainDown) "SUSTAIN ON" else "SUSTAIN OFF",
                                color = if (sustainDown) StagePalette.BgVoid else StagePalette.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(StagePalette.AccentRed)
                                .clickable { expanded = false }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "FECHAR",
                                color = StagePalette.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                // Painel de Timbres (Slots) + Volume de cada timbre + Master
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StagePalette.BgPanel)
                        .border(1.dp, StagePalette.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "TIMBRES (TOQUE PARA SELECIONAR • CAIXA PARA ATIVAR/DESATIVAR)",
                        color = StagePalette.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(slots) { idx, slot ->
                            val isSelected = idx == selectedSlotIndex
                            Column(
                                modifier = Modifier
                                    .width(168.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) StagePalette.BgCard else StagePalette.BgVoid)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) StagePalette.AccentCyan else StagePalette.BorderSubtle,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectSlot(idx) }
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "S${idx + 1}: ${slot.title}",
                                        color = StagePalette.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (slot.isEnabled) StagePalette.AccentGreen else StagePalette.BgPanel)
                                            .clickable { onToggleMute(idx) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (slot.isEnabled) "ON" else "OFF",
                                            color = if (slot.isEnabled) StagePalette.BgVoid else StagePalette.TextSecondary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }

                                Text(
                                    text = slot.presetName.ifBlank { slot.sf2FileName ?: "Timbre padrao" },
                                    color = StagePalette.TextSecondary,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "VOL ${(slot.volume * 100).toInt()}%",
                                        color = StagePalette.AccentCyan,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(54.dp)
                                    )
                                    Slider(
                                        value = slot.volume.coerceIn(0f, 1.15f),
                                        onValueChange = { onChangeSlotVolume(idx, it) },
                                        valueRange = 0f..1.15f,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Controle de Volume Master rapido
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MASTER ${(masterVolume * 100).toInt()}%",
                            color = StagePalette.AccentAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.width(86.dp)
                        )
                        Slider(
                            value = masterVolume.coerceIn(0f, 1.15f),
                            onValueChange = onChangeMasterVolume,
                            valueRange = 0f..1.15f,
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                        )
                    }
                }

                // Teclado grande de 49 teclas (C2 a C6)
                KeyboardSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 8.dp),
                    minKeyHeightDp = 150,
                    showAllWhiteLabels = true
                )
            }
        }
    }
}

private fun formatSoundfontTitle(rawName: String, fallback: String): String {
    val chosen = rawName.ifBlank { fallback }
    return chosen
        .substringAfterLast("/")
        .removeSuffix(".sf2")
        .removeSuffix(".SF2")
        .removeSuffix(".sf3")
        .removeSuffix(".SF3")
        .replace("_", " ")
        .replace("-", " ")
        .trim()
        .ifBlank { fallback }
}

private fun scanDownloadedSoundfonts(): List<java.io.File> {
    val roots = listOf(
        "/storage/emulated/0/Download",
        "/storage/emulated/0/Music",
        "/storage/emulated/0/SoundFonts",
        "/storage/emulated/0/SF2",
        "/storage/emulated/0/KeysHBT"
    )
    val found = mutableListOf<java.io.File>()
    val seen = mutableSetOf<String>()
    for (rootPath in roots) {
        val dir = java.io.File(rootPath)
        if (dir.exists() && dir.isDirectory) {
            dir.walkTopDown().maxDepth(2).filter { f ->
                f.isFile && (f.name.endsWith(".sf2", true) || f.name.endsWith(".sf3", true))
            }.forEach { f ->
                if (seen.add(f.absolutePath)) {
                    found.add(f)
                }
            }
        }
    }
    return found.sortedBy { it.name.lowercase() }

    if (showEffectsDesk) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {
            expandedKnobId = null
            showEffectsDesk = false
        }) {
            Surface(
                color = StagePalette.SurfaceCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MESA FX • LED KNOBS", color = StagePalette.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        TextButton(onClick = { expandedKnobId = null; showEffectsDesk = false }) {
                            Text("FECHAR", color = StagePalette.TextSecondary)
                        }
                    }

                    val activeKnob = expandedKnobId
                    if (activeKnob != null) {
                        val currentVal = when (activeKnob) {
                            "REVERB" -> reverbAmount
                            "CHORUS" -> chorusAmount
                            "MASTER_VOL" -> masterVolume.coerceIn(0f, 1.25f) / 1.25f
                            else -> selectedSlot.volume.coerceIn(0f, 1f)
                        }
                        val maxRange = if (activeKnob == "MASTER_VOL") 1.25f else 1f
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "$activeKnob • TOQUE NO LAUNCHKEY PARA MAPEAR",
                                color = StagePalette.AccentCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LedMontageKnob(
                                label = activeKnob,
                                normalizedValue = currentVal.coerceIn(0f, 1f),
                                displayText = "${(currentVal.coerceIn(0f, 1f) * 100).toInt()}%",
                                sizeDp = 128,
                                onValueChange = { norm ->
                                    when (activeKnob) {
                                        "REVERB" -> onChangeReverb(norm)
                                        "CHORUS" -> onChangeChorus(norm)
                                        "MASTER_VOL" -> onChangeMasterVolume(norm * maxRange)
                                        else -> onChangeSlotVolume(selectedSlot.index, norm)
                                    }
                                },
                                onClickExpand = {
                                    onArmMidiLearn(activeKnob, selectedSlot.index)
                                }
                            )
                            TextButton(onClick = { expandedKnobId = null }) {
                                Text("VOLTAR PARA MESA", color = StagePalette.TextPrimary)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            LedMontageKnob(
                                label = "REVERB",
                                normalizedValue = reverbAmount.coerceIn(0f, 1f),
                                displayText = "${(reverbAmount * 100).toInt()}%",
                                sizeDp = 76,
                                onValueChange = onChangeReverb,
                                onClickExpand = {
                                    expandedKnobId = "REVERB"
                                    onArmMidiLearn("REVERB", selectedSlot.index)
                                }
                            )
                            LedMontageKnob(
                                label = "CHORUS",
                                normalizedValue = chorusAmount.coerceIn(0f, 1f),
                                displayText = "${(chorusAmount * 100).toInt()}%",
                                sizeDp = 76,
                                onValueChange = onChangeChorus,
                                onClickExpand = {
                                    expandedKnobId = "CHORUS"
                                    onArmMidiLearn("CHORUS", selectedSlot.index)
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            LedMontageKnob(
                                label = "VOL SLOT",
                                normalizedValue = selectedSlot.volume.coerceIn(0f, 1f),
                                displayText = "${(selectedSlot.volume * 100).toInt()}%",
                                sizeDp = 76,
                                onValueChange = { v -> onChangeSlotVolume(selectedSlot.index, v) },
                                onClickExpand = {
                                    expandedKnobId = "SLOT_VOL"
                                    onArmMidiLearn("SLOT_VOL", selectedSlot.index)
                                }
                            )
                            LedMontageKnob(
                                label = "VOL MASTER",
                                normalizedValue = (masterVolume / 1.25f).coerceIn(0f, 1f),
                                displayText = "${(masterVolume * 100).toInt()}%",
                                sizeDp = 76,
                                onValueChange = { v -> onChangeMasterVolume(v * 1.25f) },
                                onClickExpand = {
                                    expandedKnobId = "MASTER_VOL"
                                    onArmMidiLearn("MASTER_VOL", selectedSlot.index)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedMontageKnob(
    label: String,
    normalizedValue: Float,
    displayText: String,
    sizeDp: Int,
    onValueChange: (Float) -> Unit,
    onClickExpand: () -> Unit
) {
    val litLeds = (normalizedValue.coerceIn(0f, 1f) * 15).toInt()
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size((sizeDp + 24).dp)
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val totalLeds = 15
                val startAngle = 135f
                val sweepTotal = 270f
                val radius = size.minDimension / 2f - 6.dp.toPx()
                for (i in 0 until totalLeds) {
                    val angleDeg = startAngle + (sweepTotal * i / (totalLeds - 1))
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val cx = center.x + (radius * Math.cos(rad)).toFloat()
                    val cy = center.y + (radius * Math.sin(rad)).toFloat()
                    val active = i < litLeds
                    drawCircle(
                        color = if (active) Color(0xFF00E5FF) else Color(0x3378909C),
                        radius = if (active) 3.6.dp.toPx() else 2.6.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(cx, cy)
                    )
                }
            }
            Surface(
                onClick = onClickExpand,
                shape = androidx.compose.foundation.shape.CircleShape,
                color = StagePalette.SurfaceElevated,
                modifier = Modifier.size(sizeDp.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(displayText, color = StagePalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(label, color = StagePalette.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = normalizedValue.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            modifier = Modifier.width((sizeDp + 36).dp).height(22.dp)
        )
    }
}
