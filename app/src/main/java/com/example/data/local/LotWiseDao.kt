package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LotWiseDao {

    @Query("SELECT * FROM fx_rates")
    fun observeFxRates(): Flow<List<CachedFxRateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFxRates(rates: List<CachedFxRateEntity>)

    @Query("SELECT signalId FROM bookmarked_signals ORDER BY savedAtMillis DESC")
    fun observeBookmarkedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(entity: BookmarkedSignalEntity)

    @Query("DELETE FROM bookmarked_signals WHERE signalId = :signalId")
    suspend fun deleteBookmark(signalId: String)

    @Query("SELECT * FROM lot_calculations ORDER BY createdAtMillis DESC")
    fun observeCalculations(): Flow<List<CalculationRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalculation(record: CalculationRecordEntity)

    @Query("DELETE FROM lot_calculations WHERE id = :id")
    suspend fun deleteCalculation(id: Long)

    @Query("DELETE FROM lot_calculations")
    suspend fun clearCalculations()
}
