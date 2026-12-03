package com.muyu.app.data.preferences

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.muyu.app.domain.model.AppPreferences
import com.muyu.app.domain.model.ThemeMode
import com.muyu.app.domain.repository.PreferencesRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val PREFERENCES_STORE_NAME = "app_preferences"
private const val LOG_TAG = "PreferencesRepo"

private val Context.appPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_STORE_NAME
)

/**
 * Jetpack DataStore implementation of [PreferencesRepository].
 */
class DataStorePreferencesRepository(
    private val context: Context
) : PreferencesRepository {

    override val preferencesFlow: Flow<AppPreferences> = context.appPreferencesStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.w(LOG_TAG, "Failed reading preferences; falling back to defaults.", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { storedPreferences ->
            AppPreferences(
                themeMode = ThemeMode.fromStorageKey(storedPreferences[KEY_THEME_MODE]),
                isHapticsEnabled = storedPreferences[KEY_IS_HAPTICS_ENABLED] ?: true
            )
        }

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        try {
            context.appPreferencesStore.edit { mutablePreferences ->
                mutablePreferences[KEY_THEME_MODE] = themeMode.storageKey
            }
        } catch (exception: IOException) {
            Log.e(LOG_TAG, "Failed persisting theme mode: ${themeMode.storageKey}", exception)
            throw exception
        }
    }

    override suspend fun updateHapticsEnabled(isEnabled: Boolean) {
        try {
            context.appPreferencesStore.edit { mutablePreferences ->
                mutablePreferences[KEY_IS_HAPTICS_ENABLED] = isEnabled
            }
        } catch (exception: IOException) {
            Log.e(LOG_TAG, "Failed persisting haptics enabled flag: $isEnabled", exception)
            throw exception
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_IS_HAPTICS_ENABLED = booleanPreferencesKey("is_haptics_enabled")
    }
}
