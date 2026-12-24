package com.keyshbt.app.fadersknobs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keyshbt.app.piano.PianoSlotStore
import com.keyshbt.app.piano.ComponentThemePrefs
import com.keyshbt.app.piano.KnobThemeStyle
import com.keyshbt.app.KeysHbtSyncHub
import com.keyshbt.app.piano.PianoTimbreSlot
import androidx.compose.animation.AnimatedVisibility
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Deprecated("Legacy Compose mixer; the active mixer is the HTML workstation.")
@Composable
fun FaderKnobModule(
    state: FaderKnobState,
    onStateChange: (FaderKnobState) -> Unit,
    activeSlotId: String,
    onSelectSlot: (String) -> Unit,
    onSlotsUpdated: (List<PianoTimbreSlot>) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    var style by remember { mutableStateOf(FaderKnobPrefs.loadStyle(ctx)) }
    var slots by remember { mutableStateOf(PianoSlotStore.loadSlots(ctx)) }
    var editingSlot by remember { mutableStateOf<PianoTimbreSlot?>(null) }
    val syncSnap by KeysHbtSyncHub.state.collectAsState()
    val knobTheme = syncSnap.knobTheme
    var showKnobThemeDrawer by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var muted by remember { mutableStateOf(setOf<Int>()) }
    var mutedBackup by remember { mutableStateOf<Map<Int, Float>>(emptyMap()) }
    var soloBackup by remember { mutableStateOf<List<Float>?>(null) }

    LaunchedEffect(activeSlotId) { slots = PianoSlotStore.loadSlots(ctx) }

    fun changeFader(index: Int, value: Float) {
        val next = state.faders.toMutableList()
        while (next.size < 8) next.add(0.8f)
        next[index] = value.coerceIn(0f, 1f)
        onStateChange(state.copy(faders = next))
    }

    fun syncSlots(newSlots: List<PianoTimbreSlot>) {
        slots = newSlots
        PianoSlotStore.saveSlots(ctx, newSlots)
        onSlotsUpdated(newSlots)
    }

    Column(
        modifier = modifier.fillMaxSize()
            .background(Color(0xFF080E15))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("KEYS HBT  /  STAGE MIXER", color = Color(0xFFEAF5FC), fontWeight = FontWeight.Black)
                Text("8 PARTS  •  SF2 PERFORMANCE CONTROL", color = Color(0xFF7F98AA), style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { showKnobThemeDrawer = !showKnobThemeDrawer }) {
                Text(if (showKnobThemeDrawer) "FECHAR TEMA" else "TEMA DOS KNOBS")
            }
        }

        AnimatedVisibility(visible = showKnobThemeDrawer) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                KnobThemeStyle.entries.forEach { kTheme ->
                    FilterChip(
                        selected = knobTheme == kTheme,
                        onClick = {
                            KeysHbtSyncHub.setKnobTheme(ctx, kTheme)
                            ComponentThemePrefs.saveKnobTheme(ctx, kTheme)
                        },
                        label = { Text(kTheme.label, maxLines = 1) },
                        border = BorderStroke(1.dp, Color(kTheme.primary))
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            slots.take(8).forEachIndexed { idx, slot ->
                val active = slot.id == activeSlotId
                val accent = Color(slot.accentHex)
                val knobValue = state.knobs.getOrElse(idx) { 0.5f }
                val faderValue = state.faders.getOrElse(idx) { 0.8f }
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .background(Color(0xFF111C27), RoundedCornerShape(9.dp))
                        .then(
                            Modifier
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(
                            if (active) accent.copy(alpha = 0.15f) else Color(0xFF172432),
                            RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp)
                        ).clickable {
                            onSelectSlot(slot.id)
                            PianoSlotStore.saveActiveId(ctx, slot.id)
                        }.padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("CH 0${idx + 1}", color = accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(
                            slot.label,
                            color = Color(0xFFEAF5FC),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = { editingSlot = slot; editName = slot.label },
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("Timbre", color = Color(0xFF91A8B9), style = MaterialTheme.typography.labelSmall) }
                    }

                    StyledKnob(
                        value = knobValue,
                        style = style,
                        accent = accent,
                        onValueChange = { value ->
                            val next = state.knobs.toMutableList()
                            while (next.size < 8) next.add(0.5f)
                            next[idx] = value
                            onStateChange(state.copy(knobs = next))
                            onSelectSlot(slot.id)
                        }
                    )
                    Text("CTRL", color = Color(0xFF91A8B9), style = MaterialTheme.typography.labelSmall)

                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("+6", color = Color(0xFF71899B), style = MaterialTheme.typography.labelSmall)
                            Canvas(
                                modifier = Modifier.width(44.dp).fillMaxHeight()
                                    .padding(vertical = 4.dp)
                                    .pointerInput(idx, faderValue) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            changeFader(idx, (1f - change.position.y / size.height).coerceIn(0f, 1f))
                                        }
                                    }
                            ) {
                                val centerX = size.width / 2f
                                val top = 7f
                                val bottom = size.height - 7f
                                val trackHeight = bottom - top
                                drawRoundRect(
                                    color = Color(0xFF344858),
                                    topLeft = Offset(centerX - 3f, top),
                                    size = Size(6f, trackHeight),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f)
                                )
                                for (tick in 0..10) {
                                    val y = top + trackHeight * tick / 10f
                                    drawLine(Color(0xFF7890A2).copy(alpha = 0.55f), Offset(centerX + 7f, y), Offset(centerX + 13f, y), 1f)
                                }
                                val thumbY = bottom - trackHeight * faderValue
                                drawRoundRect(
                                    color = accent.copy(alpha = 0.35f),
                                    topLeft = Offset(centerX - 2f, thumbY),
                                    size = Size(4f, bottom - thumbY),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f)
                                )
                                drawRoundRect(
                                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color(0xFFF1F6FA), Color(0xFF718697), Color(0xFFD5E1E9))
                                    ),
                                    topLeft = Offset(centerX - 15f, thumbY - 8f),
                                    size = Size(30f, 16f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f)
                                )
                                drawLine(Color(0xFF23313D), Offset(centerX - 8f, thumbY), Offset(centerX + 8f, thumbY), 2f)
                            }
                            Text("-∞", color = Color(0xFF71899B), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Text("${(faderValue * 100).toInt()}%", color = Color(0xFFEAF5FC), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val isMuted = idx in muted
                        Button(
                            onClick = {
                                if (isMuted) {
                                    muted = muted - idx
                                    changeFader(idx, mutedBackup[idx] ?: 0.8f)
                                    mutedBackup = mutedBackup - idx
                                } else {
                                    muted = muted + idx
                                    mutedBackup = mutedBackup + (idx to faderValue)
                                    changeFader(idx, 0f)
                                }
                            },
                            modifier = Modifier.weight(1f).height(30.dp),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMuted) Color(0xFFFFB34D) else Color(0xFF263746),
                                contentColor = if (isMuted) Color(0xFF17100A) else Color(0xFFB6C7D4)
                            )
                        ) { Text("M", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall) }
                        Button(
                            onClick = {
                                val current = state.faders.toMutableList()
                                if (soloBackup == null) {
                                    soloBackup = current.toList()
                                    val isolated = List(8) { i -> if (i == idx) current.getOrElse(i) { 0.8f } else 0f }
                                    onStateChange(state.copy(faders = isolated))
                                } else {
                                    onStateChange(state.copy(faders = soloBackup!!))
                                    soloBackup = null
                                }
                            },
                            modifier = Modifier.weight(1f).height(30.dp),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (soloBackup != null && faderValue > 0f) Color(0xFF55D9F4) else Color(0xFF263746),
                                contentColor = Color(0xFF07121A)
                            )
                        ) { Text("S", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF101B26), RoundedCornerShape(8.dp)).padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("MASTER  •  48 kHz", color = Color(0xFFB7C9D7), style = MaterialTheme.typography.labelSmall)
            Text("M = MUTE  /  S = SOLO  /  ARRASTE O FADER", color = Color(0xFF6F8799), style = MaterialTheme.typography.labelSmall)
        }
    }

    editingSlot?.let { target ->
        AlertDialog(
            onDismissRequest = { editingSlot = null },
            title = { Text("Renomear timbre") },
            text = {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    singleLine = true,
                    label = { Text("Nome do timbre") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = editName.trim().ifBlank { target.label }.take(18)
                    val updated = slots.map { if (it.id == target.id) it.copy(label = clean) else it }
                    syncSlots(updated)
                    onSelectSlot(target.id)
                    PianoSlotStore.saveActiveId(ctx, target.id)
                    editingSlot = null
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { editingSlot = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun StyledKnob(
    value: Float,
    style: KnobStyle,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        modifier = Modifier.size(66.dp).pointerInput(style) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                val delta = (-dragAmount.y + dragAmount.x) / 220f
                onValueChange((clamped + delta).coerceIn(0f, 1f))
            }
        }
    ) {
        val radius = size.minDimension / 2f - 8f
        val center = Offset(size.width / 2f, size.height / 2f)
        val startAngle = 135f
        val sweep = 270f
        when (style) {
            KnobStyle.NEON_ARC -> {
                drawArc(Color.White.copy(alpha = 0.14f), startAngle, sweep, false,
                    Offset(center.x - radius, center.y - radius), Size(radius * 2, radius * 2),
                    style = Stroke(width = 7f, cap = StrokeCap.Round))
                drawArc(accent, startAngle, sweep * clamped, false,
                    Offset(center.x - radius, center.y - radius), Size(radius * 2, radius * 2),
                    style = Stroke(width = 7f, cap = StrokeCap.Round))
                val a = ((startAngle + sweep * clamped) * PI / 180.0).toFloat()
                drawCircle(Color.White, 4f, Offset(center.x + radius * 0.65f * cos(a), center.y + radius * 0.65f * sin(a)))
            }
            KnobStyle.ANALOG_CAP -> {
                drawCircle(Color(0xFF232730), radius, center)
                drawCircle(Color(0xFF3E4554), radius, center, style = Stroke(width = 3f))
                val a = ((startAngle + sweep * clamped) * PI / 180.0).toFloat()
                drawLine(accent, center, Offset(center.x + radius * 0.85f * cos(a), center.y + radius * 0.85f * sin(a)), 5f, cap = StrokeCap.Round)
            }
            KnobStyle.DOT_RING -> {
                val dots = 13
                val activeDots = (clamped * dots).toInt()
                for (i in 0 until dots) {
                    val a = ((startAngle + sweep * i / (dots - 1f)) * PI / 180.0).toFloat()
                    drawCircle(if (i < activeDots) accent else Color.White.copy(alpha = 0.2f),
                        if (i < activeDots) 4.5f else 3f,
                        Offset(center.x + radius * cos(a), center.y + radius * sin(a)))
                }
            }
        }
    }
}
