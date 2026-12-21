package com.example.lara.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.laraSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lara_settings",
)

class LaraSettingsStore(private val context: Context) {
    private object Keys {
        val PREFERRED_VOICE = stringPreferencesKey("preferred_voice_name")
        val SPEECH_LANGUAGE = stringPreferencesKey("speech_language")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val CONFIRM_MODE = booleanPreferencesKey("confirm_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
    }

    val settings: Flow<LaraSettings> = context.laraSettingsDataStore.data.map { prefs ->
        LaraSettings(
            preferredVoiceName = prefs[Keys.PREFERRED_VOICE].orEmpty(),
            speechLanguage = prefs[Keys.SPEECH_LANGUAGE] ?: "auto",
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            confirmMode = prefs[Keys.CONFIRM_MODE] ?: false,
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
        )
    }

    suspend fun setPreferredVoice(name: String) {
        context.laraSettingsDataStore.edit { it[Keys.PREFERRED_VOICE] = name }
    }

    suspend fun setSpeechLanguage(langTag: String) {
        context.laraSettingsDataStore.edit { it[Keys.SPEECH_LANGUAGE] = langTag }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.laraSettingsDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setConfirmMode(enabled: Boolean) {
        context.laraSettingsDataStore.edit { it[Keys.CONFIRM_MODE] = enabled }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.laraSettingsDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }
}
