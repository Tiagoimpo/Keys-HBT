package com.keyshbt.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object StagePalette {
    val SurfaceElevated = androidx.compose.ui.graphics.Color(0xFF1E2430)
    val SurfaceCard = androidx.compose.ui.graphics.Color(0xFF171C26)
    val BgVoid = Color(0xFF070A10)
    val BgPanel = Color(0xFF0E131D)
    val BgCard = Color(0xFF141B29)
    val BgCardSelected = Color(0xFF1A2538)
    val BorderSubtle = Color(0xFF25324A)

    val AccentCyan = Color(0xFF22D3EE)
    val AccentBlue = Color(0xFF3B82F6)
    val AccentGreen = Color(0xFF22C55E)
    val AccentAmber = Color(0xFFF59E0B)
    val AccentOrange = Color(0xFFF97316)
    val AccentRed = Color(0xFFEF4444)
    val AccentPurple = Color(0xFFA855F7)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val KeysHbtDarkScheme = darkColorScheme(
    primary = StagePalette.AccentCyan,
    secondary = StagePalette.AccentAmber,
    tertiary = StagePalette.AccentPurple,
    background = StagePalette.BgVoid,
    surface = StagePalette.BgPanel,
    onPrimary = StagePalette.BgVoid,
    onSecondary = StagePalette.BgVoid,
    onBackground = StagePalette.TextPrimary,
    onSurface = StagePalette.TextPrimary
)

@Composable
fun KeysHbtTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KeysHbtDarkScheme,
        content = content
    )
}
