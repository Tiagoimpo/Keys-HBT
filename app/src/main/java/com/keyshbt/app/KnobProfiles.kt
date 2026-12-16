package com.keyshbt.app
import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.keyshbt.app.data.SavedSlotMedia
import com.keyshbt.app.data.TmTimbresLibraryStore
import org.json.JSONObject

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.pow

data class KnobSpec(
    val id: String,
    val title: String,
    val min: Float,
    val max: Float,
    val defaultValue: Float,
    val unit: String = "%",
    val curve: Float = 1.35f
) {
    fun expressivePercent(value: Float): Int {
        val span = (max - min).takeIf { it != 0f } ?: 1f
        val norm = ((value - min) / span).coerceIn(0f, 1f)
        val curved = norm.pow(1f / curve).coerceIn(0f, 1f)
        return (curved * 100f).toInt()
    }
}

data class KnobPreset(
    val key: String,
    val name: String,
    val tagline: String,
    val knobs: List<KnobSpec>
)

object TmKnobPresets {
    val all: List<KnobPreset> = listOf(
        KnobPreset(
            key = "studio",
            name = "Mesa de Estúdio",
            tagline = "Console analógico: ganho expressivo, grave encorpado e sala viva",
            knobs = listOf(
                KnobSpec("gain", "GANHO DE PALCO", 0f, 100f, 78f, "%", 1.45f),
                KnobSpec("low",  "CORPO GRAVE",   -12f, 12f, 4f, "dB", 1.15f),
                KnobSpec("high", "PRESENÇA VOZ",  -12f, 12f, 5f, "dB", 1.20f),
                KnobSpec("hall", "SALA VIVA",      0f, 100f, 45f, "%", 1.25f)
            )
        ),
        KnobPreset(
            key = "synth",
            name = "Sintetizador Palco",
            tagline = "Varredura de filtro, mordida, ataque e cauda longa",
            knobs = listOf(
                KnobSpec("cut",  "ABERTURA FILTRO", 0f, 100f, 72f, "%", 1.35f),
                KnobSpec("reso", "MORDIDA FILTRO",  0f, 100f, 38f, "%", 1.25f),
                KnobSpec("att",  "ENTRADA SUAVE",   0f, 100f, 25f, "%", 1.15f),
                KnobSpec("rel",  "CAUDA INFINITA",  0f, 100f, 60f, "%", 1.30f)
            )
        ),
        KnobPreset(
            key = "atmos",
            name = "Camada Imersiva",
            tagline = "Nuvem harmônica, chorus largo e profundidade de palco",
            knobs = listOf(
                KnobSpec("wash",  "NÉVOA HARMÔNICA",  0f, 100f, 65f, "%", 1.35f),
                KnobSpec("chor",  "LARGURA ESTÉREO",  0f, 100f, 55f, "%", 1.25f),
                KnobSpec("sub",   "GRAVE SUBTERRÂNEO", 0f, 100f, 50f, "%", 1.40f),
                KnobSpec("swell", "DINÂMICA VIVA",    0f, 100f, 75f, "%", 1.50f)
            )
        ),
        KnobPreset(
            key = "live",
            name = "Controle de Banda",
            tagline = "Resposta rápida para palco: nível, pan, médios e brilho",
            knobs = listOf(
                KnobSpec("lvl", "VOLUME IMEDIATO", 0f, 100f, 80f, "%", 1.45f),
                KnobSpec("pan", "PANORÂMICA",     -50f, 50f, 0f, "", 1.00f),
                KnobSpec("mid", "LIMPEZA MÉDIA",  -12f, 12f, -2f, "dB", 1.15f),
                KnobSpec("top", "BRILHO PALCO",     0f, 100f, 60f, "%", 1.25f)
            )
        ),
        KnobPreset(
            key = "solo",
            name = "Impacto & Solo",
            tagline = "Salta na frente da música com drive, pressão e espaço",
            knobs = listOf(
                KnobSpec("boost", "PULO DE VOLUME",   0f, 100f, 88f, "%", 1.55f),
                KnobSpec("drive", "SATURAÇÃO QUENTE", 0f, 100f, 42f, "%", 1.35f),
                KnobSpec("comp",  "PRESSÃO",          0f, 100f, 58f, "%", 1.25f),
                KnobSpec("echo",  "ECO DE PALCO",     0f, 100f, 48f, "%", 1.25f)
            )
        )
    )

