package com.keyshbt.app.midi

import android.content.Context
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.settings.audio_midi.MidiHardwareBridge
import com.keyshbt.app.settings.audio_midi.MidiMappingStore
import com.keyshbt.app.settings.audio_midi.MidiMappingRule
import com.keyshbt.app.piano.AudioEngineAdapter
import com.keyshbt.app.piano.PianoAudioPlayer
import java.util.concurrent.ConcurrentHashMap

object MidiControllerManager {
    private val gateStates = ConcurrentHashMap<String, Boolean>()
    @Volatile private var cachedRules: List<MidiMappingRule> = emptyList()

    fun load(context: Context) {
        cachedRules = MidiMappingStore.loadRules(context)
        gateStates.clear()
    }

    fun handleIncomingCc(
        context: Context,
        channel: Int,
        cc: Int,
        value: Int,
        fallback: PianoAudioPlayer
    ) {
        val rule = findRule("CC", channel, cc) ?: return
        val pressed = value.coerceIn(0, 127) >= 64
        if (isGateAction(rule.targetKey)) {
            val key = "${rule.targetKey}:$channel"
            val wasPressed = gateStates.put(key, pressed) ?: false
            if (!pressed || wasPressed) return
        }
        applyRule(context, rule, value, fallback)
    }

    fun handleIncomingNote(
        context: Context,
        channel: Int,
        note: Int,
        velocity: Int,
        noteOn: Boolean,
        fallback: PianoAudioPlayer
    ): Boolean {
        val rule = findRule("NOTE", channel, note) ?: return false
        if (!noteOn) {
            if (isGateAction(rule.targetKey)) {
                gateStates["${rule.targetKey}:$channel"] = false
            }
            return true
        }
        if (isGateAction(rule.targetKey)) {
            val key = "${rule.targetKey}:$channel"
            val wasPressed = gateStates.put(key, true) ?: false
            if (wasPressed) return true
        }
        applyRule(context, rule, velocity, fallback)
        return true
    }

    private fun findRule(type: String, channel: Int, data1: Int): MidiMappingRule? =
        cachedRules.firstOrNull {
            it.messageType.equals(type, ignoreCase = true) &&
                it.channel == channel.coerceIn(0, 15) &&
                it.data1 == data1.coerceIn(0, 127)
        }

    private fun isGateAction(target: String): Boolean =
        target == "slot_next" || target == "slot_prev" || target == "panic"

    private fun applyRule(context: Context, rule: MidiMappingRule, rawValue: Int, fallback: PianoAudioPlayer) {
        val value = rawValue.coerceIn(0, 127)
        val normalized = value / 127f
        val activeSlot = MidiHardwareBridge.activeSlotIndex.coerceIn(0, 7)
        when {
            rule.targetKey.startsWith("fader_") -> {
                val slot = rule.targetKey.substringAfter("fader_").toIntOrNull() ?: return
                if (slot in 0..7) AudioEngineAdapter.setSlotVolume(slot, normalized, fallback, slot == activeSlot)
            }
            rule.targetKey.startsWith("knob_") && rule.targetKey.endsWith("_toggle") -> {
                NativeAudioEngine.safeCall {
                    NativeAudioEngine.nativeSetSlotEnabled(activeSlot, value >= 64)
                }
            }
            rule.targetKey == "knob_0" -> setPartParam(activeSlot, 0, 0.05f + normalized * 0.95f, fallback)
            rule.targetKey == "knob_1" -> setPartParam(activeSlot, 1, normalized, fallback)
            rule.targetKey == "knob_2" -> setPartParam(activeSlot, 2, normalized, fallback)
            rule.targetKey == "knob_3" -> setPartParam(activeSlot, 3, normalized, fallback)
            rule.targetKey == "knob_4" -> setPartParam(activeSlot, 4, normalized, fallback)
            rule.targetKey == "knob_5" -> setPartParam(activeSlot, 5, normalized, fallback)
            rule.targetKey == "knob_6" -> setPartParam(activeSlot, 6, normalized * 2f - 1f, fallback)
            rule.targetKey == "knob_7" -> setPartParam(activeSlot, 7, normalized, fallback)
            rule.targetKey == "slot_next" -> MidiHardwareBridge.setActiveSlot(context, (activeSlot + 1) % 8)
            rule.targetKey == "slot_prev" -> MidiHardwareBridge.setActiveSlot(context, (activeSlot + 7) % 8)
            rule.targetKey == "panic" -> AudioEngineAdapter.allNotesOff(fallback)
        }
    }

    private fun setPartParam(slot: Int, parameter: Int, value: Float, fallback: PianoAudioPlayer) {
        if (parameter == 0) fallback.brightness = value.coerceIn(0f, 1f)
        if (parameter == 7) fallback.setSlotExpression(slot, value)
        NativeAudioEngine.safeCall {
            NativeAudioEngine.nativeSetSlotParam(slot, parameter, value)
        }
    }
}
