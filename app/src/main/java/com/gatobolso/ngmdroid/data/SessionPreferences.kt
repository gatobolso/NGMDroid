package com.gatobolso.ngmdroid.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gatobolso.ngmdroid.model.ServerProfile
import com.gatobolso.ngmdroid.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "ngm_prefs")

class SessionPreferences(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val KEY_PROFILES = stringPreferencesKey("server_profiles")
        private val KEY_ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_LOG_LINES = intPreferencesKey("log_lines")
    }

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[KEY_THEME_MODE]) {
            "LIGHT" -> ThemeMode.LIGHT
            "DARK" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val logLinesFlow: Flow<Int> = context.dataStore.data.map { it[KEY_LOG_LINES] ?: 200 }

    suspend fun getProfiles(): List<ServerProfile> {
        val raw = context.dataStore.data.first()[KEY_PROFILES] ?: return emptyList()
        return runCatching { json.decodeFromString<List<ServerProfile>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveProfiles(profiles: List<ServerProfile>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PROFILES] = json.encodeToString(profiles)
        }
    }

    suspend fun getActiveProfileId(): String? = context.dataStore.data.first()[KEY_ACTIVE_PROFILE_ID]

    suspend fun setActiveProfileId(id: String?) {
        context.dataStore.edit { prefs ->
            if (id == null) prefs.remove(KEY_ACTIVE_PROFILE_ID)
            else prefs[KEY_ACTIVE_PROFILE_ID] = id
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setLogLines(lines: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LOG_LINES] = lines
        }
    }
}