    fun byKey(key: String): KnobPreset = all.firstOrNull { it.key == key } ?: all.first()
}

@Composable
fun KnobOptionsSection(
    layerNames: List<String>,
    selectedLayerIndex: Int,
    onSelectLayerIndex: (Int) -> Unit,
    layerPresets: Map<Int, String>,
    onChangeLayerPreset: (Int, String) -> Unit,
    layerValues: Map<String, Float>,
    onChangeKnobValue: (layerIdx: Int, knob: KnobSpec, newValue: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    val activeLayerName = layerNames.getOrElse(selectedLayerIndex) { "Camada ${selectedLayerIndex + 1}" }
    val activePresetKey = layerPresets[selectedLayerIndex] ?: TmKnobPresets.all.first().key
    val activePreset = TmKnobPresets.byKey(activePresetKey)
    val tm_midi_badge_step2 = true
    val midiBindings = MidiAutoMapManager.currentBindings()
    val mappedCcLabel = midiBindings.values.firstOrNull {
        it.targetKey == activePreset.key || it.targetKey == "layer_${selectedLayerIndex + 1}_vol"
    }?.let { "CC ${it.ccNumber}" }


    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0B1220), RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.42f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeLayerName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (mappedCcLabel != null) "Perfil: ${activePreset.name} · $mappedCcLabel" else "Perfil: ${activePreset.name}",
                            color = Color(0xFF38BDF8),
                            fontSize = 12.sp
                        )
                        Text(
                            text = "• Resetar",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable {
                                activePreset.knobs.forEach { k ->
                                    onChangeKnobValue(selectedLayerIndex, k, k.defaultValue)
                                }
                            }
                        )
                    }
            }
            Button(
                onClick = { menuOpen = !menuOpen },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (menuOpen) "Fechar Opções" else "Opções de Knob",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        if (menuOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111C33), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Escolha a camada:",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    layerNames.forEachIndexed { idx, name ->
                        val isSelected = idx == selectedLayerIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (isSelected) Color(0xFF0284C7) else Color(0xFF0B1220),
                                    RoundedCornerShape(8.dp)
                                )
                                .border(1.dp, Color(0xFF475569), RoundedCornerShape(8.dp))
                                .clickable { onSelectLayerIndex(idx) }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name.substringAfter("— ").ifBlank { name },
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = "Escolha o estilo de knobs:",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                TmKnobPresets.all.forEach { preset ->
                    val chosen = preset.key == activePreset.key
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (chosen) Color(0xFF172554) else Color(0xFF0B1220),
                                RoundedCornerShape(10.dp)
                            )
                            .border(
                                1.dp,
                                if (chosen) Color(0xFF38BDF8) else Color(0xFF334155),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                onChangeLayerPreset(selectedLayerIndex, preset.key)
                            }
                            .padding(10.dp)
                    ) {
                        Text(
                            text = preset.name,
                            color = Color(0xFF7DD3FC),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = preset.tagline,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        activePreset.knobs.forEach { knob ->
            val key = "${selectedLayerIndex}_${activePreset.key}_${knob.id}"
            val currentVal = layerValues[key] ?: knob.defaultValue
            val expPct = knob.expressivePercent(currentVal)
            val unitSuffix = if (knob.unit.isNotBlank()) " ${knob.unit}" else ""

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111827), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = knob.title,
                        color = Color(0xFFE2E8F0),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "${currentVal.toInt()}$unitSuffix ($expPct% exp)",
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Slider(
                    value = currentVal,
                    onValueChange = { onChangeKnobValue(selectedLayerIndex, knob, it) },
                    valueRange = knob.min..knob.max,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF38BDF8),
                        activeTrackColor = Color(0xFF0284C7),
                        inactiveTrackColor = Color(0xFF1E293B)
                    )
                )
            }
        }
    }
}

