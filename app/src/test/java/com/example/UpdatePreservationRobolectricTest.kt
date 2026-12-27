package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BookmarkedSignalEntity
import com.example.data.local.CachedFxRateEntity
import com.example.data.local.CalculationRecordEntity
import com.example.data.local.LotWiseDatabase
import com.example.data.local.RiskPreferencesDataStore
import com.example.model.AccountCurrency
import com.example.model.RiskProfile
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdatePreservationRobolectricTest {

    @Test
    fun updateVersionMetadataPreservesPackageNameAndIncrementsVersion() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("com.aistudio.lotwise.fqvkmr", context.packageName)
        assertEquals("com.aistudio.lotwise.fqvkmr", BuildConfig.APPLICATION_ID)
        assertEquals(2, BuildConfig.VERSION_CODE)
        assertEquals("1.0.1", BuildConfig.VERSION_NAME)
    }

    @Test
    fun roomDatabasePreservesBookmarksLogsAndRatesAcrossReopen(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "lotwise_upgrade_verify.db"
        context.deleteDatabase(dbName)

        // Simulate existing v1.0 database populated by user
        val oldDb = Room.databaseBuilder(context, LotWiseDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(*LotWiseDatabase.MIGRATIONS)
            .build()
        val oldDao = oldDb.lotWiseDao()
        oldDao.insertBookmark(BookmarkedSignalEntity(signalId = "sig_eurusd_01", savedAtMillis = 1_700_000_000_000L))
        oldDao.insertCalculation(
            CalculationRecordEntity(
                pairSymbol = "EUR/USD",
                direction = "BUY",
                accountBalance = 1_000.0,
                accountCurrency = "USD",
                riskPercent = 1.0,
                stopLossPips = 24.0,
                entryPrice = 1.08350,
                stopLossPrice = 1.08110,
                takeProfitPrice = 1.08940,
                recommendedLots = 0.04,
                riskAmount = 9.60,
                riskRewardRatio = 2.46,
                createdAtMillis = 1_700_000_001_000L,
            ),
        )
        oldDao.upsertFxRates(
            listOf(CachedFxRateEntity("EUR", 0.9223, 1_700_000_002_000L, "Frankfurter Live")),
        )
        oldDb.close()

        // Reopen without uninstall/delete — simulates app update over existing install
        val updatedDb = Room.databaseBuilder(context, LotWiseDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(*LotWiseDatabase.MIGRATIONS)
            .build()
        val newDao = updatedDb.lotWiseDao()
        assertEquals(listOf("sig_eurusd_01"), newDao.observeBookmarkedIds().first())

        val savedLogs = newDao.observeCalculations().first()
        assertEquals(1, savedLogs.size)
        assertEquals("EUR/USD", savedLogs.first().pairSymbol)
        assertEquals(0.04, savedLogs.first().recommendedLots, 0.0001)
        assertEquals(9.60, savedLogs.first().riskAmount, 0.001)

        val rates = newDao.observeFxRates().first()
        assertEquals(1, rates.size)
        assertEquals("EUR", rates.first().currencyCode)
        updatedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun dataStorePreservesSettingsDisclaimerAndSignalUnlocks(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = RiskPreferencesDataStore(context)
        val expected = RiskProfile(
            accountBalance = 2_500.0,
            accountCurrency = AccountCurrency.EUR,
            riskPercent = 1.5,
            leverage = 200,
            maxDailyDrawdownPercent = 4.0,
            themeMode = ThemeMode.LIGHT,
        )
        store.updateRiskProfile(expected)
        store.acceptDisclaimer()
        val now = 1_700_000_000_000L
        val duration = 24L * 60L * 60L * 1000L
        store.unlockSignalFor24Hours("sig_xauusd_03", now, duration)

        val readProfile = store.riskProfileFlow.first()
        assertEquals(2_500.0, readProfile.accountBalance, 0.001)
        assertEquals(AccountCurrency.EUR, readProfile.accountCurrency)
        assertEquals(1.5, readProfile.riskPercent, 0.001)
        assertEquals(200, readProfile.leverage)
        assertEquals(4.0, readProfile.maxDailyDrawdownPercent, 0.001)
        assertEquals(ThemeMode.LIGHT, readProfile.themeMode)

        assertTrue(store.disclaimerAcceptedFlow.first() == true)
        assertEquals(now + duration, store.unlockedSignalsFlow.first()["sig_xauusd_03"])
    }
}
