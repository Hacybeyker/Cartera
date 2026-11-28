package com.hacybeyker.cartera.core.data.startup

import com.hacybeyker.cartera.core.data.market.history.PriceHistoryDao
import com.hacybeyker.cartera.core.data.preferences.source.local.DisplayPreferencesLocalSource
import com.hacybeyker.cartera.core.domain.startup.LocalStorage
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class RoomAndDataStoreLocalStorage @Inject constructor(
    private val histories: PriceHistoryDao,
    private val preferences: DisplayPreferencesLocalSource
) : LocalStorage {

    // Room abre la base con su primera consulta y DataStore lee su archivo con la primera lectura: con una de cada
    // una quedan abiertos los dos.
    override fun open() {
        runBlocking {
            histories.count().first()
            preferences.balancesHidden.first()
        }
    }
}
