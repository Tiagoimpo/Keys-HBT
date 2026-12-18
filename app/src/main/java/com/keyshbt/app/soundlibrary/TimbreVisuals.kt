package com.keyshbt.app.soundlibrary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TimbreVisualMeta(
    val icon: String,
    val tag: String,
    val tint: Color
)

object TimbreVisuals {
    fun resolve(name: String, fallbackColor: Color = Color(0xFF00E5FF)): TimbreVisualMeta {
        val n = name.lowercase()
        return when {
            listOf("dx", "fm", "rhodes", "wurli", "e.piano", "epiano", "electric piano", "e piano").any { it in n } ->
                TimbreVisualMeta("🎹", "EP/DX", Color(0xFFB388FF))
            listOf("piano", "grand", "upright", "steinway", "yamaha c", "nord p").any { it in n } ->
                TimbreVisualMeta("🎼", "PIANO", Color(0xFF00E5FF))
            listOf("pad", "warm", "ambient", "shimmer", "atmosphere", "choir", "vox").any { it in n } ->
                TimbreVisualMeta("✨", "PAD", Color(0xFF2EE6A6))
            listOf("guitar", "gtr", "guitarra", "violao", "violão", "strat", "nylon", "steel").any { it in n } ->
                TimbreVisualMeta("🎸", "GTR", Color(0xFFFFB74D))
            listOf("bass", "baixo", "sub", "808").any { it in n } ->
                TimbreVisualMeta("🔊", "BASS", Color(0xFFFF6E7F))
            listOf("organ", "orgao", "órgão", "hammond", "b3").any { it in n } ->
                TimbreVisualMeta("🎛️", "ORGAN", Color(0xFFF5D08A))
            listOf("string", "corda", "violin", "cello", "orchestra").any { it in n } ->
                TimbreVisualMeta("🎻", "STR", Color(0xFF80DEEA))
            listOf("brass", "metal", "horn", "sax", "trumpet", "trompete").any { it in n } ->
                TimbreVisualMeta("🎺", "BRASS", Color(0xFFFFD166))
            listOf("lead", "synth", "arp", "pluck", "saw", "square").any { it in n } ->
                TimbreVisualMeta("⚡", "SYNTH", Color(0xFF38BDF8))
            listOf("drum", "bateria", "perc", "kit", "snare", "kick").any { it in n } ->
                TimbreVisualMeta("🥁", "DRUM", Color(0xFFFF8A65))
            listOf("flute", "flauta", "wood", "clarinet").any { it in n } ->
                TimbreVisualMeta("🎶", "WIND", Color(0xFFA7F3D0))
            else -> TimbreVisualMeta("🎵", "TIMBRE", fallbackColor)
        }
    }
}

@Composable
fun TimbreIconBadge(
    name: String,
    accent: Color = Color(0xFF00E5FF),
    size: Dp = 34.dp
) {
    val meta = TimbreVisuals.resolve(name, accent)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(meta.tint.copy(alpha = 0.16f))
            .border(1.dp, meta.tint.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = meta.icon,
            fontSize = (size.value * 0.50f).sp
        )
    }
}

@Composable
fun StylishTimbreLabel(
    name: String,
    accent: Color = Color(0xFF00E5FF),
    showBadge: Boolean = true,
    badgeSize: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val meta = TimbreVisuals.resolve(name, accent)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showBadge) {
            TimbreIconBadge(name = name, accent = accent, size = badgeSize)
        }
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta.tag,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = meta.tint,
                maxLines = 1
            )
        }
    }
}
