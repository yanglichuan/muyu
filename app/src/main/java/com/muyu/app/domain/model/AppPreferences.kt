package com.muyu.app.domain.model

/**
 * Immutable user preferences controlling appearance and interaction feedback.
 */
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isHapticsEnabled: Boolean = true
)
