package com.hacybeyker.cartera.core.database

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.hacybeyker.cartera.core.data.market.history.PriceHistoryDao
import com.hacybeyker.cartera.core.data.market.history.PriceHistoryEntity
import com.hacybeyker.cartera.core.data.market.history.PricePointsConverter

/**
 * La base local de la app. Guarda solo datos públicos de mercado que se pueden volver a pedir; nada del usuario.
 * Cada cambio de esquema sube [VERSION], deja su JSON en `app/schemas/` y suma su migración a [MIGRATIONS].
 */
@Database(entities = [PriceHistoryEntity::class], version = CarteraDatabase.VERSION, exportSchema = true)
@ColumnTypeConverters(PricePointsConverter::class)
abstract class CarteraDatabase : RoomDatabase() {

    abstract fun priceHistoryDao(): PriceHistoryDao

    companion object {
        const val VERSION = 2
        const val FILE_NAME = "cartera.db"
    }
}
