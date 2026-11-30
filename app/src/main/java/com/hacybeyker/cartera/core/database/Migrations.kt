package com.hacybeyker.cartera.core.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * La versión 2 suma cuándo se guardó cada historial. Lo que venía de la 1 queda con 0, es decir vencido: se sigue
 * mostrando y se vuelve a pedir la primera vez que se abre.
 */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE price_history ADD COLUMN saved_at INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
