package com.keyshbt.app.ui.stage.dialogs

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
fun LivrariaTimbresDialog(
    layerId: Int,
    currentName: String?,
    bibliotecaSons: List<String>,
    onSelectTimbre: (String) -> Unit,
    onImportTimbre: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val id = layerId
    val layerName = currentName
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth(0.85f).height(280.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1524)), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Color(0xFF00E5FF))) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LIVRARIA DE TIMBRES (SF2 / SF3)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White) }
                }
                Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Escolha o instrumento para o Modulo $id:", color = Color(0xFF00E5FF), fontSize = 10.sp)
                if (onImportTimbre != null) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF00E5FF).copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(6.dp))
                            .clickable { onImportTimbre() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("+ IMPORTAR SF2", color = Color(0xFF00E5FF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
                LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(bibliotecaSons) { som ->
                        Box(modifier = Modifier.fillMaxWidth().background(if (layerName == som) Color(0xFF142B3B) else Color(0xFF1A2234), RoundedCornerShape(6.dp)).border(1.dp, if (layerName == som) Color(0xFF00E5FF) else Color(0xFF253147), RoundedCornerShape(6.dp)).clickable { onSelectTimbre(som); onDismiss() }.padding(8.dp), contentAlignment = Alignment.CenterStart) {
                            Text(som, color = if (layerName == som) Color.White else Color.LightGray, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
