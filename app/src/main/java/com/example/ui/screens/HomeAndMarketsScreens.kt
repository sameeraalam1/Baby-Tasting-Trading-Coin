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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoinPool
import com.example.data.model.MarketCategory
import com.example.ui.components.CoinCard
import com.example.ui.components.PillBadge
import com.example.ui.components.PillTone
import com.example.ui.components.StatBox
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.CardDark
import com.example.ui.theme.InnerDark
import com.example.ui.theme.OnBullishGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.TonUtils

@Composable
fun HomeScreen(
    tonBalance: Double,
    coinsProfitUsd: Double,
    launchedCoins: List<CoinPool>,
    fbLoaded: Boolean,
    onRefresh: () -> Unit,
    onCoinClick: (CoinPool) -> Unit
) {
    val isLoss = coinsProfitUsd <= -0.0001
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val heroBrush = Brush.radialGradient(
                    colors = listOf(BullishGreen.copy(alpha = 0.14f), CardDark),
                    radius = 650f
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(heroBrush)
                        .border(1.dp, BullishGreen.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PORTFOLIO OVERVIEW",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        PillBadge(text = "0% EXTRA TAX", tone = PillTone.GREEN)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBox(
                            label = "TON Balance",
                            value = TonUtils.fmtTonBal(tonBalance),
                            valueColor = BullishGreen,
                            backgroundColor = InnerDark,
                            modifier = Modifier.weight(1f)
                        )
                        StatBox(
                            label = "Coin Profit",
                            value = TonUtils.fmtProfitUsd(coinsProfitUsd),
                            valueColor = if (isLoss) BearishRed else BullishGreen,
                            backgroundColor = InnerDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Launched Coins (${launchedCoins.size})",
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh coins",
                            tint = TextMuted
                        )
                    }
                }
            }

            if (launchedCoins.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (fbLoaded) "No coins launched yet" else "Loading coins...",
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(launchedCoins, key = { it.tokenAddress }) { coin ->
                    CoinCard(
                        coin = coin,
                        onClick = { onCoinClick(coin) },
                        modifier = Modifier.testTag("home_coin_${coin.symbol}")
                    )
                }
            }
        }
    }
}

@Composable
fun MarketsScreen(
    pools: List<CoinPool>,
    selectedCategory: MarketCategory,
    searchQuery: String,
    isLoading: Boolean,
    errorMessage: String?,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectCategory: (MarketCategory) -> Unit,
    onPoolClick: (CoinPool) -> Unit
) {
    val topPool = pools.firstOrNull()
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (topPool != null) {
                item(key = "koth_${topPool.poolAddress}") {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        PillBadge(text = "👑 KING OF THE HILL", tone = PillTone.GOLD)
                        CoinCard(
                            coin = topPool,
                            isKoth = true,
                            onClick = { onPoolClick(topPool) },
                            leftSubtitle = "${TonUtils.fmtPrice(topPool.priceUsd)} • MCap ${TonUtils.fmtCompact(topPool.fdvUsd)}",
                            rightSubtitle = "Vol ${TonUtils.fmtCompact(topPool.vol24h)}",
                            modifier = Modifier.testTag("koth_card")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search coin or EQ...", color = TextMuted, fontSize = 13.sp) },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search icon",
                                tint = TextMuted
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CardDark,
                            unfocusedContainerColor = CardDark,
                            focusedBorderColor = BullishGreen,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("markets_search_input")
                    )
                    Button(
                        onClick = onSearchSubmit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BullishGreen,
                            contentColor = OnBullishGreen
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("markets_search_button")
                    ) {
                        Text(text = "Search", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    MarketCategory.entries.forEach { cat ->
                        val active = cat == selectedCategory
                        val emoji = when (cat) {
                            MarketCategory.TRENDING -> "🔥"
                            MarketCategory.NEW -> "✨"
                            MarketCategory.TOP_LIQ -> "💎"
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) BullishGreen else CardDark)
                                .border(
                                    1.dp,
                                    if (active) BullishGreen else BorderSlate,
                                    CircleShape
                                )
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("category_tab_${cat.name}")
                        ) {
                            Text(
                                text = "$emoji ${cat.label}",
                                color = if (active) OnBullishGreen else TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (isLoading && pools.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Loading...", color = TextMuted, fontSize = 13.sp)
                    }
                }
            } else if (pools.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = errorMessage ?: "No pools found",
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(pools, key = { "${it.poolAddress}_${it.tokenAddress}" }) { pool ->
                    CoinCard(
                        coin = pool,
                        onClick = { onPoolClick(pool) },
                        leftSubtitle = "${TonUtils.fmtPrice(pool.priceUsd)} • MCap ${TonUtils.fmtCompact(pool.fdvUsd)}",
                        rightSubtitle = "Vol ${TonUtils.fmtCompact(pool.vol24h)}"
                    )
                }
            }
        }
    }
}
