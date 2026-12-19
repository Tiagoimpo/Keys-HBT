package com.keyshbt.app.piano

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keyshbt.app.fadersknobs.FaderKnobState
import com.keyshbt.app.soundlibrary.TimbreIconBadge
import com.keyshbt.app.fadersknobs.KnobStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PianoStripControls(
    slots: List<PianoTimbreSlot>,
    activeSlotId: String,
    faderKnobState: FaderKnobState,
    knobTheme: KnobThemeStyle,
    onKnobThemeChange: (KnobThemeStyle) -> Unit,
    onSelectSlot: (String) -> Unit,
    onStateChange: (FaderKnobState) -> Unit,
    modifier: Modifier = Modifier
) {
    var showKnobThemeDrawer by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Text(
                // text = "Faders & Knobs • ${knobTheme.label}",
                // style = MaterialTheme.typography.labelMedium,
                // color = Color(knobTheme.primary),
                // fontWeight = FontWeight.SemiBold
            // )
            // OutlinedButton(
                // onClick = { showKnobThemeDrawer = !showKnobThemeDrawer },
                // contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            // ) {
                // Text(if (showKnobThemeDrawer) "Tema knob ▲" else "Tema knob", style = MaterialTheme.typography.labelSmall)
            // }
        // }

        AnimatedVisibility(visible = showKnobThemeDrawer) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(KnobThemeStyle.entries) { _, style ->
                    val selected = style == knobTheme
                    FilterChip(
                        selected = selected,
                        onClick = { onKnobThemeChange(style) },
                        label = { Text(style.label, maxLines = 1) },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = Color(style.primary)
                        )
                    )
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(slots, key = { _, slot -> slot.id }) { idx, slot ->
                val isActive = slot.id == activeSlotId
                val accent = Color(knobTheme.primary)
                val faderVal = faderKnobState.faders.getOrElse(idx) { 0.8f }
                val knobVal = faderKnobState.knobs.getOrElse(idx) { 0.5f }

                Surface(
                    modifier = Modifier
                        .width(126.dp)
                        .clickable { onSelectSlot(slot.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isActive) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniFader(
                            value = faderVal,
                            accent = accent,
                            trackColor = Color(knobTheme.track),
                            onValueChange = { v ->
                                val next = faderKnobState.faders.toMutableList().apply {
                                    while (size <= idx) add(0.8f)
                                    this[idx] = v
                                }
                                onStateChange(faderKnobState.copy(faders = next))
                            }
                        )
                        MiniKnob(
                            value = knobVal,
                            style = faderKnobState.knobStyle,
                            theme = knobTheme,
                            onValueChange = { v ->
                                val next = faderKnobState.knobs.toMutableList().apply {
                                    while (size <= idx) add(0.5f)
                                    this[idx] = v
                                }
                                onStateChange(faderKnobState.copy(knobs = next))
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            TimbreIconBadge(name = slot.label, accent = accent, size = 20.dp)
                            Text(
                                text = slot.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) accent else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "F ${(faderVal * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniFader(
    value: Float,
    accent: Color,
    trackColor: Color,
    onValueChange: (Float) -> Unit
) {
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        modifier = Modifier
            .width(14.dp)
            .height(42.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = -dragAmount.y / size.height.coerceAtLeast(1)
                    onValueChange((clamped + delta).coerceIn(0f, 1f))
                }
            }
    ) {
        val trackX = size.width / 2f
        drawLine(
            color = trackColor,
            start = Offset(trackX, 4f),
            end = Offset(trackX, size.height - 4f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        val thumbY = (size.height - 8f) * (1f - clamped) + 4f
        drawLine(
            color = accent,
            start = Offset(trackX, size.height - 4f),
            end = Offset(trackX, thumbY),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(1f, (thumbY - 4f).coerceIn(0f, size.height - 8f)),
            size = Size(size.width - 2f, 8f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f)
        )
    }
}

@Composable
private fun MiniKnob(
    value: Float,
    style: KnobStyle,
    theme: KnobThemeStyle,
    onValueChange: (Float) -> Unit
) {
    val clamped = value.coerceIn(0f, 1f)
    val accent = Color(theme.primary)
    Canvas(
        modifier = Modifier
            .size(34.dp)
            .pointerInput(style) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = (-dragAmount.y + dragAmount.x) / 160f
                    onValueChange((clamped + delta).coerceIn(0f, 1f))
                }
            }
    ) {
        val radius = size.minDimension / 2f - 4f
        val center = Offset(size.width / 2f, size.height / 2f)
        val startAngle = 135f
        val sweep = 270f

        when (style) {
            KnobStyle.NEON_ARC -> {
                drawArc(
                    color = Color(theme.track),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = startAngle,
                    sweepAngle = sweep * clamped,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }
            KnobStyle.ANALOG_CAP -> {
                drawCircle(color = Color(theme.cap), radius = radius, center = center)
                val rad = ((startAngle + sweep * clamped) * PI / 180.0).toFloat()
                drawLine(
                    color = accent,
                    start = center,
                    end = Offset(center.x + radius * 0.8f * cos(rad), center.y + radius * 0.8f * sin(rad)),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
            KnobStyle.DOT_RING -> {
                val dots = 9
                val active = (clamped * dots).toInt()
                for (i in 0 until dots) {
                    val f = i / (dots - 1f).coerceAtLeast(1f)
                    val rad = ((startAngle + sweep * f) * PI / 180.0).toFloat()
                    drawCircle(
                        color = if (i < active) accent else Color(theme.track),
                        radius = 2.4f,
                        center = Offset(center.x + radius * cos(rad), center.y + radius * sin(rad))
                    )
                }
            }
        }
    }
}
