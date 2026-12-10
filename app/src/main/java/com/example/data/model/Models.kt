package com.example.data.model

import kotlinx.serialization.Serializable

enum class TopTab { HOME, MARKETS, TRADE, LAUNCH, PROFILE }

enum class SubDestination {
    NONE,
    DETAIL,
    MY_LAUNCHES,
    STOCK,
    REFER,
    PRIVACY
}

enum class MarketCategory(val endpoint: String, val label: String) {
    TRENDING("trending_pools", "Trending"),
    NEW("new_pools", "New"),
    TOP_LIQ("pools", "Top Liq")
}

enum class TradeMode { BUY, SELL }

enum class OrderType { MARKET, LIMIT }

enum class LimitOrderStatus { OPEN, FILLED, CANCELLED }

data class LimitOrder(
    val id: Long = 0L,
    val tokenAddress: String,
    val symbol: String,
    val coinName: String,
    val image: String = "",
    val mode: TradeMode,
    val amountInput: Double,
    val targetPriceUsd: Double,
    val createdPriceUsd: Double,
    val status: LimitOrderStatus = LimitOrderStatus.OPEN,
    val createdAt: Long = System.currentTimeMillis(),
    val filledAt: Long = 0L
)

enum class DetailSubTab { TRADES, POOL }

enum class ChartType(val label: String) {
    CANDLES("Candles"),
    LINE("Line / Area")
}

enum class ChartTheme(val label: String) {
    GREEN_RED("Green / Red"),
    BLUE_GOLD("Blue / Gold")
}

enum class TimeframeOption(val type: String, val aggregate: Int, val label: String) {
    M1("minute", 1, "1m"),
    M5("minute", 5, "5m"),
    M15("minute", 15, "15m"),
    H1("hour", 1, "1H"),
    D1("day", 1, "1D")
}

@Serializable
data class SocialLink(
    val label: String = "",
    val url: String = ""
)

@Serializable
data class CoinPool(
    val poolAddress: String = "",
    val tokenAddress: String = "",
    val name: String = "",
    val symbol: String = "",
    val decimals: Int = 9,
    val image: String = "",
    val description: String = "",
    val dex: String = "TON",
    val hasLiquidityPool: Boolean = false,
    val priceUsd: Double = 0.0,
    val prevPriceUsd: Double = 0.0,
    val fdvUsd: Double = 0.0,
    val liqUsd: Double = 0.0,
    val vol24h: Double = 0.0,
    val change24h: Double = 0.0,
    val tx24h: Int = 0,
    val supply: Double = 0.0,
    val initialLiquidityTon: Double = 0.0,
    val telegramLink: String = "",
    val xLink: String = "",
    val socialLinks: List<SocialLink> = emptyList(),
    val coinLink: String = "",
    val ownerId: String = "",
    val ownerTgId: String = "",
    val ownerWallet: String = "",
    val ownerDeviceId: String = "",
    val adminAddress: String = "",
    val onChainSupplyRaw: String = "",
    val mintable: Boolean? = null,
    val fixedSupply: Boolean = false,
    val mintRevoked: Boolean = false,
    val onChainVerified: Boolean = false,
    val onChainVerifiedAt: Long = 0L,
    val launchedDate: String = "",
    val lastPostedDate: String = "",
    val createdAt: Long = 0L,
    val lastTradeAt: Long = 0L
)

data class OhlcvCandle(
    val timeSec: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

data class PoolTrade(
    val kind: String,
    val traderAddress: String,
    val volumeUsd: Double,
    val priceUsd: Double = 0.0,
    val timestampMillis: Long
)

data class JettonHolding(
    val tokenAddress: String,
    val walletAddress: String,
    val name: String,
    val symbol: String,
    val decimals: Int,
    val image: String,
    val rawBalance: String,
    val balanceHuman: Double,
    val priceUsd: Double,
    val change24h: Double,
    val usdValue: Double,
    val profitUsd: Double
)

data class WalletState(
    val connected: Boolean = false,
    val address: String? = null,
    val chain: String = "-239",
    val tonBalance: Double = 0.0,
    val jettons: List<JettonHolding> = emptyList(),
    val coinsTotalUsd: Double = 0.0,
    val coinsProfitUsd: Double = 0.0,
    val lastSyncAt: Long = 0L
)

data class SwapQuote(
    val source: String = "--",
    val outputAmount: Double = 0.0,
    val minOutputAmount: Double = 0.0,
    val priceImpactPct: Double = 0.0,
    val unitLabel: String = "",
    val isEstimated: Boolean = false
)

data class ChartConfig(
    val type: ChartType = ChartType.CANDLES,
    val theme: ChartTheme = ChartTheme.GREEN_RED,
    val targetPrice: Double? = null,
    val hidden: Boolean = false
)

data class UserProfile(
    val userKey: String = "",
    val tgId: String = "",
    val username: String = "trader",
    val firstName: String = "Trader",
    val lastName: String = "",
    val photoUrl: String = ""
) {
    val displayName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
            .ifBlank { username.ifBlank { "Trader" } }
}

data class ReferralUser(
    val userKey: String,
    val id: String = "",
    val username: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val photoUrl: String = "",
    val joinedAt: Long = 0L
) {
    val displayName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
            .ifBlank { username.ifBlank { "User" } }
}

data class JettonOnChainInfo(
    val totalSupplyRaw: String,
    val mintable: Boolean?,
    val adminAddress: String,
    val name: String,
    val symbol: String,
    val decimals: Int,
    val image: String,
    val description: String
)
