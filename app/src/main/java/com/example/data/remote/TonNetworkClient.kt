package com.example.data.remote

import com.example.data.model.CoinPool
import com.example.data.model.JettonHolding
import com.example.data.model.JettonOnChainInfo
import com.example.data.model.OhlcvCandle
import com.example.data.model.PoolTrade
import com.example.data.model.ReferralUser
import com.example.data.model.SwapQuote
import com.example.data.model.TradeMode
import com.example.util.Constants
import com.example.util.TonUtils
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.net.URLEncoder
import kotlin.math.abs
import kotlin.math.pow

class TonNetworkClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) {
            requestTimeoutMillis = 12_000
            connectTimeoutMillis = 7_000
            socketTimeoutMillis = 10_000
        }
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun JsonElement?.asObj(): JsonObject? = this as? JsonObject
    private fun JsonElement?.asArr(): JsonArray? = this as? JsonArray
    private fun JsonObject?.str(key: String): String =
        (this?.get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()

    private fun JsonObject?.dbl(key: String): Double =
        (this?.get(key) as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()
            ?: (this?.get(key) as? JsonPrimitive)?.doubleOrNull ?: 0.0

    private fun JsonObject?.intVal(key: String): Int =
        (this?.get(key) as? JsonPrimitive)?.intOrNull
            ?: (this?.get(key) as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0

    private fun JsonObject?.boolVal(key: String): Boolean? {
        val p = this?.get(key) as? JsonPrimitive ?: return null
        return p.contentOrNull?.toBooleanStrictOrNull()
    }

    private suspend fun getJson(url: String, headers: Map<String, String> = emptyMap()): JsonElement? {
        return try {
            val resp = client.get(url) {
                headers.forEach { (k, v) -> header(k, v) }
            }
            if (!resp.status.isSuccess()) return null
            json.parseToJsonElement(resp.bodyAsText())
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchTonUsdPrice(): Double {
        val cg = getJson("https://api.coingecko.com/api/v3/simple/price?ids=the-open-network&vs_currencies=usd")
            ?.asObj()?.get("the-open-network")?.asObj()?.dbl("usd") ?: 0.0
        if (cg > 0.0) return cg
        val ta = getJson("https://tonapi.io/v2/rates?tokens=ton&currencies=usd")
            ?.asObj()?.get("rates")?.asObj()?.get("TON")?.asObj()?.get("prices")?.asObj()?.dbl("USD") ?: 0.0
        return ta
    }

    suspend fun fetchMarketPools(endpoint: String): List<CoinPool> {
        val geckoUrl = "https://api.geckoterminal.com/api/v2/networks/ton/$endpoint?include=base_token,dex"
        val geckoJson = getJson(geckoUrl, mapOf("Accept" to "application/json;version=20230203"))
        if (geckoJson != null) {
            val parsed = parseGeckoPools(geckoJson)
            if (parsed.isNotEmpty()) return parsed
        }
        return fetchDexScreenerSearch("TON")
    }

    suspend fun searchMarketPools(query: String): List<CoinPool> {
        val geckoUrl = "https://api.geckoterminal.com/api/v2/search/pools?query=${enc(query)}&network=ton&include=base_token,dex"
        val geckoJson = getJson(geckoUrl, mapOf("Accept" to "application/json;version=20230203"))
        if (geckoJson != null) {
            val parsed = parseGeckoPools(geckoJson)
            if (parsed.isNotEmpty()) return parsed
        }
        return fetchDexScreenerSearch(query)
    }

    private suspend fun fetchDexScreenerSearch(query: String): List<CoinPool> {
        val ds = getJson("https://api.dexscreener.com/latest/dex/search?q=${enc(query)}")?.asObj() ?: return emptyList()
        val pairs = ds["pairs"].asArr() ?: return emptyList()
        return pairs.mapNotNull { el ->
            val p = el.asObj() ?: return@mapNotNull null
            if (p.str("chainId") != "ton") return@mapNotNull null
            val base = p["baseToken"].asObj() ?: return@mapNotNull null
            val txH24 = p["txns"].asObj()?.get("h24").asObj()
            CoinPool(
                poolAddress = p.str("pairAddress"),
                tokenAddress = base.str("address"),
                name = base.str("name").ifBlank { base.str("symbol") },
                symbol = base.str("symbol").uppercase(),
                decimals = 9,
                image = p["info"].asObj().str("imageUrl"),
                dex = p.str("dexId").ifBlank { "DEX" }.uppercase(),
                hasLiquidityPool = true,
                priceUsd = p.dbl("priceUsd"),
                fdvUsd = p.dbl("fdv").takeIf { it > 0.0 } ?: p.dbl("marketCap"),
                liqUsd = p["liquidity"].asObj().dbl("usd"),
                vol24h = p["volume"].asObj().dbl("h24"),
                change24h = p["priceChange"].asObj().dbl("h24"),
                tx24h = txH24.intVal("buys") + txH24.intVal("sells"),
                createdAt = p["pairCreatedAt"]?.jsonPrimitive?.longOrNull ?: 0L
            )
        }
    }

    suspend fun fetchTokenBestPool(tokenAddress: String): CoinPool? {
        if (TonUtils.isPlaceholderAddress(tokenAddress)) return null
        val eq = TonUtils.toBounceableEQ(tokenAddress)
        val gecko = getJson(
            "https://api.geckoterminal.com/api/v2/networks/ton/tokens/${enc(eq)}/pools?include=base_token,dex",
            mapOf("Accept" to "application/json;version=20230203")
        )
        if (gecko != null) {
            val pools = parseGeckoPools(gecko)
            if (pools.isNotEmpty()) return pools.first()
        }
        val ds = getJson("https://api.dexscreener.com/latest/dex/tokens/${enc(eq)}")?.asObj()
        val tonPairs = ds?.get("pairs").asArr()?.mapNotNull { it.asObj() }?.filter { it.str("chainId") == "ton" }
            ?.sortedByDescending { it["liquidity"].asObj().dbl("usd") }
        val tp = tonPairs?.firstOrNull()
        if (tp != null) {
            val base = tp["baseToken"].asObj()
            val txH24 = tp["txns"].asObj()?.get("h24").asObj()
            return CoinPool(
                poolAddress = tp.str("pairAddress").ifBlank { eq },
                tokenAddress = base?.str("address").orEmpty().ifBlank { eq },
                name = base?.str("name").orEmpty(),
                symbol = base?.str("symbol").orEmpty().uppercase(),
                image = tp["info"].asObj().str("imageUrl"),
                dex = tp.str("dexId").ifBlank { "DEX" }.uppercase(),
                hasLiquidityPool = true,
                priceUsd = tp.dbl("priceUsd"),
                fdvUsd = tp.dbl("fdv").takeIf { it > 0.0 } ?: tp.dbl("marketCap"),
                liqUsd = tp["liquidity"].asObj().dbl("usd"),
                vol24h = tp["volume"].asObj().dbl("h24"),
                change24h = tp["priceChange"].asObj().dbl("h24"),
                tx24h = txH24.intVal("buys") + txH24.intVal("sells")
            )
        }
        return null
    }

    private fun parseGeckoPools(root: JsonElement): List<CoinPool> {
        val obj = root.asObj() ?: return emptyList()
        val includedMap = mutableMapOf<String, JsonObject>()
        obj["included"].asArr()?.forEach { item ->
            val o = item.asObj() ?: return@forEach
            val id = o.str("id")
            if (id.isNotBlank()) includedMap[id] = o
        }
        return obj["data"].asArr()?.mapNotNull { item ->
            val pool = item.asObj() ?: return@mapNotNull null
            val attr = pool["attributes"].asObj() ?: return@mapNotNull null
            val rel = pool["relationships"].asObj()
            val baseId = rel?.get("base_token").asObj()?.get("data").asObj().str("id")
            val dexId = rel?.get("dex").asObj()?.get("data").asObj().str("id").ifBlank { "TON" }
            val baseAttr = includedMap[baseId]?.get("attributes").asObj()
            val namePart = attr.str("name").ifBlank { "TOKEN / TON" }.substringBefore("/").trim()
            val txH24 = attr["transactions"].asObj()?.get("h24").asObj()
            val createdStr = attr.str("pool_created_at")
            CoinPool(
                poolAddress = attr.str("address"),
                tokenAddress = baseAttr?.str("address").orEmpty().ifBlank { attr.str("address") },
                name = baseAttr?.str("name").orEmpty().ifBlank { namePart },
                symbol = baseAttr?.str("symbol").orEmpty().ifBlank { namePart }.uppercase(),
                decimals = baseAttr?.intVal("decimals")?.takeIf { it in 0..18 } ?: 9,
                image = baseAttr?.str("image_url").orEmpty(),
                dex = dexId.uppercase(),
                hasLiquidityPool = true,
                priceUsd = attr.dbl("base_token_price_usd"),
                fdvUsd = attr.dbl("fdv_usd").takeIf { it > 0.0 } ?: attr.dbl("market_cap_usd"),
                liqUsd = attr.dbl("reserve_in_usd"),
                vol24h = attr["volume_usd"].asObj().dbl("h24"),
                change24h = attr["price_change_percentage"].asObj().dbl("h24"),
                tx24h = txH24.intVal("buys") + txH24.intVal("sells"),
                createdAt = if (createdStr.isNotBlank()) TonUtils.parseIsoToMillis(createdStr) else 0L
            )
        }.orEmpty()
    }

    suspend fun fetchOhlcvCandles(poolAddress: String, type: String, aggregate: Int): List<OhlcvCandle> {
        if (TonUtils.isPlaceholderAddress(poolAddress)) return emptyList()
        val attempts = mutableListOf(type to aggregate)
        listOf("minute" to 15, "hour" to 1, "day" to 1).forEach {
            if (it != type to aggregate) attempts.add(it)
        }
        for ((t, agg) in attempts) {
            val url = "https://api.geckoterminal.com/api/v2/networks/ton/pools/${enc(poolAddress)}/ohlcv/$t?aggregate=$agg&limit=100"
            val root = getJson(url, mapOf("Accept" to "application/json;version=20230203"))?.asObj()
            val list = root?.get("data").asObj()?.get("attributes").asObj()?.get("ohlcv_list").asArr()
            if (!list.isNullOrEmpty()) {
                val parsed = list.mapNotNull { rowEl ->
                    val row = rowEl.asArr() ?: return@mapNotNull null
                    if (row.size < 6) return@mapNotNull null
                    val ts = row[0].jsonPrimitive.doubleOrNull?.toLong() ?: return@mapNotNull null
                    if (ts <= 0L) return@mapNotNull null
                    OhlcvCandle(
                        timeSec = ts,
                        open = row[1].jsonPrimitive.doubleOrNull ?: 0.0,
                        high = row[2].jsonPrimitive.doubleOrNull ?: 0.0,
                        low = row[3].jsonPrimitive.doubleOrNull ?: 0.0,
                        close = row[4].jsonPrimitive.doubleOrNull ?: 0.0,
                        volume = row[5].jsonPrimitive.doubleOrNull ?: 0.0
                    )
                }.sortedBy { it.timeSec }.distinctBy { it.timeSec }
                if (parsed.isNotEmpty()) return parsed
            }
        }
        return emptyList()
    }

    suspend fun fetchPoolTrades(poolAddress: String): List<PoolTrade> {
        if (TonUtils.isPlaceholderAddress(poolAddress)) return emptyList()
        val url = "https://api.geckoterminal.com/api/v2/networks/ton/pools/${enc(poolAddress)}/trades"
        val root = getJson(url, mapOf("Accept" to "application/json;version=20230203"))?.asObj() ?: return emptyList()
        return root["data"].asArr()?.mapNotNull { item ->
            val attr = item.asObj()?.get("attributes").asObj() ?: return@mapNotNull null
            PoolTrade(
                kind = attr.str("kind").ifBlank { "swap" },
                traderAddress = attr.str("tx_from_address").ifBlank { "Trader" },
                volumeUsd = attr.dbl("volume_in_usd"),
                priceUsd = attr.dbl("price_to_in_usd"),
                timestampMillis = TonUtils.parseIsoToMillis(attr.str("block_timestamp"))
            )
        }.orEmpty()
    }

    suspend fun fetchJettonOnChainInfo(tokenAddress: String, isTestnet: Boolean = false): JettonOnChainInfo? {
        if (TonUtils.isPlaceholderAddress(tokenAddress)) return null
        val base = if (isTestnet) "https://testnet.tonapi.io" else "https://tonapi.io"
        val eq = TonUtils.toBounceableEQ(tokenAddress, isTestnet)
        val obj = getJson("$base/v2/jettons/${enc(eq)}")?.asObj() ?: return null
        val meta = obj["metadata"].asObj()
        return JettonOnChainInfo(
            totalSupplyRaw = obj.str("total_supply"),
            mintable = obj.boolVal("mintable"),
            adminAddress = obj["admin"].asObj().str("address"),
            name = meta.str("name"),
            symbol = meta.str("symbol").uppercase(),
            decimals = meta?.intVal("decimals")?.takeIf { it in 0..18 } ?: 9,
            image = meta.str("image"),
            description = meta.str("description")
        )
    }

    data class WalletOnChainSnapshot(
        val tonBalance: Double,
        val rawJettons: List<RawJettonItem>
    )

    data class RawJettonItem(
        val tokenAddress: String,
        val walletAddress: String,
        val name: String,
        val symbol: String,
        val decimals: Int,
        val image: String,
        val rawBalance: String,
        val balanceHuman: Double,
        val priceUsd: Double,
        val change24h: Double
    )

    suspend fun fetchWalletOnChain(address: String, isTestnet: Boolean): WalletOnChainSnapshot {
        val tonapiBase = if (isTestnet) "https://testnet.tonapi.io" else "https://tonapi.io"
        val toncenterBase = if (isTestnet) "https://testnet.toncenter.com" else "https://toncenter.com"

        var tonBalance: Double? = null
        val accJson = getJson("$tonapiBase/v2/accounts/${enc(address)}")?.asObj()
        if (accJson != null && accJson.containsKey("balance")) {
            tonBalance = accJson.dbl("balance") / 1e9
        }
        if (tonBalance == null) {
            val tc = getJson("$toncenterBase/api/v2/getAddressBalance?address=${enc(address)}")?.asObj()
            if (tc?.boolVal("ok") == true) {
                tonBalance = tc.dbl("result") / 1e9
            }
        }

        val rawJettons = mutableListOf<RawJettonItem>()
        val jetJson = getJson("$tonapiBase/v2/accounts/${enc(address)}/jettons?currencies=usd")?.asObj()
        jetJson?.get("balances").asArr()?.forEach { el ->
            val j = el.asObj() ?: return@forEach
            val balStr = j.str("balance")
            val balNum = balStr.toDoubleOrNull() ?: 0.0
            if (balNum <= 0.0) return@forEach
            val jettonMeta = j["jetton"].asObj() ?: return@forEach
            val dec = jettonMeta.intVal("decimals").takeIf { it in 0..18 } ?: 9
            val balHuman = balNum / 10.0.pow(dec)
            val priceObj = j["price"].asObj()
            val priceUsd = priceObj?.get("prices").asObj().dbl("USD")
            val diffStr = priceObj?.get("diff_24h").asObj().str("USD")
                .replace("%", "").replace("−", "-")
            val pct = diffStr.toDoubleOrNull() ?: 0.0
            rawJettons.add(
                RawJettonItem(
                    tokenAddress = jettonMeta.str("address"),
                    walletAddress = j["wallet_address"].asObj().str("address"),
                    name = jettonMeta.str("name").ifBlank { "Token" },
                    symbol = jettonMeta.str("symbol").uppercase().ifBlank { "TOKEN" },
                    decimals = dec,
                    image = jettonMeta.str("image"),
                    rawBalance = balStr,
                    balanceHuman = balHuman,
                    priceUsd = priceUsd,
                    change24h = pct
                )
            )
        }
        return WalletOnChainSnapshot(tonBalance = tonBalance ?: 0.0, rawJettons = rawJettons)
    }

    data class MarketEnrichment(val priceUsd: Double, val change24h: Double, val liqUsd: Double)

    suspend fun enrichJettonsMarketData(addresses: List<String>): Map<String, MarketEnrichment> {
        if (addresses.isEmpty()) return emptyMap()
        val eqList = addresses.map { TonUtils.toBounceableEQ(it) }.distinct().take(25)
        val map = mutableMapOf<String, MarketEnrichment>()
        val joined = eqList.joinToString(",") { enc(it) }
        val ds = getJson("https://api.dexscreener.com/latest/dex/tokens/$joined")?.asObj()
        ds?.get("pairs").asArr()?.forEach { el ->
            val pair = el.asObj() ?: return@forEach
            if (pair.str("chainId") != "ton") return@forEach
            val baseAddr = pair["baseToken"].asObj().str("address")
            if (baseAddr.isBlank()) return@forEach
            val liq = pair["liquidity"].asObj().dbl("usd")
            val k1 = TonUtils.normalizeAddrKey(baseAddr)
            val k2 = TonUtils.normalizeAddrKey(TonUtils.toBounceableEQ(baseAddr))
            val existing = map[k1]
            if (existing == null || liq > existing.liqUsd) {
                val info = MarketEnrichment(
                    priceUsd = pair.dbl("priceUsd"),
                    change24h = pair["priceChange"].asObj().dbl("h24"),
                    liqUsd = liq
                )
                map[k1] = info
                map[k2] = info
            }
        }
        return map
    }

    suspend fun fetchSwapQuote(
        mode: TradeMode,
        tokenAddress: String,
        decimals: Int,
        amount: Double,
        slippagePct: Double,
        tonUsd: Double,
        poolPriceUsd: Double,
        poolLiqUsd: Double,
        fallbackDex: String
    ): SwapQuote? {
        if (amount <= 0.0 || TonUtils.isPlaceholderAddress(tokenAddress)) return null
        val isBuy = mode == TradeMode.BUY
        val offer = if (isBuy) Constants.TON_NATIVE else tokenAddress
        val ask = if (isBuy) tokenAddress else Constants.TON_NATIVE
        val inDecimals = if (isBuy) 9 else decimals
        val outDecimals = if (isBuy) decimals else 9
        val units = TonUtils.humanToUnitsBigInt(amount, inDecimals).toString()
        val slip = (slippagePct / 100.0).toString()
        val unitLabel = if (isBuy) "$" + "" else "TON"

        // 1. STON.fi direct zero-extra-tax route simulation
        try {
            val url = "https://api.ston.fi/v1/swap/simulate?offer_address=${enc(offer)}&ask_address=${enc(ask)}&units=$units&slippage_tolerance=$slip"
            val resp = client.post(url)
            if (resp.status.isSuccess()) {
                val obj = json.parseToJsonElement(resp.bodyAsText()).asObj()
                val askUnits = obj?.str("ask_units")?.toDoubleOrNull() ?: 0.0
                val minAskUnits = obj?.str("min_ask_units")?.toDoubleOrNull() ?: 0.0
                if (askUnits > 0.0) {
                    val outHuman = askUnits / 10.0.pow(outDecimals)
                    val minOutHuman = minAskUnits / 10.0.pow(outDecimals)
                    val impact = (abs(obj?.dbl("price_impact") ?: 0.0) * 100.0)
                        .takeIf { it > 0.0 }
                        ?: TonUtils.estimatePoolImpactPct(poolLiqUsd, poolPriceUsd, isBuy, amount, tonUsd)
                    return SwapQuote(
                        source = "STON.fi",
                        outputAmount = outHuman,
                        minOutputAmount = minOutHuman,
                        priceImpactPct = impact,
                        unitLabel = unitLabel,
                        isEstimated = false
                    )
                }
            }
        } catch (_: Exception) {
        }

        // 2. Swap.coffee multi-DEX aggregator quote fallback
        try {
            val bodyJson = buildJsonObject {
                put("input_token", buildJsonObject {
                    put("blockchain", "ton")
                    put("address", if (isBuy) "native" else tokenAddress)
                })
                put("output_token", buildJsonObject {
                    put("blockchain", "ton")
                    put("address", if (isBuy) tokenAddress else "native")
                })
                put("input_amount", amount)
            }
            val resp = client.post("https://backend.swap.coffee/v1/route") {
                contentType(ContentType.Application.Json)
                setBody(bodyJson.toString())
            }
            if (resp.status.isSuccess()) {
                val obj = json.parseToJsonElement(resp.bodyAsText()).asObj()
                val outAmt = obj?.dbl("output_amount")?.takeIf { it > 0.0 }
                    ?: obj?.get("data")?.asObj()?.dbl("output_amount") ?: 0.0
                if (outAmt > 0.0) {
                    return SwapQuote(
                        source = "Multi-DEX",
                        outputAmount = outAmt,
                        minOutputAmount = outAmt * (1.0 - slippagePct / 100.0),
                        priceImpactPct = TonUtils.estimatePoolImpactPct(poolLiqUsd, poolPriceUsd, isBuy, amount, tonUsd),
                        unitLabel = unitLabel,
                        isEstimated = false
                    )
                }
            }
        } catch (_: Exception) {
        }

        // 3. Price-based fallback estimate
        if (poolPriceUsd > 0.0 && tonUsd > 0.0) {
            val est = if (isBuy) (amount * tonUsd) / poolPriceUsd else (amount * poolPriceUsd) / tonUsd
            return SwapQuote(
                source = fallbackDex.ifBlank { "EST" },
                outputAmount = est,
                minOutputAmount = est * (1.0 - slippagePct / 100.0),
                priceImpactPct = TonUtils.estimatePoolImpactPct(poolLiqUsd, poolPriceUsd, isBuy, amount, tonUsd),
                unitLabel = unitLabel,
                isEstimated = true
            )
        }
        return null
    }

    // --- Firebase RTDB REST integration (matches original index.html schema) ---

    suspend fun fetchFirebaseLaunchedCoins(): List<CoinPool> {
        val obj = getJson("${Constants.FIREBASE_RTDB_URL}/launchedCoins.json")?.asObj() ?: return emptyList()
        return obj.values.mapNotNull { el ->
            val c = el.asObj() ?: return@mapNotNull null
            val tokenAddr = c.str("tokenAddress")
            if (tokenAddr.isBlank()) return@mapNotNull null
            CoinPool(
                poolAddress = c.str("poolAddress").ifBlank { tokenAddr },
                tokenAddress = tokenAddr,
                name = c.str("name"),
                symbol = c.str("symbol").uppercase(),
                decimals = c.intVal("decimals").takeIf { it in 0..18 } ?: 9,
                image = c.str("image"),
                description = c.str("description"),
                dex = c.str("dex").ifBlank { "STONFI" },
                hasLiquidityPool = c.boolVal("hasLiquidityPool") ?: (c.dbl("liqUsd") > 0.0),
                priceUsd = c.dbl("priceUsd"),
                prevPriceUsd = c.dbl("prevPriceUsd"),
                fdvUsd = c.dbl("fdvUsd"),
                liqUsd = c.dbl("liqUsd"),
                vol24h = c.dbl("vol24h"),
                change24h = c.dbl("change24h"),
                tx24h = c.intVal("tx24h"),
                supply = c.dbl("supply"),
                initialLiquidityTon = c.dbl("initialLiquidityTon"),
                telegramLink = c.str("telegramLink"),
                xLink = c.str("xLink"),
                socialLinks = c["socialLinks"]?.let { el ->
                    runCatching {
                        el.jsonArray.mapNotNull { item ->
                            val o = item.asObj() ?: return@mapNotNull null
                            val url = o.str("url")
                            if (url.isBlank()) null else com.example.data.model.SocialLink(o.str("label"), url)
                        }
                    }.getOrDefault(emptyList())
                } ?: emptyList(),
                coinLink = c.str("coinLink"),
                ownerId = c.str("ownerId"),
                ownerTgId = c.str("ownerTgId"),
                ownerWallet = c.str("ownerWallet"),
                ownerDeviceId = c.str("ownerDeviceId"),
                adminAddress = c.str("adminAddress"),
                onChainSupplyRaw = c.str("onChainSupplyRaw"),
                mintable = c.boolVal("mintable"),
                fixedSupply = c.boolVal("fixedSupply") ?: false,
                mintRevoked = c.boolVal("mintRevoked") ?: false,
                launchedDate = c.str("launchedDate"),
                lastPostedDate = c.str("lastPostedDate"),
                createdAt = c["createdAt"]?.jsonPrimitive?.longOrNull ?: 0L,
                lastTradeAt = c["lastTradeAt"]?.jsonPrimitive?.longOrNull ?: 0L
            )
        }
    }

    suspend fun saveFirebaseLaunchedCoin(coin: CoinPool): Boolean {
        if (coin.tokenAddress.isBlank()) return false
        return try {
            val cleanImg = if (TonUtils.isValidHttpsUrl(coin.image)) coin.image else ""
            val body = buildJsonObject {
                put("poolAddress", coin.poolAddress)
                put("tokenAddress", coin.tokenAddress)
                put("name", coin.name)
                put("symbol", coin.symbol)
                put("supply", coin.supply)
                put("decimals", coin.decimals)
                put("initialLiquidityTon", coin.initialLiquidityTon)
                put("onChainSupplyRaw", coin.onChainSupplyRaw)
                coin.mintable?.let { put("mintable", it) }
                put("fixedSupply", coin.fixedSupply)
                put("mintRevoked", coin.mintRevoked)
                put("adminAddress", coin.adminAddress)
                put("image", cleanImg)
                put("description", coin.description)
                put("telegramLink", coin.telegramLink)
                put("xLink", coin.xLink)
                put("socialLinks", buildJsonArray {
                    coin.socialLinks.forEach { link ->
                        if (TonUtils.isValidHttpsUrl(link.url)) {
                            add(buildJsonObject {
                                put("label", link.label.ifBlank { TonUtils.inferSocialLabel(link.url) })
                                put("url", link.url)
                            })
                        }
                    }
                })
                put("dex", coin.dex)
                put("hasLiquidityPool", coin.hasLiquidityPool)
                put("priceUsd", coin.priceUsd)
                put("prevPriceUsd", coin.prevPriceUsd)
                put("launchedDate", coin.launchedDate)
                put("lastPostedDate", coin.lastPostedDate)
                put("createdAt", coin.createdAt)
                put("lastTradeAt", coin.lastTradeAt)
                put("ownerId", coin.ownerId)
                put("ownerTgId", coin.ownerTgId)
                put("ownerWallet", coin.ownerWallet)
                put("ownerDeviceId", coin.ownerDeviceId)
                put("coinLink", coin.coinLink)
                put("fdvUsd", coin.fdvUsd)
                put("liqUsd", coin.liqUsd)
                put("vol24h", coin.vol24h)
                put("change24h", coin.change24h)
                put("tx24h", coin.tx24h)
            }
            val key = TonUtils.safeDbKey(coin.tokenAddress)
            val resp = client.put("${Constants.FIREBASE_RTDB_URL}/launchedCoins/$key.json") {
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }
            resp.status.isSuccess()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchFirebaseCoinTrades(tokenAddress: String): List<PoolTrade> {
        if (TonUtils.isPlaceholderAddress(tokenAddress)) return emptyList()
        val eq = TonUtils.toBounceableEQ(tokenAddress)
        val key = TonUtils.safeDbKey(eq)
        val obj = getJson("${Constants.FIREBASE_RTDB_URL}/coinTrades/$key.json?orderBy=\"\$key\"&limitToLast=40")
            ?.asObj() ?: return emptyList()
        return obj.values.mapNotNull { el ->
            val t = el.asObj() ?: return@mapNotNull null
            PoolTrade(
                kind = t.str("kind").ifBlank { "buy" },
                traderAddress = t.str("traderAddress").ifBlank { t.str("userName").ifBlank { "Trader" } },
                volumeUsd = t.dbl("volumeUsd"),
                priceUsd = t.dbl("priceUsd"),
                timestampMillis = t["ts"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis()
            )
        }
    }

    suspend fun saveFirebaseCoinTrade(tokenAddress: String, trade: PoolTrade): Boolean {
        if (TonUtils.isPlaceholderAddress(tokenAddress)) return false
        return try {
            val eq = TonUtils.toBounceableEQ(tokenAddress)
            val key = TonUtils.safeDbKey(eq)
            val body = buildJsonObject {
                put("kind", trade.kind)
                put("volumeUsd", trade.volumeUsd)
                put("priceUsd", trade.priceUsd)
                put("traderAddress", trade.traderAddress)
                put("userName", trade.traderAddress)
                put("ts", trade.timestampMillis)
            }
            val resp = client.post("${Constants.FIREBASE_RTDB_URL}/coinTrades/$key.json") {
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }
            resp.status.isSuccess()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchFirebaseReferrals(codes: List<String>): List<ReferralUser> {
        val map = mutableMapOf<String, ReferralUser>()
        for (code in codes) {
            if (code.isBlank()) continue
            val obj = getJson("${Constants.FIREBASE_RTDB_URL}/referrals/${TonUtils.safeDbKey(code)}.json")
                ?.asObj() ?: continue
            obj.values.forEach { el ->
                val u = el.asObj() ?: return@forEach
                val uKey = u.str("userKey")
                if (uKey.isNotBlank()) {
                    map[uKey] = ReferralUser(
                        userKey = uKey,
                        id = u.str("id"),
                        username = u.str("username"),
                        firstName = u.str("firstName"),
                        lastName = u.str("lastName"),
                        photoUrl = u.str("photoUrl"),
                        joinedAt = u["joinedAt"]?.jsonPrimitive?.longOrNull ?: 0L
                    )
                }
            }
        }
        return map.values.sortedByDescending { it.joinedAt }
    }

    suspend fun postCoinToTelegramChannel(coin: CoinPool): Pair<Boolean, String> {
        return try {
            val eqAddr = TonUtils.toBounceableEQ(coin.tokenAddress)
            val coinLink = coin.coinLink.ifBlank { TonUtils.buildCoinBuySellLink(coin.tokenAddress) }
            val safeDesc = coin.description.trim().take(420)
            val extraSocials = coin.socialLinks.filter {
                TonUtils.isValidHttpsUrl(it.url) &&
                    !it.url.equals(coin.telegramLink, ignoreCase = true) &&
                    !it.url.equals(coin.xLink, ignoreCase = true)
            }
            val socials = buildString {
                if (TonUtils.isValidHttpsUrl(coin.telegramLink)) append("\n✈️ ${coin.telegramLink}")
                if (TonUtils.isValidHttpsUrl(coin.xLink)) append("\n𝕏 ${coin.xLink}")
                extraSocials.forEach { s ->
                    val lbl = s.label.ifBlank { TonUtils.inferSocialLabel(s.url) }
                    append("\n🔗 $lbl: ${s.url}")
                }
            }
            val caption = buildString {
                append("🚀 <b>New Coin Launched on ${Constants.APP_SHORT_NAME}!</b>\n\n")
                append("🪙 <b>${coin.name} ($${coin.symbol})</b>\n")
                append("📝 $safeDesc")
                if (coin.supply > 0.0) append("\n📦 Supply: <b>${TonUtils.fmtUnits(coin.supply)}</b>")
                if (coin.initialLiquidityTon > 0.0) append("\n💧 Initial Liquidity: <b>${coin.initialLiquidityTon} TON</b>")
                if (coin.priceUsd > 0.0) append("\n💵 Price: <b>${TonUtils.fmtPrice(coin.priceUsd)}</b>")
                append("\n📄 CA: <code>$eqAddr</code>")
                append(socials)
                append("\n\n🔗 $coinLink")
            }
            val row1 = buildJsonArray {
                if (TonUtils.isValidHttpsUrl(coinLink)) {
                    add(buildJsonObject { put("text", "🟢 Buy / Sell $${coin.symbol}"); put("url", coinLink) })
                }
                if (eqAddr.isNotBlank() && !TonUtils.isPlaceholderAddress(eqAddr)) {
                    add(buildJsonObject { put("text", "🔍 Tonviewer"); put("url", "https://tonviewer.com/$eqAddr") })
                }
            }
            val row2 = buildJsonArray {
                add(buildJsonObject { put("text", "📢 Join Channel"); put("url", Constants.CHANNEL_LINK) })
                if (TonUtils.isValidHttpsUrl(coin.telegramLink)) {
                    add(buildJsonObject { put("text", "✈️ Telegram"); put("url", coin.telegramLink) })
                }
                if (TonUtils.isValidHttpsUrl(coin.xLink)) {
                    add(buildJsonObject { put("text", "𝕏 X"); put("url", coin.xLink) })
                }
            }
            val extraRows = extraSocials.chunked(2).map { chunk ->
                buildJsonArray {
                    chunk.forEach { s ->
                        val lbl = s.label.ifBlank { TonUtils.inferSocialLabel(s.url) }
                        add(buildJsonObject { put("text", "🔗 $lbl"); put("url", s.url) })
                    }
                }
            }
            val body = buildJsonObject {
                put("caption", caption)
                if (TonUtils.isValidHttpsUrl(coin.image)) put("imageUrl", coin.image)
                put("replyMarkup", buildJsonObject {
                    put("inline_keyboard", buildJsonArray {
                        if (row1.isNotEmpty()) add(row1)
                        add(row2)
                        extraRows.forEach { add(it) }
                    })
                })
            }
            val resp = client.post(Constants.TG_POST_API) {
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }
            val resObj = json.parseToJsonElement(resp.bodyAsText()).asObj()
            val ok = resp.status.isSuccess() && resObj?.boolVal("ok") == true
            val err = resObj?.str("error").orEmpty().ifBlank { "HTTP ${resp.status.value}" }
            ok to (if (ok) "Posted to Telegram Channel!" else err)
        } catch (e: Exception) {
            false to (e.message ?: "Telegram post error")
        }
    }

    suspend fun uploadImageToGitHub(dataUrl: String, filename: String): Result<String> {
        return try {
            val body = buildJsonObject {
                put("imageBase64", dataUrl)
                put("filename", filename)
            }
            val resp = client.post(Constants.UPLOAD_IMAGE_API) {
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }
            val resObj = json.parseToJsonElement(resp.bodyAsText()).asObj()
            val url = resObj?.str("url").orEmpty()
            if (resp.status.isSuccess() && resObj?.boolVal("ok") == true && TonUtils.isValidHttpsUrl(url)) {
                Result.success(url)
            } else {
                Result.failure(Exception(resObj?.str("error").orEmpty().ifBlank { "GitHub upload failed" }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
