package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_all_maker_prefs")

data class UserPrefs(
    val countryCode: String = "IN",
    val languageCode: String = "en",
    val autoSaveEnabled: Boolean = true,
    val activeAccountEmail: String = "guest@local.studio",
    val activeAccountName: String = "Creator Guest",
    val hasCompletedWelcome: Boolean = false,
    val darkTheme: Boolean = true
)

class UserPreferencesDataStore(private val context: Context) {
    private object Keys {
        val COUNTRY_CODE = stringPreferencesKey("country_code")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val ACCOUNT_EMAIL = stringPreferencesKey("account_email")
        val ACCOUNT_NAME = stringPreferencesKey("account_name")
        val WELCOME_DONE = booleanPreferencesKey("welcome_done")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            countryCode = prefs[Keys.COUNTRY_CODE] ?: "IN",
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            activeAccountEmail = prefs[Keys.ACCOUNT_EMAIL] ?: "guest@local.studio",
            activeAccountName = prefs[Keys.ACCOUNT_NAME] ?: "Creator Guest",
            hasCompletedWelcome = prefs[Keys.WELCOME_DONE] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true
        )
    }

    suspend fun setCountryAndLanguage(countryCode: String, languageCode: String, completedWelcome: Boolean = true) {
        context.dataStore.edit { prefs ->
            prefs[Keys.COUNTRY_CODE] = countryCode
            prefs[Keys.LANGUAGE_CODE] = languageCode
            prefs[Keys.WELCOME_DONE] = completedWelcome
        }
    }

    suspend fun setAutoSave(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_SAVE] = enabled
        }
    }

    suspend fun setActiveAccount(email: String, name: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCOUNT_EMAIL] = email
            prefs[Keys.ACCOUNT_NAME] = name
        }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = dark
        }
    }
}
