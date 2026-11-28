package com.hacybeyker.cartera.core.data.market.history

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceHistoryDao {

    @Query("SELECT * FROM price_history WHERE symbol = :symbol AND `range` = :range")
    fun observe(symbol: String, range: String): Flow<PriceHistoryEntity?>

    @Query("SELECT COUNT(*) FROM price_history")
    fun count(): Flow<Int>

    @Upsert
    suspend fun upsert(history: PriceHistoryEntity)
}
