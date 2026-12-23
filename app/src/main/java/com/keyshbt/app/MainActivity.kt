package com.keyshbt.app

import android.os.Bundle
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                LaunchedEffect(currentTab) {
                    requestedOrientation = when (currentTab) {
                        AppTab.PIANO, AppTab.FADERS -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                }
                Scaffold(
                    bottomBar = {
                        if (currentTab != AppTab.PIANO && currentTab != AppTab.FADERS) {
                            StageBottomNavigation(
                                currentTab = currentTab,
                                onSelectTab = { currentTab = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    val mod = Modifier.padding(innerPadding)
                    Column(Modifier.fillMaxSize()) {
                        if (currentTab == AppTab.PIANO || currentTab == AppTab.FADERS) {
                            StagePerformanceNavigation(
                                currentTab = currentTab,
                                onSelectTab = { currentTab = it }
                            )
                        }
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

private fun AppTab.shortTitle(): String = when (this) {
    AppTab.FADERS -> "Mix"
    AppTab.LIBRARY -> "Sons"
    AppTab.SETTINGS -> "Estúdio"
    AppTab.TM_WEB -> "Web"
    else -> label
}

private fun AppTab.navGlyph(): String = when (this) {
    AppTab.HOME -> "⌂"
    AppTab.PIANO -> "♫"
    AppTab.FADERS -> "≋"
    AppTab.LIBRARY -> "◈"
    AppTab.SETTINGS -> "⚙"
    AppTab.TM_WEB -> "▣"
}

@Composable
private fun StageBottomNavigation(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationBar(
        containerColor = androidx.compose.ui.graphics.Color(0xFF090E15),
        contentColor = androidx.compose.ui.graphics.Color(0xFFEAF5FC),
        tonalElevation = 0.dp
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == currentTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Text(
                        tab.navGlyph(),
                        fontSize = 18.sp,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                label = {
                    Text(
                        tab.shortTitle(),
                        maxLines = 1,
                        fontSize = 9.sp
                    )
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                )
            )
        }
    }
}

@Composable
private fun StagePerformanceNavigation(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(androidx.compose.ui.graphics.Color(0xFF090E15))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == currentTab
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clickable { onSelectTab(tab) },
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else androidx.compose.ui.graphics.Color(0xFF151F2B),
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                )
            ) {
                Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text(
                        tab.shortTitle(),
                        fontSize = 10.sp,
                        maxLines = 1,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
