package com.keyshbt.app

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.data.MidiRule
import com.keyshbt.app.data.SoundFontRepository
import com.keyshbt.app.data.StageSlotState
import com.keyshbt.app.data.createDefaultScenes
import com.keyshbt.app.data.createDefaultSlots
import com.keyshbt.app.data.defaultLaunchkeyMk4Rules
import com.keyshbt.app.midi.MidiControllerManager
import com.keyshbt.app.ui.stage.KeysHbtStageScreen
import com.keyshbt.app.ui.theme.KeysHbtTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class MainActivity : ComponentActivity() {

    private var midiManager: MidiControllerManager? = null
    private var prototypeWebView: WebView? = null
    private val uiHandler = Handler(Looper.getMainLooper())

    private fun loadSavedMidiRules(context: Context): List<MidiRule> {
        val prefs = context.getSharedPreferences("tm_timbres_midi_prefs", Context.MODE_PRIVATE)
        val raw = prefs.getString("midi_rules_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<MidiRule>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                result += MidiRule(
                    id = obj.optString("id", "rule_$i"),
                    controlType = obj.optString("controlType", "CC"),
                    controlNumber = obj.optInt("controlNumber", 0),
                    channel = obj.optInt("channel", 0),
                    action = obj.optString("action", "SLOT_VOL"),
                    targetSlot = obj.optInt("targetSlot", 0),
                    targetScene = obj.optInt("targetScene", 0)
                )
            }
            result
        }.getOrElse { emptyList() }
    }

    private fun saveMidiRulesLocal(context: Context, rules: List<MidiRule>) {
        val arr = JSONArray()
        rules.forEach { rule ->
            arr.put(
                JSONObject().apply {
                    put("id", rule.id)
                    put("controlType", rule.controlType)
                    put("controlNumber", rule.controlNumber)
                    put("channel", rule.channel)
                    put("action", rule.action)
                    put("targetSlot", rule.targetSlot)
                    put("targetScene", rule.targetScene)
                }
            )
        }
        context.getSharedPreferences("tm_timbres_midi_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("midi_rules_json", arr.toString())
            .apply()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NativeAudioEngine.safeCall {
            NativeAudioEngine.nativeStartEngine(preferExclusive = true, preferredBufferFrames = 64)
        }

        setContent {
            KeysHbtTheme {
                val scope = rememberCoroutineScope()

                var sampleRate by remember {
                    mutableIntStateOf(NativeAudioEngine.safeInt(48000) { NativeAudioEngine.nativeGetSampleRate() })
                }
                var bufferFrames by remember {
                    mutableIntStateOf(NativeAudioEngine.safeInt(64) { NativeAudioEngine.nativeGetBufferFrames() })
                }
                var latencyMs by remember {
                    mutableFloatStateOf(NativeAudioEngine.safeFloat(2.7f) { NativeAudioEngine.nativeGetEstimatedLatencyMs() })
                }
                var cpuLoad by remember { mutableFloatStateOf(0f) }
                var peakL by remember { mutableFloatStateOf(0f) }
                var peakR by remember { mutableFloatStateOf(0f) }
                var exclusiveMode by remember {
                    mutableStateOf(NativeAudioEngine.safeBool(false) { NativeAudioEngine.nativeIsExclusiveMode() })
                }

                var midiStatus by remember { mutableStateOf("Aguardando Novation Launchkey MK4 (USB-MIDI)") }
                var midiConnected by remember { mutableStateOf(false) }
                var lastMidiEvent by remember { mutableStateOf("MIDI READY") }

                var midiLearnArmed by remember { mutableStateOf(false) }
                var midiLearnAction by remember { mutableStateOf("SLOT_VOL") }
                var midiLearnSlot by remember { mutableIntStateOf(0) }
                val midiRules = remember {
                    mutableStateListOf<MidiRule>().apply { addAll(defaultLaunchkeyMk4Rules()) }
                }

                val scenes = remember { createDefaultScenes() }
                var activeSceneIndex by remember { mutableIntStateOf(0) }

                val slots = remember {
                    mutableStateListOf<StageSlotState>().apply { addAll(createDefaultSlots()) }
                }
                var selectedSlotIndex by remember { mutableIntStateOf(0) }

                val installedSoundFonts = remember {
                    mutableStateListOf<File>().apply {
                        addAll(SoundFontRepository.listInstalledSoundFonts(this@MainActivity))
                    }
                }

                var masterVolume by remember { mutableFloatStateOf(0.85f) }
                var limiterEnabled by remember { mutableStateOf(true) }
                var reverbAmount by remember { mutableFloatStateOf(0.22f) }
                var chorusAmount by remember { mutableFloatStateOf(0.12f) }
                var masterEqLow by remember { mutableFloatStateOf(0f) }
                var masterEqHigh by remember { mutableFloatStateOf(0f) }
                var sustainDown by remember { mutableStateOf(false) }

                var showWebPrototype by remember { mutableStateOf(true) }
                var rulesLoaded by remember { mutableStateOf(false) }

                fun safeSlotIndex(idx: Int): Int {
                    if (slots.isEmpty()) return 0
                    return idx.coerceIn(0, slots.lastIndex)
                }

                fun shouldSlotSound(slot: StageSlotState, anySoloActive: Boolean): Boolean {
                    if (!slot.isEnabled) return false
                    return if (anySoloActive) slot.isSolo else true
                }

                fun triggerAudibleNoteOn(note: Int, velocity: Int) {
                    val anySolo = slots.any { it.isEnabled && it.isSolo }
                    for (s in slots.indices) {
                        val slot = slots[s]
                        if (shouldSlotSound(slot, anySolo)) {
                            val idxCopy = slot.index
                            NativeAudioEngine.safeCall {
                                NativeAudioEngine.nativeNoteOn(idxCopy, note, velocity)
                            }
                        }
                    }
                }

                fun triggerAudibleNoteOff(note: Int) {
                    for (s in slots.indices) {
                        val idxCopy = slots[s].index
                        NativeAudioEngine.safeCall {
                            NativeAudioEngine.nativeNoteOff(idxCopy, note)
                        }
                    }
                }

                fun pushSlotToNative(slot: StageSlotState) {
                    NativeAudioEngine.safeCall {
                        NativeAudioEngine.nativeSetSlotEnabled(slot.index, slot.isEnabled)
                        NativeAudioEngine.nativeSetSlotSolo(slot.index, slot.isSolo)
                        NativeAudioEngine.nativeSetSlotVolume(slot.index, slot.volume)
                        NativeAudioEngine.nativeSetSlotPan(slot.index, slot.pan)
                        NativeAudioEngine.nativeSetSlotTranspose(slot.index, slot.transposeSemitones)
                        NativeAudioEngine.nativeSetSlotKeyRange(slot.index, slot.minNote, slot.maxNote)
                        NativeAudioEngine.nativeSetSlotVelocityCurve(slot.index, slot.velocityCurve)
                        NativeAudioEngine.nativeSetSlotParams(
                            slot.index,
                            slot.cutoff,
                            slot.resonance,
                            slot.attack,
                            slot.release,
                            slot.reverbSend,
                            slot.chorusSend,
                            slot.eqLow,
                            slot.eqHigh
                        )
                    }
                }

                fun assignSoundFont(slotIdx: Int, file: File) {
                    if (slots.isEmpty()) return
                    val safeIdx = safeSlotIndex(slotIdx)
                    scope.launch {
                        val loaded = withContext(Dispatchers.IO) {
                            NativeAudioEngine.safeBool(false) {
                                NativeAudioEngine.nativeLoadSoundFont(safeIdx, file.absolutePath, slots[safeIdx].presetIndex)
                            }
                        }
                        val pCount = NativeAudioEngine.safeInt(0) { NativeAudioEngine.nativeGetPresetCount(safeIdx) }
                        val pName = if (pCount > 0) {
                            NativeAudioEngine.safeString("Preset 1") { NativeAudioEngine.nativeGetPresetName(safeIdx, 0) }
                                .ifBlank { "Preset 1" }
                        } else {
                            if (loaded) "SF2 Loaded" else "Fallback Synth"
                        }
                        val updated = slots[safeIdx].copy(
                            sf2FileName = file.name,
                            sf2Path = file.absolutePath,
                            presetIndex = 0,
                            presetName = pName,
                            isEnabled = true
                        )
                        slots[safeIdx] = updated
                        pushSlotToNative(updated)
                    }
                }

                fun applyScene(sceneIdx: Int) {
                    val target = scenes.getOrNull(sceneIdx) ?: return
                    activeSceneIndex = sceneIdx
                    target.slots.forEachIndexed { idx, presetSlot ->
                        if (idx < slots.size) {
                            val current = slots[idx]
                            val merged = current.copy(
                                title = presetSlot.title,
                                isEnabled = presetSlot.isEnabled,
                                isSolo = presetSlot.isSolo,
                                volume = presetSlot.volume,
                                pan = presetSlot.pan,
                                transposeSemitones = presetSlot.transposeSemitones,
                                minNote = presetSlot.minNote,
                                maxNote = presetSlot.maxNote,
                                velocityCurve = presetSlot.velocityCurve,
                                reverbSend = presetSlot.reverbSend,
                                chorusSend = presetSlot.chorusSend
                            )
                            slots[idx] = merged
                            pushSlotToNative(merged)
                        }
                    }
                }

                fun applyRuleValue(rule: MidiRule, isNoteOn: Boolean, value0To127: Int) {
                    if (slots.isEmpty()) return
                    val norm = (value0To127 / 127f).coerceIn(0f, 1f)
                    val sIdx = safeSlotIndex(rule.targetSlot)
                    when (rule.action) {
                        "SLOT_VOL" -> {
                            val updated = slots[sIdx].copy(volume = norm * 1.15f)
                            slots[sIdx] = updated
                            NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotVolume(sIdx, updated.volume) }
                        }
                        "SLOT_MUTE" -> {
                            if (isNoteOn && value0To127 >= 64) {
                                val updated = slots[sIdx].copy(isEnabled = !slots[sIdx].isEnabled)
                                slots[sIdx] = updated
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotEnabled(sIdx, updated.isEnabled) }
                            }
                        }
                        "SLOT_SOLO" -> {
                            if (isNoteOn && value0To127 >= 64) {
                                val updated = slots[sIdx].copy(isSolo = !slots[sIdx].isSolo)
                                slots[sIdx] = updated
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSlotSolo(sIdx, updated.isSolo) }
                            }
                        }
                        "SCENE_SELECT" -> {
                            if (isNoteOn && value0To127 >= 64) {
                                applyScene(rule.targetScene)
                            }
                        }
                        "MASTER_VOL" -> {
                            masterVolume = norm * 1.15f
                            NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetMasterVolume(masterVolume) }
                        }
                        "SUSTAIN" -> {
                            val down = value0To127 >= 64
                            sustainDown = down
                            NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSustain(down) }
                        }
                        "PANIC" -> {
                            if (isNoteOn && value0To127 >= 64) {
                                sustainDown = false
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeAllNotesOff() }
                            }
                        }
                    }
                }

                val sf2Picker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            val imported = withContext(Dispatchers.IO) {
                                SoundFontRepository.importSoundFontFromUri(this@MainActivity, uri)
                            }
                            if (imported != null) {
                                installedSoundFonts.clear()
                                installedSoundFonts.addAll(SoundFontRepository.listInstalledSoundFonts(this@MainActivity))
                                val targetSlot = safeSlotIndex(selectedSlotIndex)
                                assignSoundFont(targetSlot, imported)
                                notifyWebViewSf2Imported(targetSlot, imported.name)
                            }
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    val savedRules = loadSavedMidiRules(this@MainActivity)
                    if (savedRules.isNotEmpty()) {
                        midiRules.clear()
                        midiRules.addAll(savedRules)
                    }
                    rulesLoaded = true

                    slots.forEach { pushSlotToNative(it) }
                    NativeAudioEngine.safeCall {
                        NativeAudioEngine.nativeSetMasterVolume(masterVolume)
                        NativeAudioEngine.nativeSetLimiterEnabled(limiterEnabled)
                        NativeAudioEngine.nativeSetReverbAmount(reverbAmount)
                        NativeAudioEngine.nativeSetChorusAmount(chorusAmount)
                        NativeAudioEngine.nativeSetMasterEq(masterEqLow, masterEqHigh)
                    }

                    val mgr = MidiControllerManager(
                        context = this@MainActivity,
                        onStatusChange = { status: String, connected: Boolean ->
                            midiStatus = status
                            midiConnected = connected
                        },
                        onNoteOn = { note: Int, ch: Int, vel: Int ->
                            lastMidiEvent = "N:$note V:$vel C${ch + 1}"
                            if (midiLearnArmed) {
                                midiRules.removeAll { it.controlType == "NOTE" && it.controlNumber == note }
                                midiRules += MidiRule(
                                    id = "note_${ch}_$note",
                                    controlType = "NOTE",
                                    controlNumber = note,
                                    channel = ch,
                                    action = midiLearnAction,
                                    targetSlot = midiLearnSlot
                                )
                                midiLearnArmed = false
                            }
                            val matching = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note }
                            if (matching.isNotEmpty()) {
                                matching.forEach { rule -> applyRuleValue(rule, true, vel) }
                            } else {
                                triggerAudibleNoteOn(note, vel)
                            }
                        },
                        onNoteOff = { note: Int, _: Int ->
                            val matching = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note }
                            if (matching.isNotEmpty()) {
                                matching.forEach { rule -> applyRuleValue(rule, false, 0) }
                            } else {
                                triggerAudibleNoteOff(note)
                            }
                        },
                        onControlChange = { cc: Int, ch: Int, value: Int ->
                            lastMidiEvent = "CC:$cc V:$value C${ch + 1}"
                            if (midiLearnArmed && value > 8) {
                                midiRules.removeAll { it.controlType == "CC" && it.controlNumber == cc }
                                midiRules += MidiRule(
                                    id = "cc_${ch}_$cc",
                                    controlType = "CC",
                                    controlNumber = cc,
                                    channel = ch,
                                    action = midiLearnAction,
                                    targetSlot = midiLearnSlot
                                )
                                midiLearnArmed = false
                                return@MidiControllerManager
                            }
                            midiRules.filter { it.controlType == "CC" && it.controlNumber == cc }
                                .forEach { rule -> applyRuleValue(rule, value >= 64, value) }
                        },
                        onPitchBend = { _: Int, norm: Float ->
                            NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetPitchBend(norm) }
                        },
                        onProgramChange = { program: Int, _: Int ->
                            if (scenes.isNotEmpty()) {
                                applyScene(program % scenes.size)
                            }
                        }
                    )
                    midiManager = mgr
                    mgr.start()
                }

                LaunchedEffect(midiRules.toList(), rulesLoaded) {
                    if (rulesLoaded) {
                        saveMidiRulesLocal(this@MainActivity, midiRules.toList())
                    }
                }

                LaunchedEffect(showWebPrototype) {
                    if (showWebPrototype) return@LaunchedEffect
                    while (true) {
                        delay(180L)
                        sampleRate = NativeAudioEngine.safeInt(sampleRate) { NativeAudioEngine.nativeGetSampleRate() }
                        bufferFrames = NativeAudioEngine.safeInt(bufferFrames) { NativeAudioEngine.nativeGetBufferFrames() }
                        latencyMs = NativeAudioEngine.safeFloat(latencyMs) { NativeAudioEngine.nativeGetEstimatedLatencyMs() }
                        cpuLoad = NativeAudioEngine.safeFloat(0f) { NativeAudioEngine.nativeGetCpuLoadPercent() }
                        peakL = NativeAudioEngine.safeFloat(0f) { NativeAudioEngine.nativeGetPeakLeft() }
                        peakR = NativeAudioEngine.safeFloat(0f) { NativeAudioEngine.nativeGetPeakRight() }
                        exclusiveMode = NativeAudioEngine.safeBool(exclusiveMode) { NativeAudioEngine.nativeIsExclusiveMode() }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF060B14))
                ) {
                    if (showWebPrototype) {
                        PrototypeWebView(
                            modifier = Modifier.fillMaxSize(),
                            assetUrl = "file:///android_asset/home_stage_faders_prototype.html",
                            onTriggerPanic = {
                                sustainDown = false
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeAllNotesOff() }
                            },
                            onSetSustain = { down ->
                                sustainDown = down
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSustain(down) }
                            },
                            onOpenSf2Picker = { slotIdx ->
                                selectedSlotIndex = safeSlotIndex(slotIdx)
                                sf2Picker.launch(arrayOf("*/*"))
                            },
                            onWebViewReady = { wv -> prototypeWebView = wv }
                        )
                    } else {
                        KeysHbtStageScreen(
                            modifier = Modifier.fillMaxSize(),
                            sustainActive = sustainDown,
                            onToggleSustain = {
                                val next = !sustainDown
                                sustainDown = next
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeSetSustain(next) }
                            },
                            onPanic = {
                                sustainDown = false
                                NativeAudioEngine.safeCall { NativeAudioEngine.nativeAllNotesOff() }
                            },
                            onOpenSoundfontPicker = { slotIdx ->
                                selectedSlotIndex = safeSlotIndex(slotIdx)
                                sf2Picker.launch(arrayOf("*/*"))
                            },
                            onNavigate = { route ->
                                if (route == "PAD" || route == "SEQUENCER") {
                                    showWebPrototype = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun notifyWebViewSf2Imported(slotIdx: Int, fileName: String) {
        val safeName = fileName
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", " ")
            .replace("\r", " ")
        uiHandler.post {
            prototypeWebView?.evaluateJavascript(
                "if (typeof window.onNativeSf2Imported === 'function') { window.onNativeSf2Imported($slotIdx, '$safeName'); }",
                null
            )
        }
    }

    override fun onDestroy() {
        uiHandler.removeCallbacksAndMessages(null)
        midiManager?.stop()
        midiManager = null
        prototypeWebView?.apply {
            removeJavascriptInterface("AndroidBridge")
            stopLoading()
            destroy()
        }
        prototypeWebView = null
        NativeAudioEngine.safeCall { NativeAudioEngine.nativeStopEngine() }
        super.onDestroy()
    }
}

private class KeysHbtBridge(
    private val mainHandler: Handler,
    private val onPanicAction: () -> Unit,
    private val onSustainAction: (Boolean) -> Unit,
    private val onOpenSf2PickerAction: (Int) -> Unit = {}
) {
    @JavascriptInterface
    fun panic() {
        mainHandler.post { onPanicAction() }
    }

    @JavascriptInterface
    fun setSustain(enabled: Boolean) {
        mainHandler.post { onSustainAction(enabled) }
    }

    @JavascriptInterface
    fun openSf2Picker(slotIndex: Int) {
        mainHandler.post { onOpenSf2PickerAction(slotIndex) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PrototypeWebView(
    modifier: Modifier = Modifier,
    assetUrl: String,
    onTriggerPanic: () -> Unit,
    onSetSustain: (Boolean) -> Unit,
    onOpenSf2Picker: (Int) -> Unit = {},
    onWebViewReady: (WebView) -> Unit = {}
) {
    val bridgeHandler = remember { Handler(Looper.getMainLooper()) }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = true
                    allowContentAccess = true
                    mediaPlaybackRequiresUserGesture = false
                    cacheMode = WebSettings.LOAD_DEFAULT
                }

                addJavascriptInterface(
                    KeysHbtBridge(
                        mainHandler = bridgeHandler,
                        onPanicAction = onTriggerPanic,
                        onSustainAction = onSetSustain,
                        onOpenSf2PickerAction = onOpenSf2Picker
                    ),
                    "AndroidBridge"
                )

                loadUrl(assetUrl)
                onWebViewReady(this)
            }
        }
    )
}
