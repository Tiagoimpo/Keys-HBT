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
                            // Preserve every MIDI callback after hot-unplug/reconnect.
                            // Previously pitch bend and CC mapping silently stopped working.
                            connect(
                                appCtx, preferredId, onNoteOn, onNoteOff,
                                onSustain, onStatus, onControlChange, onPitchBend
                            )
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

        val messageParser = MidiMessageParser(
            onNoteOn = { channel, note, velocity ->
                onNoteOn(channel, note, (velocity / 127f).coerceIn(0.01f, 1f))
            },
            onNoteOff = onNoteOff,
            onSustain = { down -> onSustain?.invoke(down) },
            onControlChange = { channel, cc, value ->
                onControlChange?.invoke(channel, cc, value)
            },
            onPitchBend = { channel, normalized ->
                onPitchBend?.invoke(channel, normalized)
            }
        )
        val receiver = object : MidiReceiver() {
            override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
                messageParser.consume(msg, offset, count)
            }
        }
        currentReceiver = receiver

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
            runCatching { port.connect(receiver) }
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
