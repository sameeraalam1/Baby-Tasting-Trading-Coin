package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import com.example.data.model.LimitOrder
import com.example.data.model.LimitOrderStatus
import com.example.data.model.OrderType
import com.example.data.model.TradeMode
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BearishRedDim
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BlueDim
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.BullishGreenDim
import com.example.ui.theme.CardDark
import com.example.ui.theme.CardHover
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InnerDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.TonUtils

@Composable
fun OrderTypeAndLimitPriceBlock(
    orderType: OrderType,
    livePriceUsd: Double,
    limitPriceText: String,
    onSelectOrderType: (OrderType) -> Unit,
    onLimitPriceChange: (String) -> Unit,
    onLimitOffsetPct: (Double) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(InnerDark, RoundedCornerShape(10.dp))
                .border(1.dp, BorderSlate, RoundedCornerShape(10.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                OrderType.MARKET to "⚡ Market Price",
                OrderType.LIMIT to "🎯 Limit Order"
            ).forEach { (type, label) ->
                val active = orderType == type
                val activeColor = if (type == OrderType.MARKET) BullishGreen else GoldAccent
                val activeBg = if (type == OrderType.MARKET) BullishGreenDim else Color(0x28FFD166)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) activeBg else Color.Transparent)
                        .border(
                            width = if (active) 1.dp else 0.dp,
                            color = if (active) activeColor else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectOrderType(type) }
                        .padding(vertical = 8.dp)
                        .testTag("order_type_${type.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) activeColor else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        if (orderType == OrderType.LIMIT) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(12.dp))
                    .border(1.dp, GoldAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIMIT TARGET PRICE (USD)",
                        color = GoldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Market: ${TonUtils.fmtPrice(livePriceUsd)}",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(InnerDark, RoundedCornerShape(10.dp))
                        .border(1.dp, BorderSlate, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$",
                        color = GoldAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = JetBrainsMono
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicTextField(
                        value = limitPriceText,
                        onValueChange = onLimitPriceChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = JetBrainsMono
                        ),
                        cursorBrush = SolidColor(GoldAccent),
                        decorationBox = { inner ->
                            if (limitPriceText.isEmpty()) {
                                Text(
                                    text = "0.0000",
                                    color = TextMuted,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = JetBrainsMono
                                )
                            }
                            inner()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("limit_price_input")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(
                        -10.0 to "-10%",
                        -5.0 to "-5%",
                        0.0 to "Spot",
                        5.0 to "+5%",
                        10.0 to "+10%",
                        25.0 to "+25%"
                    ).forEach { (pct, label) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(CardHover)
                                .border(1.dp, BorderSlate, RoundedCornerShape(7.dp))
                                .clickable { onLimitOffsetPct(pct) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (pct < 0) BullishGreen else if (pct > 0) GoldAccent else BlueAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LimitOrdersListCard(
    orders: List<LimitOrder>,
    onFillNow: (LimitOrder) -> Unit,
    onCancel: (Long) -> Unit
) {
    val activeAndRecent = orders.filter { it.status != LimitOrderStatus.CANCELLED }.take(12)
    if (activeAndRecent.isEmpty()) return

    Surface(
        color = CardDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🎯 Limit Orders (${activeAndRecent.count { it.status == LimitOrderStatus.OPEN }} Open)",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                PillBadge(text = "0% TAX", tone = PillTone.GREEN)
            }
            Spacer(modifier = Modifier.height(6.dp))
            activeAndRecent.forEachIndexed { idx, order ->
                val isBuy = order.mode == TradeMode.BUY
                val isOpen = order.status == LimitOrderStatus.OPEN
                val unit = if (isBuy) "TON" else order.symbol
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            PillBadge(
                                text = if (isBuy) "BUY LIMIT" else "SELL LIMIT",
                                tone = if (isBuy) PillTone.GREEN else PillTone.RED
                            )
                            Text(
                                text = "$${order.symbol}",
                                color = TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            PillBadge(
                                text = order.status.name,
                                tone = when (order.status) {
                                    LimitOrderStatus.OPEN -> PillTone.GOLD
                                    LimitOrderStatus.FILLED -> PillTone.GREEN
                                    LimitOrderStatus.CANCELLED -> PillTone.NEUTRAL
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${TonUtils.fmtUnits(order.amountInput)} $unit @ ${TonUtils.fmtPrice(order.targetPriceUsd)}",
                            color = TextMuted,
                            fontSize = 11.5.sp,
                            fontFamily = JetBrainsMono
                        )
                    }
                    if (isOpen) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BullishGreenDim)
                                    .border(1.dp, BullishGreen, RoundedCornerShape(8.dp))
                                    .clickable { onFillNow(order) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                                    .testTag("fill_limit_order_${order.id}")
                            ) {
                                Text("⚡ Fill", color = BullishGreen, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BearishRedDim)
                                    .border(1.dp, BearishRed, RoundedCornerShape(8.dp))
                                    .clickable { onCancel(order.id) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                                    .testTag("cancel_limit_order_${order.id}")
                            ) {
                                Text("✕", color = BearishRed, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
                if (idx < activeAndRecent.lastIndex) {
                    HorizontalDivider(color = Color(0xFF1C2436))
                }
            }
        }
    }
}
