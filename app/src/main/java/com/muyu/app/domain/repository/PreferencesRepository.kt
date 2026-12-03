package com.muyu.app.domain.repository

import com.muyu.app.domain.model.AppPreferences
import com.muyu.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Contract for observing and persisting user-level application preferences.
 */
interface PreferencesRepository {
    val preferencesFlow: Flow<AppPreferences>

    /** Persists the selected [themeMode]. */
    suspend fun updateThemeMode(themeMode: ThemeMode)

    /** Persists whether tactile haptic feedback is active. */
    suspend fun updateHapticsEnabled(isEnabled: Boolean)
}