@Composable
fun TmTimbresKnobsHost(
    layerNames: List<String> = listOf(
        "Camada 1 - Piano",
        "Camada 2 - Pad",
        "Camada 3 - Lead"
    ),
    modifier: Modifier = Modifier,
    onKnobExpressiveChanged: (layerIndex: Int, knobId: String, rawValue: Float, expressivePercent: Int) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    var selectedLayerIndex by remember { mutableStateOf(0) }
    val layerPresets = remember {
        mutableStateMapOf<Int, String>().apply {
            put(0, "studio")
            put(1, "atmos")
            put(2, "solo")
        }
    }
    val layerValues = remember { mutableStateMapOf<String, Float>() }

    fun persistKnobsState() {
        val knobsJson = JSONObject()
        layerValues.forEach { (k, v) ->
            knobsJson.put(k, v.toDouble())
        }
        val presetsJson = JSONObject()
        layerPresets.forEach { (idx, presetId) ->
            presetsJson.put(idx.toString(), presetId)
        }
        val payload = JSONObject().apply {
            put("presets", presetsJson)
            put("values", knobsJson)
        }
        val existing = TmTimbresLibraryStore.getSlotConfig(context, "tm_knobs_state")
        TmTimbresLibraryStore.upsertSlotConfig(
            context,
            SavedSlotMedia(
                slotKey = "tm_knobs_state",
                category = "knob_preset",
                displayName = "Perfis e Knobs TM TIMBRES",
                localFilePath = existing?.localFilePath,
                volume = existing?.volume ?: 0.85f,
                pan = existing?.pan ?: 0.0f,
                octaveShift = existing?.octaveShift ?: 0,
                knobValuesJson = payload.toString()
            )
        )
    }

    LaunchedEffect(context) {
        val saved = TmTimbresLibraryStore.getSlotConfig(context, "tm_knobs_state")
        if (saved != null && saved.knobValuesJson.isNotBlank()) {
            runCatching {
                val root = JSONObject(saved.knobValuesJson)
                val presetsObj = root.optJSONObject("presets")
                if (presetsObj != null) {
                    val keys = presetsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val idx = k.toIntOrNull()
                        val pid = presetsObj.optString(k, "")
                        if (idx != null && pid.isNotBlank()) {
                            layerPresets[idx] = pid
                        }
                    }
                }
                val valuesObj = root.optJSONObject("values")
                if (valuesObj != null) {
                    val vKeys = valuesObj.keys()
                    while (vKeys.hasNext()) {
                        val vk = vKeys.next()
                        val num = valuesObj.optDouble(vk, Double.NaN)
                        if (!num.isNaN()) {
                            layerValues[vk] = num.toFloat()
                        }
                    }
                }
            }
        }
    }

    KnobOptionsSection(
        layerNames = layerNames,
        selectedLayerIndex = selectedLayerIndex,
        onSelectLayerIndex = { selectedLayerIndex = it },
        layerPresets = layerPresets,
        onChangeLayerPreset = { idx, presetKey ->
            layerPresets[idx] = presetKey
            persistKnobsState()
        },
        layerValues = layerValues,
        onChangeKnobValue = { layerIdx, knob, newValue ->
            val presetKey = layerPresets[layerIdx] ?: TmKnobPresets.all.first().key
            layerValues["${layerIdx}_${presetKey}_${knob.id}"] = newValue
            onKnobExpressiveChanged(layerIdx, knob.id, newValue, knob.expressivePercent(newValue))
            persistKnobsState()
        },
        modifier = modifier
    )
}
