package com.somatrem.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.somatrem.app.data.model.AppLanguage
import com.somatrem.app.data.model.AppThemeMode
import com.somatrem.app.scanner.ScanEngineMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "somatrem_prefs")

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val languageKey = stringPreferencesKey("app_language")
    private val autoUpdateKey = booleanPreferencesKey("auto_update_enabled")
    private val scanModeKey = stringPreferencesKey("scan_engine_mode")
    private val geminiApiKeyPref = stringPreferencesKey("gemini_api_key")

    val themeMode: Flow<AppThemeMode> = context.settingsDataStore.data.map { prefs ->
        AppThemeMode.fromStorageKey(prefs[themeKey])
    }

    val language: Flow<AppLanguage> = context.settingsDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[languageKey])
    }

    val autoUpdateEnabled: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[autoUpdateKey] ?: true
    }

    val scanEngineMode: Flow<ScanEngineMode> = context.settingsDataStore.data.map { prefs ->
        ScanEngineMode.fromStorageKey(prefs[scanModeKey])
    }

    val geminiApiKey: Flow<String> = context.settingsDataStore.data.map { prefs ->
        prefs[geminiApiKeyPref].orEmpty()
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[themeKey] = mode.storageKey
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { prefs ->
            prefs[languageKey] = language.code
        }
    }

    suspend fun setAutoUpdateEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[autoUpdateKey] = enabled
        }
    }

    suspend fun setScanEngineMode(mode: ScanEngineMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[scanModeKey] = mode.storageKey
        }
    }

    suspend fun setGeminiApiKey(key: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[geminiApiKeyPref] = key.trim()
        }
    }
}
