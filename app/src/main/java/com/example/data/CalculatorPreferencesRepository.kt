package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CalculationEntry
import com.example.model.CalculatorInputs
import com.example.model.DEFAULT_OPACITY
import com.example.model.MAX_HISTORY_SIZE
import com.example.model.MAX_WINDOW_SCALE
import com.example.model.MIN_OPACITY
import com.example.model.MIN_WINDOW_SCALE
import com.example.model.OverlayPosition
import com.example.model.PersistedOverlayState
import com.example.model.SCALE_MEDIUM
import com.example.model.UnitKey
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.calcDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "calc_flotante_prefs"
)

class CalculatorPreferencesRepository(private val context: Context) {

    private object Keys {
        val HISTORY_JSON = stringPreferencesKey("history_json_v1")
        val OPACITY = floatPreferencesKey("overlay_opacity_v1")
        val BUBBLE_X = floatPreferencesKey("bubble_x_v1")
        val BUBBLE_Y = floatPreferencesKey("bubble_y_v1")
        val WINDOW_X = floatPreferencesKey("window_x_v1")
        val WINDOW_Y = floatPreferencesKey("window_y_v1")
        val WINDOW_SCALE = floatPreferencesKey("window_scale_v1")
    }

    suspend fun loadHistory(): List<CalculationEntry> {
        return try {
            val prefs = context.calcDataStore.data.first()
            val raw = prefs[Keys.HISTORY_JSON] ?: return emptyList()
            val array = JSONArray(raw)
            buildList {
                val limit = minOf(array.length(), MAX_HISTORY_SIZE)
                for (i in 0 until limit) {
                    val obj = array.optJSONObject(i) ?: continue
                    val inputsObj = obj.optJSONObject("inputs") ?: continue
                    add(
                        CalculationEntry(
                            id = obj.optString("id"),
                            tropasDisplay = obj.optString("tropasDisplay"),
                            delantero = obj.optString("delantero"),
                            defensa = obj.optString("defensa"),
                            extraDisplay = obj.optString("extraDisplay"),
                            resultText = obj.optString("resultText"),
                            inputs = CalculatorInputs(
                                tropas = inputsObj.optString("tropas"),
                                tropasUnit = UnitKey.fromCode(inputsObj.optString("tropasUnit")),
                                delantero = inputsObj.optString("delantero"),
                                defensa = inputsObj.optString("defensa"),
                                extra = inputsObj.optString("extra"),
                                extraUnit = UnitKey.fromCode(inputsObj.optString("extraUnit"))
                            ),
                            createdAt = obj.optLong("createdAt")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveHistory(entries: List<CalculationEntry>) {
        try {
            val array = JSONArray()
            entries.take(MAX_HISTORY_SIZE).forEach { entry ->
                val inputsObj = JSONObject().apply {
                    put("tropas", entry.inputs.tropas)
                    put("tropasUnit", entry.inputs.tropasUnit.code)
                    put("delantero", entry.inputs.delantero)
                    put("defensa", entry.inputs.defensa)
                    put("extra", entry.inputs.extra)
                    put("extraUnit", entry.inputs.extraUnit.code)
                }
                val obj = JSONObject().apply {
                    put("id", entry.id)
                    put("tropasDisplay", entry.tropasDisplay)
                    put("delantero", entry.delantero)
                    put("defensa", entry.defensa)
                    put("extraDisplay", entry.extraDisplay)
                    put("resultText", entry.resultText)
                    put("inputs", inputsObj)
                    put("createdAt", entry.createdAt)
                }
                array.put(obj)
            }
            context.calcDataStore.edit { prefs ->
                prefs[Keys.HISTORY_JSON] = array.toString()
            }
        } catch (_: Exception) {
            // Ignore persistence failures gracefully
        }
    }

    suspend fun loadOverlayState(): PersistedOverlayState {
        return try {
            val prefs = context.calcDataStore.data.first()
            val opacity = prefs[Keys.OPACITY]?.takeIf { it in 0.6f..1f } ?: DEFAULT_OPACITY
            val bubblePos = if (prefs[Keys.BUBBLE_X] != null && prefs[Keys.BUBBLE_Y] != null) {
                OverlayPosition(prefs[Keys.BUBBLE_X]!!, prefs[Keys.BUBBLE_Y]!!)
            } else {
                null
            }
            val windowPos = if (prefs[Keys.WINDOW_X] != null && prefs[Keys.WINDOW_Y] != null) {
                OverlayPosition(prefs[Keys.WINDOW_X]!!, prefs[Keys.WINDOW_Y]!!)
            } else {
                null
            }
            val windowScale = prefs[Keys.WINDOW_SCALE]
                ?.coerceIn(MIN_WINDOW_SCALE, MAX_WINDOW_SCALE)
                ?: SCALE_MEDIUM
            PersistedOverlayState(
                bubblePos = bubblePos,
                windowPos = windowPos,
                opacity = opacity.coerceIn(MIN_OPACITY, 1f),
                windowScale = windowScale
            )
        } catch (_: Exception) {
            PersistedOverlayState()
        }
    }

    suspend fun saveOverlayState(state: PersistedOverlayState) {
        try {
            context.calcDataStore.edit { prefs ->
                prefs[Keys.OPACITY] = state.opacity.coerceIn(MIN_OPACITY, 1f)
                prefs[Keys.WINDOW_SCALE] = state.windowScale.coerceIn(MIN_WINDOW_SCALE, MAX_WINDOW_SCALE)
                state.bubblePos?.let {
                    prefs[Keys.BUBBLE_X] = it.x
                    prefs[Keys.BUBBLE_Y] = it.y
                }
                state.windowPos?.let {
                    prefs[Keys.WINDOW_X] = it.x
                    prefs[Keys.WINDOW_Y] = it.y
                }
            }
        } catch (_: Exception) {
            // Ignore persistence failures gracefully
        }
    }
}
