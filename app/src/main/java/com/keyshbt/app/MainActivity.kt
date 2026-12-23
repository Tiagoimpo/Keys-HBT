package com.keyshbt.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import com.keyshbt.app.settings.audio_midi.SettingsAudioMidiModule
import com.keyshbt.app.soundlibrary.KeysHbtAppTheme
import com.keyshbt.app.soundlibrary.SoundLibraryModule
import com.keyshbt.app.soundlibrary.SoundLibraryCatalogStore
import com.keyshbt.app.ui.TMWebWorkstationScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        KeysHbtSyncHub.init(this)
        setContent {
            val sync by KeysHbtSyncHub.state.collectAsState()
            var audioMidiConfig by remember { mutableStateOf(AudioMidiConfig()) }
            var settingsOpen by remember { mutableStateOf(false) }
            var soundLibraryOpen by remember { mutableStateOf(SoundLibraryCatalogStore.loadItems(this@MainActivity).isEmpty()) }
            var libraryTargetSlot by remember { mutableStateOf(0) }

            LaunchedEffect(Unit) {
                val savedItems = SoundLibraryCatalogStore.loadItems(this@MainActivity)
                val assignments = (0..7).mapNotNull { slot ->
                    val soundId = SoundLibraryCatalogStore.loadSlotSoundId(this@MainActivity, slot)
                    val item = savedItems.firstOrNull { it.id == soundId }
                    if (item != null) slot to item else null
                }
                withContext(Dispatchers.IO) {
                    if (assignments.isNotEmpty()) {
                        assignments.forEach { (slot, item) ->
                            AudioEngineAdapter.syncSlotSoundFont(
                                slotIndex = slot,
                                localPath = item.filePath,
                                presetIndex = 0,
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
                                presetIndex = 0,
                                fallback = PianoAudioPlayer()
                            )
                        }
                    }
                }
            }

            KeysHbtAppTheme(themeId = sync.appTheme) {
                Box(Modifier.fillMaxSize()) {
                    if (soundLibraryOpen) {
                        SoundLibraryModule(
                            onDoubleTapClose = { soundLibraryOpen = false },
                            initialTargetSlot = libraryTargetSlot,
                            onSoundDoubleTap = { soundLibraryOpen = false },
                            selectedTheme = sync.appTheme,
                            onThemeChange = { KeysHbtSyncHub.setAppTheme(this@MainActivity, it) },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        TMWebWorkstationScreen(
                            engine = NativeAudioEngine,
                            onOpenSettings = { settingsOpen = true },
                            onOpenSoundLibrary = { libraryTargetSlot = 0; soundLibraryOpen = true },
                            onOpenSoundLibraryForSlot = { slot -> libraryTargetSlot = slot.coerceIn(0, 7); soundLibraryOpen = true },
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
                                        onConfigChange = { audioMidiConfig = it },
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
