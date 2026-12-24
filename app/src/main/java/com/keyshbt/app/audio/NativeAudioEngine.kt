package com.keyshbt.app.audio

import android.util.Log

object NativeAudioEngine {
    private const val TAG = "KeysHBT_JNI"

    @Volatile
    var isLibraryLoaded: Boolean = false
        private set

    @Volatile
    var lastLoadError: String? = null
        private set

    init {
        try {
            System.loadLibrary("keyshbt_audio")
            isLibraryLoaded = true
            lastLoadError = null
            Log.i(TAG, "Loaded native library keyshbt_audio successfully")
        } catch (t: Throwable) {
            isLibraryLoaded = false
            lastLoadError = t.message ?: t.javaClass.simpleName
            Log.e(TAG, "Failed to load native library keyshbt_audio", t)
        }
    }

    external fun nativeStartEngine(preferExclusive: Boolean, preferredBufferFrames: Int): Boolean
    external fun nativeStopEngine()
    external fun nativeIsRunning(): Boolean
    external fun nativeGetLastAudioError(): String
    external fun nativeSetTestTone(enabled: Boolean)

    external fun nativeLoadSoundFont(slotIndex: Int, filePath: String, presetIndex: Int): Boolean
    external fun nativeGetPresetCount(slotIndex: Int): Int
    external fun nativeGetPresetName(slotIndex: Int, presetIndex: Int): String
    external fun nativeSelectPreset(slotIndex: Int, presetIndex: Int): Boolean

    external fun nativeNoteOn(slotIndex: Int, note: Int, velocity: Int)
    external fun nativeNoteOff(slotIndex: Int, note: Int)
    external fun nativeAllNotesOff()
    external fun nativeSetSustain(down: Boolean)
    external fun nativeSetPitchBend(normValue: Float)

    external fun nativeSetSlotEnabled(slotIndex: Int, enabled: Boolean)
    external fun nativeSetSlotSolo(slotIndex: Int, solo: Boolean)
    external fun nativeSetSlotVolume(slotIndex: Int, volume: Float)
    external fun nativeSetSlotPan(slotIndex: Int, pan: Float)
    external fun nativeSetSlotExpression(slotIndex: Int, expression: Float)
    external fun nativeSetSlotParam(slotIndex: Int, parameter: Int, value: Float)
    external fun nativeSetPreferredDeviceId(deviceId: Int)
    external fun nativeSetSlotTranspose(slotIndex: Int, semitones: Int)
    external fun nativeSetSlotKeyRange(slotIndex: Int, minNote: Int, maxNote: Int)
    external fun nativeSetSlotVelocityCurve(slotIndex: Int, curve: Int)
    external fun nativeSetSlotParams(
        slotIndex: Int,
        cutoff: Float,
        resonance: Float,
        attack: Float,
        release: Float,
        reverbSend: Float,
        chorusSend: Float,
        eqLow: Float,
        eqHigh: Float
    )

    external fun nativeSetMasterVolume(volume: Float)
    external fun nativeSetLimiterEnabled(enabled: Boolean)
    external fun nativeSetReverbAmount(amount: Float)
    external fun nativeSetChorusAmount(amount: Float)
    external fun nativeSetMasterEq(lowDb: Float, highDb: Float)

    external fun nativeGetSampleRate(): Int
    external fun nativeGetBufferFrames(): Int
    external fun nativeGetEstimatedLatencyMs(): Float
    external fun nativeGetCpuLoadPercent(): Float
    external fun nativeGetCallbackOverruns(): Int
    external fun nativeGetCallbackSilenceCount(): Int
    external fun nativeGetCommandQueueOverflows(): Int
    external fun nativeGetRenderErrors(): Int
    external fun nativeGetPeakLeft(): Float
    external fun nativeGetPeakRight(): Float
    external fun nativeIsExclusiveMode(): Boolean

    fun safeCall(block: () -> Unit) {
        if (!isLibraryLoaded) return
        try {
            block()
        } catch (t: Throwable) {
            Log.w(TAG, "Native call failed safely: ${t.message}", t)
        }
    }

    fun safeBool(default: Boolean = false, block: () -> Boolean): Boolean {
        if (!isLibraryLoaded) return default
        return try {
            block()
        } catch (t: Throwable) {
            Log.w(TAG, "Native bool call failed safely: ${t.message}", t)
            default
        }
    }

    fun safeInt(default: Int = 0, block: () -> Int): Int {
        if (!isLibraryLoaded) return default
        return try {
            block()
        } catch (t: Throwable) {
            Log.w(TAG, "Native int call failed safely: ${t.message}", t)
            default
        }
    }

    fun safeFloat(default: Float = 0f, block: () -> Float): Float {
        if (!isLibraryLoaded) return default
        return try {
            block()
        } catch (t: Throwable) {
            Log.w(TAG, "Native float call failed safely: ${t.message}", t)
            default
        }
    }

    fun safeString(default: String = "", block: () -> String): String {
        if (!isLibraryLoaded) return default
        return try {
            block()
        } catch (t: Throwable) {
            Log.w(TAG, "Native string call failed safely: ${t.message}", t)
            default
        }
    }
}
