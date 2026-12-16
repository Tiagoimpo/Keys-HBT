package com.keyshbt.app.midi

import android.content.Context
import com.keyshbt.app.data.SavedSlotMedia
import com.keyshbt.app.data.TmTimbresLibraryStore
import org.json.JSONObject

data class MidiCcBinding(
    val targetKey: String,
    val ccNumber: Int,
    val channel: Int = 0
)

object MidiAutoMapManager {
    private const val STORAGE_SLOT_KEY = "tm_midi_cc_map_v1"
    const val MAX_AUTO_STEPS = 9

    private val bindings = mutableMapOf<String, MidiCcBinding>()
    private val ccToTargetKey = mutableMapOf<Int, String>()

    fun load(context: Context): Map<String, MidiCcBinding> {
        bindings.clear()
        ccToTargetKey.clear()
        val saved = TmTimbresLibraryStore.getSlotConfig(context, STORAGE_SLOT_KEY) ?: return emptyMap()
        if (saved.knobValuesJson.isBlank()) return emptyMap()
        runCatching {
            val root = JSONObject(saved.knobValuesJson)
            val mapObj = root.optJSONObject("bindings") ?: return@runCatching
            val keys = mapObj.keys()
            while (keys.hasNext()) {
                val targetKey = keys.next()
                val item = mapObj.optJSONObject(targetKey) ?: continue
                val cc = item.optInt("cc", -1)
                val ch = item.optInt("channel", 0).coerceIn(0, 15)
                if (cc in 0..127) {
                    val b = MidiCcBinding(targetKey = targetKey, ccNumber = cc, channel = ch)
                    bindings[targetKey] = b
                    ccToTargetKey[cc] = targetKey
                }
            }
        }
        return bindings.toMap()
    }

    fun save(context: Context) {
        val mapObj = JSONObject()
        bindings.forEach { (k, v) ->
            mapObj.put(
                k,
                JSONObject().apply {
                    put("cc", v.ccNumber)
                    put("channel", v.channel)
                }
            )
        }
        val payload = JSONObject().apply {
            put("bindings", mapObj)
        }.toString()

        val existing = TmTimbresLibraryStore.getSlotConfig(context, STORAGE_SLOT_KEY)
        TmTimbresLibraryStore.upsertSlotConfig(
            context,
            SavedSlotMedia(
                slotKey = STORAGE_SLOT_KEY,
                category = "knob_preset",
                displayName = "Mapeamento MIDI CC TM TIMBRES",
                localFilePath = existing?.localFilePath,
                volume = existing?.volume ?: 0.85f,
                pan = existing?.pan ?: 0.0f,
                octaveShift = existing?.octaveShift ?: 0,
                knobValuesJson = payload
            )
        )
    }

    /**
     * Aprende um CC inicial em `startTargetKey` e preenche automaticamente os proximos
     * alvos de `orderedTargetKeys` com `startCc + 1`, `startCc + 2`... ate `MAX_AUTO_STEPS`.
     */
    fun applySequentialLearn(
        context: Context,
        startTargetKey: String,
        startCc: Int,
        channel: Int,
        orderedTargetKeys: List<String>,
        autoIncrementCount: Int = MAX_AUTO_STEPS
    ): List<MidiCcBinding> {
        if (startCc !in 0..127) return emptyList()
        val ch = channel.coerceIn(0, 15)
        val startIdx = orderedTargetKeys.indexOf(startTargetKey).takeIf { it >= 0 } ?: 0
        val maxSteps = autoIncrementCount.coerceIn(0, MAX_AUTO_STEPS)
        val result = mutableListOf<MidiCcBinding>()

        for (offset in 0..maxSteps) {
            val targetIdx = startIdx + offset
            if (targetIdx >= orderedTargetKeys.size) break
            val ccVal = startCc + offset
            if (ccVal > 127) break

            val tKey = orderedTargetKeys[targetIdx]
            val prev = bindings[tKey]
            if (prev != null) {
                ccToTargetKey.remove(prev.ccNumber)
            }
            val prevForCc = ccToTargetKey[ccVal]
            if (prevForCc != null) {
                bindings.remove(prevForCc)
            }
            val binding = MidiCcBinding(targetKey = tKey, ccNumber = ccVal, channel = ch)
            bindings[tKey] = binding
            ccToTargetKey[ccVal] = tKey
            result += binding
        }
        save(context)
        return result
    }

    fun resolveTargetForCc(ccNumber: Int): MidiCcBinding? {
        val key = ccToTargetKey[ccNumber] ?: return null
        return bindings[key]
    }

    fun currentBindings(): Map<String, MidiCcBinding> = bindings.toMap()
private var armedTargetKey: String? = null
    private var armedOrderedKeys: List<String> = emptyList()
    private var armedAutoIncrementSteps: Int = MAX_AUTO_STEPS

    fun armLearn(
        targetKey: String,
        orderedTargetKeys: List<String>,
        autoIncrementSteps: Int = MAX_AUTO_STEPS
    ) {
        armedTargetKey = targetKey
        armedOrderedKeys = orderedTargetKeys
        armedAutoIncrementSteps = autoIncrementSteps.coerceIn(0, MAX_AUTO_STEPS)
    }

    fun disarmLearn() {
        armedTargetKey = null
        armedOrderedKeys = emptyList()
    }

    fun isLearning(): Boolean = armedTargetKey != null

    /**
     * Processa um Control Change recebido do teclado MIDI:
     * - Se estiver armado para Learn, aprende o CC inicial e auto-preenche os proximos (+1 ate +9).
     * - Caso contrario, retorna o alvo mapeado e o valor normalizado (0.0..1.0).
     */
    fun handleIncomingCc(
        context: Context,
        ccNumber: Int,
        channel: Int,
        rawValue: Int,
        onLearned: ((List<MidiCcBinding>) -> Unit)? = null
    ): Pair<MidiCcBinding, Float>? {
        val cc = ccNumber.coerceIn(0, 127)
        val valNorm = (rawValue.coerceIn(0, 127)) / 127f
        val startKey = armedTargetKey
        if (startKey != null) {
            val ordered = if (armedOrderedKeys.isNotEmpty()) armedOrderedKeys else listOf(startKey)
            val steps = armedAutoIncrementSteps
            disarmLearn()
            val learned = applySequentialLearn(
                context = context,
                startTargetKey = startKey,
                startCc = cc,
                channel = channel,
                orderedTargetKeys = ordered,
                autoIncrementCount = steps
            )
            onLearned?.invoke(learned)
        }
        val binding = resolveTargetForCc(cc) ?: return null
        return binding to valNorm
    }
}
