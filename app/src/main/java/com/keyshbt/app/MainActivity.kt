package com.keyshbt.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.data.MidiRule
import com.keyshbt.app.data.SoundFontRepository
import com.keyshbt.app.data.StageSlotState
import com.keyshbt.app.data.createDefaultScenes
import com.keyshbt.app.data.createDefaultSlots
import com.keyshbt.app.data.defaultLaunchkeyMk4Rules
import com.keyshbt.app.midi.MidiControllerManager
import com.keyshbt.app.ui.stage.KeysHbtStageScreen
import com.keyshbt.app.ui.theme.KeysHbtTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    private var midiManager: MidiControllerManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NativeAudioEngine.safeCall {
            NativeAudioEngine.nativeStartEngine(preferExclusive = true, preferredBufferFrames = 64)
        }

        setContent {
            KeysHbtTheme {
                val scope = rememberCoroutineScope()
                val mainHandler = remember { Handler(Looper.getMainLooper()) }

                var sampleRate by remember {
                    mutableIntStateOf(NativeAudioEngine.safeInt(48000) { NativeAudioEngine.nativeGetSampleRate() })
                }
                var bufferFrames by remember {
                    mutableIntStateOf(NativeAudioEngine.safeInt(64) { NativeAudioEngine.nativeGetBufferFrames() })
                }
                var latencyMs by remember {
                    mutableFloatStateOf(NativeAudioEngine.safeFloat(2.7f) { NativeAudioEngine.nativeGetEstimatedLatencyMs() })
                }
                var cpuLoad by remember { mutableFloatStateOf(0f) }
                var peakL by remember { mutableFloatStateOf(0f) }
                var peakR by remember { mutableFloatStateOf(0f) }
                var exclusiveMode by remember {
                    mutableStateOf(NativeAudioEngine.safeBool(false) { NativeAudioEngine.nativeIsExclusiveMode() })
                }

                var midiStatus by remember { mutableStateOf("Aguardando Novation Launchkey MK4 (USB-MIDI)") }
                var midiConnected by remember { mutableStateOf(false) }
                var lastMidiEvent by remember { mutableStateOf("MIDI READY") }

                var midiLearnArmed by remember { mutableStateOf(false) }
                var midiLearnAction by remember { mutableStateOf("SLOT_VOL") }
                var midiLearnSlot by remember { mutableIntStateOf(0) }
                val midiRules = remember { mutableStateListOf<MidiRule>().apply { addAll(defaultLaunchkeyMk4Rules()) } }

                val scenes = remember { createDefaultScenes() }
                var activeSceneIndex by remember { mutableIntStateOf(0) }

                val slots = remember { mutableStateListOf<StageSlotState>().apply { addAll(createDefaultSlots()) } }
                var selectedSlotIndex by remember { mutableIntStateOf(0) }

                val installedSoundFonts = remember {
                    mutableStateListOf<File>().apply { addAll(SoundFontRepository.listInstalledSoundFonts(this@MainActivity)) }
                }

                var masterVolume by remember { mutableFloatStateOf(0.85f) }
                var limiterEnabled by remember { mutableStateOf(true) }
                var reverbAmount by remember { mutableFloatStateOf(0.22f) }
                var chorusAmount by remember { mutableFloatStateOf(0.12f) }
                var masterEqLow by remember { mutableFloatStateOf(0f) }
                var masterEqHigh by remember { mutableFloatStateOf(0f) }
                var sustainDown by remember { mutableStateOf(false) }

                fun pushSlotToNative(slot: StageSlotState) {
                    NativeAudioEngine.safeCall {
                        NativeAudioEngine.nativeSetSlotEnabled(slot.index, slot.isEnabled)
                        NativeAudioEngine.nativeSetSlotSolo(slot.index, slot.isSolo)
                        NativeAudioEngine.nativeSetSlotVolume(slot.index, slot.volume)
                        NativeAudioEngine.nativeSetSlotPan(slot.index, slot.pan)
                        NativeAudioEngine.nativeSetSlotTranspose(slot.index, slot.transposeSemitones)
                        NativeAudioEngine.nativeSetSlotKeyRange(slot.index, slot.minNote, slot.maxNote)
                        NativeAudioEngine.nativeSetSlotVelocityCurve(slot.index, slot.velocityCurve)
                        NativeAudioEngine.nativeSetSlotParams(
                            slot.index,
                            slot.cutoff,
                            slot.resonance,
                            slot.attack,
                            slot.release,
                            slot.reverbSend,
                            slot.chorusSend,
                            slot.eqLow,
                            slot.eqHigh
                        )
                    }
                }

                fun assignSoundFont(slotIdx: Int, file: File) {
                    val safeIdx = slotIdx.coerceIn(0, slots.lastIndex)
                    scope.launch {
                        val loaded = withContext(Dispatchers.IO) {
                            NativeAudioEngine.safeBool(false) {
                                NativeAudioEngine.nativeLoadSoundFont(safeIdx, file.absolutePath, slots[safeIdx].presetIndex)
                            }
                        }
                        val pCount = NativeAudioEngine.safeInt(0) { NativeAudioEngine.nativeGetPresetCount(safeIdx) }
                        val pName = if (pCount > 0) {
                            NativeAudioEngine.safeString("Preset 1") { NativeAudioEngine.nativeGetPresetName(safeIdx, 0) }
                                .ifBlank { "Preset 1" }
                        } else {
                            if (loaded) "SF2 Loaded" else "Fallback Synth"
                        }
                        val updated = slots[safeIdx].copy(
                            sf2FileName = file.name,
                            sf2Path = file.absolutePath,
                            presetIndex = 0,
                            presetName = pName,
                            isEnabled = true
                        )
                        slots[safeIdx] = updated
                        pushSlotToNative(updated)
                    }
                }

                fun cyclePreset(slotIdx: Int, delta: Int) {
                    val safeIdx = slotIdx.coerceIn(0, slots.lastIndex)
                    val current = slots[safeIdx]
                    val count = NativeAudioEngine.safeInt(0) { NativeAudioEngine.nativeGetPresetCount(safeIdx) }
                    if (count > 0) {
                        val nextIdx = (current.presetIndex + delta + count) % count
                        NativeAudioEngine.safeCall {
                            NativeAudioEngine.nativeSelectPreset(safeIdx, nextIdx)
                        }
                        val nextName = NativeAudioEngine.safeString("Preset ${nextIdx + 1}") {
                            NativeAudioEngine.nativeGetPresetName(safeIdx, nextIdx)
                        }.ifBlank { "Preset ${nextIdx + 1}" }
                        slots[safeIdx] = current.copy(presetIndex = nextIdx, presetName = nextName)
                    } else {
                        val nextIdx = (current.presetIndex + delta).coerceAtLeast(0)
                        slots[safeIdx] = current.copy(presetIndex = nextIdx, presetName = "Bank Patch #${nextIdx + 1}")
                    }
                }

                fun applyScene(sceneIdx: Int) {
                    val target = scenes.getOrNull(sceneIdx) ?: return
                    activeSceneIndex = sceneIdx
                    target.slots.forEachIndexed { idx, presetSlot ->
                        if (idx < slots.size) {
                            val current = slots[idx]
                            val merged = current.copy(
                                title = presetSlot.title,
                                isEnabled = presetSlot.isEnabled,
                                isSolo = presetSlot.isSolo,
                                volume = presetSlot.volume,
                                pan = presetSlot.pan,
                                transposeSemitones = presetSlot.transposeSemitones,
                                minNote = presetSlot.minNote,
                                maxNote = presetSlot.maxNote,
                                velocityCurve = presetSlot.velocityCurve,
                                reverbSend = presetSlot.reverbSend,
                                chorusSend = presetSlot.chorusSend
                            )
                            slots[idx] = merged
                            pushSlotToNative(merged)
                        }
                    }
                }

                fun applyRuleValue(rule: MidiRule, isNoteOn: Boolean, value0To127: Int) {
                    val norm = (value0To127 / 127f).coerceIn(0f, 1f)
                    val sIdx = rule.targetSlot.coerceIn(0, slots.lastIndex)
                    when (rule.action) {
                        "SLOT_VOL" -> {
                            val updated = slots[sIdx].copy(volume = norm * 1.15f)
                            slots[sIdx] = updated
                            NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotVolume(sIdx, updated.volume) }
                        }
                        "SLOT_MUTE" -> {
                            if (isNoteOn && value0To127 >= 64) {
                                val updated = slots[sIdx].copy(isEnabled = !slots[sIdx].isEnabled)
                                slots[sIdx] = updated
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotEnabled(sIdx, updated.isEnabled) }
                            }
                        }
                        "SLOT_SOLO" -> {
                            if (isNoteOn && value0To127 >= 64) {
                                val updated = slots[sIdx].copy(isSolo = !slots[sIdx].isSolo)
                                slots[sIdx] = updated
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotSolo(sIdx, updated.isSolo) }
                            }
                        }
                        "SCENE_SELECT" -> {
                            if (isNoteOn && value0To127 >= 64) {
                                applyScene(rule.targetScene)
                            }
                        }
                        "MASTER_VOL" -> {
                            masterVolume = norm * 1.15f
                            NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetMasterVolume(masterVolume) }
                        }
                        "SUSTAIN" -> {
                            val down = value0To127 >= 64
                            sustainDown = down
                            NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSustain(down) }
                        }
                        "PANIC" -> {
                            if (isNoteOn && value0To127 >= 64) {
                                sustainDown = false
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeAllNotesOff() }
                            }
                        }
                    }
                }

                val sf2Picker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            val imported = withContext(Dispatchers.IO) {
                                SoundFontRepository.importSoundFontFromUri(this@MainActivity, uri)
                            }
                            if (imported != null) {
                                installedSoundFonts.clear()
                                installedSoundFonts.addAll(SoundFontRepository.listInstalledSoundFonts(this@MainActivity))
                                assignSoundFont(selectedSlotIndex, imported)
                            }
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    slots.forEach { pushSlotToNative(it) }
                    NativeAudioEngine.safeCall {
                        NativeAudioEngine.nativeSetMasterVolume(masterVolume)
                        NativeAudioEngine.nativeSetLimiterEnabled(limiterEnabled)
                        NativeAudioEngine.nativeSetReverbAmount(reverbAmount)
                        NativeAudioEngine.nativeSetChorusAmount(chorusAmount)
                        NativeAudioEngine.nativeSetMasterEq(masterEqLow, masterEqHigh)
                    }

                    val mgr = MidiControllerManager(
                        context = this@MainActivity,
                        onStatusChange = { status, connected ->
                            midiStatus = status
                            midiConnected = connected
                        },
                        onNoteOn = { note, ch, vel ->
                            lastMidiEvent = "N:$note V:$vel C${ch + 1}"
                            if (midiLearnArmed) {
                                midiRules.removeAll { it.controlType == "NOTE" && it.controlNumber == note }
                                midiRules += MidiRule(
                                    id = "note_${ch}_$note",
                                    controlType = "NOTE",
                                    controlNumber = note,
                                    channel = ch,
                                    action = midiLearnAction,
                                    targetSlot = midiLearnSlot
                                )
                                midiLearnArmed = false
                            }
                            val matching = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note }
                            if (matching.isNotEmpty()) {
                                matching.forEach { applyRuleValue(it, true, vel) }
                            } else {
                                for (s in slots.indices) {
                                    if (slots[s].isEnabled) {
                                        val idxCopy = s
                                        NativeAudioEngine.safeCall {
                                            NativeAudioEngine.nativeNoteOn(idxCopy, note, vel)
                                        }
                                    }
                                }
                            }
                        },
                        onNoteOff = { note, _ ->
                            val matching = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note }
                            if (matching.isNotEmpty()) {
                                matching.forEach { applyRuleValue(it, false, 0) }
                            } else {
                                for (s in slots.indices) {
                                    val idxCopy = s
                                    NativeAudioEngine.safeCall {
                                        NativeAudioEngine.nativeNoteOff(idxCopy, note)
                                    }
                                }
                            }
                        },
                        onControlChange = { cc, ch, value ->
                            lastMidiEvent = "CC:$cc V:$value C${ch + 1}"
                            if (midiLearnArmed && value > 8) {
                                midiRules.removeAll { it.controlType == "CC" && it.controlNumber == cc }
                                midiRules += MidiRule(
                                    id = "cc_${ch}_$cc",
                                    controlType = "CC",
                                    controlNumber = cc,
                                    channel = ch,
                                    action = midiLearnAction,
                                    targetSlot = midiLearnSlot
                                )
                                midiLearnArmed = false
                                return@MidiControllerManager
                            }
                            midiRules.filter { it.controlType == "CC" && it.controlNumber == cc }
                                .forEach { applyRuleValue(it, value >= 64, value) }
                        },
                        onPitchBend = { _, norm ->
                            NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetPitchBend(norm) }
                        },
                        onProgramChange = { program, _ ->
                            applyScene(program % scenes.size)
                        }
                    )
                    midiManager = mgr
                    mgr.start()
                }

                LaunchedEffect(Unit) {
                    while (true) {
                        delay(120L)
                        sampleRate = NativeAudioEngine.safeInt(sampleRate) { NativeAudioEngine.nativeGetSampleRate() }
                        bufferFrames = NativeAudioEngine.safeInt(bufferFrames) { NativeAudioEngine.nativeGetBufferFrames() }
                        latencyMs = NativeAudioEngine.safeFloat(latencyMs) { NativeAudioEngine.nativeGetEstimatedLatencyMs() }
                        cpuLoad = NativeAudioEngine.safeFloat(0f) { NativeAudioEngine.nativeGetCpuLoadPercent() }
                        peakL = NativeAudioEngine.safeFloat(0f) { NativeAudioEngine.nativeGetPeakLeft() }
                        peakR = NativeAudioEngine.safeFloat(0f) { NativeAudioEngine.nativeGetPeakRight() }
                        exclusiveMode = NativeAudioEngine.safeBool(exclusiveMode) { NativeAudioEngine.nativeIsExclusiveMode() }
                    }
                }

                KeysHbtStageScreen(
                    sampleRate = sampleRate,
                    bufferFrames = bufferFrames,
                    latencyMs = latencyMs,
                    cpuLoad = cpuLoad,
                    peakL = peakL,
                    peakR = peakR,
                    exclusiveMode = exclusiveMode,
                    midiStatus = midiStatus,
                    midiConnected = midiConnected,
                    lastMidiEvent = lastMidiEvent,
                    midiLearnArmed = midiLearnArmed,
                    midiLearnAction = midiLearnAction,
                    midiLearnSlot = midiLearnSlot,
                    midiRules = midiRules.toList(),
                    scenes = scenes,
                    activeSceneIndex = activeSceneIndex,
                    slots = slots.toList(),
                    selectedSlotIndex = selectedSlotIndex,
                    installedSoundFonts = installedSoundFonts.toList(),
                    masterVolume = masterVolume,
                    limiterEnabled = limiterEnabled,
                    reverbAmount = reverbAmount,
                    chorusAmount = chorusAmount,
                    masterEqLow = masterEqLow,
                    masterEqHigh = masterEqHigh,
                    sustainDown = sustainDown,
                    onPanic = {
                        sustainDown = false
                        lastMidiEvent = "PANIC ALL OFF"
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeAllNotesOff() }
                    },
                    onRefreshMidi = {
                        mainHandler.post { midiManager?.refreshDevices() }
                    },
                    onSelectScene = { applyScene(it) },
                    onSelectSlot = { selectedSlotIndex = it.coerceIn(0, slots.lastIndex) },
                    onToggleMute = { idx ->
                        val nextEnabled = !slots[idx].isEnabled
                        slots[idx] = slots[idx].copy(isEnabled = nextEnabled)
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotEnabled(idx, nextEnabled) }
                    },
                    onToggleSolo = { idx ->
                        val nextSolo = !slots[idx].isSolo
                        slots[idx] = slots[idx].copy(isSolo = nextSolo)
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotSolo(idx, nextSolo) }
                    },
                    onChangeSlotVolume = { idx, vol ->
                        slots[idx] = slots[idx].copy(volume = vol)
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotVolume(idx, vol) }
                    },
                    onChangeSlotPan = { idx, pan ->
                        slots[idx] = slots[idx].copy(pan = pan)
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotPan(idx, pan) }
                    },
                    onChangeSlotTranspose = { idx, semi ->
                        val clamped = semi.coerceIn(-24, 24)
                        slots[idx] = slots[idx].copy(transposeSemitones = clamped)
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotTranspose(idx, clamped) }
                    },
                    onChangeSlotRange = { idx, lo, hi ->
                        slots[idx] = slots[idx].copy(minNote = lo, maxNote = hi)
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotKeyRange(idx, lo, hi) }
                    },
                    onChangeSlotVelocityCurve = { idx, curve ->
                        slots[idx] = slots[idx].copy(velocityCurve = curve)
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotVelocityCurve(idx, curve) }
                    },
                    onChangeSlotParams = { idx, cut, res, att, rel, rSend, cSend, eqL, eqH ->
                        slots[idx] = slots[idx].copy(
                            cutoff = cut,
                            resonance = res,
                            attack = att,
                            release = rel,
                            reverbSend = rSend,
                            chorusSend = cSend,
                            eqLow = eqL,
                            eqHigh = eqH
                        )
                        NativeAudioEngine.safeCall {
                            NativeAudioEngine.nativeSetSlotParams(idx, cut, res, att, rel, rSend, cSend, eqL, eqH)
                        }
                    },
                    onImportSoundFont = { sf2Picker.launch(arrayOf("*/*")) },
                    onAssignSoundFontToSlot = { idx, file -> assignSoundFont(idx, file) },
                    onCycleSlotPreset = { idx, delta -> cyclePreset(idx, delta) },
                    onArmMidiLearn = { action, slotIdx ->
                        midiLearnAction = action
                        midiLearnSlot = slotIdx
                        midiLearnArmed = true
                    },
                    onCancelMidiLearn = { midiLearnArmed = false },
                    onDeleteMidiRule = { ruleId -> midiRules.removeAll { it.id == ruleId } },
                    onChangeMasterVolume = { vol ->
                        masterVolume = vol
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetMasterVolume(vol) }
                    },
                    onToggleLimiter = { enabled ->
                        limiterEnabled = enabled
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetLimiterEnabled(enabled) }
                    },
                    onChangeReverb = { amt ->
                        reverbAmount = amt
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetReverbAmount(amt) }
                    },
                    onChangeChorus = { amt ->
                        chorusAmount = amt
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetChorusAmount(amt) }
                    },
                    onChangeMasterEq = { low, high ->
                        masterEqLow = low
                        masterEqHigh = high
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetMasterEq(low, high) }
                    },
                    onToggleSustain = {
                        val next = !sustainDown
                        sustainDown = next
                        NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSustain(next) }
                    },
                    onPlayNoteOn = { note, vel ->
                        val slot = slots[selectedSlotIndex]
                        NativeAudioEngine.safeCall {
                            NativeAudioEngine.nativeNoteOn(slot.index, note, vel)
                        }
                    },
                    onPlayNoteOff = { note ->
                        val slot = slots[selectedSlotIndex]
                        NativeAudioEngine.safeCall {
                            NativeAudioEngine.nativeNoteOff(slot.index, note)
                        }
                    },
                    onRestartAudioEngine = { excl, frames ->
                        NativeAudioEngine.safeCall {
                            NativeAudioEngine.nativeStopEngine()
                            NativeAudioEngine.nativeStartEngine(excl, frames)
                        }
                        slots.forEach { pushSlotToNative(it) }
                    }
                ,
                onStartSlotVolumeLearn = { idx ->
                    uiState = uiState.copy(
                        activeMidiLearnTarget = "SLOT_${idx}_VOLUME",
                        lastMidiEvent = "Aguardando CC para VOL Slot ${idx + 1}..."
                    )
                },
                onClearSlotVolumeCc = { idx ->
                    val updated = uiState.slotVolumeCcMappings.toMutableMap().apply { remove(idx) }
                    uiState = uiState.copy(
                        slotVolumeCcMappings = updated,
                        lastMidiEvent = "CC removido do VOL Slot ${idx + 1}"
                    )
                },
                onOpenSoundfontLibraryForSlot = { idx ->
                    uiState = uiState.copy(
                        activeSlotIndex = idx,
                        soundfontLibrarySlotIndex = idx
                    )
                },
                onCloseSoundfontLibrary = {
                    uiState = uiState.copy(soundfontLibrarySlotIndex = null)
                },
                onSelectDownloadedSoundfont = { slotIdx, filePath, displayName ->
                    NativeAudioEngine.safeCall {
                        NativeAudioEngine.nativeLoadSoundfont(slotIdx, filePath)
                    }
                    val nextSlots = uiState.slots.map { slot ->
                        if (slot.index == slotIdx) {
                            slot.copy(
                                name = displayName,
                                soundfontName = filePath.substringAfterLast("/"),
                                presetName = displayName
                            )
                        } else {
                            slot
                        }
                    }
                    uiState = uiState.copy(
                        activeSlotIndex = slotIdx,
                        slots = nextSlots,
                        soundfontLibrarySlotIndex = null,
                        lastMidiEvent = "Timbre carregado: $displayName"
                    )
                }
            )
            }
        }
    }

    override fun onDestroy() {
        midiManager?.stop()
        midiManager = null
        NativeAudioEngine.safeCall { NativeAudioEngine.nativeStopEngine() }
        super.onDestroy()
    }
}
