package com.keyshbt.app
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility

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
import com.keyshbt.app.piano.PianoCleanHost
import com.keyshbt.app.piano.PianoAudioPlayer
import com.keyshbt.app.piano.AudioEngineAdapter
import com.keyshbt.app.piano.PianoNoteEngine
import com.keyshbt.app.settings.audio_midi.AudioMidiConfig
import com.keyshbt.app.settings.audio_midi.SettingsAudioMidiModule
import com.keyshbt.app.soundlibrary.KeysHbtAppTheme
import com.keyshbt.app.soundlibrary.SoundLibraryModule
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.ui.TMWebWorkstationScreen

private enum class AppTab(val label: String) {
    PIANO("Piano"),
    FADERS("Fader e Knob"),
    SETTINGS("Configurações"),
    LIBRARY("Livraria de Sons"),
    TM_WEB("TM Web")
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
                    // bottomBar removido: navegação movida para o seletor expansível no topo
                ) { innerPadding ->
                    val mod = Modifier.padding(innerPadding)
                    TopNavAccordionBar(
    currentTab = currentTab,
    onSelectTab = { currentTab = it }
)
when (currentTab) {
    AppTab.TM_WEB -> TMWebWorkstationScreen(engine = NativeAudioEngine, modifier = mod)
                    AppTab.PIANO -> PianoCleanHost(
                        activeTimbreLabel = sync.slots.firstOrNull { it.id == sync.activeSlotId }?.label ?: "Livraria / SF2",
                        onOpenLibrary = { currentTab = AppTab.LIBRARY },
                        onPanicAudio = {
                            runCatching {
                                val player = PianoAudioPlayer()
                                AudioEngineAdapter.allNotesOff(player)
                            }
                        },
                        onNoteDown = { _ -> },
                        onNoteUp = { _ -> }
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
,
                        onDoubleTapClose = { currentTab = AppTab.PIANO }
                    ,
                        onSoundDoubleTap = { _ -> currentTab = AppTab.PIANO }
                    )
                    }
                }
            }
        }
    }
}


private fun AppTab.shortTitle(): String = when (this) {
    AppTab.PIANO -> "Piano"
    AppTab.FADERS -> "Fader e Knob"
    AppTab.SETTINGS -> "Configurações"
    AppTab.LIBRARY -> "Livraria de Sons",
    AppTab.TM_WEB -> "TM Web"
}

@Composable
private fun TopNavAccordionBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val tabs = remember { AppTab.entries }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = androidx.compose.ui.Modifier.clickable { expanded = !expanded }
        ) {
            Row(
                modifier = androidx.compose.ui.Modifier
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentTab != AppTab.LIBRARY) { Text(text = "Keys-HBT • ${currentTab.shortTitle()}") }
                Text(text = if (expanded) "▴" else "▾")
            }
        }

        AnimatedVisibility(visible = expanded) {
            Row(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEach { tab ->
                    val selected = tab == currentTab
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = if (selected) 8.dp else 2.dp,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = androidx.compose.ui.Modifier
                            .weight(1f)
                            .clickable {
                                onSelectTab(tab)
                                expanded = false
                            }
                    ) {
                        Column(
                            modifier = androidx.compose.ui.Modifier
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = if (selected) "●" else "◦")
                            Text(text = tab.shortTitle(), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
