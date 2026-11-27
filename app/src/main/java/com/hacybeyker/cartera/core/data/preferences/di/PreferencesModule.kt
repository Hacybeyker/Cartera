package com.hacybeyker.cartera.core.data.preferences.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.hacybeyker.cartera.core.common.IoDispatcher
import com.hacybeyker.cartera.core.data.preferences.DataStoreDisplayPreferencesRepository
import com.hacybeyker.cartera.core.data.preferences.source.local.DisplayPreferencesLocalSource
import com.hacybeyker.cartera.core.domain.preferences.DisplayPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesModule {

    @Binds
    abstract fun bindDisplayPreferencesRepository(
        repository: DataStoreDisplayPreferencesRepository
    ): DisplayPreferencesRepository

    companion object {
        // Singleton: DataStore no admite dos instancias sobre el mismo archivo. Un archivo corrupto se reemplaza por
        // uno vacío, que equivale a los valores por defecto.
        @Provides
        @Singleton
        fun provideDisplayPreferencesStore(
            @ApplicationContext context: Context,
            @IoDispatcher io: CoroutineDispatcher
        ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            scope = CoroutineScope(io + SupervisorJob()),
            produceFile = { context.preferencesDataStoreFile(DisplayPreferencesLocalSource.FILE_NAME) }
        )
    }
}
