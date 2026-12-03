package com.muyu.app.domain.model

/**
 * Supported application appearance modes.
 */
enum class ThemeMode(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        /** Resolves a persisted key into [ThemeMode], defaulting to [SYSTEM]. */
        fun fromStorageKey(rawKey: String?): ThemeMode {
            return entries.firstOrNull { mode -> mode.storageKey == rawKey } ?: SYSTEM
        }
    }
}
