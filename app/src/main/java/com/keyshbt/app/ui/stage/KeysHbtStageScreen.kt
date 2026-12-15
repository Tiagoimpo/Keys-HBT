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
