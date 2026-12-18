package com.keyshbt.app.midi

import android.content.Context

data class MidiCcBinding(
    val cc: Int = 0,
    val target: String = ""
)

object MidiControllerManager {
    fun load(context: Context) = Unit
    fun handleIncomingCc(cc: Int, value: Int) = Unit
}
