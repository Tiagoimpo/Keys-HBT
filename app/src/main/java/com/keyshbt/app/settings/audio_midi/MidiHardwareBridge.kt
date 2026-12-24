package com.keyshbt.app.settings.audio_midi

import android.content.Context
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.Looper

object MidiHardwareBridge {
    private var manager: MidiManager? = null
    private var callback: MidiManager.DeviceCallback? = null
    private var openDevice: MidiDevice? = null
    private var openOutputPort: MidiOutputPort? = null
    private var activeDeviceId: String? = null
    private var openingDeviceId: String? = null
    private var currentReceiver: MidiReceiver? = null

    @Volatile var connectionStatus: String = "MIDI: aguardando teclado"
        private set
    @Volatile var activeSlotIndex: Int = 0
        private set

    fun setActiveSlot(slot: Int) {
        if (slot in 0..7) activeSlotIndex = slot
    }

    fun setActiveSlot(context: Context, slot: Int) {
        if (slot !in 0..7) return
        activeSlotIndex = slot
        context.getSharedPreferences("keys_hbt_midi_state", Context.MODE_PRIVATE)
            .edit().putInt("active_part", slot).apply()
    }

    fun restoreActiveSlot(context: Context): Int {
        val saved = context.getSharedPreferences("keys_hbt_midi_state", Context.MODE_PRIVATE)
            .getInt("active_part", -1)
        if (saved in 0..7) activeSlotIndex = saved
        return saved
    }

    fun savedActiveSlot(context: Context): Int =
        context.getSharedPreferences("keys_hbt_midi_state", Context.MODE_PRIVATE)
            .getInt("active_part", -1)

    fun connect(
        context: Context,
        preferredId: String? = null,
        onNoteOn: (channel: Int, note: Int, velocity: Float) -> Unit,
        onNoteOff: (channel: Int, note: Int) -> Unit,
        onSustain: ((Boolean) -> Unit)? = null,
        onStatus: ((String) -> Unit)? = null,
        onControlChange: ((channel: Int, cc: Int, value: Int) -> Unit)? = null,
        onPitchBend: ((channel: Int, normalized: Float) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        val mgr = manager ?: (appCtx.getSystemService(Context.MIDI_SERVICE) as? MidiManager).also { manager = it }
        if (mgr == null) {
            report("MIDI indisponível neste dispositivo", onStatus)
            return
        }

        val mainHandler = Handler(Looper.getMainLooper())
        if (callback == null) {
            val cb = object : MidiManager.DeviceCallback() {
                override fun onDeviceAdded(device: MidiDeviceInfo?) {
                    mainHandler.post {
                        report("Novo dispositivo MIDI detectado", onStatus)
                        connect(appCtx, preferredId, onNoteOn, onNoteOff, onSustain, onStatus, onControlChange, onPitchBend)
                    }
                }

                override fun onDeviceRemoved(device: MidiDeviceInfo?) {
                    mainHandler.post {
                        if (device != null && device.id.toString() == activeDeviceId) {
                            closeCurrentDevice()
                            activeDeviceId = null
                            openingDeviceId = null
                            report("MIDI desconectado — procurando outro controlador", onStatus)
                            connect(appCtx, preferredId, onNoteOn, onNoteOff, onSustain, onStatus, onControlChange)
                        }
                    }
                }
            }
            callback = cb
            runCatching { mgr.registerDeviceCallback(cb, mainHandler) }
                .onFailure { report("Falha ao monitorar dispositivos MIDI", onStatus) }
        }

        val infos: List<MidiDeviceInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { mgr.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM).toList() }
                .getOrElse { emptyList() }
        } else {
            @Suppress("DEPRECATION")
            mgr.devices?.toList() ?: emptyList()
        }

        val outputDevices = infos.filter { it.outputPortCount > 0 }
        val target = outputDevices.firstOrNull { preferredId != null && it.id.toString() == preferredId }
            ?: outputDevices.firstOrNull()

        if (target == null) {
            report("Nenhum teclado MIDI com saída disponível", onStatus)
            return
        }

