package com.keyshbt.app.ui.stage

import com.keyshbt.app.ui.stage.dialogs.LivrariaTimbresDialog

import com.keyshbt.app.ui.stage.model.TimbreLayer
import com.keyshbt.app.ui.stage.components.CardModuleItem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun KeysHbtStageScreen(
    modifier: Modifier = Modifier,
    sustainActive: Boolean = false,
    onToggleSustain: () -> Unit = {},
    onPanic: () -> Unit = {},
    onOpenSoundfontPicker: (Int) -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    var localSustain by remember { mutableStateOf(false) }
    var isKeyboardExpanded by remember { mutableStateOf(false) }
    var activeBottomTab by remember { mutableStateOf("MIXER") }
    var panicPulse by remember { mutableStateOf(false) }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isCompactPortrait = screenWidthDp < 500
    var layers by remember {
        mutableStateOf(
            listOf(
                TimbreLayer(1, "PIANO - GRAND YAMAHA", effectType = "REVERB", volume = 0.85f),
                TimbreLayer(2, "PAD - WARM DREAM", effectType = "DELAY", volume = 0.75f),
                TimbreLayer(3, "STRINGS - ORCHESTRA", effectType = "CHORUS", volume = 0.70f)
            )
        )
    }
    var showLivrariaDialogForId by remember { mutableStateOf<Int?>(null) }
    var showEfeitoDialogForId by remember { mutableStateOf<Int?>(null) }
    var nextId by remember { mutableStateOf(4) }

    val bibliotecaSons = listOf(
        "PIANO - GRAND YAMAHA", "PIANO - BRIGHT C7", "PIANO - ELECTRIC MK1",
        "PAD - WARM DREAM", "PAD - ANALOG AMBIENT", "PAD - HEAVEN VOICES",
        "STRINGS - ORCHESTRA", "STRINGS - CHAMBER", "STRINGS - SLOW CINEMATIC",
        "BRASS - JAZZ SECTION", "BRASS - SYNTH BRASS 80s", "ORGAN - B3 DRAWBAR",
        "ORGAN - CHURCH PIPE", "SOLO - SYNTH LEAD", "BASS - ACOUSTIC", "SYNTH - BELLS"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0E17))
            .padding(8.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0xFF142B3B), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Audiotrack,
                            contentDescription = "Logo",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Keys-HBT",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "LIVE AUDIO WORKSTATION • SF2 ENGINE",
                            color = Color(0xFF00E5FF),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "MASTER 85%",
                        color = Color.Gray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .width(80.dp)
                            .height(18.dp)
                            .background(Color(0xFF151C26), RoundedCornerShape(9.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.85f)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF00E5FF), Color(0xFF00B0FF))
                                    ),
                                    RoundedCornerShape(9.dp)
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 4.dp)
                                .size(10.dp)
                                .background(Color.White, CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { localSustain = false; panicPulse = !panicPulse },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("PANIC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF101622), RoundedCornerShape(6.dp))
                    .border(1.dp, Color(0xFF1E2838), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFF00E5FF), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "MIDI: Novation Launchkey MK4 (USB-MIDI) • Canal 1 • Conectado",
                        color = Color(0xFF00E5FF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Audio",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "AAudio • 48kHz • 64f • 2.7ms • Ultra Baixa",
                        maxLines = 1,
                        softWrap = false,
                        color = Color(0xFF4CAF50),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isCompactPortrait) 2.dp else 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CAMADAS / TIMBRES ATIVOS (${layers.size} de 8)",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                if (layers.size < 8) {
                    Button(
                        onClick = {
                            val nextNum = layers.size + 1
                            layers = layers + TimbreLayer(
                                id = nextId,
                                name = "SELECIONE TIMBRE $nextNum",
                                effectType = "REVERB"
                            )
                            nextId++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add",
                            tint = Color.Black,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "ADICIONAR INSTRUMENTO",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(layers) { layer ->
                    CardModuleItem(
                        layer = layer,
                        onToggleActive = {
                            layers = layers.map { if (it.id == layer.id) it.copy(isActive = !it.isActive) else it }
                        },
                        onDelete = {
                            layers = layers.filter { it.id != layer.id }
                        },
                        onOpenLivraria = { showLivrariaDialogForId = layer.id },
                        onOpenEfeito = { showEfeitoDialogForId = layer.id },
                        onUpdateVolume = { vol ->
                            layers = layers.map { if (it.id == layer.id) it.copy(volume = vol) else it }
                        },
                        onToggleMute = {
                            layers = layers.map { if (it.id == layer.id) it.copy(isMuted = !it.isMuted) else it }
                        },
                        onToggleSolo = {
                            layers = layers.map { if (it.id == layer.id) it.copy(isSolo = !it.isSolo) else it }
                        },
                        onUpdateOctave = { oct ->
                            layers = layers.map { if (it.id == layer.id) it.copy(octave = oct) else it }
                        },
                        onUpdatePan = { pan ->
                            layers = layers.map { if (it.id == layer.id) it.copy(pan = pan) else it }
                        }
                    )
                }

                if (layers.size < 8) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(105.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0F1522))
                                .border(
                                    BorderStroke(1.dp, Brush.sweepGradient(listOf(Color(0xFF1E293B), Color(0xFF25334A)))),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    val nextNum = layers.size + 1
                                    layers = layers + TimbreLayer(
                                        id = nextId,
                                        name = "NOVO INSTRUMENTO $nextNum",
                                        effectType = "REVERB"
                                    )
                                    nextId++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.AddCircleOutline,
                                    contentDescription = "Add",
                                    tint = Color(0xFF00E5FF).copy(alpha = 0.7f),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "ADICIONAR INSTRUMENTO",
                                    color = Color(0xFF00E5FF).copy(alpha = 0.7f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "(LIVRARIA / TIMBRE)",
                                    color = Color.Gray,
                                    fontSize = 8.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F1522), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF1E2838), RoundedCornerShape(8.dp))
                    .padding(4.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "49 TECLAS (C2-C6) • MULTI-LAYER ACTIVE (${layers.count { it.isActive }} ATIVOS)",
                            color = Color(0xFF00E5FF),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFF1B2232), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) { Text("SUS", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFF00E5FF), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) { Text("EXPANDIR", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .background(Color.Black)
                            .padding(1.dp)
                    ) {
                        val whiteKeys = 29
                        for (i in 0 until whiteKeys) {
                            val label = when (i) {
                                0 -> "C2"; 7 -> "C3"; 14 -> "C4"; 21 -> "C5"; 28 -> "C6"; else -> ""
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(Color.White, RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp))
                                    .border(0.5.dp, Color.LightGray)
                                    .padding(bottom = 2.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (label.isNotEmpty()) {
                                    Text(label, color = Color.Black, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (i < whiteKeys - 1) Spacer(modifier = Modifier.width(1.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth().height(34.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val tabs = listOf(
                    "MIXER" to Icons.Default.Tune, "LAYERS" to Icons.Default.Layers,
                    "MIDI LEARN" to Icons.Default.Piano, "SETLIST" to Icons.Default.List,
                    "DSP / FX" to Icons.Default.GraphicEq, "SETTINGS" to Icons.Default.Settings
                )
                tabs.forEach { (title, icon) ->
                    val isSelected = activeBottomTab == title
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (isSelected) Color(0xFF00E5FF) else Color(0xFF101726), RoundedCornerShape(4.dp))
                            .clickable {
                    activeBottomTab = title
                    onNavigate(title)
                },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = title, tint = if (isSelected) Color.Black else Color.Gray, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(title, color = if (isSelected) Color.Black else Color.Gray, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        showLivrariaDialogForId?.let { id ->
    val targetLayer = layers.find { it.id == id }
    LivrariaTimbresDialog(
        layerId = id,
        currentName = targetLayer?.name,
        bibliotecaSons = bibliotecaSons,
        onSelectTimbre = { som -> layers = layers.map { if (it.id == id) it.copy(name = som) else it } },
        onImportTimbre = { showLivrariaDialogForId = null; onOpenSoundfontPicker(id) },
        onDismiss = { showLivrariaDialogForId = null }
    )
}
showEfeitoDialogForId?.let { id ->
            val layer = layers.find { it.id == id } ?: return@let
            var fxType by remember { mutableStateOf(layer.effectType) }
            var fxDepth by remember { mutableStateOf(layer.effectDepth) }
            var fxPreset by remember { mutableStateOf(layer.effectPreset) }

            Dialog(onDismissRequest = { showEfeitoDialogForId = null }) {
                Card(
                    modifier = Modifier.fillMaxWidth(0.9f).height(290.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0B101D)),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF))
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("AJUSTE DE EFEITO • ${layer.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            IconButton(onClick = {
                                layers = layers.map { if (it.id == id) it.copy(effectType = fxType, effectDepth = fxDepth, effectPreset = fxPreset) else it }
                                showEfeitoDialogForId = null
                            }) { Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White) }
                        }
                        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            Column(modifier = Modifier.weight(0.45f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("REVERB", "DELAY", "CHORUS", "PHASER", "FLANGER", "EQUALIZADOR").forEach { t ->
                                    val isSel = fxType == t
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth().height(26.dp)
                                            .background(if (isSel) Color(0xFF142B3B) else Color(0xFF151C2A), RoundedCornerShape(6.dp))
                                            .border(1.dp, if (isSel) Color(0xFF00E5FF) else Color(0xFF222C3E), RoundedCornerShape(6.dp))
                                            .clickable { fxType = t }.padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) { Text(t, color = if (isSel) Color(0xFF00E5FF) else Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(0.55f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text("$fxType • $fxPreset", color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(modifier = Modifier.size(90.dp).clip(CircleShape).background(Color(0xFF0A0F1A)).border(2.dp, Color(0xFF1B263B), CircleShape), contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawArc(
                                            brush = Brush.sweepGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF9800), Color(0xFF00E5FF))),
                                            startAngle = 130f, sweepAngle = fxDepth * 280f, useCenter = false,
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp).clip(CircleShape)
                                            .background(Brush.radialGradient(listOf(Color(0xFF28354D), Color(0xFF141A26))))
                                            .border(1.dp, Color(0xFF384A6A), CircleShape)
                                            .clickable { fxDepth = if (fxDepth >= 1.0f) 0.1f else fxDepth + 0.1f },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize().graphicsLayer(rotationZ = -140f + (fxDepth * 280f))) {
                                            Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(5.dp).background(Color(0xFF00E5FF), CircleShape))
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("${(fxDepth * 100).toInt()}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("DEPTH", color = Color(0xFF00E5FF), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                layers = layers.map { if (it.id == id) it.copy(effectType = fxType, effectDepth = fxDepth, effectPreset = fxPreset) else it }
                                showEfeitoDialogForId = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth().height(28.dp),
                            contentPadding = PaddingValues(0.dp)
                    ) { Text("CONFIRMAR EFEITO", color = Color.Black, fontWeight = FontWeight.Bold) }
}
}
}
}
}
}
