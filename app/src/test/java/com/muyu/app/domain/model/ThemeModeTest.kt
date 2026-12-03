package com.muyu.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {

    @Test
    fun `fromStorageKey resolves known keys and falls back to SYSTEM`() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageKey("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageKey("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageKey("system"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageKey("unknown"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageKey(null))
    }
}
