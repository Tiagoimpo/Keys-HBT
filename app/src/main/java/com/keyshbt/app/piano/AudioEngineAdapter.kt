package com.keyshbt.app.piano

import com.keyshbt.app.audio.NativeAudioEngine
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object AudioEngineAdapter {
    private val engine: NativeAudioEngine = NativeAudioEngine
    private val loadedSf2BySlot = ConcurrentHashMap<Int, String>()
    private val fallbackNotes = ConcurrentHashMap.newKeySet<Int>()

    @Volatile var nativeReady: Boolean = false
        private set

    @Volatile var lastLoadError: String? = null
        private set

    fun startEngine(preferExclusive: Boolean = true, preferredBufferFrames: Int = 256): Boolean {
        // Never retain a generic error from an earlier attempt: each attempt must report
        // the current native failure (including JNI lookup/bridge errors).
        lastLoadError = null
        if (!engine.isLibraryLoaded) {
            nativeReady = false
            lastLoadError = "Biblioteca nativa de áudio não carregou: ${engine.lastLoadError ?: "erro desconhecido"}"
            return false
        }
        nativeReady = runCatching {
            engine.nativeStartEngine(preferExclusive, preferredBufferFrames)
        }.onFailure { lastLoadError = "Falha ao iniciar áudio: ${it.message ?: it.javaClass.simpleName}" }
            .getOrDefault(false)
        if (!nativeReady) {
            val nativeErrorResult = runCatching { engine.nativeGetLastAudioError() }
            val nativeError = nativeErrorResult.getOrNull()?.trim()
            lastLoadError = when {
                !nativeError.isNullOrBlank() ->
                    "Saída de áudio indisponível: $nativeError"
                nativeErrorResult.isFailure ->
                    "Falha ao consultar o diagnóstico nativo: ${nativeErrorResult.exceptionOrNull()?.let { it.message ?: it.javaClass.simpleName } ?: "erro JNI desconhecido"}"
                else ->
                    "O motor nativo falhou ao iniciar, mas não retornou o motivo. Verifique a saída de áudio e o dispositivo selecionado."
            }
        }
        if (nativeReady) {
            runCatching { engine.nativeSetLimiterEnabled(true) }
            runCatching { engine.nativeSetMasterEq(-1.5f, 1.5f) }
        }
        return nativeReady
    }

    fun setPreferredDeviceId(deviceId: Int) {
        if (engine.isLibraryLoaded) runCatching { engine.nativeSetPreferredDeviceId(deviceId) }
    }

    fun isRunning(): Boolean =
        nativeReady && runCatching { engine.nativeIsRunning() }.getOrDefault(false)

    // The Oboe stream can close independently after a route change or device error.
    // Do not trust the cached nativeReady flag alone: reopen the stream before loading
    // or sending notes so a recovered SF2 does not remain silently assigned to a dead stream.
    private fun ensureEngineRunning(): Boolean {
        if (isRunning()) return true
        return startEngine()
    }

    fun hasSoundFont(slotIndex: Int): Boolean = slotIndex in 0..7 && loadedSf2BySlot.containsKey(slotIndex)

    fun stopEngine(fallback: PianoAudioPlayer? = null) {
        runCatching { engine.nativeAllNotesOff() }
        fallback?.allNotesOff()
        fallbackNotes.clear()
        runCatching { engine.nativeStopEngine() }
        nativeReady = false
        // Invalidate the adapter cache; MainActivity re-syncs the assigned slots and presets
        // after the stream restarts. The native engine may retain the loaded SoundFont resources.
        loadedSf2BySlot.clear()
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
        if (slotIndex !in 0..7) {
            lastLoadError = "PART inválida. Selecione uma PART entre 1 e 8."
            return false
        }
        if (!ensureEngineRunning()) {
            if (lastLoadError.isNullOrBlank()) lastLoadError = "Motor de áudio não está iniciado ou a saída foi desconectada."
            return false
        }
        if (!isValidSf2(localPath)) {
            val file = localPath?.let(::File)
            lastLoadError = when {
                localPath.isNullOrBlank() -> "Caminho do SF2 está vazio."
                file == null || !file.exists() -> "Arquivo SF2 não encontrado no armazenamento do app."
                !file.isFile -> "O caminho selecionado não é um arquivo."
                file.length() <= 1024L -> "Arquivo SF2 vazio ou incompleto (${file.length()} bytes)."
                !file.extension.equals("sf2", ignoreCase = true) -> "Formato inválido. Selecione um arquivo .SF2."
                else -> "Arquivo SF2 inválido."
            }
            return false
        }
        lastLoadError = null
        val path = localPath!!
        val alreadyLoaded = loadedSf2BySlot[slotIndex] == path
        val loadedOk = if (alreadyLoaded) {
            true
        } else {
            runCatching { engine.nativeAllNotesOff() }
            runCatching { fallback.allNotesOff() }
            fallbackNotes.removeIf { it / 128 == slotIndex }
            val result = runCatching {
                engine.nativeLoadSoundFont(slotIndex, path, presetIndex)
            }
            if (result.isFailure) {
                lastLoadError = "Erro nativo ao abrir SF2: ${result.exceptionOrNull()?.message ?: "falha JNI"}"
                false
            } else if (result.getOrDefault(false)) {
                loadedSf2BySlot[slotIndex] = path
                true
            } else {
                lastLoadError = "FluidSynth rejeitou o arquivo SF2. O arquivo pode estar corrompido ou incompatível."
                false
            }
        }
        if (loadedOk) {
            val selected = runCatching { engine.nativeSelectPreset(slotIndex, presetIndex) }
            if (selected.isFailure || !selected.getOrDefault(false)) {
                lastLoadError = "O SF2 abriu, mas não foi possível selecionar o preset."
                return false
            }
        }
        return loadedOk
    }

    fun getPresetCount(slotIndex: Int): Int =
        if (nativeReady) runCatching { engine.nativeGetPresetCount(slotIndex) }.getOrDefault(0) else 0

    fun getPresetName(slotIndex: Int, presetIndex: Int): String =
        if (nativeReady) runCatching { engine.nativeGetPresetName(slotIndex, presetIndex) }.getOrDefault("") else ""

    fun noteOn(
        slotIndex: Int,
        note: Int,
        velocity: Float,
        fallback: PianoAudioPlayer,
        allowFallback: Boolean = true
    ) {
        if (slotIndex !in 0..7 || note !in 0..127) return
        val velInt = (velocity.coerceIn(0f, 1f) * 127f).toInt().coerceIn(1, 127)
        val hasSf2 = loadedSf2BySlot.containsKey(slotIndex)
        val key = slotIndex * 128 + note
        if (hasSf2 && ensureEngineRunning()) {
            val ok = runCatching {
                engine.nativeNoteOn(slotIndex, note, velInt)
                true
            }.getOrDefault(false)
            if (!ok && allowFallback) {
                fallbackNotes.add(key)
                fallback.noteOn(slotIndex, note, velocity)
            }
        } else if (allowFallback) {
            fallbackNotes.add(key)
            fallback.noteOn(slotIndex, note, velocity)
        }
    }

    fun noteOff(
        slotIndex: Int,
        note: Int,
        fallback: PianoAudioPlayer,
        allowFallback: Boolean = true
    ) {
        if (slotIndex !in 0..7 || note !in 0..127) return
        val key = slotIndex * 128 + note
        if (fallbackNotes.remove(key)) {
            fallback.noteOff(slotIndex, note)
        } else if (nativeReady && loadedSf2BySlot.containsKey(slotIndex)) {
            runCatching { engine.nativeNoteOff(slotIndex, note) }
        } else if (allowFallback) {
            fallback.noteOff(slotIndex, note)
        }
    }

    fun allNotesOff(fallback: PianoAudioPlayer) {
        if (nativeReady) {
            runCatching { engine.nativeAllNotesOff() }
        }
        fallback.allNotesOff()
        fallbackNotes.clear()
    }

    fun setSustain(enabled: Boolean, fallback: PianoAudioPlayer) {
        fallback.sustainEnabled = enabled
        if (nativeReady) {
            runCatching { engine.nativeSetSustain(enabled) }
        }
    }

    fun setPitchBend(normValue: Float, fallback: PianoAudioPlayer? = null) {
        fallback?.setPitchBend(normValue)
        if (nativeReady) {
            runCatching { engine.nativeSetPitchBend(normValue.coerceIn(-1f, 1f)) }
        }
    }

    fun setSlotEnabled(slotIndex: Int, enabled: Boolean, fallback: PianoAudioPlayer? = null) {
        fallback?.setSlotEnabled(slotIndex, enabled)
        if (nativeReady) {
            runCatching { engine.nativeSetSlotEnabled(slotIndex, enabled) }
        }
    }

    fun setSlotSolo(slotIndex: Int, solo: Boolean, fallback: PianoAudioPlayer? = null) {
        fallback?.setSlotSolo(slotIndex, solo)
        if (nativeReady) {
            runCatching { engine.nativeSetSlotSolo(slotIndex, solo) }
        }
    }

    fun setSlotVolume(
        slotIndex: Int,
        volume: Float,
        fallback: PianoAudioPlayer,
        isActiveSlot: Boolean
    ) {
        val clamped = volume.coerceIn(0f, 1f)
        fallback.setSlotVolume(slotIndex, clamped)
        if (nativeReady) {
            runCatching { engine.nativeSetSlotVolume(slotIndex, clamped) }
        }
    }

    fun setSlotPan(slotIndex: Int, pan: Float) {
        if (nativeReady) {
            runCatching { engine.nativeSetSlotPan(slotIndex, pan.coerceIn(-1f, 1f)) }
        }
    }

    fun setSlotTranspose(slotIndex: Int, semitones: Int) {
        if (nativeReady) {
            runCatching { engine.nativeSetSlotTranspose(slotIndex, semitones.coerceIn(-24, 24)) }
        }
    }

    fun setSlotKeyRange(slotIndex: Int, minNote: Int, maxNote: Int) {
        if (nativeReady) {
            runCatching {
                engine.nativeSetSlotKeyRange(
                    slotIndex,
                    minNote.coerceIn(0, 127),
                    maxNote.coerceIn(0, 127)
                )
            }
        }
    }

    fun setSlotVelocityCurve(slotIndex: Int, curve: Int) {
        if (nativeReady) {
            runCatching { engine.nativeSetSlotVelocityCurve(slotIndex, curve) }
        }
    }

    fun setMasterVolume(volume: Float, fallback: PianoAudioPlayer) {
        val clamped = volume.coerceIn(0f, 1.25f)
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

    fun sampleRate(): Int =
        if (nativeReady) runCatching { engine.nativeGetSampleRate() }.getOrDefault(0) else 0

    fun bufferFrames(): Int =
        if (nativeReady) runCatching { engine.nativeGetBufferFrames() }.getOrDefault(0) else 0

    fun estimatedLatencyMs(): Float =
        if (nativeReady) runCatching { engine.nativeGetEstimatedLatencyMs() }.getOrDefault(0f) else 0f

    fun cpuLoadPercent(): Float =
        if (nativeReady) runCatching { engine.nativeGetCpuLoadPercent() }.getOrDefault(0f) else 0f

    fun peakLeft(): Float =
        if (nativeReady) runCatching { engine.nativeGetPeakLeft() }.getOrDefault(0f) else 0f

    fun peakRight(): Float =
        if (nativeReady) runCatching { engine.nativeGetPeakRight() }.getOrDefault(0f) else 0f

    fun isExclusiveMode(): Boolean =
        if (nativeReady) runCatching { engine.nativeIsExclusiveMode() }.getOrDefault(false) else false
}
