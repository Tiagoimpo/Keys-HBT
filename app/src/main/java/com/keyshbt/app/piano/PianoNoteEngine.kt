package com.keyshbt.app.piano

import java.util.concurrent.ConcurrentHashMap

class PianoNoteEngine(
    private val onNoteOn: (midiNote: Int, velocity: Float) -> Unit = { _, _ -> },
    private val onNoteOff: (midiNote: Int) -> Unit = {}
) {
    private val pointerToNote = ConcurrentHashMap<Long, Int>()
    private val activeNotes = ConcurrentHashMap.newKeySet<Int>()

    @Synchronized
    fun press(pointerId: Long, midiNote: Int, velocity: Float = 0.9f) {
        val previous = pointerToNote.put(pointerId, midiNote)
        if (previous == midiNote) return
        if (previous != null) {
            releaseNoteIfUnreferenced(previous, ignorePointer = pointerId)
        }
        // Emit one Note On per pitch; additional pointers share the same held voice.
        if (activeNotes.add(midiNote)) onNoteOn(midiNote, velocity)
    }

    @Synchronized
    fun releasePointer(pointerId: Long) {
        val note = pointerToNote.remove(pointerId) ?: return
        releaseNoteIfUnreferenced(note, ignorePointer = pointerId)
    }

    @Synchronized
    fun allNotesOff() {
        val notes = activeNotes.toList()
        pointerToNote.clear()
        activeNotes.clear()
        notes.forEach { onNoteOff(it) }
    }

    private fun releaseNoteIfUnreferenced(note: Int, ignorePointer: Long) {
        val stillHeld = pointerToNote.any { (k, v) -> k != ignorePointer && v == note }
        if (!stillHeld) {
            if (activeNotes.remove(note)) onNoteOff(note)
        }
    }
}
