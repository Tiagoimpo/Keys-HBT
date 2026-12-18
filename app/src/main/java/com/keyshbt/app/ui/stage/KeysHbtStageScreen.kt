package com.keyshbt.app.ui.stage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WHITE_KEY_SEMITONES = intArrayOf(0, 2, 4, 5, 7, 9, 11)

private fun whiteKeyIndexToMidi(index: Int, baseOctave: Int = 2, transpose: Int = 0): Int {
    val octaveOffset = index / 7
    val degree = index % 7
    return ((baseOctave + 1 + octaveOffset) * 12 + WHITE_KEY_SEMITONES[degree] + transpose)
        .coerceIn(0, 127)
}

@Composable
fun StageKeyboardSection(
    activeLayersCount: Int,
    activePaletteAccent: Color,
    activePaletteGlow: Color,
    sustainActive: Boolean,
    isKeyboardExpanded: Boolean,
    baseOctave: Int = 2,
    transposeSemitones: Int = 0,
    onToggleSustain: () -> Unit,
    onToggleExpand: () -> Unit,
    onPanic: () -> Unit,
    onNoteOn: (midiNote: Int, velocity: Int) -> Unit = { _, _ -> },
    onNoteOff: (midiNote: Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pressedMidiNotes = remember { mutableStateListOf<Int>() }
    val whiteKeys = 29

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0F1522).copy(alpha = 0.92f), RoundedCornerShape(8.dp))
            .border(
                1.dp,
                if (pressedMidiNotes.isNotEmpty()) activePaletteAccent.copy(alpha = 0.75f) else Color(0xFF1E2838),
                RoundedCornerShape(8.dp)
            )
            .padding(4.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "C2-C6 • $activeLayersCount ATIVOS",
                    color = Color(0xFF00E5FF),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sustainActive) Color(0xFF00E5FF) else Color(0xFF1B2232))
                            .clickable { onToggleSustain() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "SUS",
                            color = if (sustainActive) Color.Black else Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF3A1F26))
                            .clickable {
                                pressedMidiNotes.toList().forEach { onNoteOff(it) }
                                pressedMidiNotes.clear()
                                onPanic()
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text("PANIC", color = Color(0xFFFF6B81), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF00E5FF))
                            .clickable { onToggleExpand() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isKeyboardExpanded) "REDUZIR" else "EXPANDIR",
                            color = Color.Black,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isKeyboardExpanded) Modifier.weight(1f) else Modifier.height(74.dp))
                    .background(Color.Black)
                    .padding(1.dp)
            ) {
                for (i in 0 until whiteKeys) {
                    val midiNote = whiteKeyIndexToMidi(i, baseOctave, transposeSemitones)
                    val isPressed = pressedMidiNotes.contains(midiNote)
                    val label = when (i) {
                        0 -> "C2"; 7 -> "C3"; 14 -> "C4"; 21 -> "C5"; 28 -> "C6"; else -> ""
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                if (isPressed) activePaletteAccent else Color.White,
                                RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp)
                            )
                            .border(
                                width = if (isPressed) 1.5.dp else 0.5.dp,
                                color = if (isPressed) activePaletteGlow else Color.LightGray
                            )
                            .pointerInput(midiNote) {
                                detectTapGestures(
                                    onPress = {
                                        if (!pressedMidiNotes.contains(midiNote)) {
                                            pressedMidiNotes.add(midiNote)
                                        }
                                        onNoteOn(midiNote, 100)
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            pressedMidiNotes.remove(midiNote)
                                            onNoteOff(midiNote)
                                        }
                                    }
                                )
                            }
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
}
