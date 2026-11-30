package com.hacybeyker.cartera.core.database.di

import android.content.Context
import androidx.room3.Room
import com.hacybeyker.cartera.core.common.IoDispatcher
import com.hacybeyker.cartera.core.data.market.history.PriceHistoryDao
import com.hacybeyker.cartera.core.database.CarteraDatabase
import com.hacybeyker.cartera.core.database.MIGRATIONS
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // Sin fallbackToDestructiveMigration: un cambio de esquema sin su migración debe fallar, no borrar la base.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context, @IoDispatcher io: CoroutineDispatcher): CarteraDatabase =
        Room.databaseBuilder<CarteraDatabase>(context, CarteraDatabase.FILE_NAME)
            .addMigrations(*MIGRATIONS)
            .setQueryCoroutineContext(io)
            .build()

    @Provides
    fun providePriceHistoryDao(database: CarteraDatabase): PriceHistoryDao = database.priceHistoryDao()
}
