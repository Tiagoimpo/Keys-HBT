package com.keyshbt.app.ui.stage.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keyshbt.app.ui.stage.model.TimbreLayer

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
    val cyan = Color(0xFF00E5FF)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1A2234))
            .border(1.dp, Color(0xFF2B3852), RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "S${layer.id} • ${layer.name}",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (layer.isActive) cyan else Color(0xFF283548))
                    .clickable { onToggleActive() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (layer.isActive) "ON" else "OFF",
                    color = if (layer.isActive) Color.Black else Color.LightGray,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF3A1F26))
                    .clickable { onDelete() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text("X", color = Color(0xFFFF6B81), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF151C2A))
                    .clickable { onOpenLivraria() }
                    .padding(vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("LIVRARIA", color = Color(0xFF80D8FF), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF151C2A))
                    .clickable { onOpenEfeito() }
                    .padding(vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("EFEITO", color = Color(0xFFFFD180), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("VOL", color = Color(0xFF94A3B8), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Slider(
                value = layer.volume,
                onValueChange = onUpdateVolume,
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp),
                colors = SliderDefaults.colors(
                    thumbColor = cyan,
                    activeTrackColor = cyan,
                    inactiveTrackColor = Color(0xFF283548)
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (layer.isMuted) Color(0xFFE53935) else Color(0xFF151C2A))
                    .clickable { onToggleMute() },
                contentAlignment = Alignment.Center
            ) {
                Text("M", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (layer.isSolo) Color(0xFFFFB300) else Color(0xFF151C2A))
                    .clickable { onToggleSolo() },
                contentAlignment = Alignment.Center
            ) {
                Text("S", color = if (layer.isSolo) Color.Black else Color.Gray, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF151C2A))
                    .clickable { onUpdateOctave(if (layer.octave >= 2) -2 else layer.octave + 1) }
                    .padding(horizontal = 5.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (layer.octave >= 0) "+${layer.octave}" else "${layer.octave}",
                    color = Color.LightGray,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = layer.pan,
                onValueChange = onUpdatePan,
                valueRange = -1f..1f,
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFFD180),
                    activeTrackColor = Color(0xFFFFD180),
                    inactiveTrackColor = Color(0xFF283548)
                )
            )
        }
    }
}
