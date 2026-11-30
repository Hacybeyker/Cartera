package com.hacybeyker.cartera.core.data.market.history

import androidx.room3.ColumnTypeConverter
import kotlinx.serialization.json.Json

class PricePointsConverter {

    @ColumnTypeConverter
    fun toJson(points: List<StoredPricePoint>): String = Json.encodeToString(points)

    @ColumnTypeConverter
    fun toPoints(json: String): List<StoredPricePoint> = Json.decodeFromString(json)
}
