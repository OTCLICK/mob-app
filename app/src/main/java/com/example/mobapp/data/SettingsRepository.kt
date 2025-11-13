package com.example.mobapp.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val dataStore = context.dataStore

    val themeFlow = dataStore.data.map { preferences ->
        preferences[THEME_KEY] ?: "system"
    }

    val notificationsFlow = dataStore.data.map { preferences ->
        preferences[NOTIFICATIONS_KEY] ?: true
    }

    val backupFileNameFlow = dataStore.data.map { preferences ->
        preferences[BACKUP_FILENAME_KEY] ?: "backup_25.txt"
    }

    suspend fun setTheme(theme: String) {
        dataStore.edit { it[THEME_KEY] = theme }
    }

    suspend fun setNotifications(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_KEY] = enabled }
    }

    suspend fun setBackupFileName(name: String) {
        dataStore.edit { it[BACKUP_FILENAME_KEY] = name }
    }

    companion object {
        private val THEME_KEY = stringPreferencesKey("theme")
        private val NOTIFICATIONS_KEY = booleanPreferencesKey("notifications")
        private val BACKUP_FILENAME_KEY = stringPreferencesKey("backup_filename")
    }
}