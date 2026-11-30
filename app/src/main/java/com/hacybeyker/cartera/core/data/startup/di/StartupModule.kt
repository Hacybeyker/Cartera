package com.hacybeyker.cartera.core.data.startup.di

import com.hacybeyker.cartera.core.data.startup.RoomAndDataStoreLocalStorage
import com.hacybeyker.cartera.core.domain.startup.LocalStorage
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class StartupModule {

    @Binds
    abstract fun bindLocalStorage(storage: RoomAndDataStoreLocalStorage): LocalStorage
}
