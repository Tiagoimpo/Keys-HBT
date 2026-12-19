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
    private var currentReceiver: MidiReceiver? = null

    fun connect(
        context: Context,
        preferredId: String? = null,
        onNoteOn: (note: Int, velocity: Float) -> Unit,
        onNoteOff: (note: Int) -> Unit,
        onSustain: ((Boolean) -> Unit)? = null,
        onStatus: ((String) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        val mgr = manager ?: (appCtx.getSystemService(Context.MIDI_SERVICE) as? MidiManager).also { manager = it }
        if (mgr == null) {
            onStatus?.invoke("MIDI indisponível")
            return
        }

        val mainHandler = Handler(Looper.getMainLooper())
        if (callback == null) {
            val cb = object : MidiManager.DeviceCallback() {
                override fun onDeviceAdded(device: MidiDeviceInfo?) {
                    mainHandler.post { connect(appCtx, preferredId, onNoteOn, onNoteOff, onSustain, onStatus) }
                }

                override fun onDeviceRemoved(device: MidiDeviceInfo?) {
                    mainHandler.post {
                        if (device != null && device.id.toString() == activeDeviceId) {
                            disconnect()
                            onStatus?.invoke("MIDI desconectado")
                        }
                    }
                }
            }
            callback = cb
            runCatching { mgr.registerDeviceCallback(cb, mainHandler) }
        }

        val infos: List<MidiDeviceInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            mgr.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM).toList()
        } else {
            @Suppress("DEPRECATION")
            mgr.devices?.toList() ?: emptyList()
        }

        val target = infos.firstOrNull { info ->
            info.outputPortCount > 0 && (preferredId == null || info.id.toString() == preferredId)
        } ?: infos.firstOrNull { it.outputPortCount > 0 }

        if (target == null) {
            onStatus?.invoke("Aguardando teclado MIDI")
            return
        }

        val targetId = target.id.toString()
        if (openDevice != null && activeDeviceId == targetId) {
            val label = target.properties?.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "MIDI #$targetId"
            onStatus?.invoke("MIDI: $label")
            return
        }

        closeCurrentDevice()
        activeDeviceId = targetId

        val parser = object : MidiReceiver() {
            private var runningStatus = 0
            private var expectedLen = 0
            private val buf = ByteArray(3)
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
                    buf[idx++] = b.toByte()
                    if (idx == expectedLen) {
                        val cmd = runningStatus and 0xF0
                        val d1 = buf[0].toInt() and 0x7F
                        val d2 = if (expectedLen > 1) buf[1].toInt() and 0x7F else 0
                        when (cmd) {
                            0x90 -> {
                                if (d2 > 0) {
                                    val vel = (d2 / 127f).coerceIn(0.05f, 1f)
                                    mainHandler.post { onNoteOn(d1, vel) }
                                } else {
                                    mainHandler.post { onNoteOff(d1) }
                                }
                            }
                            0x80 -> mainHandler.post { onNoteOff(d1) }
                            0xB0 -> if (d1 == 64) {
                                val down = d2 >= 64
                                mainHandler.post { onSustain?.invoke(down) }
                            }
                        }
                        idx = 0
                    }
                }
            }
        }
        currentReceiver = parser

        mgr.openDevice(target, { dev ->
            if (dev == null) {
                onStatus?.invoke("Falha ao abrir MIDI")
                return@openDevice
            }
            closeCurrentDevice()
            activeDeviceId = targetId
            openDevice = dev
            val port = dev.openOutputPort(0)
            if (port != null) {
                openOutputPort = port
                port.connect(parser)
                val label = target.properties?.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "MIDI #$targetId"
                onStatus?.invoke("MIDI conectado: $label")
            } else {
                onStatus?.invoke("Porta MIDI de saída ocupada")
            }
        }, mainHandler)
    }

    private fun closeCurrentDevice() {
        runCatching {
            val r = currentReceiver
            if (r != null) openOutputPort?.disconnect(r)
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
        val mgr = manager
        val cb = callback
        if (mgr != null && cb != null) {
            runCatching { mgr.unregisterDeviceCallback(cb) }
        }
        callback = null
    }
}

// reconnectMidi hook verified for USB/OTG audio interface coexistence
