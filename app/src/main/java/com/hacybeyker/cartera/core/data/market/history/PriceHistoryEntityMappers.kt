package com.hacybeyker.cartera.core.data.market.history

import com.hacybeyker.cartera.core.domain.market.HistoryRange
import com.hacybeyker.cartera.core.domain.market.PriceHistory
import com.hacybeyker.cartera.core.domain.market.PricePoint
import java.time.Instant
import java.time.OffsetDateTime

fun PriceHistoryEntity.toPriceHistory(): PriceHistory = PriceHistory(
    symbol = symbol,
    range = HistoryRange.entries.first { it.wireName == range },
    currency = currency,
    points = points.map { PricePoint(ts = OffsetDateTime.parse(it.ts), price = it.price.toBigDecimal()) }
)

fun PriceHistory.toEntity(savedAt: Instant): PriceHistoryEntity = PriceHistoryEntity(
    symbol = symbol,
    range = range.wireName,
    currency = currency,
    points = points.map { StoredPricePoint(ts = it.ts.toString(), price = it.price.toPlainString()) },
    savedAt = savedAt.toEpochMilli()
)
