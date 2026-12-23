package com.keyshbt.app.settings.audio_midi
import android.media.midi.MidiDevice
import android.media.midi.MidiReceiver

import android.content.Context
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject

data class MidiEndpointItem(
    val id: String,
    val name: String,
    val isConnected: Boolean = true
)

enum class MappableTarget(val label: String, val key: String) {
    KNOB_0("Knob 1", "knob_0"),
    KNOB_1("Knob 2", "knob_1"),
    KNOB_2("Knob 3", "knob_2"),
    KNOB_3("Knob 4", "knob_3"),
    KNOB_4("Knob 5", "knob_4"),
    KNOB_5("Knob 6", "knob_5"),
    KNOB_6("Knob 7", "knob_6"),
    KNOB_7("Knob 8", "knob_7"),
    KNOB_0_TOGGLE("Knob 1 ON/OFF", "knob_0_toggle"),
    KNOB_1_TOGGLE("Knob 2 ON/OFF", "knob_1_toggle"),
    KNOB_2_TOGGLE("Knob 3 ON/OFF", "knob_2_toggle"),
    KNOB_3_TOGGLE("Knob 4 ON/OFF", "knob_3_toggle"),
    KNOB_4_TOGGLE("Knob 5 ON/OFF", "knob_4_toggle"),
    KNOB_5_TOGGLE("Knob 6 ON/OFF", "knob_5_toggle"),
    KNOB_6_TOGGLE("Knob 7 ON/OFF", "knob_6_toggle"),
    KNOB_7_TOGGLE("Knob 8 ON/OFF", "knob_7_toggle"),
    FADER_0("Fader 1", "fader_0"),
    FADER_1("Fader 2", "fader_1"),
    FADER_2("Fader 3", "fader_2"),
    FADER_3("Fader 4", "fader_3"),
    FADER_4("Fader 5", "fader_4"),
    FADER_5("Fader 6", "fader_5"),
    FADER_6("Fader 7", "fader_6"),
    FADER_7("Fader 8", "fader_7"),
    SLOT_NEXT("Próximo Timbre", "slot_next"),
    SLOT_PREV("Timbre Anterior", "slot_prev"),
    PANIC("Panic (All Notes Off)", "panic")
}

data class MidiMappingRule(
    val targetKey: String,
    val messageType: String,
    val channel: Int,
    val data1: Int
)

object MidiMappingStore {
    private const val PREFS = "keys_hbt_midi_mappings"
    private const val KEY_RULES = "rules_json"
    private const val KEY_SELECTED_MIDI = "selected_midi_id"

    fun loadSelectedMidiId(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SELECTED_MIDI, null)

    fun saveSelectedMidiId(context: Context, id: String?) {
        val ed = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (id == null) ed.remove(KEY_SELECTED_MIDI) else ed.putString(KEY_SELECTED_MIDI, id)
        ed.apply()
    }

    fun loadRules(context: Context): List<MidiMappingRule> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_RULES, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        MidiMappingRule(
                            targetKey = o.optString("targetKey"),
                            messageType = o.optString("messageType", "CC"),
                            channel = o.optInt("channel", 0),
                            data1 = o.optInt("data1", 0)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveRule(context: Context, rule: MidiMappingRule) {
        val current = loadRules(context).filterNot { it.targetKey == rule.targetKey } + rule
        persist(context, current)
    }

    fun removeRule(context: Context, targetKey: String) {
        val current = loadRules(context).filterNot { it.targetKey == targetKey }
        persist(context, current)
    }

    private fun persist(context: Context, rules: List<MidiMappingRule>) {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("targetKey", r.targetKey)
                    put("messageType", r.messageType)
                    put("channel", r.channel)
                    put("data1", r.data1)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_RULES, arr.toString()).apply()
    }
}

object MidiLearnState {
    @Volatile private var targetKey: String? = null
    @Volatile private var onCaptured: ((MidiMappingRule) -> Unit)? = null

    @Synchronized
    fun begin(target: String, callback: (MidiMappingRule) -> Unit) {
        targetKey = target
        onCaptured = callback
    }

    @Synchronized
    fun cancel() {
        targetKey = null
        onCaptured = null
    }

    @Synchronized
    fun capture(channel: Int, cc: Int): Boolean {
        val target = targetKey ?: return false
        val callback = onCaptured
        targetKey = null
        onCaptured = null
        callback?.invoke(MidiMappingRule(target, "CC", channel.coerceIn(0, 15), cc.coerceIn(0, 127)))
        return true
    }

    fun isLearning(): Boolean = targetKey != null
}

object MidiDeviceHub {
    fun listDevices(context: Context): List<MidiEndpointItem> {
        val manager = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager ?: return emptyList()
        val infos: List<MidiDeviceInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            @Suppress("UNCHECKED_CAST")
            (manager.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM) as? Collection<MidiDeviceInfo>)
                ?.toList().orEmpty()
        } else {
            @Suppress("DEPRECATION")
            manager.devices?.toList().orEmpty()
        }
        return infos.map { info ->
            val name = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
                ?: info.properties.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
                ?: "Controlador MIDI #${info.id}"
            MidiEndpointItem(id = info.id.toString(), name = name, isConnected = true)
        }
    }

    fun registerHotPlugCallback(
        context: Context,
        onChanged: (List<MidiEndpointItem>) -> Unit
    ): (() -> Unit)? {
        val manager = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager ?: return null
        val handler = Handler(Looper.getMainLooper())
        val cb = object : MidiManager.DeviceCallback() {
            override fun onDeviceAdded(device: MidiDeviceInfo?) {
                onChanged(listDevices(context))
            }
            override fun onDeviceRemoved(device: MidiDeviceInfo?) {
                onChanged(listDevices(context))
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            manager.registerDeviceCallback(MidiManager.TRANSPORT_MIDI_BYTE_STREAM, { r -> handler.post(r) }, cb)
        } else {
            @Suppress("DEPRECATION")
            manager.registerDeviceCallback(cb, handler)
        }
        return { runCatching { manager.unregisterDeviceCallback(cb) } }
    }
}

object MidiInputBridge {
    private var openDevice: MidiDevice? = null
    private var activeDeviceId: String? = null

    fun connect(
        context: Context,
        preferredId: String? = null,
        onNoteOn: (note: Int, velocity: Float) -> Unit,
        onNoteOff: (note: Int) -> Unit,
        onSustain: ((Boolean) -> Unit)? = null
    ) {
        // Temporariamente desativado para destravar o build; reconectar após validar o APK
    }

    fun disconnect() {
        runCatching { openDevice?.close() }
        openDevice = null
        activeDeviceId = null
    }
}
