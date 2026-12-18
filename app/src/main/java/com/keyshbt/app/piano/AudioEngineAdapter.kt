package com.keyshbt.app.piano

import java.io.File

object AudioEngineAdapter {
    private val nativeClass: Class<*>? by lazy {
        runCatching { Class.forName("com.keyshbt.app.audio.NativeAudioEngine") }.getOrNull()
    }

    private fun invokeStatic(name: String, vararg args: Pair<Class<*>, Any?>): Any? {
        val cls = nativeClass ?: return null
        return runCatching {
            val paramTypes = args.map { it.first }.toTypedArray()
            val values = args.map { it.second }.toTypedArray()
            val method = cls.getDeclaredMethod(name, *paramTypes).apply { isAccessible = true }
            method.invoke(null, *values)
        }.getOrNull()
    }

    fun isNativeAvailable(): Boolean = nativeClass != null

    fun selectPreset(slotIndex: Int, presetIndex: Int) {
        invokeStatic(
            "nativeSelectPreset",
            Int::class.javaPrimitiveType!! to slotIndex,
            Int::class.javaPrimitiveType!! to presetIndex
        )
    }

    fun getPresetName(presetIndex: Int): String? =
        invokeStatic("nativeGetPresetName", Int::class.javaPrimitiveType!! to presetIndex) as? String

    fun noteOn(note: Int, velocity: Float, fallback: PianoAudioPlayer, channel: Int = 0) {
        val velInt = (velocity.coerceIn(0f, 1f) * 127f).toInt()
        val res = invokeStatic(
            "nativeNoteOn",
            Int::class.javaPrimitiveType!! to channel,
            Int::class.javaPrimitiveType!! to note,
            Int::class.javaPrimitiveType!! to velInt
        )
        if (res == null) {
            fallback.noteOn(note, velocity)
        }
    }

    fun noteOff(note: Int, fallback: PianoAudioPlayer, channel: Int = 0) {
        val res = invokeStatic(
            "nativeNoteOff",
            Int::class.javaPrimitiveType!! to channel,
            Int::class.javaPrimitiveType!! to note
        )
        if (res == null) {
            fallback.noteOff(note)
        }
    }

    fun allNotesOff(fallback: PianoAudioPlayer) {
        invokeStatic("nativeAllNotesOff")
        fallback.allNotesOff()
    }

    fun setSustain(enabled: Boolean, fallback: PianoAudioPlayer) {
        fallback.sustainEnabled = enabled
        invokeStatic("nativeSetSustain", Boolean::class.javaPrimitiveType!! to enabled)
    }

    fun setSlotEnabled(slotIndex: Int, enabled: Boolean) {
        invokeStatic(
            "nativeSetSlotEnabled",
            Int::class.javaPrimitiveType!! to slotIndex,
            Boolean::class.javaPrimitiveType!! to enabled
        )
    }

    fun setSlotVolume(slotIndex: Int, volume: Float, fallback: PianoAudioPlayer, isActiveSlot: Boolean) {
        if (isActiveSlot) fallback.masterGain = volume.coerceIn(0f, 1f)
        invokeStatic(
            "nativeSetSlotVolume",
            Int::class.javaPrimitiveType!! to slotIndex,
            Float::class.javaPrimitiveType!! to volume.coerceIn(0f, 1f)
        )
    }

    fun setMasterVolume(volume: Float, fallback: PianoAudioPlayer) {
        fallback.masterGain = volume.coerceIn(0f, 1f)
        invokeStatic("nativeSetMasterVolume", Float::class.javaPrimitiveType!! to volume.coerceIn(0f, 1f))
    }

    fun isValidSf2(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val f = File(path)
        return f.exists() && f.isFile && f.length() > 1024 && f.extension.equals("sf2", ignoreCase = true)
    }

    fun estimatedLatencyMs(): Float =
        (invokeStatic("nativeGetEstimatedLatencyMs") as? Float) ?: 0f

    fun isExclusiveMode(): Boolean =
        (invokeStatic("nativeIsExclusiveMode") as? Boolean) ?: false
}
