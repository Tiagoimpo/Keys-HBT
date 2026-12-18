package com.keyshbt.app.piano

import com.keyshbt.app.audio.NativeAudioEngine
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object AudioEngineAdapter {
    private val engine by lazy { NativeAudioEngine() }
    private val loadedSf2BySlot = ConcurrentHashMap<Int, String>()

    @Volatile var nativeReady: Boolean = false
        private set

    fun startEngine(preferExclusive: Boolean = true, preferredBufferFrames: Int = 0): Boolean {
        nativeReady = runCatching {
            engine.nativeStartEngine(preferExclusive, preferredBufferFrames)
        }.getOrDefault(false)
        return nativeReady
    }

    fun stopEngine() {
        runCatching { engine.nativeAllNotesOff() }
        runCatching { engine.nativeStopEngine() }
        nativeReady = false
    }

    fun isValidSf2(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val f = File(path)
        return f.exists() && f.isFile && f.length() > 1024 && f.extension.equals("sf2", ignoreCase = true)
    }

    fun syncSlotSoundFont(
        slotIndex: Int,
        localPath: String?,
        presetIndex: Int,
        fallback: PianoAudioPlayer
    ): Boolean {
        if (!nativeReady) startEngine()
        if (!nativeReady || !isValidSf2(localPath)) {
            return false
        }
        val path = localPath!!
        val alreadyLoaded = loadedSf2BySlot[slotIndex] == path
        val loadedOk = if (alreadyLoaded) {
            true
        } else {
            runCatching { engine.nativeAllNotesOff() }
            fallback.allNotesOff()
            val ok = runCatching {
                engine.nativeLoadSoundFont(slotIndex, path, presetIndex)
            }.getOrDefault(false)
            if (ok) loadedSf2BySlot[slotIndex] = path
            ok
        }
        if (loadedOk) {
            runCatching { engine.nativeSelectPreset(slotIndex, presetIndex) }
        }
        return loadedOk
    }

    fun noteOn(
        slotIndex: Int,
        note: Int,
        velocity: Float,
        fallback: PianoAudioPlayer
    ) {
        val velInt = (velocity.coerceIn(0f, 1f) * 127f).toInt().coerceIn(1, 127)
        val hasSf2 = loadedSf2BySlot.containsKey(slotIndex)
        if (nativeReady && hasSf2) {
            val ok = runCatching {
                engine.nativeNoteOn(slotIndex, note, velInt)
                true
            }.getOrDefault(false)
            if (!ok) fallback.noteOn(note, velocity)
        } else {
            fallback.noteOn(note, velocity)
        }
    }

    fun noteOff(
        slotIndex: Int,
        note: Int,
        fallback: PianoAudioPlayer
    ) {
        val hasSf2 = loadedSf2BySlot.containsKey(slotIndex)
        if (nativeReady && hasSf2) {
            runCatching { engine.nativeNoteOff(slotIndex, note) }
        }
        fallback.noteOff(note)
    }

    fun allNotesOff(fallback: PianoAudioPlayer) {
        if (nativeReady) {
            runCatching { engine.nativeAllNotesOff() }
        }
        fallback.allNotesOff()
    }

    fun setSustain(enabled: Boolean, fallback: PianoAudioPlayer) {
        fallback.sustainEnabled = enabled
        if (nativeReady) {
            runCatching { engine.nativeSetSustain(enabled) }
        }
    }

    fun setSlotEnabled(slotIndex: Int, enabled: Boolean) {
        if (nativeReady) {
            runCatching { engine.nativeSetSlotEnabled(slotIndex, enabled) }
        }
    }

    fun setSlotVolume(
        slotIndex: Int,
        volume: Float,
        fallback: PianoAudioPlayer,
        isActiveSlot: Boolean
    ) {
        val clamped = volume.coerceIn(0f, 1f)
        if (isActiveSlot) fallback.masterGain = clamped
        if (nativeReady) {
            runCatching { engine.nativeSetSlotVolume(slotIndex, clamped) }
        }
    }

    fun setMasterVolume(volume: Float, fallback: PianoAudioPlayer) {
        val clamped = volume.coerceIn(0f, 1f)
        fallback.masterGain = clamped
        if (nativeReady) {
            runCatching { engine.nativeSetMasterVolume(clamped) }
        }
    }


    fun setLimiterEnabled(enabled: Boolean) {
        if (nativeReady) {
            runCatching { engine.nativeSetLimiterEnabled(enabled) }
        }
    }

    fun setReverbAmount(amount: Float) {
        if (nativeReady) {
            runCatching { engine.nativeSetReverbAmount(amount.coerceIn(0f, 1f)) }
        }
    }

    fun setChorusAmount(amount: Float) {
        if (nativeReady) {
            runCatching { engine.nativeSetChorusAmount(amount.coerceIn(0f, 1f)) }
        }
    }

    fun setMasterEq(lowDb: Float, highDb: Float) {
        if (nativeReady) {
            runCatching {
                engine.nativeSetMasterEq(lowDb.coerceIn(-12f, 12f), highDb.coerceIn(-12f, 12f))
            }
        }
    }

    fun estimatedLatencyMs(): Float =
        if (nativeReady) runCatching { engine.nativeGetEstimatedLatencyMs() }.getOrDefault(0f) else 0f

    fun isExclusiveMode(): Boolean =
        if (nativeReady) runCatching { engine.nativeIsExclusiveMode() }.getOrDefault(false) else false
}
