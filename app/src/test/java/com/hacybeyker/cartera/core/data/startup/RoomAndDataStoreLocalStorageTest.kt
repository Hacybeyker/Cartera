package com.hacybeyker.cartera.core.data.startup

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hacybeyker.cartera.core.data.preferences.source.local.DisplayPreferencesLocalSource
import com.hacybeyker.cartera.core.database.CarteraDatabase
import com.hacybeyker.cartera.core.database.MIGRATIONS
import com.hacybeyker.cartera.core.testing.currentThreadName
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** La base y las preferencias reales, sobre archivos, con su trabajo en un hilo propio como en la app. */
@RunWith(AndroidJUnit4::class)
class RoomAndDataStoreLocalStorageTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val storageThread = Executors.newSingleThreadExecutor { Thread(it, STORAGE_THREAD) }
    private val storageDispatcher = storageThread.asCoroutineDispatcher()
    private val storageScope = CoroutineScope(storageDispatcher + SupervisorJob())

    private val databaseOpenings = CopyOnWriteArrayList<String>()
    private val preferenceFileOpenings = CopyOnWriteArrayList<String>()

    private val database: CarteraDatabase by lazy {
        Room.databaseBuilder<CarteraDatabase>(context, DATABASE)
            .addMigrations(*MIGRATIONS)
            .setQueryCoroutineContext(storageDispatcher)
            .addCallback(
                object : RoomDatabase.Callback() {
                    override suspend fun onOpen(connection: SQLiteConnection) {
                        databaseOpenings += currentThreadName()
                    }
                }
            )
            .build()
    }

    private val preferences: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(
            scope = storageScope,
            produceFile = {
                preferenceFileOpenings += currentThreadName()
                File(folder.root, "cartera_preferences.preferences_pb")
            }
        )
    }

    private val storage by lazy {
        RoomAndDataStoreLocalStorage(database.priceHistoryDao(), DisplayPreferencesLocalSource(preferences))
    }

    @After
    fun tearDown() {
        database.close()
        storageScope.cancel()
        storageThread.shutdownNow()
        context.deleteDatabase(DATABASE)
    }

    @Test
    fun `building the storage opens nothing`() {
        storage

        assertFalse(context.getDatabasePath(DATABASE).exists())
        assertEquals(emptyList<String>(), databaseOpenings)
        assertEquals(emptyList<String>(), preferenceFileOpenings)
    }

    @Test
    fun `opening leaves the database and the preferences open by the time it returns`() {
        storage.open()

        assertTrue(context.getDatabasePath(DATABASE).exists())
        assertEquals(1, databaseOpenings.size)
        assertEquals(1, preferenceFileOpenings.size)
    }

    @Test
    fun `both are opened on the storage thread while the caller waits for them`() {
        storage.open()

        assertEquals(listOf(STORAGE_THREAD), databaseOpenings)
        assertEquals(listOf(STORAGE_THREAD), preferenceFileOpenings)
        assertFalse(currentThreadName() == STORAGE_THREAD)
    }

    @Test
    fun `opening again finds both already open`() {
        storage.open()

        storage.open()

        assertEquals(1, databaseOpenings.size)
        assertEquals(1, preferenceFileOpenings.size)
    }

    private companion object {
        const val STORAGE_THREAD = "test-storage"
        const val DATABASE = "local-storage-test.db"
    }
}
