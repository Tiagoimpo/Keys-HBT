package com.keyshbt.app.piano

import androidx.compose.ui.graphics.Color

enum class VisorHudTheme(
    val label: String,
    val bgTop: Color,
    val bgBottom: Color,
    val border: Color,
    val accent: Color,
    val secondary: Color
) {
    CYBER_NEON(
        label = "NEON",
        bgTop = Color(0xFF0A1628),
        bgBottom = Color(0xFF050A14),
        border = Color(0xFF22D3EE),
        accent = Color(0xFF38BDF8),
        secondary = Color(0xFFF59E0B)
    ),
    OLED_HUD(
        label = "OLED",
        bgTop = Color(0xFF0D1117),
        bgBottom = Color(0xFF05070A),
        border = Color(0xFF334155),
        accent = Color(0xFFE2E8F0),
        secondary = Color(0xFF10B981)
    ),
    SYNTH_MATRIX(
        label = "MATRIX",
        bgTop = Color(0xFF071A14),
        bgBottom = Color(0xFF030C09),
        border = Color(0xFF10B981),
        accent = Color(0xFF34D399),
        secondary = Color(0xFFFBBF24)
    ),
    WARP_CORE(
        label = "WARP",
        bgTop = Color(0xFF190B2E),
        bgBottom = Color(0xFF090412),
        border = Color(0xFFC084FC),
        accent = Color(0xFFE879F9),
        secondary = Color(0xFF38BDF8)
    )
}
