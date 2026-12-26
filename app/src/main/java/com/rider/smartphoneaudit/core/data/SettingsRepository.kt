package com.rider.smartphoneaudit.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.auditSettings by preferencesDataStore(
    name = "rider_smartphone_audit_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

data class AppSettings(
    val language: String = "SYSTEM",
    val theme: String = "DARK",
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val offlineMode: Boolean = true
)

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.auditSettings.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { p ->
            AppSettings(
                language = p[stringPreferencesKey("language")]
                    ?.takeIf { it in setOf("SYSTEM", "ENGLISH", "HINDI") } ?: "SYSTEM",
                theme = p[stringPreferencesKey("theme")]
                    ?.takeIf { it in setOf("SYSTEM", "LIGHT", "DARK") } ?: "DARK",
                soundEnabled = p[booleanPreferencesKey("sound")] ?: true,
                hapticsEnabled = p[booleanPreferencesKey("haptics")] ?: true,
                offlineMode = p[booleanPreferencesKey("offline")] ?: true
            )
        }

    suspend fun setLanguage(value: String) { context.auditSettings.edit { it[stringPreferencesKey("language")] = value } }
    suspend fun setTheme(value: String) { context.auditSettings.edit { it[stringPreferencesKey("theme")] = value } }
    suspend fun setSound(value: Boolean) { context.auditSettings.edit { it[booleanPreferencesKey("sound")] = value } }
    suspend fun setHaptics(value: Boolean) { context.auditSettings.edit { it[booleanPreferencesKey("haptics")] = value } }
    suspend fun setOffline(value: Boolean) { context.auditSettings.edit { it[booleanPreferencesKey("offline")] = value } }
}
