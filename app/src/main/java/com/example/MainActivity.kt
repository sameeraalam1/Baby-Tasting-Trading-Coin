package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SubDestination
import com.example.data.model.TopTab
import com.example.data.model.TradeMode
import com.example.ui.TradingViewModel
import com.example.ui.components.AppHeader
import com.example.ui.components.ChartEditBottomSheet
import com.example.ui.components.IntroSplashOverlay
import com.example.ui.components.MintMoreBottomSheet
import com.example.ui.components.PendingWalletActionBottomSheet
import com.example.ui.components.SlippageBottomSheet
import com.example.ui.components.ToastBanner
import com.example.ui.components.WalletConnectBottomSheet
import com.example.ui.screens.CoinDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LaunchScreen
import com.example.ui.screens.MarketsScreen
import com.example.ui.screens.MyLaunchesScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferScreen
import com.example.ui.screens.StockScreen
import com.example.ui.screens.TradingScreen
import com.example.ui.theme.BabyTastingCoinTheme
import com.example.ui.theme.BgMidnight
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.BullishGreenDim
import com.example.ui.theme.TextMuted
import com.example.util.Constants
import com.example.util.TonUtils
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: TradingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        viewModel.handleDeepLink(intent?.data)
        setContent {
            BabyTastingCoinTheme {
                BabyTastingApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.handleDeepLink(intent.data)
    }
}

