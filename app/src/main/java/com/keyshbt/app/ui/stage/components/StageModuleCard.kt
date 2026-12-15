package com.keyshbt.app.ui.stage.components

import com.keyshbt.app.ui.stage.model.TimbreLayer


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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A2234), RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFF2B3852), RoundedCornerShape(8.dp))
            .padding(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SLOT ${layer.id}: ${layer.name}",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .background(
                        if (layer.isActive) Color(0xFF00E5FF) else Color(0xFF283548),
                        RoundedCornerShape(4.dp)
                    )
                    .clickable { onToggleActive() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (layer.isActive) "ATIVO" else "OFF",
                    color = if (layer.isActive) Color.Black else Color.LightGray,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .background(Color(0xFF3A1F26), RoundedCornerShape(4.dp))
                    .clickable { onDelete() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("X", color = Color(0xFFFF6B81), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFF151C2A), RoundedCornerShape(4.dp))
                    .clickable { onOpenLivraria() }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("LIVRARIA", color = Color(0xFF80D8FF), fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFF151C2A), RoundedCornerShape(4.dp))
                    .clickable { onOpenEfeito() }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("EFEITO", color = Color(0xFFFFD180), fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("VOL", color = Color.Gray, fontSize = 7.sp, fontWeight = FontWeight.Bold)
            Slider(
                value = layer.volume,
                onValueChange = onUpdateVolume,
                modifier = Modifier.weight(1f).height(14.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(if (layer.isMuted) Color(0xFFE53935) else Color(0xFF151C2A), RoundedCornerShape(2.dp))
                    .clickable { onToggleMute() },
                contentAlignment = Alignment.Center
            ) {
                Text("M", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(if (layer.isSolo) Color(0xFFFFB300) else Color(0xFF151C2A), RoundedCornerShape(2.dp))
                    .clickable { onToggleSolo() },
                contentAlignment = Alignment.Center
            ) {
                Text("S", color = if (layer.isSolo) Color.Black else Color.Gray, fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .background(Color(0xFF151C2A), RoundedCornerShape(2.dp))
                    .clickable { onUpdateOctave(if (layer.octave >= 2) -2 else layer.octave + 1) }
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    "OCT ${if (layer.octave >= 0) "+${layer.octave}" else layer.octave}",
                    color = Color.LightGray,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text("PAN", color = Color.Gray, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                Slider(
                    value = layer.pan,
                    onValueChange = onUpdatePan,
                    modifier = Modifier.weight(1f).height(14.dp)
                )
            }
        }
    }
}
