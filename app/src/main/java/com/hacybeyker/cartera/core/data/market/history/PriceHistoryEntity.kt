package com.hacybeyker.cartera.core.data.market.history

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import kotlinx.serialization.Serializable

/**
 * El historial de un rango de una acción, entero en una fila: se lee y se reemplaza completo y nunca se consulta por
 * punto, así que los puntos van juntos en [points]. Montos y fechas se guardan como texto, tal como llegan.
 */
@Entity(tableName = "price_history", primaryKeys = ["symbol", "range"])
data class PriceHistoryEntity(
    val symbol: String,
    val range: String,
    val currency: String,
    val points: List<StoredPricePoint>,
    @ColumnInfo(name = "saved_at", defaultValue = "0") val savedAt: Long
)

@Serializable
data class StoredPricePoint(val ts: String, val price: String)