@Composable
fun BabyTastingApp(viewModel: TradingViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launchedCoins by viewModel.launchedCoins.collectAsStateWithLifecycle()
    val limitOrders by viewModel.limitOrders.collectAsStateWithLifecycle()
    val userLaunches by viewModel.userLaunches.collectAsStateWithLifecycle()
    val userStock by viewModel.userStock.collectAsStateWithLifecycle()

    LaunchedEffect(state.toastMessage) {
        if (!state.toastMessage.isNullOrBlank()) {
            delay(3200L)
            viewModel.consumeToast()
        }
    }

    LaunchedEffect(state.openExternalUrl) {
        val url = state.openExternalUrl ?: return@LaunchedEffect
        openUrlSafe(context, url, null)
        viewModel.consumeExternalLink()
    }

    LaunchedEffect(state.sharePayload) {
        val payload = state.sharePayload ?: return@LaunchedEffect
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, payload.first)
            putExtra(Intent.EXTRA_TEXT, payload.second)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, payload.first))
        }
        viewModel.consumeSharePayload()
    }

    val activeNavTab = when {
        state.subDestination == SubDestination.DETAIL -> TopTab.MARKETS
        state.subDestination in listOf(
            SubDestination.MY_LAUNCHES,
            SubDestination.STOCK,
            SubDestination.REFER,
            SubDestination.PRIVACY
        ) -> TopTab.PROFILE
        else -> state.currentTab
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMidnight)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = BgMidnight,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    AppHeader(
                        tonUsd = state.tonUsd,
                        tonBalance = state.wallet.tonBalance,
                        coinsProfitUsd = state.wallet.coinsProfitUsd,
                        onBrandClick = { viewModel.selectTopTab(TopTab.HOME) },
                        onStatsClick = { viewModel.selectTopTab(TopTab.PROFILE) }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = BorderSlate)
                            NavigationBar(
                                containerColor = BgMidnight.copy(alpha = 0.96f),
                                windowInsets = WindowInsets(0, 0, 0, 0),
                                modifier = Modifier.navigationBarsPadding()
                            ) {
                                NavItemData.entries.forEach { item ->
                                    val selected = activeNavTab == item.tab
                                    val isTradeCenter = item == NavItemData.TRADE
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTopTab(item.tab) },
                                        icon = {
                                            if (isTradeCenter) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (selected) BullishGreen else BullishGreenDim)
                                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = item.label,
                                                        tint = if (selected) com.example.ui.theme.OnBullishGreen else BullishGreen
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isTradeCenter || selected) FontWeight.ExtraBold else FontWeight.Bold
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = BullishGreen,
                                            selectedTextColor = BullishGreen,
                                            indicatorColor = if (isTradeCenter) Color.Transparent else BullishGreenDim,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = if (isTradeCenter) BullishGreen else TextMuted
                                        ),
                                        modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = BgMidnight,
                            modifier = Modifier
                                .fillMaxHeight()
                                .navigationBarsPadding()
                        ) {
                            NavItemData.entries.forEach { item ->
                                val selected = activeNavTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTopTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = BullishGreen,
                                        selectedTextColor = BullishGreen,
                                        indicatorColor = BullishGreenDim,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}")
                                )
                            }
                        }
                        VerticalDivider(color = BorderSlate)
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (state.subDestination) {
                            SubDestination.DETAIL -> {
                                val selected = state.selectedCoin
                                if (selected != null) {
                                    val isLaunchedByCommunity = launchedCoins.any {
                                        TonUtils.sameTonAddress(it.tokenAddress, selected.tokenAddress)
                                    }
                                    CoinDetailScreen(
                                        coin = selected,
                                        isLaunchedByCommunity = isLaunchedByCommunity,
                                        isCreator = viewModel.isUserLaunchedCoin(selected) || viewModel.isWalletJettonAdmin(selected),
                                        isAdmin = viewModel.isWalletJettonAdmin(selected),
                                        heldJettonAmount = viewModel.getHeldJettonAmount(selected.tokenAddress),
                                        slippagePct = state.slippagePct,
                                        timeframe = state.timeframe,
                                        chartConfig = state.chartConfig,
                                        candles = state.candles,
                                        isLoadingChart = state.isLoadingChart,
                                        tradeMode = state.tradeMode,
                                        tradeAmountText = state.tradeAmountText,
                                        orderType = state.orderType,
                                        limitPriceText = state.limitPriceText,
                                        coinLimitOrders = limitOrders.filter {
                                            TonUtils.sameTonAddress(it.tokenAddress, selected.tokenAddress)
                                        },
                                        swapQuote = state.swapQuote,
                                        isQuoting = state.isQuoting,
                                        isExecutingTrade = state.isExecutingTrade,
                                        tradeButtonOverride = state.tradeButtonOverride,
                                        detailSubTab = state.detailSubTab,
                                        trades = state.trades,
                                        isLoadingTrades = state.isLoadingTrades,
                                        onBack = { viewModel.navigateBack() },
                                        onRepostTg = { viewModel.repostSelectedCoinToTelegram() },
                                        onShare = { viewModel.shareCoin(selected) },
                                        onOpenSlippage = { viewModel.openSlippageSheet() },
                                        onCopyCA = {
                                            copyToClipboard(context, "Contract Address", selected.tokenAddress)
                                            viewModel.showToast("Copied")
                                        },
                                        onOpenUrl = { url -> viewModel.openExternalLink(url) },
                                        onSelectTimeframe = { tf -> viewModel.selectTimeframe(tf) },
                                        onOpenChartEdit = { viewModel.openChartEditSheet() },
                                        onDeleteChartOrLines = { viewModel.deleteChartOrLines() },
                                        onRestoreChart = { viewModel.restoreChart() },
                                        onSelectOrderType = { viewModel.setOrderType(it) },
                                        onLimitPriceChange = { viewModel.updateLimitPrice(it) },
                                        onLimitOffsetPct = { viewModel.applyLimitPriceOffsetPct(it) },
                                        onSetTradeMode = { m -> viewModel.setTradeMode(m) },
                                        onTradeAmountChange = { txt -> viewModel.updateTradeAmount(txt) },
                                        onQuickSellPct = { pct -> viewModel.applyQuickSellPct(pct) },
                                        onExecuteSwap = { viewModel.executeSwap() },
                                        onOneClickBuy = { viewModel.executeOneClickTrade(TradeMode.BUY) },
                                        onOneClickSell = { viewModel.executeOneClickTrade(TradeMode.SELL) },
                                        onFillLimitOrder = { viewModel.executeLimitOrderNow(it) },
                                        onCancelLimitOrder = { viewModel.cancelLimitOrder(it) },
                                        onMintFullSupply = { viewModel.mintFullSupply() },
                                        onOpenMintMore = { viewModel.openMintMoreSheet() },
                                        onAddLiquidityPool = { viewModel.addLiquidityPool() },
                                        onRevokeMint = { viewModel.revokeMint() },
                                        onSelectSubTab = { sub -> viewModel.selectDetailSubTab(sub) }
                                    )
                                }
                            }

                            SubDestination.MY_LAUNCHES -> {
                                MyLaunchesScreen(
                                    coins = userLaunches,
                                    onBack = { viewModel.navigateBack() },
                                    onCoinClick = { viewModel.openCoinDetail(it) }
                                )
                            }

                            SubDestination.STOCK -> {
                                StockScreen(
                                    items = userStock,
                                    wallet = state.wallet,
                                    onBack = { viewModel.navigateBack() },
                                    onItemClick = { viewModel.openStockCoin(it) }
                                )
                            }

                            SubDestination.REFER -> {
                                val refLink = viewModel.getUserReferralLink()
                                ReferScreen(
                                    referralLink = refLink,
                                    referrals = state.referrals,
                                    onBack = { viewModel.navigateBack() },
                                    onCopyLink = {
                                        copyToClipboard(context, "Referral Link", refLink)
                                        viewModel.showToast("Referral link copied")
                                    },
                                    onShareLink = { viewModel.shareReferralLink() }
                                )
                            }

                            SubDestination.PRIVACY -> {
                                PrivacyScreen(onBack = { viewModel.navigateBack() })
                            }

                            SubDestination.NONE -> {
                                when (state.currentTab) {
                                    TopTab.HOME -> HomeScreen(
                                        tonBalance = state.wallet.tonBalance,
                                        coinsProfitUsd = state.wallet.coinsProfitUsd,
                                        launchedCoins = launchedCoins,
                                        fbLoaded = state.fbLaunchedLoaded,
                                        onRefresh = { viewModel.refreshHome() },
                                        onCoinClick = { viewModel.openCoinDetail(it) }
                                    )

                                    TopTab.MARKETS -> MarketsScreen(
                                        pools = state.marketPools,
                                        selectedCategory = state.marketCategory,
                                        searchQuery = state.searchQuery,
                                        isLoading = state.isLoadingMarkets,
                                        errorMessage = state.marketError,
                                        onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                        onSearchSubmit = { viewModel.searchMarkets() },
                                        onSelectCategory = { viewModel.loadMarketCategory(it) },
                                        onPoolClick = { viewModel.openCoinDetail(it) }
                                    )

                                    TopTab.TRADE -> TradingScreen(
                                        selectedCoin = state.selectedCoin,
                                        launchedCoins = launchedCoins,
                                        marketPools = state.marketPools,
                                        tonBalance = state.wallet.tonBalance,
                                        heldJettonAmount = state.selectedCoin?.let {
                                            viewModel.getHeldJettonAmount(it.tokenAddress)
                                        } ?: 0.0,
                                        slippagePct = state.slippagePct,
                                        timeframe = state.timeframe,
                                        chartConfig = state.chartConfig,
                                        candles = state.candles,
                                        isLoadingChart = state.isLoadingChart,
                                        tradeMode = state.tradeMode,
                                        tradeAmountText = state.tradeAmountText,
                                        orderType = state.orderType,
                                        limitPriceText = state.limitPriceText,
                                        limitOrders = limitOrders,
                                        swapQuote = state.swapQuote,
                                        isQuoting = state.isQuoting,
                                        isExecutingTrade = state.isExecutingTrade,
                                        tradeButtonOverride = state.tradeButtonOverride,
                                        trades = state.trades,
                                        isLoadingTrades = state.isLoadingTrades,
                                        onSelectCoin = { viewModel.selectTradingCoin(it) },
                                        onOpenCoinDetail = { viewModel.openCoinDetail(it) },
                                        onOpenMarkets = { viewModel.selectTopTab(TopTab.MARKETS) },
                                        onOpenSlippage = { viewModel.openSlippageSheet() },
                                        onSelectTimeframe = { viewModel.selectTimeframe(it) },
                                        onOpenChartEdit = { viewModel.openChartEditSheet() },
                                        onDeleteChartOrLines = { viewModel.deleteChartOrLines() },
                                        onRestoreChart = { viewModel.restoreChart() },
                                        onSelectOrderType = { viewModel.setOrderType(it) },
                                        onLimitPriceChange = { viewModel.updateLimitPrice(it) },
                                        onLimitOffsetPct = { viewModel.applyLimitPriceOffsetPct(it) },
                                        onSetTradeMode = { viewModel.setTradeMode(it) },
                                        onTradeAmountChange = { viewModel.updateTradeAmount(it) },
                                        onQuickSellPct = { viewModel.applyQuickSellPct(it) },
                                        onOneClickBuy = { viewModel.executeOneClickTrade(TradeMode.BUY) },
                                        onOneClickSell = { viewModel.executeOneClickTrade(TradeMode.SELL) },
                                        onFillLimitOrder = { viewModel.executeLimitOrderNow(it) },
                                        onCancelLimitOrder = { viewModel.cancelLimitOrder(it) }
                                    )

                                    TopTab.LAUNCH -> LaunchScreen(
                                        form = state.launchForm,
                                        onUpdateForm = { viewModel.updateLaunchForm(it) },
                                        onImagePicked = { viewModel.onLaunchImagePicked(it) },
                                        onSubmitLaunch = { viewModel.submitLaunchCoin() }
                                    )

                                    TopTab.PROFILE -> ProfileScreen(
                                        userProfile = state.userProfile,
                                        wallet = state.wallet,
                                        tonUsd = state.tonUsd,
                                        onOpenWalletConnect = { viewModel.openWalletConnectSheet() },
                                        onDisconnectWallet = { viewModel.disconnectWallet() },
                                        onJoinChannel = { viewModel.openExternalLink(Constants.CHANNEL_LINK) },
                                        onOpenSub = { viewModel.openProfileSub(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Sheets & Modals
        if (state.showWalletConnectSheet) {
            WalletConnectBottomSheet(
                currentAddress = state.wallet.address,
                onDismiss = { viewModel.closeWalletConnectSheet() },
                onConnectAddress = { addr, isTest -> viewModel.connectWalletAddress(addr, isTest) },
                onOpenWalletApp = { url -> openUrlSafe(context, url, null) }
            )
        }

        if (state.showSlippageSheet) {
            SlippageBottomSheet(
                currentSlippage = state.slippagePct,
                onDismiss = { viewModel.closeSlippageSheet() },
                onSelectSlippage = { viewModel.setSlippage(it) }
            )
        }

        if (state.showChartEditSheet) {
            ChartEditBottomSheet(
                currentConfig = state.chartConfig,
                onDismiss = { viewModel.closeChartEditSheet() },
                onApply = { t, th, tp -> viewModel.applyChartEdits(t, th, tp) },
                onClearLines = { viewModel.clearChartLines() }
            )
        }

        if (state.showMintMoreSheet) {
            MintMoreBottomSheet(
                onDismiss = { viewModel.closeMintMoreSheet() },
                onConfirmMint = { viewModel.confirmMintMore(it) }
            )
        }

        state.pendingWalletAction?.let { pending ->
            PendingWalletActionBottomSheet(
                action = pending,
                onOpenInWallet = { primary, fallback -> openUrlSafe(context, primary, fallback) },
                onConfirmDone = { viewModel.confirmPendingWalletAction() },
                onDismiss = { viewModel.dismissPendingWalletAction() }
            )
        }

        // Toast overlay
        ToastBanner(
            message = state.toastMessage,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        )

        // Dot-Matrix Intro Splash
        IntroSplashOverlay(
            visible = state.showSplash,
            onFinish = { viewModel.dismissSplash() }
        )
    }
}

private enum class NavItemData(
    val tab: TopTab,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
) {
    HOME(TopTab.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    MARKETS(TopTab.MARKETS, "Markets", Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    TRADE(TopTab.TRADE, "Trade", Icons.Filled.SwapHoriz, Icons.Outlined.SwapHoriz),
    LAUNCH(TopTab.LAUNCH, "Launch", Icons.Filled.RocketLaunch, Icons.Outlined.RocketLaunch),
    PROFILE(TopTab.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun openUrlSafe(context: Context, primaryUrl: String, fallbackUrl: String?) {
    val primaryIntent = Intent(Intent.ACTION_VIEW, Uri.parse(primaryUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(primaryIntent)
    } catch (_: Exception) {
        if (!fallbackUrl.isNullOrBlank()) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}
