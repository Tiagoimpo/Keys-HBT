package com.keyshbt.app

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.piano.AudioEngineAdapter
import com.keyshbt.app.piano.PianoAudioPlayer
import com.keyshbt.app.settings.audio_midi.AudioMidiConfig
import com.keyshbt.app.settings.audio_midi.AudioMidiConfigStore
import com.keyshbt.app.settings.audio_midi.SettingsAudioMidiModule
import com.keyshbt.app.settings.audio_midi.MidiHardwareBridge
import com.keyshbt.app.settings.audio_midi.MidiMappingStore
import com.keyshbt.app.settings.audio_midi.AudioDeviceRouter
import com.keyshbt.app.settings.audio_midi.MidiLearnState
import com.keyshbt.app.midi.MidiControllerManager
import com.keyshbt.app.soundlibrary.KeysHbtAppTheme
import com.keyshbt.app.soundlibrary.SoundLibraryModule
import com.keyshbt.app.soundlibrary.SoundLibraryCatalogStore
import com.keyshbt.app.ui.TMWebWorkstationScreen
import com.keyshbt.app.update.AppUpdateManager
import com.keyshbt.app.update.ReleaseUpdate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val resumeCounter = androidx.compose.runtime.mutableIntStateOf(0)
    private val midiNoteSlots = java.util.concurrent.ConcurrentHashMap<Int, java.util.concurrent.ConcurrentLinkedDeque<Int>>()
    private val midiMappedNotes = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
    private val midiFallbackPlayer = PianoAudioPlayer()

    private fun connectMidi(preferredId: String?, onStatus: (String) -> Unit) {
        AudioEngineAdapter.allNotesOff(midiFallbackPlayer)
        MidiHardwareBridge.disconnect()
        midiNoteSlots.clear()
        midiMappedNotes.clear()
        MidiControllerManager.load(this)
        MidiHardwareBridge.connect(
            context = this,
            preferredId = preferredId,
            onNoteOn = { channel, note, velocity ->
                val noteKey = (channel.coerceIn(0, 15) shl 7) or note.coerceIn(0, 127)
                val learned = MidiLearnState.captureNote(channel, note)
                val mapped = !learned && MidiControllerManager.handleIncomingNote(
                    this, channel, note, (velocity * 127f).toInt(), true, midiFallbackPlayer
                )
                if (learned || mapped) {
                    midiMappedNotes.add(noteKey)
                } else {
                    val slot = MidiHardwareBridge.activeSlotIndex.coerceIn(0, 7)
                    midiNoteSlots.computeIfAbsent(noteKey) { java.util.concurrent.ConcurrentLinkedDeque<Int>() }.addLast(slot)
                    val engineRunning = AudioEngineAdapter.isRunning()
                    val hasSoundFont = AudioEngineAdapter.hasSoundFont(slot)
                    val message = when {
                        !engineRunning -> "MIDI recebeu nota $note • motor de áudio parado"
                        !hasSoundFont -> "MIDI recebeu nota $note • PART " + (slot + 1) + " sem SF2"
                        else -> "MIDI ativo • nota $note • PART " + (slot + 1)
                    }
                    android.os.Handler(android.os.Looper.getMainLooper()).post { onStatus(message) }
                    AudioEngineAdapter.noteOn(slot, note, velocity, midiFallbackPlayer, allowFallback = false)
                }
            },
            onNoteOff = { channel, note ->
                val noteKey = (channel.coerceIn(0, 15) shl 7) or note.coerceIn(0, 127)
                if (midiMappedNotes.remove(noteKey)) {
                    MidiControllerManager.handleIncomingNote(this, channel, note, 0, false, midiFallbackPlayer)
                } else {
                    val owners = midiNoteSlots[noteKey]
                    val slot = owners?.pollFirst() ?: MidiHardwareBridge.activeSlotIndex
                    if (owners != null && owners.isEmpty()) midiNoteSlots.remove(noteKey, owners)
                    AudioEngineAdapter.noteOff(slot.coerceIn(0, 7), note, midiFallbackPlayer, allowFallback = false)
                }
            },
            onSustain = { down ->
                AudioEngineAdapter.setSustain(down, midiFallbackPlayer)
            },
            onStatus = { status ->
                if (status.contains("desconectado", ignoreCase = true) || status.contains("procurando", ignoreCase = true)) {
                    midiNoteSlots.clear()
                    midiMappedNotes.clear()
                    AudioEngineAdapter.allNotesOff(midiFallbackPlayer)
                }
                onStatus(status)
            },
            onControlChange = { channel, cc, value ->
                if (!MidiLearnState.capture(channel, cc)) {
                    MidiControllerManager.handleIncomingCc(this, channel, cc, value, midiFallbackPlayer)
                }
            },
            onPitchBend = { _, normalized ->
                AudioEngineAdapter.setPitchBend(normalized, midiFallbackPlayer)
            }
        )
    }

    override fun onResume() {
        super.onResume()
        resumeCounter.intValue++
    }

    override fun onDestroy() {
        MidiHardwareBridge.disconnect()
        midiNoteSlots.clear()
        AudioEngineAdapter.stopEngine(midiFallbackPlayer)
        midiFallbackPlayer.release()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        KeysHbtSyncHub.init(this)
        setContent {
            val resumeTick = resumeCounter.intValue
            val sync by KeysHbtSyncHub.state.collectAsState()
            var audioMidiConfig by remember { mutableStateOf(AudioMidiConfigStore.load(this@MainActivity)) }
            var midiInitialized by remember { mutableStateOf(false) }
            var settingsOpen by remember { mutableStateOf(false) }
            var soundLibraryOpen by remember { mutableStateOf(false) }
            var libraryTargetSlot by remember { mutableStateOf(0) }
            var availableUpdate by remember { mutableStateOf<ReleaseUpdate?>(null) }
            var showUpdatePrompt by remember { mutableStateOf(false) }
            var showUpdateDialog by remember { mutableStateOf(false) }
            var showUpdateResultDialog by remember { mutableStateOf(false) }
            var checkingUpdate by remember { mutableStateOf(false) }
            var hasAskedUpdateThisSession by remember { mutableStateOf(false) }
            var updateDownloading by remember { mutableStateOf(false) }
            var updateStatus by remember { mutableStateOf<String?>(null) }
            var midiStatus by remember { mutableStateOf(MidiHardwareBridge.connectionStatus) }
            val reconnectMidi: (String?) -> Unit = { preferredId ->
                connectMidi(preferredId) { status -> midiStatus = status }
            }
            val updateScope = rememberCoroutineScope()

            val downloadAndInstallUpdate: (ReleaseUpdate) -> Unit = { update ->
                if (!updateDownloading) {
                    updateScope.launch {
                        updateDownloading = true
                        updateStatus = "Baixando ${update.versionName}..."
                        try {
                            val apk = withContext(Dispatchers.IO) {
                                AppUpdateManager.downloadApk(this@MainActivity, update)
                            }
                            updateStatus = "Download concluído. Abrindo instalador do Android..."
                            AppUpdateManager.installApk(this@MainActivity, apk)
                        } catch (error: Exception) {
                            updateStatus = error.message ?: "Não foi possível baixar a atualização."
                        } finally {
                            updateDownloading = false
                        }
                    }
                }
            }

            val installPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                if (Build.VERSION.SDK_INT < 26 || packageManager.canRequestPackageInstalls()) {
                    availableUpdate?.let { downloadAndInstallUpdate(it) }
                } else {
                    updateStatus = "Permissão não concedida. Autorize a instalação para continuar."
                }
            }

            LaunchedEffect(resumeTick) {
                if (resumeTick > 0 && !hasAskedUpdateThisSession) {
                    hasAskedUpdateThisSession = true
                    delay(500)
                    showUpdatePrompt = true
                }
            }

            LaunchedEffect(audioMidiConfig.bufferFrames) {
                if (!midiInitialized) MidiHardwareBridge.restoreActiveSlot(this@MainActivity)
                val audioReady = withContext(Dispatchers.IO) {
                    // Reabrir o stream aplica de verdade o buffer selecionado na configuração.
                    AudioEngineAdapter.stopEngine()
                    val preferredOutput = AudioDeviceRouter.resolvePreferredDevice(
                        this@MainActivity,
                        AudioDeviceRouter.listOutputDevices(this@MainActivity)
                    )
                    AudioEngineAdapter.setPreferredDeviceId(preferredOutput?.id ?: -1)
                    val started = AudioEngineAdapter.startEngine(
                        preferExclusive = true,
                        preferredBufferFrames = audioMidiConfig.bufferFrames
                    )
                    if (started) {
                        val savedItems = SoundLibraryCatalogStore.loadItems(this@MainActivity)
                        val assignments = (0..7).mapNotNull { slot ->
                            val soundId = SoundLibraryCatalogStore.loadSlotSoundId(this@MainActivity, slot)
                            val item = savedItems.firstOrNull { it.id == soundId }
                            if (item != null) Triple(slot, item, SoundLibraryCatalogStore.loadSlotPresetIndex(this@MainActivity, slot)) else null
                        }
                        if (assignments.isNotEmpty()) {
                            assignments.forEach { (slot, item, presetIndex) ->
                                AudioEngineAdapter.syncSlotSoundFont(
                                    slotIndex = slot,
                                    localPath = item.filePath,
                                    presetIndex = presetIndex,
                                    fallback = PianoAudioPlayer()
                                )
                            }
                        } else {
                            val activeId = SoundLibraryCatalogStore.loadActiveId(this@MainActivity)
                            val activeItem = savedItems.firstOrNull { it.id == activeId } ?: savedItems.firstOrNull()
                            if (activeItem != null) {
                                AudioEngineAdapter.syncSlotSoundFont(
                                    slotIndex = 0,
                                    localPath = activeItem.filePath,
                                    presetIndex = SoundLibraryCatalogStore.loadSlotPresetIndex(this@MainActivity, 0),
                                    fallback = PianoAudioPlayer()
                                )
                            }
                        }
                    }
                    started
                }
                if (!audioReady) midiStatus = "Áudio indisponível — verifique a saída de som"
                if (!midiInitialized) {
                    reconnectMidi(MidiMappingStore.loadSelectedMidiId(this@MainActivity))
                    midiInitialized = true
                }
            }

            KeysHbtAppTheme(themeId = sync.appTheme) {
                Box(Modifier.fillMaxSize()) {
                    if (showUpdatePrompt) {
                        AlertDialog(
                            onDismissRequest = { if (!checkingUpdate) showUpdatePrompt = false },
                            title = { Text("DESEJA ATUALIZAR O APP?", fontWeight = FontWeight.Bold) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Vamos procurar a versão mais recente do KEYS HBT. Se houver uma atualização, você poderá baixar e instalar.")
                                    if (checkingUpdate) {
                                        CircularProgressIndicator()
                                        Text("Verificando a versão mais recente...")
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    enabled = !checkingUpdate,
                                    onClick = {
                                        checkingUpdate = true
                                        updateScope.launch {
                                            val update = withContext(Dispatchers.IO) {
                                                AppUpdateManager.checkForUpdate(this@MainActivity)
                                            }
                                            checkingUpdate = false
                                            showUpdatePrompt = false
                                            if (update != null) {
                                                availableUpdate = update
                                                showUpdateDialog = true
                                                updateStatus = null
                                                if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
                                                    installPermissionLauncher.launch(
                                                        Intent(
                                                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                            Uri.parse("package:$packageName")
                                                        )
                                                    )
                                                } else {
                                                    downloadAndInstallUpdate(update)
                                                }
                                            } else {
                                                updateStatus = AppUpdateManager.lastCheckStatus
                                                showUpdateResultDialog = true
                                            }
                                        }
                                    }
                                ) { Text(if (checkingUpdate) "VERIFICANDO..." else "SIM, VERIFICAR") }
                            },
                            dismissButton = {
                                TextButton(
                                    enabled = !checkingUpdate,
                                    onClick = { showUpdatePrompt = false }
                                ) { Text("NÃO AGORA") }
                            }
                        )
                    }
                    if (showUpdateResultDialog) {
                        AlertDialog(
                            onDismissRequest = { showUpdateResultDialog = false },
                            title = { Text("VERIFICAÇÃO CONCLUÍDA", fontWeight = FontWeight.Bold) },
                            text = { Text(updateStatus ?: "Não foi possível confirmar se existe uma nova versão.") },
                            confirmButton = {
                                Button(onClick = { showUpdateResultDialog = false }) { Text("OK") }
                            }
                        )
                    }
                    if (showUpdateDialog && availableUpdate != null) {
                        val update = availableUpdate!!
                        AlertDialog(
                            onDismissRequest = { if (!updateDownloading) showUpdateDialog = false },
                            title = {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("NOVA ATUALIZAÇÃO DISPONÍVEL", fontWeight = FontWeight.Bold)
                                    Text(update.versionName, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
                                }
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(update.notes, style = MaterialTheme.typography.bodyMedium)
                                    updateStatus?.let {
                                        Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(
                                        "A instalação será confirmada pelo Android.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    enabled = !updateDownloading,
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
                                            installPermissionLauncher.launch(
                                                Intent(
                                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                    Uri.parse("package:$packageName")
                                                )
                                            )
                                        } else {
                                            downloadAndInstallUpdate(update)
                                        }
                                    }
                                ) {
                                    Text(if (updateDownloading) "BAIXANDO..." else "ATUALIZAR AGORA")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    enabled = !updateDownloading,
                                    onClick = { showUpdateDialog = false }
                                ) { Text("MAIS TARDE") }
                            }
                        )
                    }
                    // Mantém a WebView da workstation montada enquanto a biblioteca aparece por cima.
                    // Assim o teclado e o estado atual da tela não são reiniciados ao fechar a biblioteca.
                    TMWebWorkstationScreen(
                        engine = NativeAudioEngine,
                        fallbackPlayer = midiFallbackPlayer,
                        onOpenSettings = { settingsOpen = true },
                        onOpenSoundLibrary = { libraryTargetSlot = MidiHardwareBridge.activeSlotIndex.coerceIn(0, 7); soundLibraryOpen = true },
                        onOpenSoundLibraryForSlot = { slot ->
                            libraryTargetSlot = slot.coerceIn(0, 7)
                            MidiHardwareBridge.setActiveSlot(this@MainActivity, libraryTargetSlot)
                            soundLibraryOpen = true
                        },
                        onActiveSlotChanged = { MidiHardwareBridge.setActiveSlot(it) },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (soundLibraryOpen) {
                        SoundLibraryModule(
                            onDoubleTapClose = { soundLibraryOpen = false },
                            initialTargetSlot = libraryTargetSlot,
                            onSoundDoubleTap = { soundLibraryOpen = false },
                            selectedTheme = sync.appTheme,
                            onThemeChange = { KeysHbtSyncHub.setAppTheme(this@MainActivity, it) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (settingsOpen) {
                        Dialog(onDismissRequest = { settingsOpen = false }) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 720.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 8.dp
                            ) {
                                Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("CONFIGURAÇÕES", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("Áudio, latência e MIDI", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(onClick = { settingsOpen = false }) { Text("FECHAR") }
                                    }
                                    HorizontalDivider()
                                    SettingsAudioMidiModule(
                                        config = audioMidiConfig,
                                        onConfigChange = {
                                            audioMidiConfig = it
                                            AudioMidiConfigStore.save(this@MainActivity, it)
                                        },
                                        midiConnectionStatus = midiStatus,
                                        onMidiDeviceSelected = { id -> reconnectMidi(id) },
                                        onAudioDeviceSelected = { deviceId ->
                                            updateScope.launch {
                                                val restartResult = withContext(Dispatchers.IO) {
                                                    AudioEngineAdapter.stopEngine()
                                                    AudioEngineAdapter.setPreferredDeviceId(deviceId ?: -1)
                                                    val started = AudioEngineAdapter.startEngine(
                                                        preferExclusive = true,
                                                        preferredBufferFrames = audioMidiConfig.bufferFrames
                                                    )
                                                    var allSoundsRestored = true
                                                    if (started) {
                                                        val savedItems = SoundLibraryCatalogStore.loadItems(this@MainActivity)
                                                        for (slot in 0..7) {
                                                            val soundId = SoundLibraryCatalogStore.loadSlotSoundId(this@MainActivity, slot)
                                                            val item = savedItems.firstOrNull { it.id == soundId }
                                                            if (item != null) {
                                                                val restored = AudioEngineAdapter.syncSlotSoundFont(
                                                                    slotIndex = slot,
                                                                    localPath = item.filePath,
                                                                    presetIndex = SoundLibraryCatalogStore.loadSlotPresetIndex(this@MainActivity, slot),
                                                                    fallback = PianoAudioPlayer()
                                                                )
                                                                if (!restored) allSoundsRestored = false
                                                            }
                                                        }
                                                    }
                                                    started to allSoundsRestored
                                                }
                                                if (!restartResult.first) {
                                                    midiStatus = "Falha ao abrir a saída de áudio selecionada"
                                                } else if (!restartResult.second) {
                                                    midiStatus = "Áudio conectado; um ou mais timbres não puderam ser restaurados"
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
