package com.murat.avito.data.repository

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(
    context: Context
) {
    private val dataStore = context.settingsDataStore

    val darkThemeEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_DARK_THEME] ?: false
    }

    val consumedTokens: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_CONSUMED_TOKENS] ?: 0
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_DARK_THEME] = enabled
        }
    }

    suspend fun addConsumedTokens(tokens: Int) {
        if (tokens <= 0) return
        dataStore.edit { prefs ->
            val current = prefs[KEY_CONSUMED_TOKENS] ?: 0
            prefs[KEY_CONSUMED_TOKENS] = current + tokens
        }
    }

    companion object {
        private val KEY_DARK_THEME: Preferences.Key<Boolean> = booleanPreferencesKey("dark_theme")
        private val KEY_CONSUMED_TOKENS: Preferences.Key<Int> = intPreferencesKey("consumed_tokens")
    }
}
