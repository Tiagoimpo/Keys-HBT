package com.keyshbt.app.ui

import android.webkit.JavascriptInterface
import android.os.Handler
import android.os.Looper
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.piano.AudioEngineAdapter
import com.keyshbt.app.piano.PianoAudioPlayer
import com.keyshbt.app.settings.audio_midi.MidiHardwareBridge
import com.keyshbt.app.soundlibrary.SoundLibraryCatalogStore
import com.keyshbt.app.soundlibrary.TimbreVisuals
import com.keyshbt.app.update.AppUpdateManager

class TMWebBridge(
    private val context: Context,
    private val engine: NativeAudioEngine,
    private val fallbackPlayer: PianoAudioPlayer,
    private val onOpenSettings: () -> Unit,
    private val onOpenSoundLibrary: () -> Unit,
    private val onOpenSoundLibraryForSlot: (Int) -> Unit,
    private val onActiveSlotChanged: (Int) -> Unit
) {
    @JavascriptInterface
    fun setActiveSlot(slot: Int) {
        if (slot !in 0..7) return
        MidiHardwareBridge.setActiveSlot(context, slot)
        Handler(Looper.getMainLooper()).post { onActiveSlotChanged(slot) }
    }

    @JavascriptInterface
    fun getMidiStatus(): String = MidiHardwareBridge.connectionStatus

    @JavascriptInterface
    fun getUpdateStatus(): String = AppUpdateManager.lastCheckStatus

    @JavascriptInterface
    fun getActiveSlot(): Int = MidiHardwareBridge.restoreActiveSlot(context)

    @JavascriptInterface
    fun getSlotDisplayData(): String {
        val items = SoundLibraryCatalogStore.loadItems(context)
        val result = JSONArray()
        for (slot in 0..7) {
            val soundId = SoundLibraryCatalogStore.loadSlotSoundId(context, slot)
            val item = items.firstOrNull { it.id == soundId }
            val entry = JSONObject().put("slot", slot)
            if (item != null) {
                val displayName = SoundLibraryCatalogStore.loadSlotPresetName(context, slot)?.takeIf { it.isNotBlank() } ?: item.name
                val visual = TimbreVisuals.resolve(displayName)
                entry.put("name", displayName)
                entry.put("tag", visual.tag)
                entry.put("icon", visual.icon)
                entry.put("fileName", item.fileName)
                entry.put("format", item.format)
            } else {
                entry.put("name", "SEM TIMBRE")
                entry.put("tag", "VAZIO")
                entry.put("icon", "＋")
            }
            result.put(entry)
        }
        return result.toString()
    }
    @JavascriptInterface
    fun openSettings() {
        Handler(Looper.getMainLooper()).post { onOpenSettings() }
    }
    @JavascriptInterface
    fun openSoundLibrary() {
        Handler(Looper.getMainLooper()).post { onOpenSoundLibrary() }
    }

    @JavascriptInterface
    fun openSoundLibraryForSlot(slot: Int) {
        if (slot !in 0..7) return
        Handler(Looper.getMainLooper()).post { onOpenSoundLibraryForSlot(slot) }
    }

    @JavascriptInterface
    fun setMasterVolume(volume: Float) {
        AudioEngineAdapter.setMasterVolume(volume.coerceIn(0f, 1.25f), fallbackPlayer)
    }

    @JavascriptInterface
    fun setSlotVolume(slot: Int, volume: Float) {
        if (slot !in 0..7) return
        AudioEngineAdapter.setSlotVolume(slot, volume.coerceIn(0f, 1f), fallbackPlayer, slot == MidiHardwareBridge.activeSlotIndex)
    }

    @JavascriptInterface
    fun setSlotPan(slot: Int, pan: Float) {
        if (slot !in 0..7) return
        engine.safeCall { engine.nativeSetSlotPan(slot, pan.coerceIn(-1f, 1f)) }
    }

    @JavascriptInterface
    fun setSlotExpression(slot: Int, expression: Float) {
        if (slot !in 0..7) return
        fallbackPlayer.setSlotExpression(slot, expression.coerceIn(0f, 1f))
        engine.safeCall { engine.nativeSetSlotExpression(slot, expression.coerceIn(0f, 1f)) }
    }

    @JavascriptInterface
    fun setSlotEnabled(slot: Int, enabled: Boolean) {
        if (slot !in 0..7) return
        AudioEngineAdapter.setSlotEnabled(slot, enabled, fallbackPlayer)
    }

    @JavascriptInterface
    fun setSlotSolo(slot: Int, solo: Boolean) {
        if (slot !in 0..7) return
        AudioEngineAdapter.setSlotSolo(slot, solo, fallbackPlayer)
    }

    @JavascriptInterface
    fun allNotesOff() {
        AudioEngineAdapter.allNotesOff(fallbackPlayer)
    }

    @JavascriptInterface
    fun setSustain(down: Boolean) {
        AudioEngineAdapter.setSustain(down, fallbackPlayer)
    }

    @JavascriptInterface
    fun noteOn(slot: Int, note: Int, velocity: Int) {
        if (slot !in 0..7 || note !in 0..127) return
        AudioEngineAdapter.noteOn(slot, note, velocity.coerceIn(1, 127) / 127f, fallbackPlayer, allowFallback = false)
    }

    @JavascriptInterface
    fun noteOff(slot: Int, note: Int) {
        if (slot !in 0..7 || note !in 0..127) return
        AudioEngineAdapter.noteOff(slot, note, fallbackPlayer, allowFallback = false)
    }

    @JavascriptInterface
    fun setReverb(amount: Float) {
        engine.safeCall { engine.nativeSetReverbAmount(amount.coerceIn(0f, 1f)) }
    }

    @JavascriptInterface
    fun setChorus(amount: Float) {
        engine.safeCall { engine.nativeSetChorusAmount(amount.coerceIn(0f, 1f)) }
    }

    @JavascriptInterface
    fun setMasterEq(lowDb: Float, highDb: Float) {
        engine.safeCall { engine.nativeSetMasterEq(lowDb.coerceIn(-12f, 12f), highDb.coerceIn(-12f, 12f)) }
    }

    @JavascriptInterface
    fun setLimiter(enabled: Boolean) {
        engine.safeCall { engine.nativeSetLimiterEnabled(enabled) }
    }

    @JavascriptInterface
    fun setSlotParams(
        slot: Int,
        cutoff: Float,
        resonance: Float,
        attack: Float,
        release: Float,
        reverbSend: Float,
        chorusSend: Float,
        eqLow: Float,
        eqHigh: Float
    ) {
        if (slot !in 0..7) return
        engine.safeCall {
            engine.nativeSetSlotParams(
                slot,
                cutoff.coerceIn(0.05f, 1f),
                resonance.coerceIn(0f, 1f),
                attack.coerceIn(0f, 1f),
                release.coerceIn(0f, 1f),
                reverbSend.coerceIn(0f, 1f),
                chorusSend.coerceIn(0f, 1f),
                eqLow.coerceIn(-12f, 12f),
                eqHigh.coerceIn(-12f, 12f)
            )
        }
    }

    @JavascriptInterface
    fun setSlotKeyRange(slot: Int, minNote: Int, maxNote: Int) {
        if (slot !in 0..7) return
        engine.safeCall {
            engine.nativeSetSlotKeyRange(slot, minNote.coerceIn(0, 127), maxNote.coerceIn(0, 127))
        }
    }

    @JavascriptInterface
    fun setSlotVelocityCurve(slot: Int, curve: Int) {
        if (slot !in 0..7) return
        engine.safeCall { engine.nativeSetSlotVelocityCurve(slot, curve.coerceIn(0, 3)) }
    }

    @JavascriptInterface
    fun getPresetCount(slot: Int): Int {
        if (slot !in 0..7) return 0
        return engine.safeInt(0) { engine.nativeGetPresetCount(slot) }
    }

    @JavascriptInterface
    fun getPresetName(slot: Int, preset: Int): String {
        if (slot !in 0..7 || preset < 0) return ""
        return engine.safeString("") { engine.nativeGetPresetName(slot, preset) }
    }

    @JavascriptInterface
    fun selectPreset(slot: Int, preset: Int): Boolean {
        if (slot !in 0..7 || preset < 0) return false
        val selected = engine.safeBool(false) { engine.nativeSelectPreset(slot, preset) }
        if (selected) {
            val name = engine.safeString("") { engine.nativeGetPresetName(slot, preset) }
            SoundLibraryCatalogStore.saveSlotPreset(context, slot, preset, name)
        }
        return selected
    }

    @JavascriptInterface
    fun testAudioOutput(): String {
        if (!AudioEngineAdapter.startEngine()) {
            return "FALHA AO INICIAR ÁUDIO: " +
                (AudioEngineAdapter.lastLoadError ?: "saída de áudio indisponível.")
        }
        if (!engine.isLibraryLoaded) return "FALHA: biblioteca nativa não carregada."
        engine.safeCall { engine.nativeSetTestTone(true) }
        Handler(Looper.getMainLooper()).postDelayed({
            engine.safeCall { engine.nativeSetTestTone(false) }
        }, 2000)
        return "Teste iniciado: você deve ouvir um tom de 440 Hz por 2 segundos."
    }

    @JavascriptInterface
    fun getTelemetry(): String {
        val sr = engine.safeInt(48000) { engine.nativeGetSampleRate() }
        val buf = engine.safeInt(0) { engine.nativeGetBufferFrames() }
        val lat = engine.safeFloat(0f) { engine.nativeGetEstimatedLatencyMs() }
        val cpu = engine.safeFloat(0f) { engine.nativeGetCpuLoadPercent() }
        val cbOverruns = engine.safeInt(0) { engine.nativeGetCallbackOverruns() }
        val silence = engine.safeInt(0) { engine.nativeGetCallbackSilenceCount() }
        val queueOverflows = engine.safeInt(0) { engine.nativeGetCommandQueueOverflows() }
        val renderErrors = engine.safeInt(0) { engine.nativeGetRenderErrors() }
        val pkL = engine.safeFloat(0f) { engine.nativeGetPeakLeft() }
        val pkR = engine.safeFloat(0f) { engine.nativeGetPeakRight() }
        val running = engine.safeBool(false) { engine.nativeIsRunning() }
        return """{"sr":$sr,"buf":$buf,"lat":$lat,"cpu":$cpu,"cbOverruns":$cbOverruns,"silence":$silence,"queueOverflows":$queueOverflows,"renderErrors":$renderErrors,"pkL":$pkL,"pkR":$pkR,"running":$running}"""
    }
}
