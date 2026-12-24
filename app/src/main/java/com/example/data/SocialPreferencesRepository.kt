package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CompanionEntry
import com.example.model.MAX_SEEN_MESSAGE_IDS
import com.example.model.UserProfile
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.socialDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "calc_flotante_social_prefs"
)

data class PersistedSocialData(
    val profile: UserProfile? = null,
    val companions: List<CompanionEntry> = emptyList(),
    val lastCompanionCode: String? = null,
    val seenMessageIds: Set<String> = emptySet(),
    val vibrationEnabled: Boolean = true
)

class SocialPreferencesRepository(private val context: Context) {

    private object Keys {
        val MY_UID = stringPreferencesKey("social_my_uid_v1")
        val MY_NAME = stringPreferencesKey("social_my_name_v1")
        val MY_CODE = stringPreferencesKey("social_my_code_v1")
        val COMPANIONS_JSON = stringPreferencesKey("social_companions_json_v1")
        val LAST_COMPANION_CODE = stringPreferencesKey("social_last_companion_code_v1")
        val SEEN_MESSAGE_IDS_JSON = stringPreferencesKey("social_seen_msg_ids_v1")
        val VIBRATION_ENABLED = booleanPreferencesKey("social_vibration_enabled_v1")
    }

    suspend fun load(): PersistedSocialData {
        return try {
            val prefs = context.socialDataStore.data.first()
            val uid = prefs[Keys.MY_UID]?.takeIf { it.isNotBlank() }
            val nombre = prefs[Keys.MY_NAME]?.takeIf { it.isNotBlank() }
            val codigo = prefs[Keys.MY_CODE]?.takeIf { it.isNotBlank() }
            val profile = if (uid != null && nombre != null && codigo != null) {
                UserProfile(uid = uid, nombre = nombre, codigo = codigo)
            } else {
                null
            }

            val companions = parseCompanions(prefs[Keys.COMPANIONS_JSON])
            val lastCode = prefs[Keys.LAST_COMPANION_CODE]?.takeIf { it.isNotBlank() }
            val seenIds = parseSeenIds(prefs[Keys.SEEN_MESSAGE_IDS_JSON])
            val vibration = prefs[Keys.VIBRATION_ENABLED] ?: true

            PersistedSocialData(
                profile = profile,
                companions = companions,
                lastCompanionCode = lastCode,
                seenMessageIds = seenIds,
                vibrationEnabled = vibration
            )
        } catch (_: Exception) {
            PersistedSocialData()
        }
    }

    suspend fun saveProfile(profile: UserProfile) {
        runCatching {
            context.socialDataStore.edit { prefs ->
                prefs[Keys.MY_UID] = profile.uid
                prefs[Keys.MY_NAME] = profile.nombre
                prefs[Keys.MY_CODE] = profile.codigo
            }
        }
    }

    suspend fun saveCompanions(companions: List<CompanionEntry>) {
        runCatching {
            val array = JSONArray()
            companions.forEach { entry ->
                array.put(
                    JSONObject().apply {
                        put("codigo", entry.codigo)
                        put("nombre", entry.nombre)
                        put("uid", entry.uid)
                    }
                )
            }
            context.socialDataStore.edit { prefs ->
                prefs[Keys.COMPANIONS_JSON] = array.toString()
            }
        }
    }

    suspend fun saveLastCompanionCode(code: String?) {
        runCatching {
            context.socialDataStore.edit { prefs ->
                if (code.isNullOrBlank()) {
                    prefs.remove(Keys.LAST_COMPANION_CODE)
                } else {
                    prefs[Keys.LAST_COMPANION_CODE] = code
                }
            }
        }
    }

    suspend fun saveSeenMessageIds(ids: List<String>) {
        runCatching {
            val trimmed = ids.takeLast(MAX_SEEN_MESSAGE_IDS)
            val array = JSONArray()
            trimmed.forEach { array.put(it) }
            context.socialDataStore.edit { prefs ->
                prefs[Keys.SEEN_MESSAGE_IDS_JSON] = array.toString()
            }
        }
    }

    suspend fun saveVibrationEnabled(enabled: Boolean) {
        runCatching {
            context.socialDataStore.edit { prefs ->
                prefs[Keys.VIBRATION_ENABLED] = enabled
            }
        }
    }

    private fun parseCompanions(raw: String?): List<CompanionEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val codigo = obj.optString("codigo").trim()
                    val nombre = obj.optString("nombre").trim()
                    val uid = obj.optString("uid").trim()
                    if (codigo.isNotEmpty() && nombre.isNotEmpty() && uid.isNotEmpty()) {
                        add(CompanionEntry(codigo = codigo, nombre = nombre, uid = uid))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseSeenIds(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val array = JSONArray(raw)
            buildSet {
                for (i in 0 until array.length()) {
                    val id = array.optString(i).trim()
                    if (id.isNotEmpty()) add(id)
                }
            }
        }.getOrDefault(emptySet())
    }
}
