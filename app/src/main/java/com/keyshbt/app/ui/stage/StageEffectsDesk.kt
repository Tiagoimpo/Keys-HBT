package com.keyshbt.app.ui.stage
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keyshbt.app.data.MidiRule
import com.keyshbt.app.data.StageScenePreset
import com.keyshbt.app.data.StageSlotState
import com.keyshbt.app.data.StageTab
import com.keyshbt.app.data.midiNoteToName
import com.keyshbt.app.ui.theme.StagePalette
import java.io.File

@Composable
fun LedMontageKnob(
    label: String,
    normalizedValue: Float,
    displayText: String,
    sizeDp: Int,
    onValueChange: (Float) -> Unit,
    onClickKnob: () -> Unit
) {
    val litLeds = (normalizedValue.coerceIn(0f, 1f) * 15).toInt()
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size((sizeDp + 24).dp)
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val totalLeds = 15
                val startAngle = 135f
                val sweepTotal = 270f
                val radius = size.minDimension / 2f - 6.dp.toPx()
                for (i in 0 until totalLeds) {
                    val angleDeg = startAngle + (sweepTotal * i / (totalLeds - 1))
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val cx = center.x + (radius * Math.cos(rad)).toFloat()
                    val cy = center.y + (radius * Math.sin(rad)).toFloat()
                    val active = i < litLeds
                    drawCircle(
                        color = if (active) Color(0xFF00E5FF) else Color(0x3378909C),
                        radius = if (active) 3.6.dp.toPx() else 2.6.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(cx, cy)
                    )
                }
            }
            Surface(
                onClick = onClickKnob,
                shape = androidx.compose.foundation.shape.CircleShape,
                color = StagePalette.SurfaceElevated,
                modifier = Modifier.size(sizeDp.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(displayText, color = StagePalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(label, color = StagePalette.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = normalizedValue.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            modifier = Modifier.width((sizeDp + 36).dp).height(22.dp)
        )
    }
}
