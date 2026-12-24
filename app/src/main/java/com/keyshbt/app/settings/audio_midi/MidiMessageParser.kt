package com.keyshbt.app.settings.audio_midi

/**
 * Small allocation-free MIDI 1.0 channel-message decoder.
 * System real-time bytes may appear between data bytes and must not disturb running status.
 */
class MidiMessageParser(
    private val onNoteOn: (channel: Int, note: Int, velocity: Int) -> Unit = { _, _, _ -> },
    private val onNoteOff: (channel: Int, note: Int) -> Unit = { _, _ -> },
    private val onSustain: (down: Boolean) -> Unit = {},
    private val onControlChange: (channel: Int, cc: Int, value: Int) -> Unit = { _, _, _ -> },
    private val onPitchBend: (channel: Int, normalized: Float) -> Unit = { _, _ -> }
) {
    private var runningStatus = 0
    private var expectedData = 0
    private var dataIndex = 0
    private var firstData = 0
    private var inSystemExclusive = false

    fun reset() {
        runningStatus = 0
        expectedData = 0
        dataIndex = 0
        firstData = 0
        inSystemExclusive = false
    }

    fun consume(bytes: ByteArray, offset: Int = 0, count: Int = bytes.size - offset) {
        if (offset < 0 || count <= 0 || offset >= bytes.size) return
        val end = (offset + count).coerceAtMost(bytes.size)
        for (index in offset until end) {
            val value = bytes[index].toInt() and 0xFF

            // Real-time messages can be interleaved anywhere and do not cancel running status.
            if (value in 0xF8..0xFF) continue

            if (inSystemExclusive) {
                if (value == 0xF7) inSystemExclusive = false
                continue
            }

            if (value == 0xF0) {
                reset()
                inSystemExclusive = true
                continue
            }
            if (value >= 0xF0) {
                reset()
                continue
            }

            if ((value and 0x80) != 0) {
                runningStatus = value
                expectedData = when (value and 0xF0) {
                    0xC0, 0xD0 -> 1
                    else -> 2
                }
                dataIndex = 0
                continue
            }

            if (runningStatus == 0 || expectedData == 0) continue
            if (dataIndex == 0) {
                firstData = value and 0x7F
                dataIndex = 1
                if (expectedData == 1) {
                    // Program Change and Channel Pressure are one-byte messages.
                    dataIndex = 0
                }
                continue
            }

            dispatch(runningStatus, firstData, value and 0x7F)
            dataIndex = 0
        }
    }

    private fun dispatch(status: Int, data1: Int, data2: Int) {
        val channel = status and 0x0F
        when (status and 0xF0) {
            0x80 -> onNoteOff(channel, data1)
            0x90 -> if (data2 == 0) onNoteOff(channel, data1) else onNoteOn(channel, data1, data2)
            0xB0 -> if (data1 == 64) onSustain(data2 >= 64) else onControlChange(channel, data1, data2)
            0xE0 -> {
                val bend14 = data1 or (data2 shl 7)
                onPitchBend(channel, ((bend14 - 8192) / 8192f).coerceIn(-1f, 1f))
            }
        }
    }
}
