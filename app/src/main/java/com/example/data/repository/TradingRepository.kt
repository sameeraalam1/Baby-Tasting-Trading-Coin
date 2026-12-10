package com.example.data.repository

import com.example.data.local.AppDao
import com.example.data.local.BoughtCoinEntity
import com.example.data.local.CostBasisEntity
import com.example.data.local.LaunchedCoinEntity
import com.example.data.local.LimitOrderEntity
import com.example.data.local.LocalTradeEntity
import com.example.data.local.PreferencesManager
import com.example.data.model.CoinPool
import com.example.data.model.JettonHolding
import com.example.data.model.JettonOnChainInfo
import com.example.data.model.LimitOrder
import com.example.data.model.LimitOrderStatus
import com.example.data.model.OhlcvCandle
import com.example.data.model.PoolTrade
import com.example.data.model.ReferralUser
import com.example.data.model.SwapQuote
import com.example.data.model.TradeMode
import com.example.data.model.WalletState
import com.example.data.remote.TonNetworkClient
import com.example.util.TonUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max

class TradingRepository(
    private val dao: AppDao,
    val prefs: PreferencesManager,
    val api: TonNetworkClient
) {

    fun observeLaunchedCoins(): Flow<List<CoinPool>> =
        dao.observeLaunchedCoins().map { list ->
            list.map { it.toCoinPool() }.sortedWith(
                compareByDescending<CoinPool> {
                    (if (it.hasLiquidityPool) 1e12 else 0.0) +
                        (it.vol24h * 1000.0) +
                        (it.tx24h * 100.0) +
                        (max(it.lastTradeAt, it.createdAt) / 1e6)
                }
            )
        }

    fun observeBoughtCoins(): Flow<List<CoinPool>> =
        dao.observeBoughtCoins().map { list -> list.map { it.toCoinPool() } }

    suspend fun syncLaunchedCoinsFromFirebase(): List<CoinPool> {
        val remote = api.fetchFirebaseLaunchedCoins()
        if (remote.isEmpty()) return dao.getAllLaunchedCoins().map { it.toCoinPool() }

        val localMap = dao.getAllLaunchedCoins().associateBy { it.tokenAddressKey }.toMutableMap()
        val mergedEntities = remote.map { remoteCoin ->
            val key = TonUtils.normalizeAddrKey(TonUtils.toBounceableEQ(remoteCoin.tokenAddress))
            val existing = localMap[key]?.toCoinPool()
            val merged = if (existing != null) mergeCoinDataSafe(existing, remoteCoin) else remoteCoin
            LaunchedCoinEntity.fromCoinPool(key, merged)
        }
        dao.upsertLaunchedCoins(mergedEntities)
        return dao.getAllLaunchedCoins().map { it.toCoinPool() }
    }

    suspend fun saveLaunchedCoin(coin: CoinPool) {
        val key = TonUtils.normalizeAddrKey(TonUtils.toBounceableEQ(coin.tokenAddress))
        dao.upsertLaunchedCoin(LaunchedCoinEntity.fromCoinPool(key, coin))
        api.saveFirebaseLaunchedCoin(coin)
    }

    suspend fun refreshLaunchedCoinPrices(): Boolean {
        val current = dao.getAllLaunchedCoins()
        if (current.isEmpty()) return false
        var updated = false
        for (entity in current) {
            if (TonUtils.isPlaceholderAddress(entity.tokenAddress)) continue
            val live = api.fetchTokenBestPool(entity.tokenAddress)
            if (live != null) {
                val merged = mergeCoinDataSafe(entity.toCoinPool(), live)
                dao.upsertLaunchedCoin(LaunchedCoinEntity.fromCoinPool(entity.tokenAddressKey, merged))
                updated = true
            }
        }
        return updated
    }

    suspend fun recordCostBasis(
        userKey: String,
        isBuy: Boolean,
        tokenAddress: String,
        tokenAmount: Double,
        usdValue: Double,
        priceUsd: Double
    ) {
        if (tokenAddress.isBlank()) return
        val eq = TonUtils.toBounceableEQ(tokenAddress)
        val k1 = "${userKey}_${TonUtils.normalizeAddrKey(tokenAddress)}"
        val k2 = "${userKey}_${TonUtils.normalizeAddrKey(eq)}"
        val existing = dao.getCostBasis(k1) ?: dao.getCostBasis(k2)
            ?: CostBasisEntity(k1, 0.0, 0.0, 0.0, System.currentTimeMillis())

        var units = existing.units
        var spentUsd = existing.spentUsd
        var entryPrice = existing.entryPriceUsd

        if (isBuy) {
            val addUsd = max(0.0, usdValue)
            val addU = if (tokenAmount > 0.0) tokenAmount else if (priceUsd > 0.0) addUsd / priceUsd else 0.0
            units = max(0.0, units + addU)
            spentUsd = max(0.0, spentUsd + addUsd)
            if (units > 0.0 && spentUsd > 0.0) {
                entryPrice = spentUsd / units
            } else if (priceUsd > 0.0) {
                entryPrice = priceUsd
            }
        } else {
            if (units > 0.0 && tokenAmount > 0.0) {
                val ratio = max(0.0, 1.0 - minOf(1.0, tokenAmount / units))
                units = max(0.0, units - tokenAmount)
                spentUsd = max(0.0, spentUsd * ratio)
            }
        }
        val now = System.currentTimeMillis()
        dao.upsertCostBasis(CostBasisEntity(k1, units, spentUsd, entryPrice, now))
        if (k2 != k1) dao.upsertCostBasis(CostBasisEntity(k2, units, spentUsd, entryPrice, now))
    }

    suspend fun loadWalletWithValuations(
        address: String,
        chain: String,
        userKey: String
    ): WalletState {
        val isTestnet = chain == "-3"
        val snap = api.fetchWalletOnChain(address, isTestnet)
        val marketMap = if (!isTestnet && snap.rawJettons.isNotEmpty()) {
            api.enrichJettonsMarketData(snap.rawJettons.map { it.tokenAddress })
        } else {
            emptyMap()
        }
        val allCostBasis = dao.getAllCostBasis().associateBy { it.compositeKey }

        var totalUsd = 0.0
        var totalProfitUsd = 0.0
        val holdings = snap.rawJettons.map { j ->
            val eqAddr = TonUtils.toBounceableEQ(j.tokenAddress, isTestnet)
            val m = marketMap[TonUtils.normalizeAddrKey(j.tokenAddress)]
                ?: marketMap[TonUtils.normalizeAddrKey(eqAddr)]
            val price = if (j.priceUsd > 0.0) j.priceUsd else (m?.priceUsd ?: 0.0)
            val pct = if (j.change24h != 0.0) j.change24h else (m?.change24h ?: 0.0)
            val valUsd = j.balanceHuman * price
            totalUsd += valUsd

            val cb = allCostBasis["${userKey}_${TonUtils.normalizeAddrKey(j.tokenAddress)}"]
                ?: allCostBasis["${userKey}_${TonUtils.normalizeAddrKey(eqAddr)}"]
            val profitUsd = when {
                cb != null && cb.entryPriceUsd > 0.0 && price > 0.0 ->
                    (price - cb.entryPriceUsd) * j.balanceHuman
                valUsd > 0.0 && pct != 0.0 && (1.0 + pct / 100.0) > 0.0 ->
                    valUsd - (valUsd / (1.0 + pct / 100.0))
                else -> 0.0
            }
            totalProfitUsd += profitUsd

            JettonHolding(
                tokenAddress = eqAddr,
                walletAddress = j.walletAddress,
                name = j.name,
                symbol = j.symbol,
                decimals = j.decimals,
                image = j.image,
                rawBalance = j.rawBalance,
                balanceHuman = j.balanceHuman,
                priceUsd = price,
                change24h = pct,
                usdValue = valUsd,
                profitUsd = profitUsd
            )
        }

        prefs.saveWalletConnection(
            connected = true,
            address = address,
            chain = chain,
            tonBalance = snap.tonBalance,
            coinsTotalUsd = totalUsd,
            coinsProfitUsd = totalProfitUsd
        )

        return WalletState(
            connected = true,
            address = address,
            chain = chain,
            tonBalance = snap.tonBalance,
            jettons = holdings,
            coinsTotalUsd = totalUsd,
            coinsProfitUsd = totalProfitUsd,
            lastSyncAt = System.currentTimeMillis()
        )
    }

    suspend fun saveBoughtCoin(userKey: String, walletAddress: String, coin: CoinPool) {
        val entity = BoughtCoinEntity(
            compositeKey = "${userKey}_${TonUtils.normalizeAddrKey(coin.tokenAddress)}",
            ownerId = userKey,
            ownerWallet = walletAddress,
            tokenAddress = coin.tokenAddress,
            poolAddress = coin.poolAddress,
            name = coin.name,
            symbol = coin.symbol,
            decimals = coin.decimals,
            image = coin.image,
            description = coin.description,
            telegramLink = coin.telegramLink,
            xLink = coin.xLink,
            dex = coin.dex,
            priceUsd = coin.priceUsd,
            fdvUsd = coin.fdvUsd,
            liqUsd = coin.liqUsd,
            vol24h = coin.vol24h,
            change24h = coin.change24h,
            tx24h = coin.tx24h,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertBoughtCoin(entity)
    }

    suspend fun recordLocalAndRemoteTrade(tokenAddress: String, trade: PoolTrade) {
        val key = TonUtils.normalizeAddrKey(TonUtils.toBounceableEQ(tokenAddress))
        dao.insertLocalTrade(
            LocalTradeEntity(
                tokenAddressKey = key,
                kind = trade.kind,
                volumeUsd = trade.volumeUsd,
                priceUsd = trade.priceUsd,
                traderAddress = trade.traderAddress,
                ts = trade.timestampMillis
            )
        )
        api.saveFirebaseCoinTrade(tokenAddress, trade)
    }

    suspend fun fetchCombinedTrades(pool: CoinPool): List<PoolTrade> {
        val key = TonUtils.normalizeAddrKey(TonUtils.toBounceableEQ(pool.tokenAddress.ifBlank { pool.poolAddress }))
        val local = dao.getLocalTrades(key).map {
            PoolTrade(it.kind, it.traderAddress, it.volumeUsd, it.priceUsd, it.ts)
        }
        val fb = api.fetchFirebaseCoinTrades(pool.tokenAddress)
        val gecko = if (pool.poolAddress.isNotBlank() && !TonUtils.isPlaceholderAddress(pool.poolAddress)) {
            api.fetchPoolTrades(pool.poolAddress)
        } else emptyList()
        return (local + fb + gecko)
            .distinctBy { "${it.kind}_${it.timestampMillis}_${it.volumeUsd}" }
            .sortedByDescending { it.timestampMillis }
    }

    suspend fun fetchCombinedOhlcv(pool: CoinPool, type: String, aggregate: Int): List<OhlcvCandle> {
        val gecko = if (pool.poolAddress.isNotBlank() && !TonUtils.isPlaceholderAddress(pool.poolAddress)) {
            api.fetchOhlcvCandles(pool.poolAddress, type, aggregate)
        } else emptyList()
        if (gecko.isNotEmpty()) return gecko

        val key = TonUtils.normalizeAddrKey(TonUtils.toBounceableEQ(pool.tokenAddress))
        val trades = (dao.getLocalTrades(key).map {
            PoolTrade(it.kind, it.traderAddress, it.volumeUsd, it.priceUsd, it.ts)
        } + api.fetchFirebaseCoinTrades(pool.tokenAddress)).sortedBy { it.timestampMillis }

        val basePrice = pool.priceUsd
        val buckets = linkedMapOf<Long, OhlcvCandle>()
        if (trades.isNotEmpty()) {
            var prev = trades.first().priceUsd.takeIf { it > 0.0 } ?: basePrice.takeIf { it > 0.0 } ?: 0.0001
            for (tr in trades) {
                val tSec = (tr.timestampMillis / 60_000L) * 60L
                val pr = tr.priceUsd.takeIf { it > 0.0 } ?: prev
                val existing = buckets[tSec]
                if (existing == null) {
                    buckets[tSec] = OhlcvCandle(
                        timeSec = tSec,
                        open = prev,
                        high = maxOf(prev, pr),
                        low = minOf(prev, pr),
                        close = pr,
                        volume = tr.volumeUsd
                    )
                } else {
                    buckets[tSec] = existing.copy(
                        high = maxOf(existing.high, pr),
                        low = minOf(existing.low, pr),
                        close = pr,
                        volume = existing.volume + tr.volumeUsd
                    )
                }
                prev = pr
            }
            return buckets.values.toList()
        }
        if (basePrice > 0.0) {
            val nowSec = System.currentTimeMillis() / 1000L
            return (10 downTo 0).map { i ->
                OhlcvCandle(nowSec - i * 300L, basePrice, basePrice, basePrice, basePrice, 0.0)
            }
        }
        return emptyList()
    }

    suspend fun fetchTonUsd(): Double = api.fetchTonUsdPrice()

    suspend fun fetchMarkets(endpoint: String): List<CoinPool> = api.fetchMarketPools(endpoint)

    suspend fun searchMarkets(query: String): List<CoinPool> = api.searchMarketPools(query)

    suspend fun fetchJettonOnChainInfo(tokenAddress: String, isTestnet: Boolean): JettonOnChainInfo? =
        api.fetchJettonOnChainInfo(tokenAddress, isTestnet)

    suspend fun fetchSwapQuote(
        mode: TradeMode,
        pool: CoinPool,
        amount: Double,
        slippagePct: Double,
        tonUsd: Double
    ): SwapQuote? {
        val quote = api.fetchSwapQuote(
            mode = mode,
            tokenAddress = pool.tokenAddress,
            decimals = pool.decimals,
            amount = amount,
            slippagePct = slippagePct,
            tonUsd = tonUsd,
            poolPriceUsd = pool.priceUsd,
            poolLiqUsd = pool.liqUsd,
            fallbackDex = pool.dex
        )
        return quote?.copy(unitLabel = if (mode == TradeMode.BUY) "$${pool.symbol}" else "TON")
    }

    fun observeLimitOrders(): Flow<List<LimitOrder>> =
        dao.observeLimitOrders().map { list -> list.map { it.toLimitOrder() } }

    suspend fun getOpenLimitOrders(): List<LimitOrder> =
        dao.getOpenLimitOrders().map { it.toLimitOrder() }

    suspend fun placeLimitOrder(order: LimitOrder): Long =
        dao.insertLimitOrder(
            LimitOrderEntity(
                tokenAddress = order.tokenAddress,
                symbol = order.symbol,
                coinName = order.coinName,
                image = order.image,
                mode = order.mode.name,
                amountInput = order.amountInput,
                targetPriceUsd = order.targetPriceUsd,
                createdPriceUsd = order.createdPriceUsd,
                status = order.status.name,
                createdAt = order.createdAt,
                filledAt = order.filledAt
            )
        )

    suspend fun updateLimitOrderStatus(id: Long, status: LimitOrderStatus, filledAt: Long = 0L) {
        dao.updateLimitOrderStatus(id, status.name, filledAt)
    }

    suspend fun deleteLimitOrder(id: Long) {
        dao.deleteLimitOrder(id)
    }

    suspend fun fetchReferrals(codes: List<String>): List<ReferralUser> =
        api.fetchFirebaseReferrals(codes)

    fun mergeCoinDataSafe(base: CoinPool, patch: CoinPool): CoinPool {
        val safeImg = when {
            TonUtils.isValidHttpsUrl(patch.image) -> patch.image
            TonUtils.isValidHttpsUrl(base.image) -> base.image
            TonUtils.isSafeImageUrl(patch.image) -> patch.image
            else -> base.image
        }
        val validPatchPool = patch.poolAddress.isNotBlank() &&
            !TonUtils.isPlaceholderAddress(patch.poolAddress) &&
            patch.poolAddress != patch.tokenAddress
        val lockedForever = base.mintRevoked || base.fixedSupply || base.mintable == false ||
            patch.mintRevoked || patch.fixedSupply || patch.mintable == false
        return base.copy(
            name = patch.name.ifBlank { base.name },
            symbol = patch.symbol.ifBlank { base.symbol },
            description = patch.description.ifBlank { base.description },
            image = safeImg,
            dex = patch.dex.ifBlank { base.dex },
            poolAddress = if (validPatchPool) patch.poolAddress else base.poolAddress.ifBlank { patch.poolAddress.ifBlank { base.tokenAddress } },
            hasLiquidityPool = base.hasLiquidityPool || patch.hasLiquidityPool || patch.liqUsd > 0.0,
            priceUsd = if (patch.priceUsd > 0.0) patch.priceUsd else base.priceUsd,
            fdvUsd = if (patch.fdvUsd > 0.0) patch.fdvUsd else base.fdvUsd,
            liqUsd = if (patch.liqUsd > 0.0) patch.liqUsd else base.liqUsd,
            vol24h = maxOf(base.vol24h, patch.vol24h),
            tx24h = maxOf(base.tx24h, patch.tx24h),
            change24h = if (patch.change24h != 0.0) patch.change24h else base.change24h,
            supply = maxOf(base.supply, patch.supply),
            mintable = if (lockedForever) false else (base.mintable ?: patch.mintable),
            fixedSupply = lockedForever,
            mintRevoked = lockedForever,
            telegramLink = patch.telegramLink.ifBlank { base.telegramLink },
            xLink = patch.xLink.ifBlank { base.xLink },
            socialLinks = (base.socialLinks + patch.socialLinks)
                .filter { it.url.isNotBlank() }
                .distinctBy { it.url.lowercase() },
            coinLink = patch.coinLink.ifBlank { base.coinLink }
        )
    }
}
