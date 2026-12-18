package com.keyshbt.app.ui.stage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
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
fun KeysHbtStageScreen(
    modifier: Modifier = Modifier,
    sustainActive: Boolean = false,
    pianoOnlyStart: Boolean = true,
    onToggleSustain: () -> Unit = {},
    onPanic: () -> Unit = {},
    onOpenSoundfontPicker: (Int) -> Unit = {},
    onNavigate: (String) -> Unit = {},
    onNoteOn: (midiNote: Int, velocity: Int) -> Unit = { _, _ -> },
    onNoteOff: (midiNote: Int) -> Unit = {}
) {
    val accent = Color(0xFF00E5FF)
    val glow = Color(0xFF00B8D4)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PIANO • C2–C6",
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF151C2A))
                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .clickable { onOpenSoundfontPicker(0) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SF2",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sustainActive) accent else Color(0xFF1B2232))
                            .clickable { onToggleSustain() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SUS",
                            color = if (sustainActive) Color.Black else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF3A1F26))
                            .clickable { onPanic() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "PANIC",
                            color = Color(0xFFFF6B81),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            StageKeyboardSection(
                activeLayersCount = 1,
                activePaletteAccent = accent,
                activePaletteGlow = glow,
                sustainActive = sustainActive,
                isKeyboardExpanded = true,
                onToggleSustain = onToggleSustain,
                onToggleExpand = {},
                onPanic = onPanic,
                onNoteOn = onNoteOn,
                onNoteOff = onNoteOff,
                modifier = Modifier.weight(1f)
            )
        }
    }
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
        Row(
            modifier = Modifier
                .fillMaxSize()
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
                        .padding(bottom = 4.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (label.isNotEmpty()) {
                        Text(label, color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (i < whiteKeys - 1) Spacer(modifier = Modifier.width(1.dp))
            }
        }
    }
}
