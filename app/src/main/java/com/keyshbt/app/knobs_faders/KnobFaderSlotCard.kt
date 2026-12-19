package com.keyshbt.app.knobs_faders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun KnobFaderSlotCard(
    title: String,
    value: Float,
    muted: Boolean,
    onValueChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = value.coerceIn(0f, 1f)
    val effectiveAlpha = if (muted) 0.45f else 1f
    Surface(
        color = Color(0xFF131A22),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (muted) Color(0xFF455A64) else Color(0xFFFFB74D).copy(alpha = 0.6f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White.copy(alpha = effectiveAlpha),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                FilterChip(
                    selected = !muted,
                    onClick = onToggleMute,
                    label = { Text(if (muted) "OFF" else "ON", maxLines = 1, softWrap = false) }
                )
            }

            Canvas(
                modifier = Modifier
                    .size(84.dp)
                    .pointerInput(muted) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val delta = (-dragAmount.y / 120f) + (dragAmount.x / 160f)
                            onValueChange((clamped + delta).coerceIn(0f, 1f))
                        }
                    }
                    .pointerInput(muted) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onValueChange(ratio)
                        }
                    }
            ) {
                val stroke = 10.dp.toPx()
                drawArc(
                    color = Color(0xFF263238),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (muted) Color(0xFF78909C) else Color(0xFFFFB74D),
                    startAngle = 135f,
                    sweepAngle = 270f * clamped,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            Text(
                text = if (muted) "Mudo (${(clamped * 100).toInt()}%)" else "${(clamped * 100).toInt()}%",
                color = if (muted) Color(0xFF90A4AE) else Color(0xFFFFCC80),
                maxLines = 1,
                softWrap = false
            )

            Slider(
                value = clamped,
                onValueChange = { onValueChange(it.coerceIn(0f, 1f)) },
                valueRange = 0f..1f
            )
        }
    }
}

// onDeleteSlot hook: long-press menu to remove slot & layer
