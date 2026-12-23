package com.keyshbt.app.midi

import android.content.Context
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.settings.audio_midi.MidiHardwareBridge
import com.keyshbt.app.settings.audio_midi.MidiMappingStore

data class MidiCcBinding(
    val cc: Int = 0,
    val target: String = ""
)

object MidiControllerManager {
    private data class PartParams(
        var cutoff: Float = 1f,
        var resonance: Float = 0f,
        var attack: Float = 0f,
        var release: Float = 0f,
        var reverbSend: Float = 0.15f,
        var chorusSend: Float = 0.05f,
        var pan: Float = 0f,
        var expression: Float = 1f
    )

    private val partParams = Array(8) { PartParams() }

    fun load(context: Context) {
        MidiMappingStore.loadRules(context)
    }

    fun handleIncomingCc(context: Context, channel: Int, cc: Int, value: Int) {
        val normalized = value.coerceIn(0, 127) / 127f
        val rule = MidiMappingStore.loadRules(context).firstOrNull {
            it.messageType.equals("CC", ignoreCase = true) &&
                it.channel == channel.coerceIn(0, 15) &&
                it.data1 == cc.coerceIn(0, 127)
        } ?: return

        val activeSlot = MidiHardwareBridge.activeSlotIndex.coerceIn(0, 7)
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
            rule.targetKey == "knob_0" -> {
                partParams[activeSlot].cutoff = 0.05f + normalized * 0.95f
                applyPartParams(activeSlot)
            }
            rule.targetKey == "knob_1" -> {
                partParams[activeSlot].resonance = normalized
                applyPartParams(activeSlot)
            }
            rule.targetKey == "knob_2" -> {
                partParams[activeSlot].attack = normalized
                applyPartParams(activeSlot)
            }
            rule.targetKey == "knob_3" -> {
                partParams[activeSlot].release = normalized
                applyPartParams(activeSlot)
            }
            rule.targetKey == "knob_4" -> {
                partParams[activeSlot].reverbSend = normalized
                applyPartParams(activeSlot)
            }
            rule.targetKey == "knob_5" -> {
                partParams[activeSlot].chorusSend = normalized
                applyPartParams(activeSlot)
            }
            rule.targetKey == "knob_6" -> {
                partParams[activeSlot].pan = normalized * 2f - 1f
                NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotPan(activeSlot, partParams[activeSlot].pan) }
            }
            rule.targetKey == "knob_7" -> {
                partParams[activeSlot].expression = normalized
                NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotExpression(activeSlot, normalized) }
            }
            rule.targetKey == "slot_next" -> MidiHardwareBridge.setActiveSlot((activeSlot + 1) % 8)
            rule.targetKey == "slot_prev" -> MidiHardwareBridge.setActiveSlot((activeSlot + 7) % 8)
            rule.targetKey == "panic" -> NativeAudioEngine.safeCall { NativeAudioEngine.nativeAllNotesOff() }
        }
    }

    private fun applyPartParams(slot: Int) {
        val p = partParams[slot]
        NativeAudioEngine.safeCall {
            NativeAudioEngine.nativeSetSlotParams(
                slot, p.cutoff, p.resonance, p.attack, p.release,
                p.reverbSend, p.chorusSend, 0f, 0f
            )
        }
    }
}
