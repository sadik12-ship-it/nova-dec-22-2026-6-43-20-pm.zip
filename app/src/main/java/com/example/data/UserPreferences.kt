package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.novaDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_prefs")

data class NovaSettings(
    val language: String = "auto", // "auto" | "bn" | "en"
    val memoryEnabled: Boolean = true,
    val autoSpeakReplies: Boolean = false,
    val defaultWebSearch: Boolean = false,
    val speechRate: Float = 1.0f,
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val DEFAULT_WEB_SEARCH = booleanPreferencesKey("default_web_search")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
    }

    val settings: Flow<NovaSettings> = context.novaDataStore.data.map { prefs ->
        NovaSettings(
            language = prefs[Keys.LANGUAGE] ?: "auto",
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: false,
            defaultWebSearch = prefs[Keys.DEFAULT_WEB_SEARCH] ?: false,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
        )
    }

    suspend fun setLanguage(language: String) {
        context.novaDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setDefaultWebSearch(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.DEFAULT_WEB_SEARCH] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.novaDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.8f) }
    }
}
