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
import com.keyshbt.app.fadersknobs.FaderKnobPrefs
import com.keyshbt.app.fadersknobs.FaderKnobState
import com.keyshbt.app.piano.PianoConfig
import com.keyshbt.app.piano.PianoModule
import com.keyshbt.app.piano.PianoSlotStore
import com.keyshbt.app.settings.audio_midi.AudioMidiConfig
import com.keyshbt.app.settings.audio_midi.SettingsAudioMidiModule
import com.keyshbt.app.soundlibrary.AppThemeId
import com.keyshbt.app.soundlibrary.KeysHbtAppTheme
import com.keyshbt.app.soundlibrary.SoundLibraryModule
import com.keyshbt.app.soundlibrary.ThemePrefs

private enum class AppTab(val label: String) {
    PIANO("Piano"),
    FADERS("Fader e Knob"),
    SETTINGS("Configurações"),
    LIBRARY("Livraria de Sons")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val ctx = LocalContext.current
            var selectedTheme by remember { mutableStateOf(ThemePrefs.load(ctx)) }
            var currentTab by remember { mutableStateOf(AppTab.PIANO) }
            var pianoConfig by remember { mutableStateOf(PianoConfig()) }
            var slots by remember { mutableStateOf(PianoSlotStore.loadSlots(ctx)) }
            var activeSlotId by remember {
                mutableStateOf(PianoSlotStore.loadActiveId(ctx) ?: slots.firstOrNull()?.id.orEmpty())
            }
            var faderKnobState by remember {
                mutableStateOf(FaderKnobState(knobStyle = FaderKnobPrefs.loadStyle(ctx)))
            }
            var audioMidiConfig by remember { mutableStateOf(AudioMidiConfig()) }

            KeysHbtAppTheme(themeId = selectedTheme) {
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
                            sharedActiveSlotId = activeSlotId,
                            onSharedActiveSlotChange = { id ->
                                activeSlotId = id
                                PianoSlotStore.saveActiveId(ctx, id)
                            },
                            onSharedSlotsChange = { updated ->
                                slots = updated
                                PianoSlotStore.saveSlots(ctx, updated)
                            },
                            faderKnobState = faderKnobState,
                            onFaderKnobStateChange = { faderKnobState = it },
                            modifier = mod
                        )
                        AppTab.FADERS -> FaderKnobModule(
                            state = faderKnobState,
                            onStateChange = { faderKnobState = it },
                            activeSlotId = activeSlotId,
                            onSelectSlot = { id ->
                                activeSlotId = id
                                PianoSlotStore.saveActiveId(ctx, id)
                            },
                            onSlotsUpdated = { updated ->
                                slots = updated
                                PianoSlotStore.saveSlots(ctx, updated)
                            },
                            modifier = mod
                        )
                        AppTab.SETTINGS -> SettingsAudioMidiModule(audioMidiConfig, { audioMidiConfig = it }, mod)
                        AppTab.LIBRARY -> SoundLibraryModule(
                            selectedTheme = selectedTheme,
                            onSoundActivated = { item ->
                                activeSlotId = PianoSlotStore.loadActiveId(ctx) ?: activeSlotId
                            },
                            onThemeChange = { theme ->
                                selectedTheme = theme
                                ThemePrefs.save(ctx, theme)
                            },
                            modifier = mod
                        )
                    }
                }
            }
        }
    }
}
