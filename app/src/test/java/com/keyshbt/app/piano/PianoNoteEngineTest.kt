package com.keyshbt.app.piano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PianoNoteEngineTest {
    @Test
    fun samePitchAcrossPointersEmitsOneNoteOnAndOneNoteOff() {
        val noteOns = mutableListOf<Int>()
        val noteOffs = mutableListOf<Int>()
        val engine = PianoNoteEngine(
            onNoteOn = { note, _ -> noteOns += note },
            onNoteOff = { note -> noteOffs += note }
        )

        engine.press(1L, 60, 0.8f)
        engine.press(2L, 60, 0.7f)

        assertEquals(listOf(60), noteOns)
        assertTrue(noteOffs.isEmpty())

        engine.releasePointer(1L)
        assertTrue(noteOffs.isEmpty())

        engine.releasePointer(2L)
        assertEquals(listOf(60), noteOffs)
    }

    @Test
    fun movingPointerReleasesPreviousPitchAndKeepsOtherPointerHeld() {
        val noteOns = mutableListOf<Int>()
        val noteOffs = mutableListOf<Int>()
        val engine = PianoNoteEngine(
            onNoteOn = { note, _ -> noteOns += note },
            onNoteOff = { note -> noteOffs += note }
        )

        engine.press(1L, 60)
        engine.press(2L, 60)
        engine.press(1L, 64)

        assertEquals(listOf(60, 64), noteOns)
        assertTrue(noteOffs.isEmpty())

        engine.releasePointer(1L)
        assertEquals(listOf(64), noteOffs)

        engine.releasePointer(2L)
        assertEquals(listOf(64, 60), noteOffs)
    }

    @Test
    fun repeatedPressFromSamePointerDoesNotDuplicateNoteOn() {
        val noteOns = mutableListOf<Int>()
        val noteOffs = mutableListOf<Int>()
        val engine = PianoNoteEngine(
            onNoteOn = { note, _ -> noteOns += note },
            onNoteOff = { note -> noteOffs += note }
        )

        engine.press(7L, 67)
        engine.press(7L, 67, 0.5f)
        engine.releasePointer(7L)

        assertEquals(listOf(67), noteOns)
        assertEquals(listOf(67), noteOffs)
    }

    @Test
    fun allNotesOffClearsAllPointersAndEmitsOneOffPerPitch() {
        val noteOns = mutableListOf<Int>()
        val noteOffs = mutableListOf<Int>()
        val engine = PianoNoteEngine(
            onNoteOn = { note, _ -> noteOns += note },
            onNoteOff = { note -> noteOffs += note }
        )

        engine.press(1L, 60)
        engine.press(2L, 60)
        engine.press(3L, 72)
        engine.allNotesOff()
        engine.releasePointer(1L)
        engine.releasePointer(2L)
        engine.releasePointer(3L)

        assertEquals(listOf(60, 72), noteOns)
        assertEquals(setOf(60, 72), noteOffs.toSet())
    }
}
