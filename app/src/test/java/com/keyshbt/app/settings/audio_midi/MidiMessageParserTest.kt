package com.keyshbt.app.settings.audio_midi

import org.junit.Assert.assertEquals
import org.junit.Test

class MidiMessageParserTest {
    @Test
    fun decodesNoteOnNoteOffAndVelocityZero() {
        val ons = mutableListOf<Triple<Int, Int, Int>>()
        val offs = mutableListOf<Pair<Int, Int>>()
        val parser = MidiMessageParser(
            onNoteOn = { c, n, v -> ons += Triple(c, n, v) },
            onNoteOff = { c, n -> offs += c to n }
        )

        parser.consume(byteArrayOf(0x92.toByte(), 60, 100, 0x82.toByte(), 60, 40, 0x92.toByte(), 64, 0))

        assertEquals(listOf(Triple(2, 60, 100)), ons)
        assertEquals(listOf(2 to 60, 2 to 64), offs)
    }

    @Test
    fun supportsRunningStatusAndInterleavedRealtimeBytes() {
        val ons = mutableListOf<Int>()
        val parser = MidiMessageParser(onNoteOn = { _, note, _ -> ons += note })

        parser.consume(byteArrayOf(0x90.toByte(), 60, 100, 0xF8.toByte(), 64, 90, 67, 80))

        assertEquals(listOf(60, 64, 67), ons)
    }

    @Test
    fun decodesSustainCcAndOtherControlChanges() {
        val sustain = mutableListOf<Boolean>()
        val controls = mutableListOf<Triple<Int, Int, Int>>()
        val parser = MidiMessageParser(
            onSustain = { sustain += it },
            onControlChange = { c, cc, v -> controls += Triple(c, cc, v) }
        )

        parser.consume(byteArrayOf(0xB1.toByte(), 64, 127, 21, 96, 64, 0))

        assertEquals(listOf(true, false), sustain)
        assertEquals(listOf(Triple(1, 21, 96)), controls)
    }

    @Test
    fun decodesPitchBendEndpointsAndCenter() {
        val bends = mutableListOf<Float>()
        val parser = MidiMessageParser(onPitchBend = { _, value -> bends += value })

        parser.consume(byteArrayOf(
            0xE0.toByte(), 0, 0,
            0xE0.toByte(), 0, 64,
            0xE0.toByte(), 127, 127
        ))

        assertEquals(-1f, bends[0], 0.0001f)
        assertEquals(0f, bends[1], 0.0001f)
        assertEquals(0.9999f, bends[2], 0.001f)
    }

    @Test
    fun systemCommonMessageCancelsRunningStatusAndSysExIsIgnored() {
        val ons = mutableListOf<Int>()
        val parser = MidiMessageParser(onNoteOn = { _, note, _ -> ons += note })

        parser.consume(byteArrayOf(
            0x90.toByte(), 60, 100,
            0xF1.toByte(), 1, 64, 90,
            0xF0.toByte(), 1, 2, 3, 0xF7.toByte(),
            0x90.toByte(), 67, 100
        ))

        assertEquals(listOf(60, 67), ons)
    }

    @Test
    fun honorsOffsetAndCount() {
        val ons = mutableListOf<Int>()
        val parser = MidiMessageParser(onNoteOn = { _, note, _ -> ons += note })
        val bytes = byteArrayOf(1, 0x90.toByte(), 72, 110, 2)

        parser.consume(bytes, offset = 1, count = 3)

        assertEquals(listOf(72), ons)
    }
}
