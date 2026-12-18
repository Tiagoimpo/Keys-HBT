package com.keyshbt.app.fadersknobs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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

    LaunchedEffect(activeSlotId) {
        slots = PianoSlotStore.loadSlots(ctx)
    }

    fun syncSlots(newSlots: List<PianoTimbreSlot>) {
        slots = newSlots
        PianoSlotStore.saveSlots(ctx, newSlots)
        onSlotsUpdated(newSlots)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Fader e Knob", style = MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick = { showKnobThemeDrawer = !showKnobThemeDrawer }) {
                Text(if (showKnobThemeDrawer) "Tema knob ▲" else "Tema knob")
            }
        }
        AnimatedVisibility(visible = showKnobThemeDrawer) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KnobThemeStyle.entries, key = { it.name }) { kTheme ->
                    FilterChip(
                        selected = knobTheme == kTheme,
                        onClick = {
    com.keyshbt.app.KeysHbtSyncHub.setKnobTheme(ctx, kTheme)
                            ComponentThemePrefs.saveKnobTheme(ctx, kTheme)
                        },
                        label = { Text(kTheme.label, maxLines = 1) },
                        border = BorderStroke(1.5.dp, Color(kTheme.primary))
                    )
                }
            }
        }

        // Seletor de formato do knob (transforma o visual de todos os knobs)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Estilo:", style = MaterialTheme.typography.labelLarge)
            KnobStyle.entries.forEach { option ->
                FilterChip(
                    selected = style == option,
                    onClick = {
                        style = option
                        FaderKnobPrefs.saveStyle(ctx, option)
                        onStateChange(state.copy(knobStyle = option))
                    },
                    label = { Text(option.label, maxLines = 1) }
                )
            }
        }

        // Canais sincronizados 1:1 com os timbres do teclado
        LazyRow(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(slots, key = { it.id }) { slot ->
                val isActive = slot.id == activeSlotId
                val accent = Color(knobTheme.primary)
                val idx = slots.indexOfFirst { it.id == slot.id }.coerceAtLeast(0)
                val knobVal = state.knobs.getOrElse(idx) { 0.5f }
                val faderVal = state.faders.getOrElse(idx) { 0.8f }

                Surface(
                    modifier = Modifier.width(136.dp).fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp).fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = slot.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isActive) accent else MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(
                                    onClick = {
                                        onSelectSlot(slot.id)
                                        PianoSlotStore.saveActiveId(ctx, slot.id)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) { Text(if (isActive) "Ativo" else "Ativar") }
                                TextButton(
                                    onClick = {
                                        editingSlot = slot
                                        editName = slot.label
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) { Text("Timbre") }
                            }
                        }

                        StyledKnob(
                            value = knobVal,
                            style = style,
                            accent = accent,
                            onValueChange = { v ->
                                val nextKnobs = state.knobs.toMutableList().apply {
                                    while (size <= idx) add(0.5f)
                                    this[idx] = v
                                }
                                onStateChange(state.copy(knobs = nextKnobs))
                                onSelectSlot(slot.id)
                                PianoSlotStore.saveActiveId(ctx, slot.id)
                            }
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Fader ${(faderVal * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = faderVal,
                                onValueChange = { v ->
                                    val nextFaders = state.faders.toMutableList().apply {
                                        while (size <= idx) add(0.8f)
                                        this[idx] = v
                                    }
                                    onStateChange(state.copy(faders = nextFaders))
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    editingSlot?.let { target ->
        AlertDialog(
            onDismissRequest = { editingSlot = null },
            title = { Text("Sincronizar timbre") },
            text = {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    singleLine = true,
                    label = { Text("Nome (espelha no Piano)") }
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
            dismissButton = {
                TextButton(onClick = { editingSlot = null }) { Text("Cancelar") }
            }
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
        modifier = Modifier
            .size(84.dp)
            .pointerInput(style) {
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
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = startAngle,
                    sweepAngle = sweep * clamped,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
                val angleRad = ((startAngle + sweep * clamped) * PI / 180.0).toFloat()
                drawCircle(
                    color = Color.White,
                    radius = 5f,
                    center = Offset(center.x + radius * 0.65f * cos(angleRad), center.y + radius * 0.65f * sin(angleRad))
                )
            }
            KnobStyle.ANALOG_CAP -> {
                drawCircle(color = Color(0xFF232730), radius = radius, center = center)
                drawCircle(color = Color(0xFF3E4554), radius = radius, center = center, style = Stroke(width = 3f))
                val angleRad = ((startAngle + sweep * clamped) * PI / 180.0).toFloat()
                drawLine(
                    color = accent,
                    start = center,
                    end = Offset(center.x + radius * 0.85f * cos(angleRad), center.y + radius * 0.85f * sin(angleRad)),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
            KnobStyle.DOT_RING -> {
                val dots = 13
                val activeDots = (clamped * dots).toInt()
                for (i in 0 until dots) {
                    val frac = i / (dots - 1f).coerceAtLeast(1f)
                    val angleRad = ((startAngle + sweep * frac) * PI / 180.0).toFloat()
                    val pos = Offset(center.x + radius * cos(angleRad), center.y + radius * sin(angleRad))
                    drawCircle(
                        color = if (i < activeDots) accent else Color.White.copy(alpha = 0.2f),
                        radius = if (i < activeDots) 5.5f else 3.5f,
                        center = pos
                    )
                }
            }
        }
    }
}
