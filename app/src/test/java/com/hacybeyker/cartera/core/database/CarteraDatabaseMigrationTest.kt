package com.hacybeyker.cartera.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hacybeyker.cartera.core.data.market.history.PriceHistoryEntity
import com.hacybeyker.cartera.core.data.market.history.StoredPricePoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Cada versión del esquema (`app/schemas/`) llega a la actual con [MIGRATIONS] sin perder lo guardado. */
@RunWith(AndroidJUnit4::class)
class CarteraDatabaseMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = context.getDatabasePath("migration-test.db")

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = file,
        driver = AndroidSQLiteDriver(),
        databaseClass = CarteraDatabase::class
    )

    private suspend fun createVersion1WithOneHistory() {
        helper.createDatabase(1).use { connection ->
            connection.execSQL(
                "INSERT INTO price_history (symbol, `range`, currency, points) " +
                    "VALUES ('QORI', '1W', 'USD', '$POINTS')"
            )
        }
    }

    @Test
    fun `from 1 to 2 what was stored survives, with no saving time`() = runTest {
        createVersion1WithOneHistory()

        helper.runMigrationsAndValidate(2, listOf(MIGRATION_1_2)).use { connection ->
            connection.prepare("SELECT symbol, `range`, currency, points, saved_at FROM price_history").use { row ->
                assertTrue(row.step())
                assertEquals(listOf("QORI", "1W", "USD", POINTS), (0..3).map(row::getText))
                assertEquals(0L, row.getLong(4))
                assertFalse(row.step())
            }
        }
    }

    @Test
    fun `the app opens a version 1 database with its migrations and reads what it had`() = runTest {
        createVersion1WithOneHistory()

        val database = Room.databaseBuilder<CarteraDatabase>(context, file.path).addMigrations(*MIGRATIONS).build()
        helper.closeWhenFinished(database)

        assertEquals(
            PriceHistoryEntity(
                symbol = "QORI",
                range = "1W",
                currency = "USD",
                points = listOf(StoredPricePoint(ts = "2026-11-07T10:00-05:00", price = "115.20")),
                savedAt = 0
            ),
            database.priceHistoryDao().observe("QORI", "1W").first()
        )
    }

    private companion object {
        const val POINTS = """[{"ts":"2026-11-07T10:00-05:00","price":"115.20"}]"""
    }
}
