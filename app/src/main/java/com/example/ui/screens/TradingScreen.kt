package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartConfig
import com.example.data.model.CoinPool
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
import com.example.ui.theme.OnBullishGreen
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.TonUtils
import java.util.Locale

@Composable
fun TradingScreen(
    selectedCoin: CoinPool?,
    launchedCoins: List<CoinPool>,
    marketPools: List<CoinPool>,
    tonBalance: Double,
    heldJettonAmount: Double,
    slippagePct: Double,
    timeframe: TimeframeOption,
    chartConfig: ChartConfig,
    candles: List<OhlcvCandle>,
    isLoadingChart: Boolean,
    tradeMode: TradeMode,
    tradeAmountText: String,
    orderType: OrderType,
    limitPriceText: String,
    limitOrders: List<LimitOrder>,
    swapQuote: SwapQuote?,
    isQuoting: Boolean,
    isExecutingTrade: Boolean,
    tradeButtonOverride: String?,
    trades: List<PoolTrade>,
    isLoadingTrades: Boolean,
    onSelectCoin: (CoinPool) -> Unit,
    onOpenCoinDetail: (CoinPool) -> Unit,
    onOpenMarkets: () -> Unit,
    onOpenSlippage: () -> Unit,
    onSelectTimeframe: (TimeframeOption) -> Unit,
    onOpenChartEdit: () -> Unit,
    onDeleteChartOrLines: () -> Unit,
    onRestoreChart: () -> Unit,
    onSelectOrderType: (OrderType) -> Unit,
    onLimitPriceChange: (String) -> Unit,
    onLimitOffsetPct: (Double) -> Unit,
    onSetTradeMode: (TradeMode) -> Unit,
    onTradeAmountChange: (String) -> Unit,
    onQuickSellPct: (Int) -> Unit,
    onOneClickBuy: () -> Unit,
    onOneClickSell: () -> Unit,
    onFillLimitOrder: (LimitOrder) -> Unit,
    onCancelLimitOrder: (Long) -> Unit
) {
    val coinChoices = remember(launchedCoins, marketPools, selectedCoin) {
        val map = linkedMapOf<String, CoinPool>()
        if (selectedCoin != null) {
            map[TonUtils.normalizeAddrKey(selectedCoin.tokenAddress)] = selectedCoin
        }
        launchedCoins.forEach { c ->
            map.putIfAbsent(TonUtils.normalizeAddrKey(c.tokenAddress), c)
        }
        marketPools.forEach { c ->
            map.putIfAbsent(TonUtils.normalizeAddrKey(c.tokenAddress), c)
        }
        map.values.take(25)
    }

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
            // Instant Trade Header & Coin Switcher
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "⚡ Instant Trade",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                            PillBadge(text = "0% TAX", tone = PillTone.GREEN)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GhostButton(
                                text = "⚙️ ${if (slippagePct % 1.0 == 0.0) "${slippagePct.toInt()}%" else "$slippagePct%"}",
                                onClick = onOpenSlippage,
                                modifier = Modifier.testTag("trade_slippage_button")
                            )
                            GhostButton(
                                text = "Markets ↗",
                                onClick = onOpenMarkets,
                                modifier = Modifier.testTag("trade_browse_markets_button")
                            )
                        }
                    }

                    if (coinChoices.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(coinChoices, key = { it.tokenAddress }) { c ->
                                val isSelected = selectedCoin != null &&
                                    TonUtils.sameTonAddress(c.tokenAddress, selectedCoin.tokenAddress)
                                val up = c.change24h >= 0.0
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isSelected) BullishGreenDim else CardDark)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) BullishGreen else BorderSlate,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectCoin(c) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("trade_coin_chip_${c.symbol}")
                                ) {
                                    CoinAvatar(
                                        imageUrl = c.image,
                                        symbol = c.symbol,
                                        size = 20.dp,
                                        isCircle = true
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$${c.symbol}",
                                        color = if (isSelected) BullishGreen else TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = String.format(Locale.US, "%s%.1f%%", if (up) "+" else "", c.change24h),
                                        color = if (up) BullishGreen else BearishRed,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = JetBrainsMono
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedCoin == null) {
                item {
                    Surface(
                        color = CardDark,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Select a Coin to Trade", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text(
                                "Pick any TON coin from Markets or Launch to buy & sell in 1 click with 0% extra tax.",
                                color = TextMuted,
                                fontSize = 12.5.sp
                            )
                            Button(
                                onClick = onOpenMarkets,
                                colors = ButtonDefaults.buttonColors(containerColor = BullishGreen, contentColor = OnBullishGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Browse Markets", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            } else {
                // Selected Coin Live Summary Card
                item {
                    val up = selectedCoin.change24h >= 0.0
                    val heroBrush = Brush.radialGradient(
                        colors = listOf(BullishGreen.copy(alpha = 0.12f), CardDark),
                        radius = 750f
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(heroBrush)
                            .border(1.dp, BullishGreen.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                CoinAvatar(imageUrl = selectedCoin.image, symbol = selectedCoin.symbol, size = 44.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = selectedCoin.name,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        PillBadge(text = "$${selectedCoin.symbol}", tone = PillTone.BLUE)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = TonUtils.fmtPrice(selectedCoin.priceUsd),
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = JetBrainsMono
                                        )
                                        PillBadge(
                                            text = String.format(Locale.US, "%s%.2f%%", if (up) "+" else "", selectedCoin.change24h),
                                            tone = if (up) PillTone.GREEN else PillTone.RED
                                        )
                                    }
                                }
                            }
                            GhostButton(
                                text = "Details ↗",
                                onClick = { onOpenCoinDetail(selectedCoin) },
                                borderColor = BullishGreen.copy(alpha = 0.4f),
                                modifier = Modifier.testTag("trade_open_detail_button")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatBox("MCap", TonUtils.fmtCompact(selectedCoin.fdvUsd), valueColor = BullishGreen, backgroundColor = InnerDark, modifier = Modifier.weight(1f))
                            StatBox("Liq", TonUtils.fmtCompact(selectedCoin.liqUsd), backgroundColor = InnerDark, modifier = Modifier.weight(1f))
                            StatBox("Vol", TonUtils.fmtCompact(selectedCoin.vol24h), backgroundColor = InnerDark, modifier = Modifier.weight(1f))
                            StatBox(
                                "Held",
                                if (heldJettonAmount > 0.0) TonUtils.fmtUnits(heldJettonAmount) else "0",
                                valueColor = if (heldJettonAmount > 0.0) GoldAccent else TextMuted,
                                backgroundColor = InnerDark,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 1-Click Buy & Sell Terminal
                item {
                    Surface(
                        color = CardDark,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (orderType == OrderType.LIMIT) "LIMIT ORDER TERMINAL" else "1-CLICK SWAP TERMINAL",
                                    color = TextMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Bal: ${TonUtils.fmtTonBal(tonBalance)} • ${TonUtils.fmtUnits(heldJettonAmount)} ${selectedCoin.symbol}",
                                    color = BlueAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMono
                                )
                            }

                            OrderTypeAndLimitPriceBlock(
                                orderType = orderType,
                                livePriceUsd = selectedCoin.priceUsd,
                                limitPriceText = limitPriceText,
                                onSelectOrderType = onSelectOrderType,
                                onLimitPriceChange = onLimitPriceChange,
                                onLimitOffsetPct = onLimitOffsetPct
                            )

                            // Input mode switcher for preview quote unit
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val buyMode = tradeMode == TradeMode.BUY
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (buyMode) BullishGreenDim else SurfaceDark)
                                        .border(1.dp, if (buyMode) BullishGreen else BorderSlate, RoundedCornerShape(10.dp))
                                        .clickable { onSetTradeMode(TradeMode.BUY) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "Input in TON (Buy)",
                                        color = if (buyMode) BullishGreen else TextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                val sellMode = tradeMode == TradeMode.SELL
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sellMode) BearishRedDim else SurfaceDark)
                                        .border(1.dp, if (sellMode) BearishRed else BorderSlate, RoundedCornerShape(10.dp))
                                        .clickable { onSetTradeMode(TradeMode.SELL) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "Input in ${selectedCoin.symbol} (Sell)",
                                        color = if (sellMode) BearishRed else TextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            // Amount Field
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(InnerDark, RoundedCornerShape(12.dp))
                                    .border(1.dp, BorderSlate, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = JetBrainsMono
                                    ),
                                    cursorBrush = SolidColor(BullishGreen),
                                    decorationBox = { inner ->
                                        if (tradeAmountText.isEmpty()) {
                                            Text(
                                                "0.0",
                                                color = TextMuted,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = JetBrainsMono
                                            )
                                        }
                                        inner()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("trading_tab_amount_input")
                                )
                                Text(
                                    text = if (tradeMode == TradeMode.BUY) "TON" else selectedCoin.symbol,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            // Quick Presets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (tradeMode == TradeMode.BUY) {
                                    listOf("0.5", "1", "5", "10", "25").forEach { amtStr ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(CardHover)
                                                .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
                                                .clickable { onTradeAmountChange(amtStr) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("$amtStr T", color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    listOf(25, 50, 75, 100).forEach { pct ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(CardHover)
                                                .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
                                                .clickable { onQuickSellPct(pct) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("$pct%", color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // Zero-Tax Quote Summary
                            val estPrefix = if (swapQuote?.isEstimated == true) "~" else ""
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                TradeQuoteRow(
                                    label = "Estimated Output:",
                                    value = when {
                                        isQuoting -> "Quoting..."
                                        swapQuote != null -> "$estPrefix${TonUtils.fmtUnits(swapQuote.outputAmount)} ${swapQuote.unitLabel}"
                                        else -> "--"
                                    },
                                    valueColor = TextPrimary
                                )
                                TradeQuoteRow(
                                    label = "Min (${if (slippagePct % 1.0 == 0.0) "${slippagePct.toInt()}%" else "$slippagePct%"}):",
                                    value = if (swapQuote != null) "$estPrefix${TonUtils.fmtUnits(swapQuote.minOutputAmount)} ${swapQuote.unitLabel}" else "--"
                                )
                                TradeQuoteRow(
                                    label = "Extra Tax:",
                                    value = "0% (No Extra Fee • ${swapQuote?.source ?: "STON.fi"})",
                                    valueColor = BullishGreen
                                )
                            }

                            // 1-Click Buy & 1-Click Sell Buttons side-by-side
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
                                        .height(50.dp)
                                        .testTag("one_click_buy_button")
                                ) {
                                    Text(
                                        text = when {
                                            isExecutingTrade && tradeMode == TradeMode.BUY && tradeButtonOverride != null -> tradeButtonOverride
                                            orderType == OrderType.LIMIT -> "🎯 Limit Buy ${selectedCoin.symbol}"
                                            else -> "⚡ Buy ${selectedCoin.symbol}"
                                        },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                                        .height(50.dp)
                                        .testTag("one_click_sell_button")
                                ) {
                                    Text(
                                        text = when {
                                            isExecutingTrade && tradeMode == TradeMode.SELL && tradeButtonOverride != null -> tradeButtonOverride
                                            orderType == OrderType.LIMIT -> "🎯 Limit Sell ${selectedCoin.symbol}"
                                            else -> "⚡ Sell ${selectedCoin.symbol}"
                                        },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Active & Recent Limit Orders
                item {
                    LimitOrdersListCard(
                        orders = limitOrders,
                        onFillNow = onFillLimitOrder,
                        onCancel = onCancelLimitOrder
                    )
                }

                // Live Chart Card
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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

                // Recent Trades Feed
                item {
                    Surface(
                        color = CardDark,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "⚡ Recent Trades",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (isLoadingTrades && trades.isEmpty()) {
                                Text("Loading trades...", color = TextMuted, fontSize = 12.sp)
                            } else if (trades.isEmpty()) {
                                Text("No recent trades yet", color = TextMuted, fontSize = 12.sp)
                            } else {
                                val shown = trades.take(12)
                                shown.forEachIndexed { idx, tr ->
                                    val isBuy = tr.kind.equals("buy", ignoreCase = true)
                                    val addr = if (tr.traderAddress.length > 12) {
                                        "${tr.traderAddress.take(4)}...${tr.traderAddress.takeLast(4)}"
                                    } else tr.traderAddress
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 7.dp),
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
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TradeQuoteRow(label: String, value: String, valueColor: Color = TextMuted) {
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
