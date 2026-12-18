package com.keyshbt.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.keyshbt.app.fadersknobs.FaderKnobModule
import com.keyshbt.app.piano.PianoConfig
import com.keyshbt.app.piano.PianoModule
import com.keyshbt.app.settings.audio_midi.AudioMidiConfig
import com.keyshbt.app.settings.audio_midi.SettingsAudioMidiModule
import com.keyshbt.app.soundlibrary.KeysHbtAppTheme
import com.keyshbt.app.soundlibrary.SoundLibraryModule

private enum class AppTab(val label: String) {
    PIANO("Piano"),
    FADERS("Fader e Knob"),
    SETTINGS("Configurações"),
    LIBRARY("Livraria de Sons")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        KeysHbtSyncHub.init(this)
        setContent {
            val ctx = LocalContext.current
            val sync by KeysHbtSyncHub.state.collectAsState()
            var currentTab by remember { mutableStateOf(AppTab.PIANO) }
            var pianoConfig by remember { mutableStateOf(PianoConfig()) }
            var audioMidiConfig by remember { mutableStateOf(AudioMidiConfig()) }

            KeysHbtAppTheme(themeId = sync.appTheme) {
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    label = { Text(tab.label, maxLines = 1) },
                                    icon = {}
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    val mod = Modifier.padding(innerPadding)
                    when (currentTab) {
                        AppTab.PIANO -> PianoModule(
                            config = pianoConfig,
                            onConfigChange = { pianoConfig = it },
                            sharedActiveSlotId = sync.activeSlotId,
                            onSharedActiveSlotChange = { id -> KeysHbtSyncHub.setActiveSlot(ctx, id) },
                            onSharedSlotsChange = { updated -> KeysHbtSyncHub.setSlots(ctx, updated) },
                            faderKnobState = sync.faderKnobState,
                            onFaderKnobStateChange = { st -> KeysHbtSyncHub.setFaderKnobState(ctx, st) },
                            modifier = mod
                        )
                        AppTab.FADERS -> FaderKnobModule(
                            state = sync.faderKnobState,
                            onStateChange = { st -> KeysHbtSyncHub.setFaderKnobState(ctx, st) },
                            activeSlotId = sync.activeSlotId,
                            onSelectSlot = { id -> KeysHbtSyncHub.setActiveSlot(ctx, id) },
                            onSlotsUpdated = { updated -> KeysHbtSyncHub.setSlots(ctx, updated) },
                            modifier = mod
                        )
                        AppTab.SETTINGS -> SettingsAudioMidiModule(audioMidiConfig, { audioMidiConfig = it }, mod)
                        AppTab.LIBRARY -> SoundLibraryModule(
                            selectedTheme = sync.appTheme,
                            onSoundActivated = { KeysHbtSyncHub.refreshSlotsFromStore(ctx) },
                            onThemeChange = { theme -> KeysHbtSyncHub.setAppTheme(ctx, theme) },
                            modifier = mod
                        )
                    }
                }
            }
        }
    }
}
