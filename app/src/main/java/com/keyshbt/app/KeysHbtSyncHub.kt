package com.keyshbt.app

import android.content.Context
import com.keyshbt.app.fadersknobs.FaderKnobPrefs
import com.keyshbt.app.fadersknobs.FaderKnobState
import com.keyshbt.app.fadersknobs.KnobStyle
import com.keyshbt.app.piano.ComponentThemePrefs
import com.keyshbt.app.piano.KeyboardThemeStyle
import com.keyshbt.app.piano.KnobThemeStyle
import com.keyshbt.app.piano.PianoSlotStore
import com.keyshbt.app.piano.PianoTimbreSlot
import com.keyshbt.app.soundlibrary.AppThemeId
import com.keyshbt.app.soundlibrary.ThemePrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class KeysHbtSyncSnapshot(
    val appTheme: AppThemeId = AppThemeId.STAGE_NEON,
    val keyboardTheme: KeyboardThemeStyle = KeyboardThemeStyle.NEON_CYAN,
    val knobTheme: KnobThemeStyle = KnobThemeStyle.ELECTRIC_ARC,
    val faderKnobState: FaderKnobState = FaderKnobState(),
    val slots: List<PianoTimbreSlot> = emptyList(),
    val activeSlotId: String = ""
)

object KeysHbtSyncHub {
    private val _state = MutableStateFlow(KeysHbtSyncSnapshot())
    val state: StateFlow<KeysHbtSyncSnapshot> = _state.asStateFlow()
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val appCtx = context.applicationContext
        val loadedSlots = PianoSlotStore.loadSlots(appCtx)
        val activeId = PianoSlotStore.loadActiveId(appCtx) ?: loadedSlots.firstOrNull()?.id.orEmpty()
        val faderState = FaderKnobState(
            knobStyle = FaderKnobPrefs.loadStyle(appCtx),
            knobEnabled = FaderKnobPrefs.loadKnobEnabled(appCtx)
        )
        _state.value = KeysHbtSyncSnapshot(
            appTheme = ThemePrefs.load(appCtx),
            keyboardTheme = ComponentThemePrefs.loadKeyboardTheme(appCtx),
            knobTheme = ComponentThemePrefs.loadKnobTheme(appCtx),
            faderKnobState = faderState,
            slots = loadedSlots,
            activeSlotId = activeId
        )
        initialized = true
    }

    fun setAppTheme(context: Context, theme: AppThemeId) {
        val appCtx = context.applicationContext
        ThemePrefs.save(appCtx, theme)
        _state.update { it.copy(appTheme = theme) }
    }

    fun setKeyboardTheme(context: Context, style: KeyboardThemeStyle) {
        val appCtx = context.applicationContext
        ComponentThemePrefs.saveKeyboardTheme(appCtx, style)
        _state.update { it.copy(keyboardTheme = style) }
    }

    fun setKnobTheme(context: Context, style: KnobThemeStyle) {
        val appCtx = context.applicationContext
        ComponentThemePrefs.saveKnobTheme(appCtx, style)
        _state.update { it.copy(knobTheme = style) }
    }

    fun setKnobStyle(context: Context, style: KnobStyle) {
        val appCtx = context.applicationContext
        FaderKnobPrefs.saveStyle(appCtx, style)
        _state.update { it.copy(faderKnobState = it.faderKnobState.copy(knobStyle = style)) }
    }

    fun setFaderKnobState(context: Context, newState: FaderKnobState) {
        val appCtx = context.applicationContext
        FaderKnobPrefs.saveStyle(appCtx, newState.knobStyle)
        FaderKnobPrefs.saveKnobEnabled(appCtx, newState.knobEnabled)
        _state.update { it.copy(faderKnobState = newState) }
    }

    fun toggleKnobEnabled(context: Context, index: Int) {
        val appCtx = context.applicationContext
        _state.update { snap ->
            val list = snap.faderKnobState.knobEnabled.toMutableList().apply {
                while (size <= index) add(true)
                this[index] = !this[index]
            }
            FaderKnobPrefs.saveKnobEnabled(appCtx, list)
            snap.copy(faderKnobState = snap.faderKnobState.copy(knobEnabled = list))
        }
    }

    fun setSlots(context: Context, slots: List<PianoTimbreSlot>) {
        val appCtx = context.applicationContext
        PianoSlotStore.saveSlots(appCtx, slots)
        _state.update { snap ->
            val validActive = if (slots.any { it.id == snap.activeSlotId }) {
                snap.activeSlotId
            } else {
                slots.firstOrNull()?.id.orEmpty()
            }
            PianoSlotStore.saveActiveId(appCtx, validActive)
            snap.copy(slots = slots, activeSlotId = validActive)
        }
    }

    fun setActiveSlot(context: Context, slotId: String) {
        val appCtx = context.applicationContext
        PianoSlotStore.saveActiveId(appCtx, slotId)
        _state.update { it.copy(activeSlotId = slotId) }
    }

    fun refreshSlotsFromStore(context: Context) {
        val appCtx = context.applicationContext
        val loaded = PianoSlotStore.loadSlots(appCtx)
        val activeId = PianoSlotStore.loadActiveId(appCtx) ?: loaded.firstOrNull()?.id.orEmpty()
        _state.update { it.copy(slots = loaded, activeSlotId = activeId) }
    }
}
