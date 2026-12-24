package com.keyshbt.app.midi

import android.content.Context
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.settings.audio_midi.MidiHardwareBridge
import com.keyshbt.app.settings.audio_midi.MidiMappingStore
import com.keyshbt.app.settings.audio_midi.MidiMappingRule
import com.keyshbt.app.piano.AudioEngineAdapter
import com.keyshbt.app.piano.PianoAudioPlayer
import java.util.concurrent.ConcurrentHashMap

data class MidiCcBinding(
    val cc: Int = 0,
    val target: String = ""
)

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
        val normalized = value.coerceIn(0, 127) / 127f
        val rule = cachedRules.firstOrNull {
            it.messageType.equals("CC", ignoreCase = true) &&
                it.channel == channel.coerceIn(0, 15) &&
                it.data1 == cc.coerceIn(0, 127)
        } ?: return

        val activeSlot = MidiHardwareBridge.activeSlotIndex.coerceIn(0, 7)
        if (rule.targetKey == "slot_next" || rule.targetKey == "slot_prev" || rule.targetKey == "panic") {
            val pressed = value >= 64
            val gateKey = "${rule.targetKey}:$channel"
            val wasPressed = gateStates.put(gateKey, pressed) ?: false
            if (!pressed || wasPressed) return
        }
        when {
            rule.targetKey.startsWith("fader_") -> {
                val slot = rule.targetKey.substringAfter("fader_").toIntOrNull() ?: return
                if (slot in 0..7) NativeAudioEngine.safeCall {
                    NativeAudioEngine.nativeSetSlotVolume(slot, normalized)
                }
            }
            rule.targetKey.startsWith("knob_") && rule.targetKey.endsWith("_toggle") -> {
                NativeAudioEngine.safeCall {
                    NativeAudioEngine.nativeSetSlotEnabled(activeSlot, value >= 64)
                }
            }
            rule.targetKey == "knob_0" -> setPartParam(activeSlot, 0, 0.05f + normalized * 0.95f)
            rule.targetKey == "knob_1" -> setPartParam(activeSlot, 1, normalized)
            rule.targetKey == "knob_2" -> setPartParam(activeSlot, 2, normalized)
            rule.targetKey == "knob_3" -> setPartParam(activeSlot, 3, normalized)
            rule.targetKey == "knob_4" -> setPartParam(activeSlot, 4, normalized)
            rule.targetKey == "knob_5" -> setPartParam(activeSlot, 5, normalized)
            rule.targetKey == "knob_6" -> setPartParam(activeSlot, 6, normalized * 2f - 1f)
            rule.targetKey == "knob_7" -> setPartParam(activeSlot, 7, normalized)
            rule.targetKey == "slot_next" -> MidiHardwareBridge.setActiveSlot(context, (activeSlot + 1) % 8)
            rule.targetKey == "slot_prev" -> MidiHardwareBridge.setActiveSlot(context, (activeSlot + 7) % 8)
            rule.targetKey == "panic" -> AudioEngineAdapter.allNotesOff(fallback)
        }
    }

    private fun setPartParam(slot: Int, parameter: Int, value: Float) {
        NativeAudioEngine.safeCall {
            NativeAudioEngine.nativeSetSlotParam(slot, parameter, value)
        }
    }
}
