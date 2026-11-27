package com.hacybeyker.cartera.core.testing

import android.content.Context
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import com.hacybeyker.cartera.core.database.CarteraDatabase
import kotlinx.coroutines.test.TestDispatcher

/**
 * La base real en memoria, con sus consultas en [dispatcher]: lecturas y escrituras corren en el tiempo virtual del
 * test. Quien la abre la cierra.
 */
fun inMemoryDatabase(dispatcher: TestDispatcher): CarteraDatabase =
    Room.inMemoryDatabaseBuilder<CarteraDatabase>(ApplicationProvider.getApplicationContext<Context>())
        .setQueryCoroutineContext(dispatcher)
        .build()
