package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.CoinPool
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BearishRedDim
import com.example.ui.theme.BgMidnight
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BlueDim
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.BullishGreenDim
import com.example.ui.theme.CardDark
import com.example.ui.theme.CardHover
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDim
import com.example.ui.theme.InnerDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.TonUtils
import java.util.Locale

@Composable
fun AppHeader(
    tonUsd: Double,
    tonBalance: Double,
    coinsProfitUsd: Double,
    onBrandClick: () -> Unit,
    onStatsClick: () -> Unit
) {
    Surface(
        color = BgMidnight.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBrandClick)
                    .padding(end = 8.dp)
                    .testTag("header_brand_button")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_btc_logo),
                    contentDescription = "Baby Tasting Trading Coin logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, BullishGreen.copy(alpha = 0.55f), CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "BTC",
                            color = TextPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.5.sp
                        )
                        PillBadge(
                            text = if (tonUsd > 0.0) String.format(Locale.US, "$%.2f", tonUsd) else "$--",
                            containerColor = BullishGreenDim,
                            contentColor = BullishGreen
                        )
                    }
                    Text(
                        text = "Baby Tasting Trading Coin • 0% Tax",
                        color = TextMuted,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val isLoss = coinsProfitUsd <= -0.0001
            Surface(
                color = CardDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onStatsClick)
                    .testTag("header_wallet_stats")
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = TonUtils.fmtTonBal(tonBalance),
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        fontFamily = JetBrainsMono
                    )
                    Text(
                        text = TonUtils.fmtProfitUsd(coinsProfitUsd),
                        color = if (isLoss) BearishRed else BullishGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.5.sp,
                        fontFamily = JetBrainsMono
                    )
                }
            }
        }
    }
}

enum class PillTone { GREEN, RED, BLUE, GOLD, NEUTRAL }

@Composable
fun PillBadge(
    text: String,
    tone: PillTone = PillTone.GREEN,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (tone) {
        PillTone.GREEN -> BullishGreenDim to BullishGreen
        PillTone.RED -> BearishRedDim to BearishRed
        PillTone.BLUE -> BlueDim to BlueAccent
        PillTone.GOLD -> GoldDim to GoldAccent
        PillTone.NEUTRAL -> CardDark to TextMuted
    }
    PillBadge(text = text, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun PillBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(containerColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
fun CoinAvatar(
    imageUrl: String?,
    symbol: String,
    size: Dp = 44.dp,
    isCircle: Boolean = false
) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(12.dp)
    val fallbackText = symbol.trim().ifBlank { "?" }.take(3).uppercase()
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(CardHover)
            .border(1.dp, BorderSlate, shape),
        contentAlignment = Alignment.Center
    ) {
        if (!imageUrl.isNullOrBlank() && TonUtils.isSafeImageUrl(imageUrl) && !imageUrl.contains("missing")) {
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = "$symbol avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    Text(
                        text = fallbackText,
                        color = BullishGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                },
                loading = {
                    Text(
                        text = fallbackText,
                        color = BullishGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            )
        } else {
            Text(
                text = fallbackText,
                color = BullishGreen,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun CoinCard(
    coin: CoinPool,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isKoth: Boolean = false,
    leftSubtitle: String? = null,
    rightSubtitle: String? = null,
    rightTopOverride: @Composable (() -> Unit)? = null
) {
    val up = coin.change24h >= 0.0
    val borderColor = if (isKoth) GoldAccent.copy(alpha = 0.48f) else BorderSlate
    val bgBrush = if (isKoth) {
        Brush.radialGradient(
            colors = listOf(GoldAccent.copy(alpha = 0.17f), CardDark),
            radius = 700f
        )
    } else {
        Brush.linearGradient(listOf(CardDark, Color(0xFF101726)))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoinAvatar(imageUrl = coin.image, symbol = coin.symbol, size = 44.dp)
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                ) {
                    Text(
                        text = (if (isKoth) "👑 " else "") + coin.name.ifBlank { "Token" },
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "$${coin.symbol}",
                        color = TextMuted,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
                if (rightTopOverride != null) {
                    rightTopOverride()
                } else {
                    PillBadge(
                        text = String.format(Locale.US, "%s%.1f%%", if (up) "+" else "", coin.change24h),
                        tone = if (up) PillTone.GREEN else PillTone.RED
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = leftSubtitle ?: "${TonUtils.fmtPrice(coin.priceUsd)} • Vol ${TonUtils.fmtCompact(coin.vol24h)}",
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = rightSubtitle ?: "MCap ${TonUtils.fmtCompact(coin.fdvUsd)}",
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun StatBox(
    label: String,
    value: String,
    valueColor: Color = TextPrimary,
    subText: String? = null,
    backgroundColor: Color = CardDark,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(10.dp))
            .border(1.dp, BorderSlate, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = TextMuted,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = JetBrainsMono,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subText,
                color = TextMuted,
                fontSize = 10.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CardDark,
    contentColor: Color = TextPrimary,
    borderColor: Color = BorderSlate
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        border = if (borderColor == Color.Transparent) null else BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = text,
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ToastBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
    ) {
        Surface(
            color = CardHover,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BullishGreen),
            shadowElevation = 8.dp,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = message.orEmpty(),
                color = TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
            )
        }
    }
}
