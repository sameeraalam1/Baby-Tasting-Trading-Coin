package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartConfig
import com.example.data.model.CoinPool
import com.example.data.model.DetailSubTab
import com.example.data.model.LimitOrder
import com.example.data.model.OhlcvCandle
import com.example.data.model.OrderType
import com.example.data.model.PoolTrade
import com.example.data.model.SwapQuote
import com.example.data.model.TimeframeOption
import com.example.data.model.TradeMode
import com.example.ui.components.CandlestickChart
import com.example.ui.components.CoinAvatar
import com.example.ui.components.GhostButton
import com.example.ui.components.LimitOrdersListCard
import com.example.ui.components.OrderTypeAndLimitPriceBlock
import com.example.ui.components.PillBadge
import com.example.ui.components.PillTone
import com.example.ui.components.StatBox
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BearishRedDim
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.BullishGreenDim
import com.example.ui.theme.CardDark
import com.example.ui.theme.CardHover
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InnerDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnBlue
import com.example.ui.theme.OnBullishGreen
import com.example.ui.theme.OnGold
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.TonUtils
import java.net.URLEncoder
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoinDetailScreen(
    coin: CoinPool,
    isLaunchedByCommunity: Boolean,
    isCreator: Boolean,
    isAdmin: Boolean,
    heldJettonAmount: Double,
    slippagePct: Double,
    timeframe: TimeframeOption,
    chartConfig: ChartConfig,
    candles: List<OhlcvCandle>,
    isLoadingChart: Boolean,
    tradeMode: TradeMode,
    tradeAmountText: String,
    orderType: OrderType = OrderType.MARKET,
    limitPriceText: String = "",
    coinLimitOrders: List<LimitOrder> = emptyList(),
    swapQuote: SwapQuote?,
    isQuoting: Boolean,
    isExecutingTrade: Boolean,
    tradeButtonOverride: String?,
    detailSubTab: DetailSubTab,
    trades: List<PoolTrade>,
    isLoadingTrades: Boolean,
    onBack: () -> Unit,
    onRepostTg: () -> Unit,
    onShare: () -> Unit,
    onOpenSlippage: () -> Unit,
    onCopyCA: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSelectTimeframe: (TimeframeOption) -> Unit,
    onOpenChartEdit: () -> Unit,
    onDeleteChartOrLines: () -> Unit,
    onRestoreChart: () -> Unit,
    onSelectOrderType: (OrderType) -> Unit = {},
    onLimitPriceChange: (String) -> Unit = {},
    onLimitOffsetPct: (Double) -> Unit = {},
    onSetTradeMode: (TradeMode) -> Unit,
    onTradeAmountChange: (String) -> Unit,
    onQuickSellPct: (Int) -> Unit,
    onExecuteSwap: () -> Unit,
    onOneClickBuy: () -> Unit = onExecuteSwap,
    onOneClickSell: () -> Unit = onExecuteSwap,
    onFillLimitOrder: (LimitOrder) -> Unit = {},
    onCancelLimitOrder: (Long) -> Unit = {},
    onMintFullSupply: () -> Unit,
    onOpenMintMore: () -> Unit,
    onAddLiquidityPool: () -> Unit,
    onRevokeMint: () -> Unit,
    onSelectSubTab: (DetailSubTab) -> Unit
) {
    BackHandler(onBack = onBack)

    val eqToken = TonUtils.toBounceableEQ(coin.tokenAddress)
    val hasPoolAddr = coin.poolAddress.isNotBlank() &&
        !TonUtils.isPlaceholderAddress(coin.poolAddress) &&
        !TonUtils.sameTonAddress(coin.poolAddress, coin.tokenAddress)
    val eqPool = if (hasPoolAddr) TonUtils.toBounceableEQ(coin.poolAddress) else ""
    val encToken = URLEncoder.encode(eqToken, "UTF-8")
    val encPoolOrToken = URLEncoder.encode(eqPool.ifBlank { eqToken }, "UTF-8")

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GhostButton(
                        text = "← Back",
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isLaunchedByCommunity) {
                            GhostButton(
                                text = "📢 Post TG",
                                onClick = onRepostTg,
                                modifier = Modifier.testTag("detail_post_tg_button")
                            )
                        }
                        GhostButton(
                            text = "📤 Share",
                            onClick = onShare,
                            modifier = Modifier.testTag("detail_share_button")
                        )
                        GhostButton(
                            text = "⚙️ ${if (slippagePct % 1.0 == 0.0) "${slippagePct.toInt()}%" else "$slippagePct%"}",
                            onClick = onOpenSlippage,
                            modifier = Modifier.testTag("detail_slippage_button")
                        )
                    }
                }
            }

            // Hero
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    CoinAvatar(imageUrl = coin.image, symbol = coin.symbol, size = 50.dp)
                    Spacer(modifier = Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${coin.name} ($${coin.symbol})",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                            PillBadge(text = coin.dex.ifBlank { "TON" }, tone = PillTone.BLUE)
                            val isFixedSupplyBadge = coin.mintable == false || coin.fixedSupply || coin.mintRevoked
                            if (coin.onChainSupplyRaw == "0") {
                                PillBadge(text = "0 Supply", tone = PillTone.RED)
                            } else if (isFixedSupplyBadge) {
                                PillBadge(text = "🔒 Fixed Supply", tone = PillTone.GREEN)
                            } else if (coin.supply > 0.0 || coin.mintable == true) {
                                val supplyTxt = if (coin.supply > 0.0) "🪙 Mintable • ${TonUtils.fmtUnits(coin.supply)}" else "🪙 Mintable"
                                PillBadge(text = supplyTxt, tone = PillTone.GOLD)
                            }
                            PillBadge(text = "0% Tax", tone = PillTone.GREEN)
                        }
                        if (coin.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = coin.description,
                                color = TextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            PillBadge(
                                text = "${TonUtils.shortAddress(coin.tokenAddress)} 📋",
                                tone = PillTone.NEUTRAL,
                                modifier = Modifier
                                    .border(1.dp, BorderSlate, RoundedCornerShape(6.dp))
                                    .clickable(onClick = onCopyCA)
                                    .testTag("detail_copy_ca")
                            )
                            LinkPill("Tonviewer ↗") { onOpenUrl("https://tonviewer.com/$encToken") }
                            LinkPill("STON.fi ↗") { onOpenUrl("https://app.ston.fi/swap?ft=TON&tt=$encToken") }
                            LinkPill("DeDust ↗") { onOpenUrl("https://dedust.io/swap/TON/$encToken") }
                            LinkPill("DexScreener ↗") { onOpenUrl("https://dexscreener.com/ton/$encPoolOrToken") }
                            LinkPill("GeckoTerminal ↗") {
                                val gtUrl = if (eqPool.isNotBlank()) {
                                    "https://www.geckoterminal.com/ton/pools/${URLEncoder.encode(eqPool, "UTF-8")}"
                                } else {
                                    "https://www.geckoterminal.com/ton/tokens/$encToken"
                                }
                                onOpenUrl(gtUrl)
                            }
                            LinkPill("Swap.coffee ↗") { onOpenUrl("https://swap.coffee/dex?ft=TON&tt=$encToken") }
                            if (TonUtils.isValidHttpsUrl(coin.telegramLink)) {
                                LinkPill("Telegram ↗") { onOpenUrl(coin.telegramLink) }
                            }
                            if (TonUtils.isValidHttpsUrl(coin.xLink)) {
                                LinkPill("𝕏 X ↗") { onOpenUrl(coin.xLink) }
                            }
                            coin.socialLinks.filter {
                                TonUtils.isValidHttpsUrl(it.url) &&
                                    !it.url.equals(coin.telegramLink, ignoreCase = true) &&
                                    !it.url.equals(coin.xLink, ignoreCase = true)
                            }.forEach { social ->
                                val lbl = social.label.ifBlank { TonUtils.inferSocialLabel(social.url) }
                                LinkPill("$lbl ↗") { onOpenUrl(social.url) }
                            }
                        }
                    }
                }
            }

            // 4-Stat Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatBox("Price", TonUtils.fmtPrice(coin.priceUsd), modifier = Modifier.weight(1f))
                    StatBox("MCap", TonUtils.fmtCompact(coin.fdvUsd), valueColor = BullishGreen, modifier = Modifier.weight(1f))
                    StatBox("Liq", TonUtils.fmtCompact(coin.liqUsd), modifier = Modifier.weight(1f))
                    StatBox("24h Vol", TonUtils.fmtCompact(coin.vol24h), modifier = Modifier.weight(1f))
                }
            }

            // Chart Card or Deleted Banner
            item {
                if (chartConfig.hidden) {
                    Surface(
                        color = CardDark,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Chart deleted", color = TextMuted, fontSize = 12.5.sp)
                            GhostButton(text = "+ Restore", onClick = onRestoreChart)
                        }
                    }
                } else {
                    Surface(
                        color = CardDark,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TimeframeOption.entries.forEach { tf ->
                                        val active = tf == timeframe
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(SurfaceDark)
                                                .border(
                                                    1.dp,
                                                    if (active) BullishGreen else BorderSlate,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable { onSelectTimeframe(tf) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = tf.label,
                                                color = if (active) BullishGreen else TextMuted,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val up = coin.change24h >= 0.0
                                    Text(
                                        text = String.format(Locale.US, "%s%.2f%%", if (up) "+" else "", coin.change24h),
                                        color = if (up) BullishGreen else BearishRed,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(end = 4.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(SurfaceDark)
                                            .border(1.dp, BorderSlate, RoundedCornerShape(6.dp))
                                            .clickable(onClick = onOpenChartEdit)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("✏️ Edit", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(SurfaceDark)
                                            .border(1.dp, BorderSlate, RoundedCornerShape(6.dp))
                                            .clickable(onClick = onDeleteChartOrLines)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("🗑️ Delete", color = BearishRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            CandlestickChart(
                                candles = candles,
                                config = chartConfig,
                                isLoading = isLoadingChart
                            )
                        }
                    }
                }
            }

            // Trade Card
            item {
                Surface(
                    color = CardDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        OrderTypeAndLimitPriceBlock(
                            orderType = orderType,
                            livePriceUsd = coin.priceUsd,
                            limitPriceText = limitPriceText,
                            onSelectOrderType = onSelectOrderType,
                            onLimitPriceChange = onLimitPriceChange,
                            onLimitOffsetPct = onLimitOffsetPct
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val buyActive = tradeMode == TradeMode.BUY
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (buyActive) BullishGreenDim else SurfaceDark)
                                    .border(1.dp, if (buyActive) BullishGreen else BorderSlate, RoundedCornerShape(10.dp))
                                    .clickable { onSetTradeMode(TradeMode.BUY) }
                                    .padding(vertical = 10.dp)
                                    .testTag("mode_buy_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Buy",
                                    color = if (buyActive) BullishGreen else TextMuted,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                            val sellActive = tradeMode == TradeMode.SELL
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sellActive) BearishRedDim else SurfaceDark)
                                    .border(1.dp, if (sellActive) BearishRed else BorderSlate, RoundedCornerShape(10.dp))
                                    .clickable { onSetTradeMode(TradeMode.SELL) }
                                    .padding(vertical = 10.dp)
                                    .testTag("mode_sell_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Sell",
                                    color = if (sellActive) BearishRed else TextMuted,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(InnerDark, RoundedCornerShape(11.dp))
                                .border(1.dp, BorderSlate, RoundedCornerShape(11.dp))
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            BasicTextField(
                                value = tradeAmountText,
                                onValueChange = onTradeAmountChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = TextStyle(
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = JetBrainsMono
                                ),
                                cursorBrush = SolidColor(BullishGreen),
                                decorationBox = { inner ->
                                    if (tradeAmountText.isEmpty()) {
                                        Text(
                                            "0.0",
                                            color = TextMuted,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = JetBrainsMono
                                        )
                                    }
                                    inner()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("trade_amount_input")
                            )
                            Text(
                                text = if (tradeMode == TradeMode.BUY) "TON" else coin.symbol,
                                color = TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (tradeMode == TradeMode.BUY) {
                                listOf(1, 5, 10, 25).forEach { tonAmt ->
                                    QuickPill("$tonAmt TON", Modifier.weight(1f)) {
                                        onTradeAmountChange(tonAmt.toString())
                                    }
                                }
                            } else {
                                listOf(25, 50, 75, 100).forEach { pct ->
                                    QuickPill("$pct%", Modifier.weight(1f)) {
                                        onQuickSellPct(pct)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val estPrefix = if (swapQuote?.isEstimated == true) "~" else ""
                        QuoteRow(
                            label = "Output:",
                            value = when {
                                isQuoting -> "Quoting..."
                                swapQuote != null -> "$estPrefix${TonUtils.fmtUnits(swapQuote.outputAmount)} ${swapQuote.unitLabel}"
                                else -> "--"
                            },
                            valueColor = TextPrimary
                        )
                        QuoteRow(
                            label = "Min (${if (slippagePct % 1.0 == 0.0) "${slippagePct.toInt()}%" else "$slippagePct%"}):",
                            value = if (swapQuote != null) "$estPrefix${TonUtils.fmtUnits(swapQuote.minOutputAmount)} ${swapQuote.unitLabel}" else "--"
                        )
                        QuoteRow(
                            label = "Extra Tax:",
                            value = "0% (${swapQuote?.source ?: "STON.fi"})",
                            valueColor = BullishGreen
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOneClickBuy,
                                enabled = !isExecutingTrade,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BullishGreen,
                                    contentColor = OnBullishGreen
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_one_click_buy_button")
                            ) {
                                Text(
                                    text = when {
                                        isExecutingTrade && tradeMode == TradeMode.BUY && tradeButtonOverride != null -> tradeButtonOverride
                                        orderType == OrderType.LIMIT -> "🎯 Limit Buy $${coin.symbol}"
                                        else -> "⚡ Buy $${coin.symbol}"
                                    },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = onOneClickSell,
                                enabled = !isExecutingTrade,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BearishRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_one_click_sell_button")
                            ) {
                                Text(
                                    text = when {
                                        isExecutingTrade && tradeMode == TradeMode.SELL && tradeButtonOverride != null -> tradeButtonOverride
                                        orderType == OrderType.LIMIT -> "🎯 Limit Sell $${coin.symbol}"
                                        else -> "⚡ Sell $${coin.symbol}"
                                    },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }

                        // Creator & Admin Mint Controls: visible whenever Revoke Mint is NOT done
                        val zeroSupply = coin.onChainSupplyRaw == "0"
                        val fixedSupply = coin.mintable == false || coin.fixedSupply || coin.mintRevoked
                        val hasAdminRights = isAdmin || isCreator

                        if (!fixedSupply && zeroSupply && coin.onChainVerified && hasAdminRights) {
                            Spacer(modifier = Modifier.height(6.dp))
                            ActionFilledBtn("🪙 Mint Full Supply", GoldAccent, OnGold, onMintFullSupply, "mint_full_supply_button")
                        }
                        if (!fixedSupply && !zeroSupply && hasAdminRights) {
                            Spacer(modifier = Modifier.height(6.dp))
                            ActionFilledBtn("🪙 Mint More Coins", GoldAccent, OnGold, onOpenMintMore, "mint_more_coins_button")
                        }
                        if (!coin.hasLiquidityPool && coin.liqUsd <= 0.0 && !zeroSupply && (isCreator || heldJettonAmount > 0.0) && !TonUtils.isPlaceholderAddress(coin.tokenAddress)) {
                            Spacer(modifier = Modifier.height(6.dp))
                            ActionFilledBtn("Add Liquidity Pool", BlueAccent, OnBlue, onAddLiquidityPool, "add_liquidity_pool_button")
                        }
                        if (!fixedSupply && !zeroSupply && hasAdminRights) {
                            Spacer(modifier = Modifier.height(6.dp))
                            ActionFilledBtn("🔒 Revoke Mint (One-Time Only)", BearishRed, Color.White, onRevokeMint, "revoke_mint_button")
                        }
                        if (fixedSupply) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(InnerDark, RoundedCornerShape(10.dp))
                                    .border(1.dp, BullishGreen.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "🔒 Revoke Mint Completed (Once Only) — Supply is permanently fixed. Launch a new coin anytime.",
                                    color = BullishGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (coinLimitOrders.isNotEmpty()) {
                item {
                    LimitOrdersListCard(
                        orders = coinLimitOrders,
                        onFillNow = onFillLimitOrder,
                        onCancel = onCancelLimitOrder
                    )
                }
            }

            // Trades / Pool Subtabs
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(
                        DetailSubTab.TRADES to "⚡ Trades",
                        DetailSubTab.POOL to "📊 Pool"
                    ).forEach { (tab, label) ->
                        val active = detailSubTab == tab
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) BullishGreen else CardDark)
                                .border(1.dp, if (active) BullishGreen else BorderSlate, CircleShape)
                                .clickable { onSelectSubTab(tab) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (active) OnBullishGreen else TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    color = CardDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (detailSubTab == DetailSubTab.TRADES) {
                            if (isLoadingTrades && trades.isEmpty()) {
                                Text("Loading...", color = TextMuted, fontSize = 12.sp)
                            } else if (trades.isEmpty()) {
                                Text("No recent trades", color = TextMuted, fontSize = 12.sp)
                            } else {
                                val shown = trades.take(18)
                                shown.forEachIndexed { idx, tr ->
                                    val isBuy = tr.kind.equals("buy", ignoreCase = true)
                                    val addr = if (tr.traderAddress.length > 12) {
                                        "${tr.traderAddress.take(4)}...${tr.traderAddress.takeLast(4)}"
                                    } else tr.traderAddress
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = tr.kind.uppercase(),
                                                color = if (isBuy) BullishGreen else BearishRed,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = addr,
                                                color = TextMuted,
                                                fontFamily = JetBrainsMono,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = String.format(Locale.US, "$%.2f", tr.volumeUsd),
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                fontFamily = JetBrainsMono
                                            )
                                            Text(
                                                text = " • ${TonUtils.timeAgo(tr.timestampMillis)}",
                                                color = TextMuted,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    if (idx < shown.lastIndex) {
                                        HorizontalDivider(color = Color(0xFF1C2436))
                                    }
                                }
                            }
                        } else {
                            val isFixedSupplyPool = coin.mintable == false || coin.fixedSupply || coin.mintRevoked
                            PoolStatRow("Token", TonUtils.shortAddress(coin.tokenAddress, 8, 6), mono = true)
                            HorizontalDivider(color = Color(0xFF1C2436))
                            PoolStatRow("Pool", TonUtils.shortAddress(coin.poolAddress, 8, 6), mono = true)
                            HorizontalDivider(color = Color(0xFF1C2436))
                            PoolStatRow("DEX", coin.dex.ifBlank { "TON" }, mono = false)
                            HorizontalDivider(color = Color(0xFF1C2436))
                            if (coin.supply > 0.0) {
                                PoolStatRow("Supply", TonUtils.fmtUnits(coin.supply), mono = true)
                                HorizontalDivider(color = Color(0xFF1C2436))
                            }
                            PoolStatRow("Mint Status", if (isFixedSupplyPool) "Fixed (Revoked)" else "Mintable (Expandable)", mono = false)
                            HorizontalDivider(color = Color(0xFF1C2436))
                            PoolStatRow("24h Txns", coin.tx24h.toString(), mono = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkPill(text: String, onClick: () -> Unit) {
    PillBadge(
        text = text,
        tone = PillTone.BLUE,
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun QuickPill(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CardHover)
            .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuoteRow(label: String, value: String, valueColor: Color = TextMuted) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TextMuted, fontSize = 12.sp)
        Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMono)
    }
}

@Composable
private fun PoolStatRow(label: String, value: String, mono: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TextMuted, fontSize = 12.sp)
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (mono) JetBrainsMono else null
        )
    }
}

@Composable
private fun ActionFilledBtn(
    text: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
    tag: String? = null
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Text(text = text, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}