        val targetId = target.id.toString()
        if (openDevice != null && activeDeviceId == targetId && openOutputPort != null) {
            val label = target.properties.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "MIDI #$targetId"
            report("MIDI conectado: $label", onStatus)
            return
        }
        if (openingDeviceId == targetId) return

        closeCurrentDevice()
        activeDeviceId = targetId
        openingDeviceId = targetId
        report("Conectando ao teclado MIDI…", onStatus)

        val parser = object : MidiReceiver() {
            private var runningStatus = 0
            private var expectedLen = 0
            private val buf = ByteArray(2)
            private var idx = 0

            override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
                val end = offset + count
                var i = offset
                while (i < end) {
                    val b = msg[i].toInt() and 0xFF
                    i++
                    if (b >= 0xF8) continue
                    if ((b and 0x80) != 0) {
                        if (b < 0xF0) {
                            runningStatus = b
                            idx = 0
                            expectedLen = when (b and 0xF0) {
                                0xC0, 0xD0 -> 1
                                else -> 2
                            }
                        } else {
                            runningStatus = 0
                            expectedLen = 0
                            idx = 0
                        }
                        continue
                    }
                    if (runningStatus == 0 || expectedLen == 0) continue
                    if (idx < buf.size) buf[idx++] = b.toByte()
                    if (idx == expectedLen) {
                        val status = runningStatus
                        val command = status and 0xF0
                        val channel = status and 0x0F
                        val d1 = buf[0].toInt() and 0x7F
                        val d2 = if (expectedLen > 1) buf[1].toInt() and 0x7F else 0
                        when (command) {
                            0x90 -> if (d2 > 0) {
                                val velocity = (d2 / 127f).coerceIn(0.01f, 1f)
                                onNoteOn(channel, d1, velocity)
                            } else onNoteOff(channel, d1)
                            0x80 -> onNoteOff(channel, d1)
                            0xE0 -> {
                                val bend14 = d1 or (d2 shl 7)
                                val normalized = ((bend14 - 8192) / 8192f).coerceIn(-1f, 1f)
                                onPitchBend?.invoke(channel, normalized)
                            }
                            0xB0 -> {
                                if (d1 == 64) {
                                    val down = d2 >= 64
                                    mainHandler.post { onSustain?.invoke(down) }
                                } else {
                                    mainHandler.post { onControlChange?.invoke(channel, d1, d2) }
                                }
                            }
                        }
                        idx = 0
                    }
                }
            }
        }
        currentReceiver = parser

        mgr.openDevice(target, { device ->
            if (device == null) {
                openingDeviceId = null
                activeDeviceId = null
                report("Falha ao abrir a conexão MIDI", onStatus)
                return@openDevice
            }
            openDevice = device
            val port = runCatching { device.openOutputPort(0) }.getOrNull()
            if (port == null) {
                closeCurrentDevice()
                activeDeviceId = null
                openingDeviceId = null
                report("Porta MIDI de saída indisponível ou ocupada", onStatus)
                return@openDevice
            }
            openOutputPort = port
            runCatching { port.connect(parser) }
                .onSuccess {
                    openingDeviceId = null
                    val label = target.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
                        ?: target.properties.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
                        ?: "MIDI #$targetId"
                    report("MIDI conectado: $label", onStatus)
                }
                .onFailure {
                    closeCurrentDevice()
                    activeDeviceId = null
                    openingDeviceId = null
                    report("Não foi possível receber dados do teclado MIDI", onStatus)
                }
        }, mainHandler)
    }

    private fun report(message: String, callback: ((String) -> Unit)?) {
        connectionStatus = message
        callback?.invoke(message)
    }

    private fun closeCurrentDevice() {
        runCatching {
            val receiver = currentReceiver
            if (receiver != null) openOutputPort?.disconnect(receiver)
        }
        runCatching { openOutputPort?.close() }
        runCatching { openDevice?.close() }
        openOutputPort = null
        openDevice = null
        currentReceiver = null
    }

    fun disconnect() {
        closeCurrentDevice()
        activeDeviceId = null
        openingDeviceId = null
        val mgr = manager
        val cb = callback
        if (mgr != null && cb != null) runCatching { mgr.unregisterDeviceCallback(cb) }
        callback = null
        connectionStatus = "MIDI desconectado"
    }
}
