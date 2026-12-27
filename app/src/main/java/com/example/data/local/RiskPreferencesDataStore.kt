package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccountCurrency
import com.example.model.RiskProfile
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.riskDataStore: DataStore<Preferences> by preferencesDataStore(name = "lotwise_risk_prefs")

class RiskPreferencesDataStore(private val context: Context) {

    private object Keys {
        val ACCOUNT_BALANCE = doublePreferencesKey("account_balance")
        val ACCOUNT_CURRENCY = stringPreferencesKey("account_currency")
        val RISK_PERCENT = doublePreferencesKey("risk_percent")
        val LEVERAGE = intPreferencesKey("leverage")
        val MAX_DAILY_DRAWDOWN = doublePreferencesKey("max_daily_drawdown")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DISCLAIMER_ACCEPTED = androidx.datastore.preferences.core.booleanPreferencesKey("disclaimer_accepted")
        val UNLOCKED_SIGNALS = stringPreferencesKey("unlocked_signals_map")
    }

    val riskProfileFlow: Flow<RiskProfile> = context.riskDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val currencyCode = prefs[Keys.ACCOUNT_CURRENCY] ?: AccountCurrency.USD.code
            val currency = AccountCurrency.entries.firstOrNull { it.code == currencyCode } ?: AccountCurrency.USD
            val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
            val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK
            RiskProfile(
                accountBalance = (prefs[Keys.ACCOUNT_BALANCE] ?: 10_000.0).coerceIn(50.0, 10_000_000.0),
                accountCurrency = currency,
                riskPercent = (prefs[Keys.RISK_PERCENT] ?: 1.0).coerceIn(0.1, 10.0),
                leverage = (prefs[Keys.LEVERAGE] ?: 100).coerceIn(1, 2000),
                maxDailyDrawdownPercent = (prefs[Keys.MAX_DAILY_DRAWDOWN] ?: 3.0).coerceIn(0.5, 20.0),
                themeMode = themeMode,
            )
        }

    val disclaimerAcceptedFlow: Flow<Boolean?> = context.riskDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            prefs[Keys.DISCLAIMER_ACCEPTED] ?: false
        }

    val unlockedSignalsFlow: Flow<Map<String, Long>> = context.riskDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val raw = prefs[Keys.UNLOCKED_SIGNALS].orEmpty()
            decodeUnlockMap(raw)
        }

    suspend fun acceptDisclaimer() {
        context.riskDataStore.edit { prefs ->
            prefs[Keys.DISCLAIMER_ACCEPTED] = true
        }
    }

    suspend fun unlockSignalFor24Hours(signalId: String, nowMillis: Long, durationMillis: Long) {
        val expiry = nowMillis + durationMillis
        context.riskDataStore.edit { prefs ->
            val existing = decodeUnlockMap(prefs[Keys.UNLOCKED_SIGNALS].orEmpty())
                .filterValues { it > nowMillis }
                .toMutableMap()
            existing[signalId] = expiry
            prefs[Keys.UNLOCKED_SIGNALS] = encodeUnlockMap(existing)
        }
    }

    suspend fun updateRiskProfile(profile: RiskProfile) {
        context.riskDataStore.edit { prefs ->
            prefs[Keys.ACCOUNT_BALANCE] = profile.accountBalance.coerceIn(50.0, 10_000_000.0)
            prefs[Keys.ACCOUNT_CURRENCY] = profile.accountCurrency.code
            prefs[Keys.RISK_PERCENT] = profile.riskPercent.coerceIn(0.1, 10.0)
            prefs[Keys.LEVERAGE] = profile.leverage.coerceIn(1, 2000)
            prefs[Keys.MAX_DAILY_DRAWDOWN] = profile.maxDailyDrawdownPercent.coerceIn(0.5, 20.0)
            prefs[Keys.THEME_MODE] = profile.themeMode.name
        }
    }

    suspend fun updateBalanceAndRisk(balance: Double, riskPercent: Double) {
        context.riskDataStore.edit { prefs ->
            prefs[Keys.ACCOUNT_BALANCE] = balance.coerceIn(50.0, 10_000_000.0)
            prefs[Keys.RISK_PERCENT] = riskPercent.coerceIn(0.1, 10.0)
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.riskDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    private fun decodeUnlockMap(raw: String): Map<String, Long> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(";")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val id = parts[0].trim()
                    val ts = parts[1].trim().toLongOrNull()
                    if (id.isNotEmpty() && ts != null) id to ts else null
                } else {
                    null
                }
            }
            .toMap()
    }

    private fun encodeUnlockMap(map: Map<String, Long>): String {
        return map.entries.joinToString(";") { "${it.key}:${it.value}" }
    }
}
