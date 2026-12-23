package com.keyshbt.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.fadersknobs.FaderKnobModule
import com.keyshbt.app.piano.PianoConfig
import com.keyshbt.app.piano.PianoModule
import com.keyshbt.app.settings.audio_midi.AudioMidiConfig
import com.keyshbt.app.settings.audio_midi.SettingsAudioMidiModule
import com.keyshbt.app.soundlibrary.AppThemeId
import com.keyshbt.app.soundlibrary.KeysHbtAppTheme
import com.keyshbt.app.soundlibrary.SoundLibraryModule
import com.keyshbt.app.ui.TMWebWorkstationScreen

private enum class AppTab(val label: String) {
    HOME("Início"),
    PIANO("Piano"),
    FADERS("Mixer"),
    LIBRARY("Timbres"),
    SETTINGS("Áudio / MIDI"),
    TM_WEB("TM Web")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        KeysHbtSyncHub.init(this)
        setContent {
            val ctx = LocalContext.current
            val sync by KeysHbtSyncHub.state.collectAsState()
            var currentTab by remember { mutableStateOf(AppTab.HOME) }
            var pianoConfig by remember { mutableStateOf(PianoConfig()) }
            var audioMidiConfig by remember { mutableStateOf(AudioMidiConfig()) }

            KeysHbtAppTheme(themeId = sync.appTheme) {
                Scaffold { innerPadding ->
                    val mod = Modifier.padding(innerPadding)
                    Column(Modifier.fillMaxSize()) {
                        TopNavAccordionBar(currentTab = currentTab, onSelectTab = { currentTab = it })
                        when (currentTab) {
                            AppTab.HOME -> HomeDashboard(
                                activeTimbre = sync.slots.firstOrNull { it.id == sync.activeSlotId }?.label
                                    ?: sync.slots.firstOrNull()?.label.orEmpty(),
                                selectedTheme = sync.appTheme,
                                onThemeChange = { KeysHbtSyncHub.setAppTheme(ctx, it) },
                                onAction = { action ->
                                    when (action) {
                                        HomeAction.PIANO -> currentTab = AppTab.PIANO
                                        HomeAction.MIXER -> currentTab = AppTab.FADERS
                                        HomeAction.SOUNDS -> currentTab = AppTab.LIBRARY
                                        HomeAction.AUDIO_MIDI -> currentTab = AppTab.SETTINGS
                                        HomeAction.TM_WEB -> currentTab = AppTab.TM_WEB
                                        HomeAction.THEME_STAGE -> KeysHbtSyncHub.setAppTheme(ctx, AppThemeId.STAGE_NEON)
                                        HomeAction.THEME_AMBER -> KeysHbtSyncHub.setAppTheme(ctx, AppThemeId.STUDIO_AMBER)
                                        HomeAction.THEME_OCEAN -> KeysHbtSyncHub.setAppTheme(ctx, AppThemeId.OCEAN_PRO)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AppTab.TM_WEB -> TMWebWorkstationScreen(engine = NativeAudioEngine, modifier = mod.weight(1f))
                            AppTab.PIANO -> PianoModule(
                                config = pianoConfig,
                                onConfigChange = { pianoConfig = it },
                                sharedActiveSlotId = sync.activeSlotId,
                                onSharedActiveSlotChange = { id -> KeysHbtSyncHub.setActiveSlot(ctx, id) },
                                onSharedSlotsChange = { slots -> KeysHbtSyncHub.setSlots(ctx, slots) },
                                faderKnobState = sync.faderKnobState,
                                onFaderKnobStateChange = { state -> KeysHbtSyncHub.setFaderKnobState(ctx, state) },
                                modifier = mod.weight(1f)
                            )
                            AppTab.FADERS -> FaderKnobModule(
                                state = sync.faderKnobState,
                                onStateChange = { st -> KeysHbtSyncHub.setFaderKnobState(ctx, st) },
                                activeSlotId = sync.activeSlotId,
                                onSelectSlot = { id -> KeysHbtSyncHub.setActiveSlot(ctx, id) },
                                onSlotsUpdated = { updated -> KeysHbtSyncHub.setSlots(ctx, updated) },
                                modifier = mod.weight(1f)
                            )
                            AppTab.SETTINGS -> SettingsAudioMidiModule(audioMidiConfig, { audioMidiConfig = it }, mod.weight(1f))
                            AppTab.LIBRARY -> SoundLibraryModule(
                                selectedTheme = sync.appTheme,
                                onSoundActivated = { KeysHbtSyncHub.refreshSlotsFromStore(ctx) },
                                onThemeChange = { theme -> KeysHbtSyncHub.setAppTheme(ctx, theme) },
                                modifier = mod.weight(1f),
                                onDoubleTapClose = { currentTab = AppTab.HOME },
                                onSoundDoubleTap = { _ -> currentTab = AppTab.PIANO }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun AppTab.shortTitle(): String = label

@Composable
private fun TopNavAccordionBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.clickable { expanded = !expanded }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("KEYS HBT  •  ${currentTab.shortTitle()}", style = MaterialTheme.typography.labelLarge)
                Text(if (expanded) "▴" else "▾")
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppTab.entries.chunked(3).forEach { rowTabs ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowTabs.forEach { tab ->
                            val selected = tab == currentTab
                            Surface(
                                modifier = Modifier.weight(1f).clickable {
                                    onSelectTab(tab)
                                    expanded = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                            ) {
                                Column(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(if (selected) "●" else "◦", color = MaterialTheme.colorScheme.primary)
                                    Text(tab.shortTitle(), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                            }
                        }
                        if (rowTabs.size < 3) repeat(3 - rowTabs.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
