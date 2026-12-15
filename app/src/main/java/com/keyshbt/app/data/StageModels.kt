package com.keyshbt.app.data

data class StageSlotState(
    val index: Int,
    val title: String,
    val sf2FileName: String = "Internal Live Synth",
    val sf2Path: String = "",
    val presetIndex: Int = 0,
    val presetName: String = "Init Patch",
    val isEnabled: Boolean = index < 2,
    val isSolo: Boolean = false,
    val volume: Float = if (index == 0) 0.85f else 0.70f,
    val pan: Float = 0f,
    val transposeSemitones: Int = 0,
    val minNote: Int = 0,
    val maxNote: Int = 127,
    val velocityCurve: Int = 1, // 0=Soft, 1=Linear, 2=Hard, 3=Fixed100
    val cutoff: Float = 1.0f,
    val resonance: Float = 0.0f,
    val attack: Float = 0.0f,
    val release: Float = 0.0f,
    val reverbSend: Float = 0.18f,
    val chorusSend: Float = 0.08f,
    val eqLow: Float = 0f,
    val eqHigh: Float = 0f,
    val activeActivity: Long = 0L
) {
    val rangeLabel: String
        get() = "${midiNoteToName(minNote)} - ${midiNoteToName(maxNote)}"
}

data class StageScenePreset(
    val id: Int,
    val name: String,
    val padLabel: String,
    val soundfontLibrarySlotIndex: Int? = null,
    val slots: List<StageSlotState>
)

data class MidiRule(
    val id: String,
    val controlType: String, // "CC" or "NOTE"
    val controlNumber: Int,
    val channel: Int,
    val action: String, // "SLOT_VOL", "SLOT_MUTE", "SLOT_SOLO", "SCENE_SELECT", "MASTER_VOL", "SUSTAIN", "PANIC"
    val targetSlot: Int = 0,
    val targetScene: Int = 0,
    val label: String = ""
)

enum class StageTab(val label: String) {
    MIXER("MIXER"),
    LAYERS("LAYERS"),
    MIDI_LEARN("MIDI LEARN"),
    SETLIST("SETLIST"),
    DSP_FX("DSP / FX"),
    SETTINGS("SETTINGS")
}

fun midiNoteToName(note: Int): String {
    val clamped = note.coerceIn(0, 127)
    val names = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    val octave = (clamped / 12) - 1
    return "${names[clamped % 12]}$octave"
}

fun defaultLaunchkeyMk4Rules(): List<MidiRule> {
    val rules = mutableListOf<MidiRule>()
    // Launchkey MK4 faders commonly send CC 21..28 or 41..48; bind common CC ranges cleanly
    for (i in 0 until 8) {
        rules += MidiRule(
            id = "fader_21_$i",
            controlType = "CC",
            controlNumber = 21 + i,
            channel = -1,
            action = "SLOT_VOL",
            targetSlot = i,
            label = "Fader ${i + 1} -> Slot ${i + 1} Vol"
        )
        rules += MidiRule(
            id = "fader_41_$i",
            controlType = "CC",
            controlNumber = 41 + i,
            channel = -1,
            action = "SLOT_VOL",
            targetSlot = i,
            label = "MK4 Fader ${i + 1} -> Slot ${i + 1} Vol"
        )
    }
    rules += MidiRule(
        id = "sustain_64",
        controlType = "CC",
        controlNumber = 64,
        channel = -1,
        action = "SUSTAIN",
        label = "Pedal Sustain (CC 64)"
    )
    return rules
}

fun createDefaultSlots(): List<StageSlotState> = listOf(
    StageSlotState(0, "GRAND PIANO", "ConcertGrand.sf2", presetName = "Stage Grand", isEnabled = true, volume = 0.88f, reverbSend = 0.22f, chorusSend = 0.05f),
    StageSlotState(1, "WARM PAD", "AmbientPad.sf2", presetName = "Lush Pad", isEnabled = true, volume = 0.65f, reverbSend = 0.45f, chorusSend = 0.30f),
    StageSlotState(2, "ORCH STRINGS", "SymphonyStrings.sf2", presetName = "Marcato Strings", isEnabled = false, volume = 0.72f, reverbSend = 0.35f),
    StageSlotState(3, "HAMMOND B3", "VintageOrgan.sf2", presetName = "Drawbar B3", isEnabled = false, volume = 0.75f, chorusSend = 0.25f),
    StageSlotState(4, "FM RHODES", "DX7Rhodes.sf2", presetName = "Classic E.Piano", isEnabled = false, volume = 0.75f, chorusSend = 0.15f),
    StageSlotState(5, "BRASS SECTION", "PowerBrass.sf2", presetName = "Section Brass", isEnabled = false, volume = 0.78f, minNote = 48, maxNote = 108),
    StageSlotState(6, "SUB BASS", "AnalogBass.sf2", presetName = "Deep Sub", isEnabled = false, volume = 0.80f, minNote = 24, maxNote = 59),
    StageSlotState(7, "ANALOG LEAD", "SynthLead.sf2", presetName = "Saw Lead", isEnabled = false, volume = 0.74f, minNote = 60, maxNote = 108)
)

fun createDefaultScenes(): List<StageScenePreset> {
    val base = createDefaultSlots()
    return listOf(
        StageScenePreset(
            0,
            "SCENE 01: PIANO + PAD + STRINGS",
            "1:PIANO",
            base.mapIndexed { idx, s ->
                s.copy(isEnabled = idx in listOf(0, 1, 2), isSolo = false)
            }
        ),
        StageScenePreset(
            1,
            "SCENE 02: WORSHIP OPENING",
            "2:PAD",
            base.mapIndexed { idx, s ->
                s.copy(isEnabled = idx in listOf(0, 1), isSolo = false)
            }
        ),
        StageScenePreset(
            2,
            "SCENE 03: STRINGS & CHOIR",
            "3:STRINGS",
            base.mapIndexed { idx, s ->
                s.copy(isEnabled = idx in listOf(1, 2), isSolo = false)
            }
        ),
        StageScenePreset(
            3,
            "SCENE 04: VINTAGE ORGAN & RHODES",
            "4:ORGAN",
            base.mapIndexed { idx, s ->
                s.copy(isEnabled = idx in listOf(3, 4), isSolo = false)
            }
        ),
        StageScenePreset(
            4,
            "SCENE 05: BRASS & LEAD POWER",
            "5:BRASS",
            base.mapIndexed { idx, s ->
                s.copy(isEnabled = idx in listOf(5, 7), isSolo = false)
            }
        ),
        StageScenePreset(
            5,
            "SCENE 06: SPLIT BASS + PIANO",
            "6:SPLIT",
            base.mapIndexed { idx, s ->
                when (idx) {
                    6 -> s.copy(isEnabled = true, minNote = 24, maxNote = 59, volume = 0.85f)
                    0 -> s.copy(isEnabled = true, minNote = 60, maxNote = 108, volume = 0.85f)
                    else -> s.copy(isEnabled = false)
                }
            }
        ),
        StageScenePreset(
            6,
            "SCENE 07: SOLO CONCERT GRAND",
            "7:SOLO",
            base.mapIndexed { idx, s ->
                s.copy(isEnabled = idx == 0, minNote = 0, maxNote = 127, volume = 0.92f)
            }
        ),
        StageScenePreset(
            7,
            "SCENE 08: AMBIENT WASH",
            "8:AMBIENT",
            base.mapIndexed { idx, s ->
                s.copy(isEnabled = idx in listOf(1, 2), reverbSend = 0.65f, chorusSend = 0.45f)
            }
        )
    )
}
