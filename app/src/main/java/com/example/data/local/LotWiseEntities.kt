package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fx_rates")
data class CachedFxRateEntity(
    @PrimaryKey val currencyCode: String,
    val rateFromUsd: Double,
    val updatedAtMillis: Long,
    val source: String,
)

@Entity(tableName = "bookmarked_signals")
data class BookmarkedSignalEntity(
    @PrimaryKey val signalId: String,
    val savedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "lot_calculations")
data class CalculationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pairSymbol: String,
    val direction: String,
    val accountBalance: Double,
    val accountCurrency: String,
    val riskPercent: Double,
    val stopLossPips: Double,
    val entryPrice: Double?,
    val stopLossPrice: Double?,
    val takeProfitPrice: Double?,
    val recommendedLots: Double,
    val riskAmount: Double,
    val riskRewardRatio: Double?,
    val createdAtMillis: Long = System.currentTimeMillis(),
)
