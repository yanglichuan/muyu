package com.muyu.app.core.di

import android.content.Context
import com.muyu.app.audio.KnockPlayer
import com.muyu.app.core.common.DefaultDispatcherProvider
import com.muyu.app.core.common.DispatcherProvider
import com.muyu.app.data.MuyuRepository
import com.muyu.app.data.preferences.DataStorePreferencesRepository
import com.muyu.app.domain.repository.PreferencesRepository

/**
 * Application-scoped dependency graph contract for manual dependency injection.
 */
interface AppContainer {
    val dispatchers: DispatcherProvider
    val preferencesRepository: PreferencesRepository
    val muyuRepository: MuyuRepository
    val knockPlayer: KnockPlayer
}

/**
 * Default production [AppContainer] instantiating application-scoped singletons lazily.
 */
class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext: Context = context.applicationContext

    override val dispatchers: DispatcherProvider by lazy {
        DefaultDispatcherProvider()
    }

    override val preferencesRepository: PreferencesRepository by lazy {
        DataStorePreferencesRepository(appContext)
    }

    override val muyuRepository: MuyuRepository by lazy {
        MuyuRepository(appContext)
    }

    override val knockPlayer: KnockPlayer by lazy {
        KnockPlayer()
    }
}
