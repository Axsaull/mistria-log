package com.mistrialog.fieldsofmistria.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mistrialog.fieldsofmistria.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mistriaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mistria_preferences"
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_SAVE_ID = longPreferencesKey("active_save_id")
    }

    val themeMode: Flow<ThemeMode> = context.mistriaDataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val activeSaveId: Flow<Long?> = context.mistriaDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_SAVE_ID]
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.mistriaDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setActiveSaveId(saveId: Long) {
        context.mistriaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SAVE_ID] = saveId
        }
    }
}
