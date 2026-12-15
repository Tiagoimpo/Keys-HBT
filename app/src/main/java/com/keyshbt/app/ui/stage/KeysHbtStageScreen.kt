package com.keyshbt.app.ui.stage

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

data class TimbreLayer(
    val id: Int,
    val name: String,
    val isActive: Boolean = true,
    val volume: Float = 0.8f,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val octave: Int = 0,
    val pan: Float = 0.5f,
    val effectType: String = "REVERB",
    val effectDepth: Float = 0.78f,
    val effectPreset: String = "HALL 1"
)

@Composable
fun KeysHbtStageScreen(
    modifier: Modifier = Modifier,
    onNavigate: (String) -> Unit = {}
) {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                        onClick = { },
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
                        text = "ÁUDIO: AAudio Stereo • 48000Hz • 64f • 2.7ms • Latência Ultra Baixa",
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
                    .padding(bottom = 4.dp),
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
                            "+ ADICIONAR INSTRUMENTO",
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
                                    "+ ADICIONAR INSTRUMENTO",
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
                    val isSelected = title == "MIXER"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (isSelected) Color(0xFF00E5FF) else Color(0xFF101726), RoundedCornerShape(4.dp))
                            .clickable { onNavigate(title) },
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
            val layer = layers.find { it.id == id }
            Dialog(onDismissRequest = { showLivrariaDialogForId = null }) {
                Card(
                    modifier = Modifier.fillMaxWidth(0.85f).height(280.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1524)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF))
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("LIVRARIA DE TIMBRES (SF2 / SF3)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            IconButton(onClick = { showLivrariaDialogForId = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                            }
                        }
                        Text("Escolha o instrumento para o Modulo ${layer?.id}:", color = Color(0xFF00E5FF), fontSize = 10.sp, modifier = Modifier.padding(bottom = 8.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(bibliotecaSons) { som ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (layer?.name == som) Color(0xFF142B3B) else Color(0xFF1A2234), RoundedCornerShape(6.dp))
                                        .border(1.dp, if (layer?.name == som) Color(0xFF00E5FF) else Color(0xFF253147), RoundedCornerShape(6.dp))
                                        .clickable {
                                            layers = layers.map { if (it.id == id) it.copy(name = som) else it }
                                            showLivrariaDialogForId = null
                                        }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(som, color = if (layer?.name == som) Color.White else Color.LightGray, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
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
                        ) { Text("CONFIRMAR EFEITO", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 10.sp) }
                    }
                }
            }
        }
    }
}

@Composable
fun CardModuleItem(
    layer: TimbreLayer,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit,
    onOpenLivraria: () -> Unit,
    onOpenEfeito: () -> Unit,
    onUpdateVolume: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    onUpdateOctave: (Int) -> Unit,
    onUpdatePan: (Float) -> Unit
) {
    val isSelected = layer.isActive
    Box(
        modifier = Modifier
            .fillMaxWidth().height(105.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0F1522))
            .border(1.dp, if (isSelected) Color(0xFF00E5FF) else Color(0xFF1E293B), RoundedCornerShape(8.dp))
            .padding(5.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${layer.id} • ${layer.name}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(if (isSelected) Color(0xFF142B3B) else Color(0xFF1A2232), RoundedCornerShape(4.dp))
                            .border(1.dp, if (isSelected) Color(0xFF00E5FF) else Color(0xFF28354D), RoundedCornerShape(4.dp))
                            .clickable { onToggleActive() }.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) { Text(if (isSelected) "ATIVO" else "OFF", color = if (isSelected) Color(0xFF00E5FF) else Color.Gray, fontSize = 7.sp, fontWeight = FontWeight.Bold) }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(modifier = Modifier.size(16.dp).background(Color(0xFF251820), RoundedCornerShape(3.dp)).clickable { onDelete() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Excluir", tint = Color(0xFFE53935), modifier = Modifier.size(10.dp))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.weight(1f).height(20.dp).background(Color(0xFF162030), RoundedCornerShape(4.dp)).border(0.5.dp, Color(0xFF2B3A52), RoundedCornerShape(4.dp)).clickable { onOpenLivraria() }.padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                    Text("LIVRARIA", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                }
                Box(modifier = Modifier.weight(1f).height(20.dp).background(Color(0xFF162030), RoundedCornerShape(4.dp)).border(0.5.dp, Color(0xFF2B3A52), RoundedCornerShape(4.dp)).clickable { onOpenEfeito() }.padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                    Text("FX: ${layer.effectType}", color = Color(0xFFFF9800), fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.weight(0.42f), verticalAlignment = Alignment.CenterVertically) {
                    Text("VOL", color = Color.Gray, fontSize = 6.sp, fontWeight = FontWeight.Bold)
                    Slider(value = layer.volume, onValueChange = onUpdateVolume, modifier = Modifier.weight(1f).height(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(modifier = Modifier.size(14.dp).background(if (layer.isMuted) Color(0xFFE53935) else Color(0xFF151C2A), RoundedCornerShape(2.dp)).clickable { onToggleMute() }, contentAlignment = Alignment.Center) {
                        Text("M", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(modifier = Modifier.size(14.dp).background(if (layer.isSolo) Color(0xFFFFB300) else Color(0xFF151C2A), RoundedCornerShape(2.dp)).clickable { onToggleSolo() }, contentAlignment = Alignment.Center) {
                        Text("S", color = if (layer.isSolo) Color.Black else Color.Gray, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(modifier = Modifier.background(Color(0xFF151C2A), RoundedCornerShape(2.dp)).clickable {
                    onUpdateOctave(if (layer.octave >= 2) -2 else layer.octave + 1)
                }.padding(horizontal = 3.dp, vertical = 1.dp)) {
                    Text("OCT ${if (layer.octave >= 0) "+${layer.octave}" else layer.octave}", color = Color.LightGray, fontSize = 6.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.weight(0.28f), verticalAlignment = Alignment.CenterVertically) {
                    Text("PAN", color = Color.Gray, fontSize = 6.sp, fontWeight = FontWeight.Bold)
                    Slider(value = layer.pan, onValueChange = onUpdatePan, modifier = Modifier.weight(1f).height(12.dp))
                }
            }
        }
    }
}
