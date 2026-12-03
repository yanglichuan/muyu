package com.muyu.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.muyu.app.domain.model.MuyuLogic
import com.muyu.app.domain.model.MuyuState
import kotlinx.coroutines.flow.first

private val Context.muyuStore by preferencesDataStore(name = "muyu")

/**
 * Persists one ledger blob. Combo is cleared by [MuyuLogic.load] on the next cold start.
 */
class MuyuRepository(context: Context) {
    private val appContext = context.applicationContext

    suspend fun load(now: Long = System.currentTimeMillis()): MuyuState {
        val raw = appContext.muyuStore.data.first()[KEY]
        return MuyuLogic.load(raw, now)
    }

    suspend fun save(state: MuyuState) {
        val encoded = MuyuLogic.save(state)
        appContext.muyuStore.edit { prefs -> prefs[KEY] = encoded }
    }

    private companion object {
        val KEY = stringPreferencesKey("muyu.save.v1")
    }
}
