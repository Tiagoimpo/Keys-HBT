package com.keyshbt.app.midi

import android.content.Context
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.Executor

class MidiControllerManager(
    private val context: Context,
    private val onStatusChange: (String, Boolean) -> Unit,
    private val onNoteOn: (note: Int, channel: Int, velocity: Int) -> Unit,
    private val onNoteOff: (note: Int, channel: Int) -> Unit,
    private val onControlChange: (cc: Int, channel: Int, value: Int) -> Unit,
    private val onPitchBend: (channel: Int, normalizedBend: Float) -> Unit,
    private val onProgramChange: (program: Int, channel: Int) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainExecutor = Executor { runnable -> mainHandler.post(runnable) }

    init {
        MidiAutoMapManager.load(context)
    }

    fun dispatchAutoMappedCc(
        cc: Int,
        channel: Int,
        value: Int,
        onLearned: ((List<MidiCcBinding>) -> Unit)? = null,
        onMappedValue: (targetKey: String, normalizedValue: Float, rawValue: Int) -> Unit
    ) {
        val resolved = MidiAutoMapManager.handleIncomingCc(
            context = context,
            ccNumber = cc,
            channel = channel,
            rawValue = value,
            onLearned = onLearned
        )
        if (resolved != null) {
            onMappedValue(resolved.first.targetKey, resolved.second, value.coerceIn(0, 127))
        }
        onControlChange(cc, channel, value)
    }
    private val midiManager: MidiManager? by lazy {
        context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    }

    private val openedDevices = mutableMapOf<Int, MidiDevice>()
    private val openPortClosers = mutableListOf<AutoCloseable>()
    private var isStarted = false

    private val deviceCallback: MidiManager.DeviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) {
            mainHandler.post { refreshDevices() }
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            val id = device.id
            mainHandler.post {
                closeDeviceById(id)
                refreshDevices()
            }
        }
    }

    fun start() {
        if (isStarted) return
        isStarted = true
        val mgr = midiManager
        if (mgr == null) {
            onStatusChange("MIDI indisponível neste dispositivo", false)
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                mgr.registerDeviceCallback(MidiManager.TRANSPORT_MIDI_BYTE_STREAM, mainExecutor, deviceCallback)
            } else {
                @Suppress("DEPRECATION")
                mgr.registerDeviceCallback(deviceCallback, mainHandler)
            }
            refreshDevices()
        } catch (t: Throwable) {
            Log.e("KeysHBT_MIDI", "Failed to start MidiControllerManager", t)
            onStatusChange("Erro MIDI: ${t.message ?: "falha"}", false)
        }
    }

    fun stop() {
        isStarted = false
        try {
            midiManager?.unregisterDeviceCallback(deviceCallback)
        } catch (_: Throwable) {
        }
        closeAllDevices()
    }

    private fun handleOpenedDevice(info: MidiDeviceInfo, opened: MidiDevice?, labels: List<String>) {
        if (opened == null) return
        openedDevices[info.id] = opened
        for (portIdx in 0 until info.outputPortCount) {
            val outPort = opened.openOutputPort(portIdx)
            if (outPort != null) {
                val receiver = MidiByteParserReceiver()
                outPort.connect(receiver)
                openPortClosers += AutoCloseable {
                    try {
                        outPort.disconnect(receiver)
                        outPort.close()
                    } catch (_: Throwable) {
                    }
                }
            }
        }
        mainHandler.post {
            val summary = labels.distinct().joinToString(" + ").ifBlank { "USB-MIDI" }
            onStatusChange("CONNECTED: $summary", true)
        }
    }

    fun refreshDevices() {
        val mgr = midiManager ?: return
        val infos: Set<MidiDeviceInfo> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                mgr.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
            } else {
                @Suppress("DEPRECATION")
                mgr.devices?.toSet() ?: emptySet()
            }
        } catch (_: Throwable) {
            emptySet()
        }

        if (infos.isEmpty()) {
            closeAllDevices()
            onStatusChange("Aguardando Novation Launchkey MK4 (USB-MIDI)", false)
            return
        }

        val labels = mutableListOf<String>()
        var connectedCount = 0

        for (info in infos) {
            if (info.outputPortCount <= 0) continue
            val name = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
                ?: "USB MIDI Device #${info.id}"
            val isLaunchkey = name.contains("Launchkey", ignoreCase = true) ||
                name.contains("Novation", ignoreCase = true)
            labels += if (isLaunchkey) "Novation Launchkey MK4" else name

            if (!openedDevices.containsKey(info.id)) {
                try {
                    val currentLabels = labels.toList()
                    @Suppress("DEPRECATION")
                    val openedListener = MidiManager.OnDeviceOpenedListener { opened ->
                        handleOpenedDevice(info, opened, currentLabels)
                    }
                    @Suppress("DEPRECATION")
                    mgr.openDevice(info, openedListener, mainHandler)
                } catch (t: Throwable) {
                    Log.w("KeysHBT_MIDI", "Could not open MIDI device ${info.id}", t)
                }
            } else {
                connectedCount++
            }
        }

        val summaryName = labels.distinct().joinToString(" + ").ifBlank { "USB-MIDI" }
        if (connectedCount > 0 || openedDevices.isNotEmpty()) {
            onStatusChange("CONNECTED: $summaryName", true)
        } else {
            onStatusChange("Detectado: $summaryName (abrindo porta...)", false)
        }
    }

    private fun closeDeviceById(id: Int) {
        openedDevices.remove(id)?.let { dev ->
            try {
                dev.close()
            } catch (_: Throwable) {
            }
        }
    }

    private fun closeAllDevices() {
        for (closer in openPortClosers) {
            try {
                closer.close()
            } catch (_: Throwable) {
            }
        }
        openPortClosers.clear()
        for ((_, dev) in openedDevices) {
            try {
                dev.close()
            } catch (_: Throwable) {
            }
        }
        openedDevices.clear()
    }

    private inner class MidiByteParserReceiver : MidiReceiver() {
        private var runningStatus: Int = 0
        private val dataBytes = IntArray(2)
        private var dataCount: Int = 0
        private var expectedDataLen: Int = 0

        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            val end = (offset + count).coerceAtMost(msg.size)
            for (i in offset until end) {
                val b = msg[i].toInt() and 0xFF
                if (b >= 0xF8) {
                    continue
                }
                if ((b and 0x80) != 0) {
                    if (b < 0xF0) {
                        runningStatus = b
                        dataCount = 0
                        expectedDataLen = expectedLenForStatus(b)
                    } else {
                        runningStatus = 0
                        dataCount = 0
                        expectedDataLen = 0
                    }
                } else {
                    if (runningStatus == 0 || expectedDataLen == 0) continue
                    dataBytes[dataCount++] = b
                    if (dataCount >= expectedDataLen) {
                        dispatchMessage(runningStatus, dataBytes[0], if (expectedDataLen > 1) dataBytes[1] else 0)
                        dataCount = 0
                    }
                }
            }
        }

        private fun expectedLenForStatus(status: Int): Int {
            return when (status and 0xF0) {
                0xC0, 0xD0 -> 1
                0x80, 0x90, 0xA0, 0xB0, 0xE0 -> 2
                else -> 0
            }
        }

        private fun dispatchMessage(status: Int, d1: Int, d2: Int) {
            val type = status and 0xF0
            val ch = status and 0x0F
            mainHandler.post {
                when (type) {
                    0x90 -> {
                        if (d2 > 0) onNoteOn(d1 and 0x7F, ch, d2 and 0x7F)
                        else onNoteOff(d1 and 0x7F, ch)
                    }
                    0x80 -> onNoteOff(d1 and 0x7F, ch)
                    0xB0 -> onControlChange(d1 and 0x7F, ch, d2 and 0x7F)
                    0xE0 -> {
                        val raw14 = ((d2 and 0x7F) shl 7) or (d1 and 0x7F)
                        val norm = ((raw14 - 8192) / 8192f).coerceIn(-1f, 1f)
                        onPitchBend(ch, norm)
                    }
                    0xC0 -> onProgramChange(d1 and 0x7F, ch)
                }
            }
        }
    }
}
