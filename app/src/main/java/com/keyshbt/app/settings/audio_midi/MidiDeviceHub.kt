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
    KNOB_0_TOGGLE("Knob 1 ON/OFF", "knob_0_toggle"),
    KNOB_1_TOGGLE("Knob 2 ON/OFF", "knob_1_toggle"),
    KNOB_2_TOGGLE("Knob 3 ON/OFF", "knob_2_toggle"),
    KNOB_3_TOGGLE("Knob 4 ON/OFF", "knob_3_toggle"),
    FADER_0("Fader 1", "fader_0"),
    FADER_1("Fader 2", "fader_1"),
    FADER_2("Fader 3", "fader_2"),
    FADER_3("Fader 4", "fader_3"),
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
    private var receiver: MidiReceiver? = null
    private var activeDeviceId: String? = null

    fun connect(
        context: Context,
        preferredId: String? = null,
        onNoteOn: (note: Int, velocity: Float) -> Unit,
        onNoteOff: (note: Int) -> Unit,
        onSustain: ((Boolean) -> Unit)? = null
    ) {
        val manager = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager ?: return
        val selectedId = preferredId ?: MidiMappingStore.loadSelectedMidiId(context)
        val infos: List<MidiDeviceInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            manager.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM).toList()
        } else {
            @Suppress("DEPRECATION")
            manager.devices?.toList() ?: emptyList()
        }
        val target = infos.firstOrNull { info ->
            info.ports.any { it.type == MidiDeviceInfo.PortInfo.TYPE_INPUT } &&
                (selectedId == null || info.id.toString() == selectedId)
        } ?: infos.firstOrNull { info ->
            info.ports.any { it.type == MidiDeviceInfo.PortInfo.TYPE_INPUT }
        } ?: return

        val targetId = target.id.toString()
        if (openDevice != null && activeDeviceId == targetId) return
        disconnect()
        activeDeviceId = targetId

        val parserReceiver = object : MidiReceiver() {
            private var runningStatus = 0
            private var expectedLen = 0
            private val msgBuf = ByteArray(3)
            private var msgIdx = 0

            override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
                val end = offset + count
                var i = offset
                while (i < end) {
                    val b = msg[i].toInt() and 0xFF
                    i++
                    if (b >= 0xF8) {
                        continue // real-time
                    }
                    if ((b and 0x80) != 0) {
                        if (b < 0xF0) {
                            runningStatus = b
                            msgIdx = 0
                            expectedLen = when (b and 0xF0) {
                                0xC0, 0xD0 -> 1
                                else -> 2
                            }
                        } else {
                            runningStatus = 0
                            expectedLen = 0
                            msgIdx = 0
                        }
                        continue
                    }
                    if (runningStatus == 0 || expectedLen == 0) continue
                    msgBuf[msgIdx++] = b.toByte()
                    if (msgIdx == expectedLen) {
                        dispatch(runningStatus, msgBuf[0].toInt() and 0x7F, if (expectedLen > 1) msgBuf[1].toInt() and 0x7F else 0)
                        msgIdx = 0
                    }
                }
            }

            private fun dispatch(status: Int, d1: Int, d2: Int) {
                val cmd = status and 0xF0
                when (cmd) {
                    0x90 -> if (d2 > 0) onNoteOn(d1, (d2 / 127f).coerceIn(0.05f, 1f)) else onNoteOff(d1)
                    0x80 -> onNoteOff(d1)
                    0xB0 -> if (d1 == 64) onSustain?.invoke(d2 >= 64)
                }
            }
        }
        receiver = parserReceiver

        manager.openDevice(target, { dev ->
            if (dev == null) return@openDevice
            disconnect()
            activeDeviceId = targetId
            openDevice = dev
            val inputPort = dev.ports.firstOrNull { port -> port.type == MidiDeviceInfo.PortInfo.TYPE_INPUT }
            if (inputPort != null) {
            val inputPort = openDevice?.ports?.firstOrNull { port -> port.type == MidiDeviceInfo.PortInfo.TYPE_INPUT }
            if (inputPort != null) {
                openDevice?.openInputPort(inputPort.portNumber)?.connect(parserReceiver)
            }
            }
        }, Handler(Looper.getMainLooper()))
    }

    fun disconnect() {
        runCatching { openDevice?.close() }
        openDevice = null
        receiver = null
        activeDeviceId = null
    }
}
