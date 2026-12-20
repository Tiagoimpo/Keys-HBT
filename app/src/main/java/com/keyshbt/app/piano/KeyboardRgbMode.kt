package com.keyshbt.app.piano

enum class KeyboardRgbMode { RGB_FAIXA, SPLIT_ZONAS, REATIVO_NOTA }

private fun rgbKeyColorForNote(
    midiNote: Int,
    minNote: Int,
    maxNote: Int,
    mode: KeyboardRgbMode
): Color {
    val span = (maxNote - minNote).coerceAtLeast(1).toFloat()
    val t = ((midiNote - minNote) / span).coerceIn(0f, 1f)
    return when (mode) {
        KeyboardRgbMode.RGB_FAIXA -> {
            val hue = (275f - t * 255f + 360f) % 360f
            Color.hsv(hue = hue, saturation = 0.85f, value = 1f)
        }
        KeyboardRgbMode.SPLIT_ZONAS -> {
            if (midiNote < 60) Color(0xFF00E5FF) else Color(0xFFFF4081)
        }
        KeyboardRgbMode.REATIVO_NOTA -> {
            val hue = ((midiNote % 12) * 30f)
            Color.hsv(hue = hue, saturation = 0.75f, value = 1f)
        }
    }
}
