package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.CoinPool
import com.example.data.model.SocialLink
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val entityJson = Json { ignoreUnknownKeys = true }

@Entity(tableName = "launched_coins")
data class LaunchedCoinEntity(
    @PrimaryKey val tokenAddressKey: String,
    val tokenAddress: String,
    val poolAddress: String,
    val name: String,
    val symbol: String,
    val decimals: Int,
    val image: String,
    val description: String,
    val dex: String,
    val hasLiquidityPool: Boolean,
    val priceUsd: Double,
    val prevPriceUsd: Double,
    val fdvUsd: Double,
    val liqUsd: Double,
    val vol24h: Double,
    val change24h: Double,
    val tx24h: Int,
    val supply: Double,
    val initialLiquidityTon: Double,
    val telegramLink: String,
    val xLink: String,
    val socialLinksJson: String = "[]",
    val coinLink: String,
    val ownerId: String,
    val ownerTgId: String,
    val ownerWallet: String,
    val ownerDeviceId: String,
    val adminAddress: String,
    val onChainSupplyRaw: String,
    val mintable: Boolean?,
    val fixedSupply: Boolean,
    val mintRevoked: Boolean,
    val launchedDate: String,
    val lastPostedDate: String,
    val createdAt: Long,
    val lastTradeAt: Long
) {
    fun toCoinPool(): CoinPool = CoinPool(
        poolAddress = poolAddress,
        tokenAddress = tokenAddress,
        name = name,
        symbol = symbol,
        decimals = decimals,
        image = image,
        description = description,
        dex = dex,
        hasLiquidityPool = hasLiquidityPool,
        priceUsd = priceUsd,
        prevPriceUsd = prevPriceUsd,
        fdvUsd = fdvUsd,
        liqUsd = liqUsd,
        vol24h = vol24h,
        change24h = change24h,
        tx24h = tx24h,
        supply = supply,
        initialLiquidityTon = initialLiquidityTon,
        telegramLink = telegramLink,
        xLink = xLink,
        socialLinks = runCatching {
            entityJson.decodeFromString<List<SocialLink>>(socialLinksJson)
        }.getOrDefault(emptyList()),
        coinLink = coinLink,
        ownerId = ownerId,
        ownerTgId = ownerTgId,
        ownerWallet = ownerWallet,
        ownerDeviceId = ownerDeviceId,
        adminAddress = adminAddress,
        onChainSupplyRaw = onChainSupplyRaw,
        mintable = mintable,
        fixedSupply = fixedSupply,
        mintRevoked = mintRevoked,
        launchedDate = launchedDate,
        lastPostedDate = lastPostedDate,
        createdAt = createdAt,
        lastTradeAt = lastTradeAt
    )

    companion object {
        fun fromCoinPool(key: String, coin: CoinPool): LaunchedCoinEntity = LaunchedCoinEntity(
            tokenAddressKey = key,
            tokenAddress = coin.tokenAddress,
            poolAddress = coin.poolAddress,
            name = coin.name,
            symbol = coin.symbol,
            decimals = coin.decimals,
            image = coin.image,
            description = coin.description,
            dex = coin.dex,
            hasLiquidityPool = coin.hasLiquidityPool,
            priceUsd = coin.priceUsd,
            prevPriceUsd = coin.prevPriceUsd,
            fdvUsd = coin.fdvUsd,
            liqUsd = coin.liqUsd,
            vol24h = coin.vol24h,
            change24h = coin.change24h,
            tx24h = coin.tx24h,
            supply = coin.supply,
            initialLiquidityTon = coin.initialLiquidityTon,
            telegramLink = coin.telegramLink,
            xLink = coin.xLink,
            socialLinksJson = runCatching {
                entityJson.encodeToString(coin.socialLinks)
            }.getOrDefault("[]"),
            coinLink = coin.coinLink,
            ownerId = coin.ownerId,
            ownerTgId = coin.ownerTgId,
            ownerWallet = coin.ownerWallet,
            ownerDeviceId = coin.ownerDeviceId,
            adminAddress = coin.adminAddress,
            onChainSupplyRaw = coin.onChainSupplyRaw,
            mintable = coin.mintable,
            fixedSupply = coin.fixedSupply,
            mintRevoked = coin.mintRevoked,
            launchedDate = coin.launchedDate,
            lastPostedDate = coin.lastPostedDate,
            createdAt = coin.createdAt,
            lastTradeAt = coin.lastTradeAt
        )
    }
}

@Entity(tableName = "bought_coins")
data class BoughtCoinEntity(
    @PrimaryKey val compositeKey: String,
    val ownerId: String,
    val ownerWallet: String,
    val tokenAddress: String,
    val poolAddress: String,
    val name: String,
    val symbol: String,
    val decimals: Int,
    val image: String,
    val description: String,
    val telegramLink: String,
    val xLink: String,
    val dex: String,
    val priceUsd: Double,
    val fdvUsd: Double,
    val liqUsd: Double,
    val vol24h: Double,
    val change24h: Double,
    val tx24h: Int,
    val updatedAt: Long
) {
    fun toCoinPool(): CoinPool = CoinPool(
        poolAddress = poolAddress,
        tokenAddress = tokenAddress,
        name = name,
        symbol = symbol,
        decimals = decimals,
        image = image,
        description = description,
        telegramLink = telegramLink,
        xLink = xLink,
        dex = dex,
        hasLiquidityPool = liqUsd > 0.0,
        priceUsd = priceUsd,
        fdvUsd = fdvUsd,
        liqUsd = liqUsd,
        vol24h = vol24h,
        change24h = change24h,
        tx24h = tx24h,
        ownerId = ownerId,
        ownerWallet = ownerWallet
    )
}

@Entity(tableName = "cost_basis")
data class CostBasisEntity(
    @PrimaryKey val compositeKey: String,
    val units: Double,
    val spentUsd: Double,
    val entryPriceUsd: Double,
    val updatedAt: Long
)

@Entity(tableName = "local_trades")
data class LocalTradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tokenAddressKey: String,
    val kind: String,
    val volumeUsd: Double,
    val priceUsd: Double,
    val traderAddress: String,
    val ts: Long
)

@Entity(tableName = "limit_orders")
data class LimitOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tokenAddress: String,
    val symbol: String,
    val coinName: String,
    val image: String,
    val mode: String,
    val amountInput: Double,
    val targetPriceUsd: Double,
    val createdPriceUsd: Double,
    val status: String,
    val createdAt: Long,
    val filledAt: Long
) {
    fun toLimitOrder(): com.example.data.model.LimitOrder = com.example.data.model.LimitOrder(
        id = id,
        tokenAddress = tokenAddress,
        symbol = symbol,
        coinName = coinName,
        image = image,
        mode = runCatching { com.example.data.model.TradeMode.valueOf(mode) }
            .getOrDefault(com.example.data.model.TradeMode.BUY),
        amountInput = amountInput,
        targetPriceUsd = targetPriceUsd,
        createdPriceUsd = createdPriceUsd,
        status = runCatching { com.example.data.model.LimitOrderStatus.valueOf(status) }
            .getOrDefault(com.example.data.model.LimitOrderStatus.OPEN),
        createdAt = createdAt,
        filledAt = filledAt
    )
}
