package com.keyshbt.app.ui

import android.webkit.JavascriptInterface
import com.keyshbt.app.audio.NativeAudioEngine

class TMWebBridge(
    private val engine: NativeAudioEngine
) {
    @JavascriptInterface
    fun setMasterVolume(volume: Float) {
        engine.safeCall {
            engine.nativeSetMasterVolume(volume.coerceIn(0f, 1.5f))
        }
    }

    @JavascriptInterface
    fun setReverb(amount: Float) {
        engine.safeCall {
            engine.nativeSetReverbAmount(amount.coerceIn(0f, 1f))
        }
    }

    @JavascriptInterface
    fun setChorus(amount: Float) {
        engine.safeCall {
            engine.nativeSetChorusAmount(amount.coerceIn(0f, 1f))
        }
    }

    @JavascriptInterface
    fun setMasterEq(lowDb: Float, highDb: Float) {
        engine.safeCall {
            engine.nativeSetMasterEq(lowDb, highDb)
        }
    }

    @JavascriptInterface
    fun setLimiter(enabled: Boolean) {
        engine.safeCall {
            engine.nativeSetLimiterEnabled(enabled)
        }
    }

    @JavascriptInterface
    fun setSlotKeyRange(slot: Int, minNote: Int, maxNote: Int) {
        engine.safeCall {
            engine.nativeSetSlotKeyRange(slot, minNote, maxNote)
        }
    }

    @JavascriptInterface
    fun setSlotVelocityCurve(slot: Int, curve: Int) {
        engine.safeCall {
            engine.nativeSetSlotVelocityCurve(slot, curve)
        }
    }

    @JavascriptInterface
    fun getTelemetry(): String {
        val sr = engine.safeInt(48000) { engine.nativeGetSampleRate() }
        val buf = engine.safeInt(0) { engine.nativeGetBufferFrames() }
        val lat = engine.safeFloat(0f) { engine.nativeGetEstimatedLatencyMs() }
        val cpu = engine.safeFloat(0f) { engine.nativeGetCpuLoadPercent() }
        val pkL = engine.safeFloat(0f) { engine.nativeGetPeakLeft() }
        val pkR = engine.safeFloat(0f) { engine.nativeGetPeakRight() }
        return """{"sr":$sr,"buf":$buf,"lat":$lat,"cpu":$cpu,"pkL":$pkL,"pkR":$pkR}"""
    }
}
