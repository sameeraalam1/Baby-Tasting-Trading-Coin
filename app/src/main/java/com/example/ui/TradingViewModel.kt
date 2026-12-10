package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.ChartConfig
import com.example.data.model.ChartTheme
import com.example.data.model.ChartType
import com.example.data.model.CoinPool
import com.example.data.model.DetailSubTab
import com.example.data.model.LimitOrder
import com.example.data.model.LimitOrderStatus
import com.example.data.model.MarketCategory
import com.example.data.model.OhlcvCandle
import com.example.data.model.OrderType
import com.example.data.model.PoolTrade
import com.example.data.model.ReferralUser
import com.example.data.model.SocialLink
import com.example.data.model.SubDestination
import com.example.data.model.SwapQuote
import com.example.data.model.TimeframeOption
import com.example.data.model.TopTab
import com.example.data.model.TradeMode
import com.example.data.model.UserProfile
import com.example.data.model.WalletState
import com.example.data.remote.TonNetworkClient
import com.example.data.repository.TradingRepository
import com.example.util.Constants
import com.example.util.TonUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

data class LaunchFormState(
    val name: String = "",
    val symbol: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val pickedImageUri: String = "",
    val uploadedGitHubUrl: String = "",
    val isUploadingImage: Boolean = false,
    val imageUploadStatus: String = "",
    val imageUploadError: String = "",
    val telegramLink: String = "",
    val xLink: String = "",
    val extraLinks: List<SocialLink> = emptyList(),
    val tokenAddress: String = "",
    val supply: String = "1000000000",
    val decimals: String = "9",
    val initialLiquidityTon: String = "0",
    val isSubmitting: Boolean = false,
    val statusText: String = Constants.LAUNCH_FEE_TON.let { "Launch Coin • 0.30 TON" }
) {
    val estimatedCostText: String
        get() {
            val liq = max(0.0, initialLiquidityTon.toDoubleOrNull() ?: 0.0)
            return if (liq > 0.0) {
                "0.30 TON + $liq TON Liq (+ ~1.40 TON gas)"
            } else {
                "0.30 TON (+ ~0.28 TON refundable gas)"
            }
        }
}

data class PendingWalletAction(
    val title: String,
    val subtitle: String,
    val deepLinkUrl: String,
    val fallbackUrl: String,
    val onConfirm: suspend () -> Unit
)

data class MainUiState(
    val showSplash: Boolean = true,
    val currentTab: TopTab = TopTab.HOME,
    val subDestination: SubDestination = SubDestination.NONE,
    val prevTab: TopTab = TopTab.MARKETS,
    val tonUsd: Double = 0.0,
    val wallet: WalletState = WalletState(),
    val userProfile: UserProfile = UserProfile(),
    val fbLaunchedLoaded: Boolean = false,
    val marketCategory: MarketCategory = MarketCategory.TRENDING,
    val searchQuery: String = "",
    val marketPools: List<CoinPool> = emptyList(),
    val isLoadingMarkets: Boolean = true,
    val marketError: String? = null,
    val selectedCoin: CoinPool? = null,
    val detailSubTab: DetailSubTab = DetailSubTab.TRADES,
    val orderType: OrderType = OrderType.MARKET,
    val limitPriceText: String = "",
    val tradeMode: TradeMode = TradeMode.BUY,
    val tradeAmountText: String = "1",
    val swapQuote: SwapQuote? = null,
    val isQuoting: Boolean = false,
    val isExecutingTrade: Boolean = false,
    val isRevokingMint: Boolean = false,
    val tradeButtonOverride: String? = null,
    val slippagePct: Double = 1.0,
    val timeframe: TimeframeOption = TimeframeOption.M1,
    val chartConfig: ChartConfig = ChartConfig(),
    val candles: List<OhlcvCandle> = emptyList(),
    val isLoadingChart: Boolean = false,
    val trades: List<PoolTrade> = emptyList(),
    val isLoadingTrades: Boolean = false,
    val referrals: List<ReferralUser> = emptyList(),
    val launchForm: LaunchFormState = LaunchFormState(),
    val showWalletConnectSheet: Boolean = false,
    val showSlippageSheet: Boolean = false,
    val showChartEditSheet: Boolean = false,
    val showMintMoreSheet: Boolean = false,
    val pendingWalletAction: PendingWalletAction? = null,
    val toastMessage: String? = null,
    val openExternalUrl: String? = null,
    val sharePayload: Pair<String, String>? = null
)

class TradingViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val prefs = PreferencesManager(application)
    private val api = TonNetworkClient()
    private val repo = TradingRepository(db.appDao(), prefs, api)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val launchedCoins: StateFlow<List<CoinPool>> = repo.observeLaunchedCoins()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val limitOrders: StateFlow<List<LimitOrder>> = repo.observeLimitOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val boughtCoinsFlow = repo.observeBoughtCoins()

    val userLaunches: StateFlow<List<CoinPool>> = combine(launchedCoins, _uiState) { coins, state ->
        coins.filter { isUserLaunchedCoin(it, state.wallet, state.userProfile) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userStock: StateFlow<List<StockDisplayItem>> = combine(_uiState, boughtCoinsFlow) { state, bought ->
        buildStockList(state.wallet, bought, state.userProfile.userKey)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var quoteJob: Job? = null

    init {
        bootstrap()
        startPeriodicSync()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val deviceUid = prefs.getOrCreateDeviceUid()
            val snap = prefs.getSnapshot()
            val userKey = if (snap.walletConnected && !snap.walletAddress.isNullOrBlank()) {
                "ton_${TonUtils.toBounceableEQ(snap.walletAddress, snap.walletChain == "-3")}"
            } else {
                deviceUid
            }
            val initialWallet = WalletState(
                connected = snap.walletConnected && !snap.walletAddress.isNullOrBlank(),
                address = snap.walletAddress,
                chain = snap.walletChain,
                tonBalance = snap.cachedTonBalance,
                coinsTotalUsd = snap.cachedCoinsUsd,
                coinsProfitUsd = snap.cachedProfitUsd
            )
            _uiState.update {
                it.copy(
                    wallet = initialWallet,
                    slippagePct = snap.slippagePct,
                    chartConfig = ChartConfig(
                        type = runCatching { ChartType.valueOf(snap.chartType) }.getOrDefault(ChartType.CANDLES),
                        theme = runCatching { ChartTheme.valueOf(snap.chartTheme) }.getOrDefault(ChartTheme.GREEN_RED),
                        targetPrice = snap.chartTargetPrice
                    ),
                    userProfile = UserProfile(
                        userKey = userKey,
                        username = snap.username,
                        firstName = snap.displayName
                    )
                )
            }

            launch { refreshTonUsd() }
            launch { syncLaunchedCoins() }
            launch { loadMarketCategory(MarketCategory.TRENDING, silent = false) }
            if (initialWallet.connected && !initialWallet.address.isNullOrBlank()) {
                launch { syncWalletOnChain(initialWallet.address, initialWallet.chain) }
            }
            launch { refreshReferrals() }
        }
    }

    private fun startPeriodicSync() {
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                refreshTonUsd()
                val state = _uiState.value
                if (state.wallet.connected && !state.wallet.address.isNullOrBlank()) {
                    syncWalletOnChain(state.wallet.address, state.wallet.chain)
                }
                when {
                    state.subDestination == SubDestination.DETAIL && state.selectedCoin != null -> {
                        loadTrades(state.selectedCoin, silent = true)
                        if (!state.chartConfig.hidden) loadOhlcv(state.selectedCoin, silent = true)
                    }
                    state.currentTab == TopTab.TRADE && state.selectedCoin != null -> {
                        loadTrades(state.selectedCoin, silent = true)
                        if (!state.chartConfig.hidden) loadOhlcv(state.selectedCoin, silent = true)
                    }
                    state.currentTab == TopTab.HOME || state.subDestination == SubDestination.MY_LAUNCHES -> {
                        repo.refreshLaunchedCoinPrices()
                    }
                    state.currentTab == TopTab.MARKETS && state.searchQuery.isBlank() -> {
                        loadMarketCategory(state.marketCategory, silent = true)
                    }
                }
                checkAndTriggerLimitOrders()
            }
        }
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun selectTopTab(tab: TopTab) {
        _uiState.update {
            it.copy(
                currentTab = tab,
                subDestination = SubDestination.NONE
            )
        }
        when (tab) {
            TopTab.HOME -> viewModelScope.launch { repo.refreshLaunchedCoinPrices() }
            TopTab.MARKETS -> if (_uiState.value.marketPools.isEmpty()) {
                loadMarketCategory(_uiState.value.marketCategory, silent = false)
            }
            TopTab.TRADE -> {
                val active = _uiState.value.selectedCoin
                    ?: launchedCoins.value.firstOrNull()
                    ?: _uiState.value.marketPools.firstOrNull()
                if (active != null) {
                    selectTradingCoin(active)
                } else {
                    loadMarketCategory(_uiState.value.marketCategory, silent = false)
                }
            }
            TopTab.PROFILE -> {
                val w = _uiState.value.wallet
                if (w.connected && !w.address.isNullOrBlank() && System.currentTimeMillis() - w.lastSyncAt > 12_000L) {
                    viewModelScope.launch { syncWalletOnChain(w.address, w.chain) }
                }
            }
            TopTab.LAUNCH -> Unit
        }
    }

    fun openProfileSub(destination: SubDestination) {
        _uiState.update { it.copy(subDestination = destination) }
        if (destination == SubDestination.REFER) {
            viewModelScope.launch { refreshReferrals() }
        } else if (destination == SubDestination.STOCK) {
            val w = _uiState.value.wallet
            if (w.connected && !w.address.isNullOrBlank() && System.currentTimeMillis() - w.lastSyncAt > 8_000L) {
                viewModelScope.launch { syncWalletOnChain(w.address, w.chain) }
            }
        }
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        return when {
            state.pendingWalletAction != null -> {
                _uiState.update { it.copy(pendingWalletAction = null) }
                true
            }
            state.showWalletConnectSheet || state.showSlippageSheet ||
                state.showChartEditSheet || state.showMintMoreSheet -> {
                _uiState.update {
                    it.copy(
                        showWalletConnectSheet = false,
                        showSlippageSheet = false,
                        showChartEditSheet = false,
                        showMintMoreSheet = false
                    )
                }
                true
            }
            state.subDestination == SubDestination.DETAIL -> {
                _uiState.update {
                    it.copy(
                        subDestination = SubDestination.NONE,
                        currentTab = state.prevTab
                    )
                }
                true
            }
            state.subDestination != SubDestination.NONE -> {
                _uiState.update { it.copy(subDestination = SubDestination.NONE) }
                true
            }
            else -> false
        }
    }

    fun selectTradingCoin(coin: CoinPool) {
        val syncedCoin = launchedCoins.value.firstOrNull {
            TonUtils.sameTonAddress(it.tokenAddress, coin.tokenAddress)
        }?.let { repo.mergeCoinDataSafe(coin, it) } ?: coin
        val currentAmt = _uiState.value.tradeAmountText.ifBlank { "1" }
        _uiState.update {
            it.copy(
                selectedCoin = syncedCoin,
                chartConfig = it.chartConfig.copy(hidden = false),
                tradeAmountText = currentAmt,
                limitPriceText = formatPlainPrice(syncedCoin.priceUsd),
                swapQuote = null,
                candles = emptyList(),
                trades = emptyList(),
                isLoadingChart = true,
                isLoadingTrades = true
            )
        }
        viewModelScope.launch { refreshSelectedJettonStatus(syncedCoin) }
        viewModelScope.launch { resolveCoinPoolAndPrice(syncedCoin) }
        viewModelScope.launch { loadOhlcv(syncedCoin, silent = false) }
        viewModelScope.launch { loadTrades(syncedCoin, silent = false) }
        updateTradeAmount(currentAmt)
    }

    fun openCoinDetail(coin: CoinPool) {
        val syncedCoin = launchedCoins.value.firstOrNull {
            TonUtils.sameTonAddress(it.tokenAddress, coin.tokenAddress)
        }?.let { repo.mergeCoinDataSafe(coin, it) } ?: coin
        val fromTab = _uiState.value.currentTab
        val defaultAmt = if (_uiState.value.tradeMode == TradeMode.BUY) "1" else ""
        _uiState.update {
            it.copy(
                prevTab = fromTab,
                subDestination = SubDestination.DETAIL,
                selectedCoin = syncedCoin,
                chartConfig = it.chartConfig.copy(hidden = false),
                tradeAmountText = defaultAmt,
                limitPriceText = formatPlainPrice(syncedCoin.priceUsd),
                swapQuote = null,
                candles = emptyList(),
                trades = emptyList(),
                isLoadingChart = true,
                isLoadingTrades = true
            )
        }
        viewModelScope.launch { refreshSelectedJettonStatus(syncedCoin) }
        viewModelScope.launch { resolveCoinPoolAndPrice(syncedCoin) }
        viewModelScope.launch { loadOhlcv(syncedCoin, silent = false) }
        viewModelScope.launch { loadTrades(syncedCoin, silent = false) }
        if (defaultAmt.isNotBlank()) {
            updateTradeAmount(defaultAmt)
        }
    }

    fun openStockCoin(item: StockDisplayItem) {
        viewModelScope.launch {
            val live = api.fetchTokenBestPool(item.coin.tokenAddress)
            openCoinDetail(live ?: item.coin)
        }
    }

    fun handleDeepLink(uri: Uri?) {
        uri ?: return
        val startParam = uri.getQueryParameter("startapp")
            ?: uri.getQueryParameter("start")
            ?: uri.getQueryParameter("tgWebAppStartParam")
            ?: ""
        if (startParam.startsWith("ref_")) {
            val refCode = startParam.removePrefix("ref_")
            if (refCode.isNotBlank()) {
                viewModelScope.launch { prefs.setReferredBy(refCode) }
            }
        }
        val coinAddr = uri.getQueryParameter("coin")
            ?: if (startParam.startsWith("coin_")) startParam.removePrefix("coin_") else ""
        if (coinAddr.isNotBlank()) {
            viewModelScope.launch {
                val eq = TonUtils.toBounceableEQ(coinAddr)
                val live = api.fetchTokenBestPool(eq)
                if (live != null) {
                    openCoinDetail(live)
                    return@launch
                }
                val saved = launchedCoins.value.firstOrNull { TonUtils.sameTonAddress(it.tokenAddress, eq) }
                if (saved != null) {
                    openCoinDetail(saved)
                    return@launch
                }
                val info = api.fetchJettonOnChainInfo(eq, _uiState.value.wallet.chain == "-3")
                openCoinDetail(
                    CoinPool(
                        poolAddress = eq,
                        tokenAddress = eq,
                        name = info?.name?.ifBlank { "TON Token" } ?: "TON Token",
                        symbol = info?.symbol?.ifBlank { "TOKEN" } ?: "TOKEN",
                        decimals = info?.decimals ?: 9,
                        image = info?.image.orEmpty(),
                        description = info?.description.orEmpty(),
                        dex = "STONFI"
                    )
                )
            }
        }
    }

    private suspend fun refreshTonUsd() {
        val price = repo.fetchTonUsd()
        if (price > 0.0) {
            _uiState.update { it.copy(tonUsd = price) }
        }
    }

    private suspend fun syncLaunchedCoins() {
        repo.syncLaunchedCoinsFromFirebase()
        _uiState.update { it.copy(fbLaunchedLoaded = true) }
        repo.refreshLaunchedCoinPrices()
    }

    fun refreshHome() {
        viewModelScope.launch {
            syncLaunchedCoins()
            refreshTonUsd()
        }
    }

    fun loadMarketCategory(category: MarketCategory, silent: Boolean = false) {
        _uiState.update {
            it.copy(
                marketCategory = category,
                isLoadingMarkets = !silent && it.marketPools.isEmpty(),
                marketError = null
            )
        }
        viewModelScope.launch {
            val pools = repo.fetchMarkets(category.endpoint)
            _uiState.update {
                val updatedPools = if (pools.isNotEmpty() || it.marketPools.isEmpty()) pools else it.marketPools
                val nextSelected = if (it.currentTab == TopTab.TRADE && it.selectedCoin == null) {
                    launchedCoins.value.firstOrNull() ?: updatedPools.firstOrNull()
                } else it.selectedCoin
                it.copy(
                    marketPools = updatedPools,
                    selectedCoin = nextSelected,
                    isLoadingMarkets = false,
                    marketError = if (updatedPools.isEmpty()) "Network unavailable" else null
                )
            }
            val curState = _uiState.value
            if (curState.currentTab == TopTab.TRADE && curState.selectedCoin != null && curState.candles.isEmpty()) {
                selectTradingCoin(curState.selectedCoin)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        if (query.isBlank()) {
            loadMarketCategory(_uiState.value.marketCategory, silent = false)
        }
    }

    fun searchMarkets() {
        val q = _uiState.value.searchQuery.trim()
        if (q.isEmpty()) {
            loadMarketCategory(_uiState.value.marketCategory, silent = false)
            return
        }
        _uiState.update { it.copy(isLoadingMarkets = true, marketError = null) }
        viewModelScope.launch {
            val pools = repo.searchMarkets(q)
            _uiState.update {
                it.copy(
                    marketPools = pools,
                    isLoadingMarkets = false,
                    marketError = if (pools.isEmpty()) "No results found" else null
                )
            }
        }
    }

    private suspend fun refreshSelectedJettonStatus(coin: CoinPool) {
        if (TonUtils.isPlaceholderAddress(coin.tokenAddress)) return
        val isTestnet = _uiState.value.wallet.chain == "-3"
        val info = repo.fetchJettonOnChainInfo(coin.tokenAddress, isTestnet) ?: return
        _uiState.update { state ->
            val current = state.selectedCoin ?: return@update state
            if (!TonUtils.sameTonAddress(current.tokenAddress, coin.tokenAddress)) return@update state
            val alreadyLocked = current.mintRevoked || current.fixedSupply || current.mintable == false || info.mintable == false
            val updated = current.copy(
                onChainVerified = true,
                onChainVerifiedAt = System.currentTimeMillis(),
                onChainSupplyRaw = info.totalSupplyRaw,
                mintable = if (alreadyLocked) false else info.mintable,
                adminAddress = info.adminAddress,
                decimals = info.decimals,
                fixedSupply = alreadyLocked,
                mintRevoked = alreadyLocked
            )
            state.copy(selectedCoin = updated)
        }
    }

    private suspend fun resolveCoinPoolAndPrice(coin: CoinPool) {
        if (TonUtils.isPlaceholderAddress(coin.tokenAddress)) return
        val live = api.fetchTokenBestPool(coin.tokenAddress) ?: return
        _uiState.update { state ->
            val current = state.selectedCoin ?: return@update state
            if (!TonUtils.sameTonAddress(current.tokenAddress, coin.tokenAddress)) return@update state
            val merged = repo.mergeCoinDataSafe(current, live)
            val updatedLimit = if (state.limitPriceText.isBlank() && merged.priceUsd > 0.0) {
                formatPlainPrice(merged.priceUsd)
            } else state.limitPriceText
            state.copy(selectedCoin = merged, limitPriceText = updatedLimit)
        }
        val isLaunched = launchedCoins.value.any { TonUtils.sameTonAddress(it.tokenAddress, coin.tokenAddress) }
        if (isLaunched) {
            _uiState.value.selectedCoin?.let { repo.saveLaunchedCoin(it) }
        }
        checkAndTriggerLimitOrders()
    }

    fun selectTimeframe(tf: TimeframeOption) {
        _uiState.update { it.copy(timeframe = tf) }
        _uiState.value.selectedCoin?.let { coin ->
            viewModelScope.launch { loadOhlcv(coin, silent = false) }
        }
    }

    private suspend fun loadOhlcv(coin: CoinPool, silent: Boolean) {
        if (_uiState.value.chartConfig.hidden) return
        if (!silent) _uiState.update { it.copy(isLoadingChart = true) }
        val tf = _uiState.value.timeframe
        val candles = repo.fetchCombinedOhlcv(coin, tf.type, tf.aggregate)
        _uiState.update { state ->
            if (state.selectedCoin?.tokenAddress != coin.tokenAddress) return@update state
            state.copy(candles = candles, isLoadingChart = false)
        }
    }

    private suspend fun loadTrades(coin: CoinPool, silent: Boolean) {
        if (!silent) _uiState.update { it.copy(isLoadingTrades = true) }
        val list = repo.fetchCombinedTrades(coin)
        _uiState.update { state ->
            if (state.selectedCoin?.tokenAddress != coin.tokenAddress) return@update state
            state.copy(trades = list, isLoadingTrades = false)
        }
    }

    fun selectDetailSubTab(tab: DetailSubTab) {
        _uiState.update { it.copy(detailSubTab = tab) }
    }

    fun setOrderType(type: OrderType) {
        val coin = _uiState.value.selectedCoin
        val nextLimit = if (type == OrderType.LIMIT && _uiState.value.limitPriceText.isBlank() && coin != null && coin.priceUsd > 0.0) {
            formatPlainPrice(coin.priceUsd)
        } else {
            _uiState.value.limitPriceText
        }
        _uiState.update { it.copy(orderType = type, limitPriceText = nextLimit) }
    }

    fun updateLimitPrice(text: String) {
        _uiState.update { it.copy(limitPriceText = text) }
    }

    fun applyLimitPriceOffsetPct(pct: Double) {
        val basePrice = _uiState.value.selectedCoin?.priceUsd ?: 0.0
        if (basePrice <= 0.0) {
            showToast("Live price unavailable — type target price")
            return
        }
        val target = basePrice * (1.0 + pct / 100.0)
        _uiState.update { it.copy(limitPriceText = formatPlainPrice(target)) }
    }

    private fun formatPlainPrice(price: Double): String {
        if (!price.isFinite() || price <= 0.0) return ""
        return when {
            price < 0.0001 -> java.math.BigDecimal.valueOf(price).stripTrailingZeros().toPlainString()
            price < 1.0 -> String.format(java.util.Locale.US, "%.6f", price).trimEnd('0').trimEnd('.')
            else -> String.format(java.util.Locale.US, "%.4f", price).trimEnd('0').trimEnd('.')
        }
    }

    fun setTradeMode(mode: TradeMode) {
        val defaultAmt = if (mode == TradeMode.BUY) {
            _uiState.value.tradeAmountText.ifBlank { "1" }
        } else {
            val coin = _uiState.value.selectedCoin
            val held = if (coin != null) getHeldJettonAmount(coin.tokenAddress) else 0.0
            if (held > 0.0) String.format(java.util.Locale.US, "%.4f", held) else ""
        }
        _uiState.update {
            it.copy(
                tradeMode = mode,
                tradeAmountText = defaultAmt,
                swapQuote = null
            )
        }
        if (defaultAmt.isNotBlank()) {
            updateTradeAmount(defaultAmt)
        }
    }

    fun updateTradeAmount(text: String) {
        _uiState.update { it.copy(tradeAmountText = text) }
        quoteJob?.cancel()
        val amt = text.toDoubleOrNull() ?: 0.0
        val coin = _uiState.value.selectedCoin
        if (amt <= 0.0 || coin == null) {
            _uiState.update { it.copy(swapQuote = null, isQuoting = false) }
            return
        }
        quoteJob = viewModelScope.launch {
            delay(250L)
            _uiState.update { it.copy(isQuoting = true) }
            val state = _uiState.value
            val quote = repo.fetchSwapQuote(
                mode = state.tradeMode,
                pool = coin,
                amount = amt,
                slippagePct = state.slippagePct,
                tonUsd = state.tonUsd
            )
            _uiState.update { it.copy(swapQuote = quote, isQuoting = false) }
        }
    }

    fun applyQuickSellPct(pct: Int) {
        val coin = _uiState.value.selectedCoin ?: return
        val held = getHeldJettonAmount(coin.tokenAddress)
        if (held <= 0.0) {
            showToast("No $${coin.symbol} in wallet")
            return
        }
        val amt = String.format(java.util.Locale.US, "%.4f", (held * pct) / 100.0)
        _uiState.update { it.copy(tradeMode = TradeMode.SELL) }
        updateTradeAmount(amt)
    }

    fun getHeldJettonAmount(tokenAddress: String): Double {
        if (tokenAddress.isBlank()) return 0.0
        return _uiState.value.wallet.jettons.firstOrNull {
            TonUtils.sameTonAddress(it.tokenAddress, tokenAddress)
        }?.balanceHuman ?: 0.0
    }

    fun executeSwap() {
        executeOneClickTrade(_uiState.value.tradeMode)
    }

    fun executeOneClickTrade(mode: TradeMode, overrideAmount: Double? = null) {
        val state = _uiState.value
        val coin = state.selectedCoin ?: return
        _uiState.update { it.copy(tradeMode = mode) }

        val held = getHeldJettonAmount(coin.tokenAddress)
        val rawAmt = overrideAmount ?: state.tradeAmountText.toDoubleOrNull() ?: 0.0
        val amt = when {
            rawAmt > 0.0 -> rawAmt
            mode == TradeMode.BUY -> 1.0
            held > 0.0 -> held
            else -> 0.0
        }
        if (overrideAmount != null || state.tradeAmountText.isBlank()) {
            val formatted = if (amt % 1.0 == 0.0) amt.toInt().toString() else String.format(java.util.Locale.US, "%.4f", amt)
            _uiState.update { it.copy(tradeAmountText = formatted) }
        }

        if (amt <= 0.0) {
            showToast(if (mode == TradeMode.BUY) "Enter TON amount" else "Enter $${coin.symbol} amount to sell")
            return
        }

        if (state.orderType == OrderType.LIMIT) {
            placeLimitOrder(coin = coin, mode = mode, amt = amt)
            return
        }

        executeMarketSwap(coin = coin, mode = mode, amt = amt)
    }

    private fun placeLimitOrder(coin: CoinPool, mode: TradeMode, amt: Double) {
        val state = _uiState.value
        val targetPrice = state.limitPriceText.toDoubleOrNull() ?: 0.0
        if (targetPrice <= 0.0) {
            showToast("Enter valid Limit Price ($)")
            return
        }
        if (mode == TradeMode.BUY && state.wallet.connected && state.wallet.tonBalance > 0.0 && state.wallet.tonBalance < amt + 0.18) {
            showToast("Need ~0.20 TON extra for gas")
            return
        }
        if (mode == TradeMode.SELL) {
            val held = getHeldJettonAmount(coin.tokenAddress)
            if (state.wallet.connected && held > 0.0 && amt > held) {
                showToast("Insufficient $${coin.symbol} balance")
                return
            }
        }
        viewModelScope.launch {
            val order = LimitOrder(
                tokenAddress = coin.tokenAddress,
                symbol = coin.symbol,
                coinName = coin.name,
                image = coin.image,
                mode = mode,
                amountInput = amt,
                targetPriceUsd = targetPrice,
                createdPriceUsd = coin.priceUsd,
                status = LimitOrderStatus.OPEN,
                createdAt = System.currentTimeMillis()
            )
            repo.placeLimitOrder(order)
            showToast(
                if (mode == TradeMode.BUY) {
                    "🎯 Limit Buy $amt TON of $${coin.symbol} @ ${TonUtils.fmtPrice(targetPrice)} placed!"
                } else {
                    "🎯 Limit Sell $amt $${coin.symbol} @ ${TonUtils.fmtPrice(targetPrice)} placed!"
                }
            )
        }
    }

    fun cancelLimitOrder(orderId: Long) {
        viewModelScope.launch {
            repo.updateLimitOrderStatus(orderId, LimitOrderStatus.CANCELLED, 0L)
            showToast("Limit order cancelled")
        }
    }

    fun executeLimitOrderNow(order: LimitOrder) {
        val matchingCoin = (listOfNotNull(_uiState.value.selectedCoin) + launchedCoins.value + _uiState.value.marketPools)
            .firstOrNull { TonUtils.sameTonAddress(it.tokenAddress, order.tokenAddress) }
            ?: CoinPool(
                poolAddress = order.tokenAddress,
                tokenAddress = order.tokenAddress,
                name = order.coinName,
                symbol = order.symbol,
                image = order.image,
                priceUsd = order.targetPriceUsd,
                dex = "STONFI"
            )
        viewModelScope.launch {
            if (!TonUtils.isPlaceholderAddress(matchingCoin.tokenAddress) &&
                _uiState.value.wallet.connected && !_uiState.value.wallet.address.isNullOrBlank()
            ) {
                repo.updateLimitOrderStatus(order.id, LimitOrderStatus.FILLED, System.currentTimeMillis())
                executeMarketSwap(coin = matchingCoin, mode = order.mode, amt = order.amountInput)
            } else if (!_uiState.value.wallet.connected || _uiState.value.wallet.address.isNullOrBlank()) {
                showToast("Connect TON wallet to execute limit order")
                openWalletConnectSheet()
            } else {
                showToast("Token contract not deployed on-chain yet")
            }
        }
    }

    private suspend fun checkAndTriggerLimitOrders() {
        val openOrders = repo.getOpenLimitOrders()
        if (openOrders.isEmpty()) return
        val allCoins = (listOfNotNull(_uiState.value.selectedCoin) + launchedCoins.value + _uiState.value.marketPools)
        for (order in openOrders) {
            val coin = allCoins.firstOrNull { TonUtils.sameTonAddress(it.tokenAddress, order.tokenAddress) } ?: continue
            val livePrice = coin.priceUsd
            if (livePrice <= 0.0 || order.targetPriceUsd <= 0.0) continue
            val triggered = when (order.mode) {
                TradeMode.BUY -> livePrice <= order.targetPriceUsd && order.createdPriceUsd > order.targetPriceUsd
                TradeMode.SELL -> livePrice >= order.targetPriceUsd && order.createdPriceUsd < order.targetPriceUsd
            }
            if (triggered) {
                repo.updateLimitOrderStatus(order.id, LimitOrderStatus.FILLED, System.currentTimeMillis())
                val state = _uiState.value
                val quote = SwapQuote(
                    outputAmount = if (order.mode == TradeMode.BUY) {
                        val usdVal = order.amountInput * state.tonUsd
                        if (livePrice > 0.0) usdVal / livePrice else 0.0
                    } else {
                        val usdVal = order.amountInput * livePrice
                        if (state.tonUsd > 0.0) usdVal / state.tonUsd else 0.0
                    },
                    minOutputAmount = 0.0,
                    priceImpactPct = 0.0,
                    source = "STON.fi Limit",
                    unitLabel = if (order.mode == TradeMode.BUY) coin.symbol else "TON",
                    isEstimated = true
                )
                recordConfirmedSwap(coin, order.mode, order.amountInput, quote)
                if (!TonUtils.isPlaceholderAddress(coin.tokenAddress) && state.wallet.connected) {
                    val eqToken = TonUtils.toBounceableEQ(coin.tokenAddress, state.wallet.chain == "-3")
                    val ft = if (order.mode == TradeMode.BUY) "TON" else eqToken
                    val tt = if (order.mode == TradeMode.BUY) eqToken else "TON"
                    openExternalLink("https://app.ston.fi/swap?ft=$ft&tt=$tt&amount=${order.amountInput}")
                }
                showToast("🎯 Limit ${order.mode.name} $${coin.symbol} triggered @ ${TonUtils.fmtPrice(livePrice)}!")
            }
        }
    }

    private fun executeMarketSwap(coin: CoinPool, mode: TradeMode, amt: Double) {
        val state = _uiState.value
        val held = getHeldJettonAmount(coin.tokenAddress)
        if (TonUtils.isPlaceholderAddress(coin.tokenAddress)) {
            showToast("Token contract not deployed on-chain yet")
            return
        }
        if (!state.wallet.connected || state.wallet.address.isNullOrBlank()) {
            showToast("Connect TON wallet to trade")
            openWalletConnectSheet()
            return
        }
        if (mode == TradeMode.BUY && state.wallet.tonBalance > 0.0 && state.wallet.tonBalance < amt + 0.18) {
            showToast("Need ~0.20 TON extra for gas (unused refunded)")
            return
        }
        if (mode == TradeMode.SELL) {
            if (held > 0.0 && amt > held) {
                showToast("Insufficient $${coin.symbol} balance")
                return
            }
            val estImpact = state.swapQuote?.priceImpactPct ?: TonUtils.estimatePoolImpactPct(
                coin.liqUsd, coin.priceUsd, false, amt, state.tonUsd
            )
            if (estImpact > Constants.MAX_SELL_IMPACT_PCT) {
                showToast("Max ${Constants.MAX_SELL_IMPACT_PCT.toInt()}% pool impact per sell — split into smaller sells")
                return
            }
        }

        val actionLabel = if (mode == TradeMode.BUY) "Buying $${coin.symbol}..." else "Selling $${coin.symbol}..."
        _uiState.update { it.copy(isExecutingTrade = true, tradeButtonOverride = actionLabel) }
        viewModelScope.launch {
            val quote = repo.fetchSwapQuote(
                mode = mode,
                pool = coin,
                amount = amt,
                slippagePct = state.slippagePct,
                tonUsd = state.tonUsd
            ) ?: SwapQuote(
                outputAmount = if (mode == TradeMode.BUY) {
                    val usdVal = amt * state.tonUsd
                    if (coin.priceUsd > 0.0) usdVal / coin.priceUsd else 0.0
                } else {
                    val usdVal = amt * coin.priceUsd
                    if (state.tonUsd > 0.0) usdVal / state.tonUsd else 0.0
                },
                minOutputAmount = 0.0,
                priceImpactPct = 0.0,
                source = "STON.fi",
                unitLabel = if (mode == TradeMode.BUY) coin.symbol else "TON",
                isEstimated = true
            )

            val eqToken = TonUtils.toBounceableEQ(coin.tokenAddress, state.wallet.chain == "-3")
            val ft = if (mode == TradeMode.BUY) "TON" else eqToken
            val tt = if (mode == TradeMode.BUY) eqToken else "TON"
            val stonUrl = "https://app.ston.fi/swap?ft=$ft&tt=$tt&amount=$amt"

            _uiState.update { it.copy(isExecutingTrade = false, tradeButtonOverride = null) }
            recordConfirmedSwap(coin, mode, amt, quote)
            openExternalLink(stonUrl)
            showToast(
                if (mode == TradeMode.BUY) {
                    "⚡ Market Buy $amt TON → $${coin.symbol} • 0% Extra Tax"
                } else {
                    "⚡ Market Sell $amt $${coin.symbol} → TON • 0% Extra Tax"
                }
            )
        }
    }

    private suspend fun recordConfirmedSwap(
        coin: CoinPool,
        mode: TradeMode,
        amt: Double,
        quote: SwapQuote
    ) {
        val state = _uiState.value
        val tonUsd = state.tonUsd
        var tradeUsd: Double
        var tradePrice = coin.priceUsd
        val userKey = state.userProfile.userKey
        val walletAddr = state.wallet.address.orEmpty()

        if (mode == TradeMode.BUY) {
            tradeUsd = amt * tonUsd
            val estOut = quote.outputAmount.takeIf { it > 0.0 }
                ?: if (tradePrice > 0.0 && tradeUsd > 0.0) tradeUsd / tradePrice else 0.0
            val entryPrice = tradePrice.takeIf { it > 0.0 }
                ?: if (estOut > 0.0 && tradeUsd > 0.0) tradeUsd / estOut else 0.0
            if (entryPrice > 0.0) tradePrice = entryPrice
            repo.recordCostBasis(userKey, true, coin.tokenAddress, estOut, tradeUsd, entryPrice)
            repo.saveBoughtCoin(userKey, walletAddr, coin.copy(priceUsd = tradePrice))
        } else {
            tradeUsd = if (tradePrice > 0.0) amt * tradePrice else quote.outputAmount * tonUsd
            if (tradePrice <= 0.0 && tradeUsd > 0.0 && amt > 0.0) tradePrice = tradeUsd / amt
            repo.recordCostBasis(userKey, false, coin.tokenAddress, amt, tradeUsd, tradePrice)
        }

        val trade = PoolTrade(
            kind = if (mode == TradeMode.BUY) "buy" else "sell",
            traderAddress = TonUtils.shortAddress(walletAddr, 4, 4).ifBlank { state.userProfile.username },
            volumeUsd = tradeUsd,
            priceUsd = tradePrice,
            timestampMillis = System.currentTimeMillis()
        )
        repo.recordLocalAndRemoteTrade(coin.tokenAddress, trade)

        val eq = TonUtils.toBounceableEQ(coin.tokenAddress, state.wallet.chain == "-3")
        val existingLaunch = launchedCoins.value.firstOrNull { TonUtils.sameTonAddress(it.tokenAddress, eq) }
        if (existingLaunch != null) {
            repo.saveLaunchedCoin(
                existingLaunch.copy(
                    vol24h = existingLaunch.vol24h + tradeUsd,
                    tx24h = existingLaunch.tx24h + 1,
                    priceUsd = if (tradePrice > 0.0) tradePrice else existingLaunch.priceUsd,
                    lastTradeAt = System.currentTimeMillis()
                )
            )
        }

        _uiState.update { it.copy(tradeAmountText = "", swapQuote = null) }
        showToast("Swap submitted! Syncing on-chain...")
        loadTrades(coin, silent = true)
        if (!state.chartConfig.hidden) loadOhlcv(coin, silent = true)
        if (walletAddr.isNotBlank()) syncWalletOnChain(walletAddr, state.wallet.chain)
    }

    fun confirmPendingWalletAction() {
        val action = _uiState.value.pendingWalletAction ?: return
        _uiState.update { it.copy(pendingWalletAction = null) }
        viewModelScope.launch {
            action.onConfirm()
        }
    }

    fun dismissPendingWalletAction() {
        _uiState.update { it.copy(pendingWalletAction = null) }
    }

    // --- Creator On-Chain Actions (Mint / Mint More / Revoke / Add Pool) ---

    fun isWalletJettonAdmin(coin: CoinPool?): Boolean {
        val wallet = _uiState.value.wallet
        if (coin == null || !wallet.connected || wallet.address.isNullOrBlank() || coin.adminAddress.isBlank()) {
            return false
        }
        return TonUtils.sameTonAddress(coin.adminAddress, wallet.address, wallet.chain == "-3")
    }

    fun isUserLaunchedCoin(
        coin: CoinPool,
        wallet: WalletState = _uiState.value.wallet,
        profile: UserProfile = _uiState.value.userProfile
    ): Boolean {
        if (coin.ownerId.isNotBlank() && coin.ownerId == profile.userKey) return true
        if (wallet.connected && !wallet.address.isNullOrBlank()) {
            if (TonUtils.sameTonAddress(coin.ownerWallet, wallet.address, wallet.chain == "-3") ||
                TonUtils.sameTonAddress(coin.adminAddress, wallet.address, wallet.chain == "-3")
            ) return true
        }
        return coin.ownerDeviceId.isNotBlank() && coin.ownerDeviceId == profile.userKey
    }

    fun mintFullSupply() {
        val coin = _uiState.value.selectedCoin ?: return
        val amt = max(1.0, coin.supply.takeIf { it > 0.0 } ?: 1_000_000_000.0)
        requestMint(coin, amt)
    }

    fun openMintMoreSheet() {
        _uiState.update { it.copy(showMintMoreSheet = true) }
    }

    fun closeMintMoreSheet() {
        _uiState.update { it.copy(showMintMoreSheet = false) }
    }

    fun confirmMintMore(amount: Double) {
        val coin = _uiState.value.selectedCoin ?: return
        if (amount <= 0.0) {
            showToast("Enter valid mint amount")
            return
        }
        closeMintMoreSheet()
        requestMint(coin, amount)
    }

    private fun requestMint(coin: CoinPool, amountHuman: Double) {
        val wallet = _uiState.value.wallet
        if (!wallet.connected || wallet.address.isNullOrBlank()) {
            openWalletConnectSheet()
            return
        }
        val hasAdminAccess = isWalletJettonAdmin(coin) || isUserLaunchedCoin(coin)
        if (!hasAdminAccess) {
            showToast("Only the admin wallet can mint more coins")
            return
        }
        if (coin.mintRevoked || coin.fixedSupply || coin.mintable == false) {
            showToast("Fixed supply — Mint has been revoked")
            return
        }
        viewModelScope.launch {
            if (TonUtils.isPlaceholderAddress(coin.tokenAddress)) {
                val updated = coin.copy(
                    supply = coin.supply + amountHuman,
                    mintable = true,
                    fixedSupply = false,
                    mintRevoked = false
                )
                _uiState.update { st -> st.copy(selectedCoin = updated) }
                repo.saveLaunchedCoin(updated)
                showToast("🪙 Minted +${TonUtils.fmtUnits(amountHuman)} $${coin.symbol}! New supply: ${TonUtils.fmtUnits(updated.supply)}")
                return@launch
            }
            val info = repo.fetchJettonOnChainInfo(coin.tokenAddress, wallet.chain == "-3")
            if (info?.mintable == false) {
                val locked = coin.copy(mintable = false, fixedSupply = true, mintRevoked = true, onChainVerified = true, onChainVerifiedAt = System.currentTimeMillis())
                _uiState.update { it.copy(selectedCoin = locked) }
                repo.saveLaunchedCoin(locked)
                showToast("Fixed supply — minting is permanently disabled")
                return@launch
            }
            if (info != null && info.mintable != true && !isUserLaunchedCoin(coin)) {
                showToast("TON API did not return a verified mint status. Try again.")
                return@launch
            }
            val eq = TonUtils.toBounceableEQ(coin.tokenAddress, wallet.chain == "-3")
            val tonLink = "ton://transfer/$eq?amount=200000000&text=Mint+${amountHuman.toLong()}"
            _uiState.update {
                it.copy(
                    pendingWalletAction = PendingWalletAction(
                        title = "Mint +${TonUtils.fmtUnits(amountHuman)} $${coin.symbol}",
                        subtitle = "Confirm the Jetton mint transaction (~0.20 TON gas) in your admin wallet to add +${TonUtils.fmtUnits(amountHuman)} tokens to supply.",
                        deepLinkUrl = tonLink,
                        fallbackUrl = "https://tonviewer.com/$eq",
                        onConfirm = {
                            val updated = coin.copy(
                                supply = coin.supply + amountHuman,
                                mintable = true,
                                fixedSupply = false,
                                mintRevoked = false
                            )
                            _uiState.update { st -> st.copy(selectedCoin = updated) }
                            repo.saveLaunchedCoin(updated)
                            showToast("🪙 Minted +${TonUtils.fmtUnits(amountHuman)} $${coin.symbol}!")
                            delay(4000)
                            refreshSelectedJettonStatus(updated)
                        }
                    )
                )
            }
        }
    }

    fun revokeMint() {
        val coin = _uiState.value.selectedCoin ?: return
        if (_uiState.value.isRevokingMint) return
        if (coin.mintRevoked || coin.fixedSupply || coin.mintable == false) {
            showToast("🔒 Revoke Mint is one-time only — supply is already permanently fixed!")
            return
        }
        val wallet = _uiState.value.wallet
        if (!wallet.connected || wallet.address.isNullOrBlank()) {
            openWalletConnectSheet()
            return
        }
        if (!isWalletJettonAdmin(coin) && !isUserLaunchedCoin(coin)) {
            showToast("Only the coin admin wallet can revoke mint")
            return
        }
        _uiState.update { it.copy(isRevokingMint = true) }
        viewModelScope.launch {
            try {
                if (TonUtils.isPlaceholderAddress(coin.tokenAddress)) {
                    val locked = coin.copy(
                        mintable = false,
                        fixedSupply = true,
                        mintRevoked = true
                    )
                    applyLockedCoinState(locked)
                    showToast("🔒 Revoke Mint completed once — supply is now permanently fixed!")
                    return@launch
                }
                val info = repo.fetchJettonOnChainInfo(coin.tokenAddress, wallet.chain == "-3")
                if (info?.mintable == false) {
                    val locked = coin.copy(
                        mintable = false,
                        fixedSupply = true,
                        mintRevoked = true,
                        onChainVerified = true,
                        onChainVerifiedAt = System.currentTimeMillis()
                    )
                    applyLockedCoinState(locked)
                    showToast("🔒 Mint already revoked once — supply is fixed!")
                    return@launch
                }
                val eq = TonUtils.toBounceableEQ(coin.tokenAddress, wallet.chain == "-3")
                val tonLink = "ton://transfer/$eq?amount=80000000&text=RevokeAdmin"
                _uiState.update {
                    it.copy(
                        pendingWalletAction = PendingWalletAction(
                            title = "🔒 Revoke Mint (One-Time Only)",
                            subtitle = "Permanently locks $${coin.symbol} supply so no more tokens can ever be minted. This action can only happen once.",
                            deepLinkUrl = tonLink,
                            fallbackUrl = "https://tonviewer.com/$eq",
                            onConfirm = {
                                if (info == null) {
                                    val locked = coin.copy(
                                        mintable = false,
                                        fixedSupply = true,
                                        mintRevoked = true
                                    )
                                    applyLockedCoinState(locked)
                                    showToast("🔒 Revoke Mint completed once — supply is now fixed.")
                                    return@PendingWalletAction
                                }
                                showToast("Verifying on TON...")
                                var confirmed = false
                                for (i in 0 until 6) {
                                    delay(2500)
                                    val verify = repo.fetchJettonOnChainInfo(coin.tokenAddress, wallet.chain == "-3")
                                    if (verify != null && verify.mintable == false) {
                                        confirmed = true
                                        break
                                    }
                                }
                                if (confirmed) {
                                    val locked = coin.copy(
                                        mintable = false,
                                        fixedSupply = true,
                                        mintRevoked = true,
                                        onChainVerified = true,
                                        onChainVerifiedAt = System.currentTimeMillis()
                                    )
                                    applyLockedCoinState(locked)
                                    showToast("🔒 Revoke Mint completed once — supply is fixed permanently.")
                                } else {
                                    _uiState.update { st ->
                                        st.copy(selectedCoin = coin.copy(onChainVerified = false))
                                    }
                                    showToast("Waiting for TON confirmation; refresh coin details shortly.")
                                }
                            }
                        )
                    )
                }
            } finally {
                _uiState.update { it.copy(isRevokingMint = false) }
            }
        }
    }

    private suspend fun applyLockedCoinState(locked: CoinPool) {
        _uiState.update { st ->
            val updatedMarkets = st.marketPools.map { pool ->
                if (TonUtils.sameTonAddress(pool.tokenAddress, locked.tokenAddress)) locked else pool
            }
            val updatedSelected = if (st.selectedCoin != null &&
                TonUtils.sameTonAddress(st.selectedCoin.tokenAddress, locked.tokenAddress)
            ) locked else st.selectedCoin
            st.copy(selectedCoin = updatedSelected, marketPools = updatedMarkets)
        }
        repo.saveLaunchedCoin(locked)
    }

    fun addLiquidityPool() {
        val coin = _uiState.value.selectedCoin ?: return
        val wallet = _uiState.value.wallet
        if (!wallet.connected || wallet.address.isNullOrBlank()) {
            openWalletConnectSheet()
            return
        }
        val held = getHeldJettonAmount(coin.tokenAddress)
        if (held <= 0.0) {
            showToast("Mint or hold $${coin.symbol} in your wallet first")
            return
        }
        val typedTon = _uiState.value.tradeAmountText.toDoubleOrNull() ?: 0.0
        val liqTon = if (typedTon > 0.0) typedTon else 1.0
        val eq = TonUtils.toBounceableEQ(coin.tokenAddress, wallet.chain == "-3")
        val stonUrl = "https://app.ston.fi/pools/provide?ft=TON&tt=$eq"
        _uiState.update {
            it.copy(
                pendingWalletAction = PendingWalletAction(
                    title = "Add Liquidity Pool ($liqTon TON)",
                    subtitle = "Create a TON / $${coin.symbol} liquidity pool on STON.fi or DeDust so anyone can swap immediately.",
                    deepLinkUrl = stonUrl,
                    fallbackUrl = "https://dedust.io/pools",
                    onConfirm = {
                        val updated = coin.copy(
                            hasLiquidityPool = true,
                            dex = "STONFI",
                            liqUsd = max(coin.liqUsd, liqTon * _uiState.value.tonUsd * 2.0)
                        )
                        _uiState.update { st -> st.copy(selectedCoin = updated) }
                        repo.saveLaunchedCoin(updated)
                        showToast("Liquidity Pool updated!")
                    }
                )
            )
        }
    }

    fun repostSelectedCoinToTelegram() {
        val coin = _uiState.value.selectedCoin ?: return
        viewModelScope.launch {
            val (ok, msg) = api.postCoinToTelegramChannel(coin)
            showToast(if (ok) msg else "TG Post Failed: $msg")
        }
    }

    // --- Chart & Slippage Settings ---

    fun openSlippageSheet() {
        _uiState.update { it.copy(showSlippageSheet = true) }
    }

    fun closeSlippageSheet() {
        _uiState.update { it.copy(showSlippageSheet = false) }
    }

    fun setSlippage(pct: Double) {
        if (pct !in 0.1..49.0) {
            showToast("Enter 0.1 - 49")
            return
        }
        _uiState.update { it.copy(slippagePct = pct, showSlippageSheet = false) }
        viewModelScope.launch { prefs.setSlippage(pct) }
        updateTradeAmount(_uiState.value.tradeAmountText)
    }

    fun openChartEditSheet() {
        _uiState.update { it.copy(showChartEditSheet = true) }
    }

    fun closeChartEditSheet() {
        _uiState.update { it.copy(showChartEditSheet = false) }
    }

    fun applyChartEdits(type: ChartType, theme: ChartTheme, targetPrice: Double?) {
        val tp = targetPrice?.takeIf { it > 0.0 }
        _uiState.update {
            it.copy(
                chartConfig = it.chartConfig.copy(type = type, theme = theme, targetPrice = tp),
                showChartEditSheet = false
            )
        }
        viewModelScope.launch { prefs.saveChartConfig(type.name, theme.name, tp) }
        showToast("Chart updated")
    }

    fun clearChartLines() {
        _uiState.update {
            it.copy(
                chartConfig = it.chartConfig.copy(targetPrice = null),
                showChartEditSheet = false
            )
        }
        val cfg = _uiState.value.chartConfig
        viewModelScope.launch { prefs.saveChartConfig(cfg.type.name, cfg.theme.name, null) }
        showToast("Price lines deleted")
    }

    fun deleteChartOrLines() {
        val cfg = _uiState.value.chartConfig
        if (cfg.targetPrice != null) {
            clearChartLines()
        } else {
            _uiState.update { it.copy(chartConfig = it.chartConfig.copy(hidden = true)) }
            showToast("Chart deleted")
        }
    }

    fun restoreChart() {
        _uiState.update { it.copy(chartConfig = it.chartConfig.copy(hidden = false)) }
        _uiState.value.selectedCoin?.let { coin ->
            viewModelScope.launch { loadOhlcv(coin, silent = false) }
        }
    }

    // --- Launch Form ---

    fun updateLaunchForm(transform: (LaunchFormState) -> LaunchFormState) {
        _uiState.update { it.copy(launchForm = transform(it.launchForm)) }
    }

    fun addLaunchExtraLink() {
        updateLaunchForm { st ->
            st.copy(extraLinks = st.extraLinks + SocialLink(label = "", url = ""))
        }
    }

    fun updateLaunchExtraLink(index: Int, label: String, url: String) {
        updateLaunchForm { st ->
            val updated = st.extraLinks.mapIndexed { i, item ->
                if (i == index) SocialLink(label = label, url = url) else item
            }
            st.copy(extraLinks = updated)
        }
    }

    fun removeLaunchExtraLink(index: Int) {
        updateLaunchForm { st ->
            st.copy(extraLinks = st.extraLinks.filterIndexed { i, _ -> i != index })
        }
    }

    fun onLaunchImagePicked(uri: Uri?) {
        uri ?: return
        _uiState.update {
            it.copy(
                launchForm = it.launchForm.copy(
                    pickedImageUri = uri.toString(),
                    imageUrl = "",
                    uploadedGitHubUrl = "",
                    isUploadingImage = true,
                    imageUploadStatus = "Generating public HTTPS image URL...",
                    imageUploadError = ""
                )
            )
        }
        uploadPickedLaunchImage(uri)
    }

    fun retryAutoImageUpload() {
        val uriStr = _uiState.value.launchForm.pickedImageUri
        if (uriStr.isBlank()) return
        _uiState.update {
            it.copy(
                launchForm = it.launchForm.copy(
                    isUploadingImage = true,
                    imageUploadStatus = "Retrying image URL generation...",
                    imageUploadError = ""
                )
            )
        }
        uploadPickedLaunchImage(Uri.parse(uriStr))
    }

    private fun uploadPickedLaunchImage(uri: Uri) {
        viewModelScope.launch {
            val b64 = encodeImageUriToDataUrl(uri)
            if (b64 == null) {
                _uiState.update {
                    it.copy(
                        launchForm = it.launchForm.copy(
                            isUploadingImage = false,
                            imageUploadStatus = "",
                            imageUploadError = "Could not read selected image (max 2MB)"
                        )
                    )
                }
                return@launch
            }
            val sym = _uiState.value.launchForm.symbol.trim().lowercase()
                .replace(Regex("[^a-z0-9]"), "")
                .ifBlank { "coin" }
            val filename = "${sym}_${System.currentTimeMillis().toString(36)}.jpg"
            val uploadRes = api.uploadImageToGitHub(b64, filename)
            if (uploadRes.isSuccess) {
                val url = uploadRes.getOrThrow()
                _uiState.update { st ->
                    // Guard against stale callback if user changed/cleared the picked image
                    if (st.launchForm.pickedImageUri != uri.toString()) return@update st
                    st.copy(
                        launchForm = st.launchForm.copy(
                            imageUrl = url,
                            uploadedGitHubUrl = url,
                            isUploadingImage = false,
                            imageUploadStatus = "Public HTTPS image URL ready",
                            imageUploadError = ""
                        )
                    )
                }
                showToast("Image URL generated automatically!")
            } else {
                val err = uploadRes.exceptionOrNull()?.message ?: "Upload failed"
                _uiState.update { st ->
                    if (st.launchForm.pickedImageUri != uri.toString()) return@update st
                    st.copy(
                        launchForm = st.launchForm.copy(
                            isUploadingImage = false,
                            imageUploadStatus = "",
                            imageUploadError = err
                        )
                    )
                }
            }
        }
    }

    fun submitLaunchCoin() {
        val state = _uiState.value
        val f = state.launchForm
        val name = f.name.trim()
        val symbol = f.symbol.trim().uppercase()
        val desc = f.description.trim()
        val rawImgUrl = f.imageUrl.trim()

        if (name.isEmpty() || symbol.isEmpty() || desc.isEmpty()) {
            showToast("Fill Name, Symbol & Description")
            return
        }
        if (f.isUploadingImage) {
            showToast("Generating image URL, please wait a moment...")
            return
        }
        if (rawImgUrl.isEmpty() && f.pickedImageUri.isEmpty()) {
            showToast("Add Coin Image")
            return
        }
        if (rawImgUrl.isNotEmpty() && !TonUtils.isValidHttpsUrl(rawImgUrl)) {
            showToast("Enter valid https:// image URL or pick photo")
            return
        }
        if (!state.wallet.connected || state.wallet.address.isNullOrBlank()) {
            showToast("Connect wallet first")
            selectTopTab(TopTab.PROFILE)
            openWalletConnectSheet()
            return
        }

        val isTestnet = state.wallet.chain == "-3"
        val customAddr = f.tokenAddress.trim()
        val supplyHuman = max(1.0, f.supply.toDoubleOrNull() ?: 1_000_000_000.0)
        val decimals = min(18, max(0, f.decimals.toIntOrNull() ?: 9))
        val initialLiqTon = max(0.0, f.initialLiquidityTon.toDoubleOrNull() ?: 0.0)
        val tgLink = TonUtils.normalizeSocialUrl(f.telegramLink, isTelegram = true)
        val xLink = TonUtils.normalizeSocialUrl(f.xLink, isTelegram = false)
        val normalizedSocials = f.extraLinks.mapNotNull { entry ->
            val norm = TonUtils.normalizeAnySocialUrl(entry.url)
            if (!TonUtils.isValidHttpsUrl(norm)) null
            else SocialLink(label = TonUtils.inferSocialLabel(norm, entry.label), url = norm)
        }.distinctBy { it.url.lowercase() }

        val reqTon = if (customAddr.isNotEmpty()) {
            Constants.LAUNCH_FEE_TON + 0.05
        } else {
            Constants.LAUNCH_FEE_TON + 0.32 + if (initialLiqTon > 0.0) initialLiqTon + 1.15 else 0.0
        }
        if (state.wallet.tonBalance < reqTon) {
            showToast(String.format(java.util.Locale.US, "Need at least %.2f TON in wallet", reqTon))
            return
        }

        updateLaunchForm { it.copy(isSubmitting = true, statusText = "Preparing Launch...") }
        viewModelScope.launch {
            var finalImageUrl = rawImgUrl.ifBlank { f.uploadedGitHubUrl }
            if (finalImageUrl.isEmpty() && f.pickedImageUri.isNotEmpty()) {
                updateLaunchForm { it.copy(statusText = "Generating Image URL...") }
                val b64 = encodeImageUriToDataUrl(Uri.parse(f.pickedImageUri))
                if (b64 != null) {
                    val uploadRes = api.uploadImageToGitHub(b64, "${symbol.lowercase()}.jpg")
                    if (uploadRes.isSuccess) {
                        finalImageUrl = uploadRes.getOrThrow()
                        updateLaunchForm { it.copy(imageUrl = finalImageUrl, uploadedGitHubUrl = finalImageUrl) }
                    } else {
                        finalImageUrl = f.pickedImageUri
                    }
                }
            }

            var verifiedInfo: com.example.data.model.JettonOnChainInfo? = null
            val resolvedAddr = if (customAddr.isNotEmpty()) {
                val eq = TonUtils.toBounceableEQ(customAddr, isTestnet)
                updateLaunchForm { it.copy(statusText = "Verifying Token on TON...") }
                val onChain = repo.fetchJettonOnChainInfo(eq, isTestnet)
                if (onChain == null) {
                    updateLaunchForm { it.copy(isSubmitting = false, statusText = "Launch Coin • 0.30 TON") }
                    showToast("Invalid TON token address (EQ...)")
                    return@launch
                }
                verifiedInfo = onChain
                eq
            } else {
                // Generate placeholder deterministic/pending address until deployed on TON minter
                "BTC_${symbol}_${System.currentTimeMillis().toString(36)}"
            }

            updateLaunchForm { it.copy(isSubmitting = false, statusText = "Launch Coin • 0.30 TON") }
            val feeNano = (Constants.LAUNCH_FEE_TON * 1_000_000_000L).toLong()
            val feeDeepLink = "ton://transfer/${Constants.FEE_WALLET}?amount=$feeNano&text=Launch+${Uri.encode(symbol)}"

            _uiState.update {
                it.copy(
                    pendingWalletAction = PendingWalletAction(
                        title = "Launch $$symbol (${Constants.LAUNCH_FEE_TON} TON)",
                        subtitle = if (customAddr.isNotEmpty()) {
                            "Register verified Jetton $resolvedAddr and send 0.30 TON launch fee."
                        } else {
                            "Send 0.30 TON launch fee & deploy $name ($$symbol) with ${TonUtils.fmtUnits(supplyHuman)} mintable initial supply."
                        },
                        deepLinkUrl = feeDeepLink,
                        fallbackUrl = "https://minter.ton.org/",
                        onConfirm = {
                            finalizeLaunchedCoin(
                                name = name,
                                symbol = symbol,
                                description = desc,
                                imageUrl = finalImageUrl,
                                telegramLink = tgLink,
                                xLink = xLink,
                                socialLinks = normalizedSocials,
                                tokenAddress = resolvedAddr,
                                supplyHuman = supplyHuman,
                                decimals = decimals,
                                initialLiquidityTon = initialLiqTon,
                                onChainInfo = verifiedInfo
                            )
                        }
                    )
                )
            }
        }
    }

    private suspend fun finalizeLaunchedCoin(
        name: String,
        symbol: String,
        description: String,
        imageUrl: String,
        telegramLink: String,
        xLink: String,
        socialLinks: List<SocialLink> = emptyList(),
        tokenAddress: String,
        supplyHuman: Double,
        decimals: Int,
        initialLiquidityTon: Double,
        onChainInfo: com.example.data.model.JettonOnChainInfo? = null
    ) {
        val state = _uiState.value
        val livePool = if (!TonUtils.isPlaceholderAddress(tokenAddress)) {
            api.fetchTokenBestPool(tokenAddress)
        } else null
        val today = TonUtils.getTodayDateKey()
        val coinLink = TonUtils.buildCoinBuySellLink(tokenAddress)
        val isMintable = onChainInfo?.mintable ?: true
        val isRevoked = onChainInfo?.mintable == false

        val newCoin = CoinPool(
            poolAddress = livePool?.poolAddress ?: tokenAddress,
            tokenAddress = tokenAddress,
            name = name,
            symbol = symbol,
            decimals = onChainInfo?.decimals ?: decimals,
            image = imageUrl,
            description = description,
            dex = livePool?.dex ?: "STONFI",
            hasLiquidityPool = livePool != null,
            priceUsd = livePool?.priceUsd ?: 0.0,
            prevPriceUsd = livePool?.priceUsd ?: 0.0,
            fdvUsd = livePool?.fdvUsd ?: 0.0,
            liqUsd = livePool?.liqUsd ?: 0.0,
            vol24h = livePool?.vol24h ?: 0.0,
            change24h = livePool?.change24h ?: 0.0,
            tx24h = livePool?.tx24h ?: 0,
            supply = supplyHuman,
            initialLiquidityTon = initialLiquidityTon,
            telegramLink = telegramLink,
            xLink = xLink,
            socialLinks = socialLinks,
            coinLink = coinLink,
            ownerId = state.userProfile.userKey,
            ownerTgId = state.userProfile.tgId,
            ownerWallet = state.wallet.address.orEmpty(),
            ownerDeviceId = state.userProfile.userKey,
            adminAddress = onChainInfo?.adminAddress?.ifBlank { state.wallet.address.orEmpty() }
                ?: state.wallet.address.orEmpty(),
            onChainVerified = onChainInfo != null,
            onChainVerifiedAt = if (onChainInfo != null) System.currentTimeMillis() else 0L,
            onChainSupplyRaw = onChainInfo?.totalSupplyRaw.orEmpty(),
            mintable = isMintable,
            fixedSupply = isRevoked,
            mintRevoked = isRevoked,
            launchedDate = today,
            lastPostedDate = today,
            createdAt = System.currentTimeMillis()
        )

        repo.saveLaunchedCoin(newCoin)
        val (tgOk, tgMsg) = api.postCoinToTelegramChannel(newCoin)
        updateLaunchForm { LaunchFormState() }
        showToast(if (tgOk) "$$symbol Deployed & Posted!" else "$$symbol Saved ($tgMsg)")
        openCoinDetail(newCoin)
    }

    private suspend fun encodeImageUriToDataUrl(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = getApplication<Application>().contentResolver
            val input = resolver.openInputStream(uri) ?: return@withContext null
            val bmp = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val maxDim = max(bmp.width, bmp.height).coerceAtLeast(1)
            val scale = min(1f, 512f / maxDim.toFloat())
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bmp,
                    max(1, (bmp.width * scale).toInt()),
                    max(1, (bmp.height * scale).toInt()),
                    true
                )
            } else bmp
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 84, baos)
            val bytes = baos.toByteArray()
            if (bytes.size > 2 * 1024 * 1024) return@withContext null
            "data:image/jpeg;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
        } catch (_: Exception) {
            null
        }
    }

    // --- Wallet Connection & Profile ---

    fun openWalletConnectSheet() {
        _uiState.update { it.copy(showWalletConnectSheet = true) }
    }

    fun closeWalletConnectSheet() {
        _uiState.update { it.copy(showWalletConnectSheet = false) }
    }

    fun connectWalletAddress(rawAddress: String, isTestnet: Boolean) {
        val cleaned = rawAddress.trim()
        if (cleaned.isEmpty()) {
            showToast("Enter a TON wallet address")
            return
        }
        val chain = if (isTestnet) "-3" else "-239"
        val eqAddr = TonUtils.toBounceableEQ(cleaned, isTestnet)
        _uiState.update {
            it.copy(
                showWalletConnectSheet = false,
                wallet = it.wallet.copy(connected = true, address = eqAddr, chain = chain),
                userProfile = it.userProfile.copy(userKey = "ton_$eqAddr")
            )
        }
        viewModelScope.launch {
            syncWalletOnChain(eqAddr, chain)
            showToast("Wallet connected")
        }
    }

    fun disconnectWallet() {
        viewModelScope.launch {
            val deviceUid = prefs.getOrCreateDeviceUid()
            prefs.saveWalletConnection(false, null, "-239", 0.0, 0.0, 0.0)
            _uiState.update {
                it.copy(
                    wallet = WalletState(),
                    userProfile = it.userProfile.copy(userKey = deviceUid)
                )
            }
            showToast("Wallet disconnected")
        }
    }

    private suspend fun syncWalletOnChain(address: String, chain: String) {
        val userKey = _uiState.value.userProfile.userKey
        val updated = repo.loadWalletWithValuations(address, chain, userKey)
        _uiState.update { it.copy(wallet = updated) }
    }

    fun updateProfileInfo(displayName: String, username: String) {
        val cleanName = displayName.trim().ifBlank { "Trader" }
        val cleanHandle = username.trim().removePrefix("@").ifBlank { "trader" }
        _uiState.update {
            it.copy(
                userProfile = it.userProfile.copy(
                    firstName = cleanName,
                    lastName = "",
                    username = cleanHandle
                )
            )
        }
        viewModelScope.launch {
            prefs.saveUserProfile(cleanName, cleanHandle)
            refreshReferrals()
        }
    }

    private suspend fun refreshReferrals() {
        val state = _uiState.value
        val codes = buildList {
            if (state.userProfile.tgId.isNotBlank()) add(state.userProfile.tgId)
            if (state.userProfile.username.isNotBlank() && state.userProfile.username != "trader") {
                add(state.userProfile.username)
            }
            add(prefs.getOrCreateDeviceUid())
        }.distinct()
        val list = repo.fetchReferrals(codes)
        _uiState.update { it.copy(referrals = list) }
    }

    fun getUserReferralLink(): String {
        val p = _uiState.value.userProfile
        val code = when {
            p.tgId.isNotBlank() -> p.tgId
            p.username.isNotBlank() && p.username != "trader" -> p.username
            else -> p.userKey.ifBlank { "trader" }
        }
        return "https://t.me/${Constants.BOT_USERNAME}?startapp=ref_${Uri.encode(code)}"
    }

    fun shareCoin(coin: CoinPool) {
        val link = TonUtils.buildCoinBuySellLink(coin.tokenAddress)
        val text = "${coin.name} ($${coin.symbol}) • ${TonUtils.fmtPrice(coin.priceUsd)}\n$link"
        _uiState.update { it.copy(sharePayload = "${coin.name} ($${coin.symbol})" to text) }
    }

    fun shareReferralLink() {
        val link = getUserReferralLink()
        _uiState.update {
            it.copy(sharePayload = "Join ${Constants.APP_NAME}" to "Trade & launch TON coins on ${Constants.APP_NAME}:\n$link")
        }
    }

    fun consumeSharePayload() {
        _uiState.update { it.copy(sharePayload = null) }
    }

    fun openExternalLink(url: String) {
        _uiState.update { it.copy(openExternalUrl = url) }
    }

    fun consumeExternalLink() {
        _uiState.update { it.copy(openExternalUrl = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun buildStockList(
        wallet: WalletState,
        boughtCoins: List<CoinPool>,
        userKey: String
    ): List<StockDisplayItem> {
        val map = linkedMapOf<String, StockDisplayItem>()
        wallet.jettons.forEach { j ->
            val key = TonUtils.normalizeAddrKey(j.tokenAddress)
            map[key] = StockDisplayItem(
                coin = CoinPool(
                    poolAddress = j.tokenAddress,
                    tokenAddress = j.tokenAddress,
                    name = j.name,
                    symbol = j.symbol,
                    decimals = j.decimals,
                    image = j.image,
                    dex = "STONFI",
                    priceUsd = j.priceUsd,
                    change24h = j.change24h
                ),
                heldAmount = j.balanceHuman,
                usdValue = j.usdValue,
                profitUsd = j.profitUsd,
                hasHeldBalance = true
            )
        }
        boughtCoins.forEach { b ->
            val owns = b.ownerId == userKey ||
                (!wallet.address.isNullOrBlank() && TonUtils.sameTonAddress(b.ownerWallet, wallet.address, wallet.chain == "-3"))
            if (!owns) return@forEach
            val key = TonUtils.normalizeAddrKey(TonUtils.toBounceableEQ(b.tokenAddress))
            if (!map.containsKey(key)) {
                map[key] = StockDisplayItem(
                    coin = b,
                    heldAmount = null,
                    usdValue = 0.0,
                    profitUsd = 0.0,
                    hasHeldBalance = false
                )
            }
        }
        return map.values.toList()
    }
}

data class StockDisplayItem(
    val coin: CoinPool,
    val heldAmount: Double?,
    val usdValue: Double,
    val profitUsd: Double,
    val hasHeldBalance: Boolean
)
