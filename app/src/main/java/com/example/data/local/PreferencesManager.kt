package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "babyttc_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val DEVICE_UID = stringPreferencesKey("device_uid")
        val WALLET_CONNECTED = booleanPreferencesKey("wallet_connected")
        val WALLET_ADDRESS = stringPreferencesKey("wallet_address")
        val WALLET_CHAIN = stringPreferencesKey("wallet_chain")
        val CACHED_TON_BAL = doublePreferencesKey("cached_ton_bal")
        val CACHED_COINS_USD = doublePreferencesKey("cached_coins_usd")
        val CACHED_PROFIT_USD = doublePreferencesKey("cached_profit_usd")
        val SLIPPAGE_PCT = doublePreferencesKey("slippage_pct")
        val CHART_TYPE = stringPreferencesKey("chart_type")
        val CHART_THEME = stringPreferencesKey("chart_theme")
        val CHART_TARGET_PRICE = stringPreferencesKey("chart_target_price")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_HANDLE = stringPreferencesKey("user_handle")
        val REFERRED_BY = stringPreferencesKey("referred_by")
    }

    val slippageFlow: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.SLIPPAGE_PCT] ?: 1.0
    }

    val preferencesFlow: Flow<Preferences> = context.dataStore.data

    suspend fun getOrCreateDeviceUid(): String {
        val current = context.dataStore.data.first()[Keys.DEVICE_UID]
        if (!current.isNullOrBlank()) return current
        val created = "dev_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        context.dataStore.edit { it[Keys.DEVICE_UID] = created }
        return created
    }

    suspend fun saveWalletConnection(
        connected: Boolean,
        address: String?,
        chain: String,
        tonBalance: Double,
        coinsTotalUsd: Double,
        coinsProfitUsd: Double
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WALLET_CONNECTED] = connected
            if (address != null) prefs[Keys.WALLET_ADDRESS] = address else prefs.remove(Keys.WALLET_ADDRESS)
            prefs[Keys.WALLET_CHAIN] = chain
            prefs[Keys.CACHED_TON_BAL] = tonBalance
            prefs[Keys.CACHED_COINS_USD] = coinsTotalUsd
            prefs[Keys.CACHED_PROFIT_USD] = coinsProfitUsd
        }
    }

    suspend fun setSlippage(pct: Double) {
        context.dataStore.edit { it[Keys.SLIPPAGE_PCT] = pct }
    }

    suspend fun saveChartConfig(type: String, theme: String, targetPrice: Double?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CHART_TYPE] = type
            prefs[Keys.CHART_THEME] = theme
            if (targetPrice != null && targetPrice > 0.0) {
                prefs[Keys.CHART_TARGET_PRICE] = targetPrice.toString()
            } else {
                prefs.remove(Keys.CHART_TARGET_PRICE)
            }
        }
    }

    suspend fun saveUserProfile(displayName: String, username: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = displayName
            prefs[Keys.USER_HANDLE] = username
        }
    }

    suspend fun setReferredBy(code: String) {
        context.dataStore.edit { it[Keys.REFERRED_BY] = code }
    }

    suspend fun getSnapshot(): PrefsSnapshot {
        val prefs = context.dataStore.data.first()
        return PrefsSnapshot(
            deviceUid = prefs[Keys.DEVICE_UID].orEmpty(),
            walletConnected = prefs[Keys.WALLET_CONNECTED] ?: false,
            walletAddress = prefs[Keys.WALLET_ADDRESS],
            walletChain = prefs[Keys.WALLET_CHAIN] ?: "-239",
            cachedTonBalance = prefs[Keys.CACHED_TON_BAL] ?: 0.0,
            cachedCoinsUsd = prefs[Keys.CACHED_COINS_USD] ?: 0.0,
            cachedProfitUsd = prefs[Keys.CACHED_PROFIT_USD] ?: 0.0,
            slippagePct = prefs[Keys.SLIPPAGE_PCT] ?: 1.0,
            chartType = prefs[Keys.CHART_TYPE] ?: "CANDLES",
            chartTheme = prefs[Keys.CHART_THEME] ?: "GREEN_RED",
            chartTargetPrice = prefs[Keys.CHART_TARGET_PRICE]?.toDoubleOrNull(),
            displayName = prefs[Keys.USER_NAME] ?: "Trader",
            username = prefs[Keys.USER_HANDLE] ?: "trader",
            referredBy = prefs[Keys.REFERRED_BY].orEmpty()
        )
    }
}

data class PrefsSnapshot(
    val deviceUid: String,
    val walletConnected: Boolean,
    val walletAddress: String?,
    val walletChain: String,
    val cachedTonBalance: Double,
    val cachedCoinsUsd: Double,
    val cachedProfitUsd: Double,
    val slippagePct: Double,
    val chartType: String,
    val chartTheme: String,
    val chartTargetPrice: Double?,
    val displayName: String,
    val username: String,
    val referredBy: String
)
