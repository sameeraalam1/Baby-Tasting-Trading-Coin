package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartConfig
import com.example.data.model.ChartTheme
import com.example.data.model.ChartType
import com.example.data.model.OhlcvCandle
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.CardDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InnerDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.TonUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CandlestickChart(
    candles: List<OhlcvCandle>,
    config: ChartConfig,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    if (isLoading && candles.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(235.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "Loading chart...", color = TextMuted, fontSize = 13.sp)
        }
        return
    }

    if (candles.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(235.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "No chart trades yet", color = TextMuted, fontSize = 13.sp)
        }
        return
    }

    val displayCandles = remember(candles) { candles.takeLast(64) }
    var selectedIdx by remember(displayCandles) { mutableStateOf<Int?>(null) }

    val upColor = if (config.theme == ChartTheme.BLUE_GOLD) BlueAccent else BullishGreen
    val downColor = if (config.theme == ChartTheme.BLUE_GOLD) GoldAccent else BearishRed

    val rawMin = remember(displayCandles, config.targetPrice) {
        val candleMin = displayCandles.minOf { min(it.low, min(it.open, it.close)) }
        val tp = config.targetPrice
        if (tp != null && tp > 0.0) min(candleMin, tp) else candleMin
    }
    val rawMax = remember(displayCandles, config.targetPrice) {
        val candleMax = displayCandles.maxOf { max(it.high, max(it.open, it.close)) }
        val tp = config.targetPrice
        if (tp != null && tp > 0.0) max(candleMax, tp) else candleMax
    }
    val priceSpan = (rawMax - rawMin).takeIf { it > 0.0 } ?: (rawMax * 0.05).coerceAtLeast(1e-8)
    val minPrice = rawMin - priceSpan * 0.06
    val maxPrice = rawMax + priceSpan * 0.06
    val totalSpan = (maxPrice - minPrice).coerceAtLeast(1e-9)
    val maxVol = remember(displayCandles) { displayCandles.maxOf { it.volume }.coerceAtLeast(1e-9) }

    val activeCandle = selectedIdx?.let { displayCandles.getOrNull(it) } ?: displayCandles.last()

    Column(modifier = modifier.fillMaxWidth()) {
        // Live OHLCV readout header
        val timeFmt = remember { SimpleDateFormat("MMM d HH:mm", Locale.US) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(InnerDark, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "O:${TonUtils.fmtPrice(activeCandle.open)}  H:${TonUtils.fmtPrice(activeCandle.high)}  L:${TonUtils.fmtPrice(activeCandle.low)}  C:${TonUtils.fmtPrice(activeCandle.close)}",
                color = if (activeCandle.close >= activeCandle.open) upColor else downColor,
                fontSize = 10.sp,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = timeFmt.format(Date(activeCandle.timeSec * 1000L)),
                color = TextMuted,
                fontSize = 10.sp,
                fontFamily = JetBrainsMono
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(215.dp)
                .background(CardDark)
                .pointerInput(displayCandles) {
                    detectTapGestures(
                        onTap = { offset ->
                            val idx = ((offset.x / size.width.toFloat()) * displayCandles.size)
                                .roundToInt()
                                .coerceIn(0, displayCandles.lastIndex)
                            selectedIdx = if (selectedIdx == idx) null else idx
                        }
                    )
                }
                .pointerInput(displayCandles) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, _ ->
                            val idx = ((change.position.x / size.width.toFloat()) * displayCandles.size)
                                .toInt()
                                .coerceIn(0, displayCandles.lastIndex)
                            selectedIdx = idx
                        },
                        onDragEnd = { selectedIdx = null },
                        onDragCancel = { selectedIdx = null }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val priceAreaBottom = h * 0.78f
                val priceAreaTop = h * 0.06f
                val priceAreaHeight = (priceAreaBottom - priceAreaTop).coerceAtLeast(1f)
                val volTop = h * 0.82f
                val volHeight = (h - volTop).coerceAtLeast(1f)

                fun yForPrice(p: Double): Float {
                    val norm = ((p - minPrice) / totalSpan).toFloat().coerceIn(0f, 1f)
                    return priceAreaBottom - norm * priceAreaHeight
                }

                // Subtle grid lines
                val gridColor = Color(0xFF1C2436)
                for (i in 0..3) {
                    val gy = priceAreaTop + (priceAreaHeight * i / 3f)
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                }
                val colCount = 4
                for (i in 1 until colCount) {
                    val gx = w * i / colCount.toFloat()
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                }

                val stepX = w / displayCandles.size.coerceAtLeast(1)
                val candleBodyW = (stepX * 0.62f).coerceIn(2f, 14.dp.toPx())

                // Volume histogram
                displayCandles.forEachIndexed { idx, c ->
                    val cx = idx * stepX + stepX / 2f
                    val vH = ((c.volume / maxVol).toFloat().coerceIn(0f, 1f)) * volHeight
                    val barColor = if (c.close >= c.open) upColor.copy(alpha = 0.28f) else downColor.copy(alpha = 0.28f)
                    drawRect(
                        color = barColor,
                        topLeft = Offset(cx - candleBodyW / 2f, h - vH),
                        size = Size(candleBodyW, vH)
                    )
                }

                if (config.type == ChartType.LINE) {
                    val linePath = Path()
                    val fillPath = Path()
                    displayCandles.forEachIndexed { idx, c ->
                        val cx = idx * stepX + stepX / 2f
                        val cy = yForPrice(c.close)
                        if (idx == 0) {
                            linePath.moveTo(cx, cy)
                            fillPath.moveTo(cx, priceAreaBottom)
                            fillPath.lineTo(cx, cy)
                        } else {
                            linePath.lineTo(cx, cy)
                            fillPath.lineTo(cx, cy)
                        }
                        if (idx == displayCandles.lastIndex) {
                            fillPath.lineTo(cx, priceAreaBottom)
                            fillPath.close()
                        }
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(upColor.copy(alpha = 0.28f), Color.Transparent),
                            startY = priceAreaTop,
                            endY = priceAreaBottom
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = upColor,
                        style = Stroke(width = 2.dp.toPx())
                    )
                } else {
                    displayCandles.forEachIndexed { idx, c ->
                        val cx = idx * stepX + stepX / 2f
                        val isUp = c.close >= c.open
                        val col = if (isUp) upColor else downColor
                        val yHigh = yForPrice(c.high)
                        val yLow = yForPrice(c.low)
                        val yOpen = yForPrice(c.open)
                        val yClose = yForPrice(c.close)

                        drawLine(
                            color = col,
                            start = Offset(cx, yHigh),
                            end = Offset(cx, yLow),
                            strokeWidth = 1.4.dp.toPx()
                        )
                        val bodyTop = min(yOpen, yClose)
                        val bodyHeight = max(2.dp.toPx(), kotlin.math.abs(yClose - yOpen))
                        drawRect(
                            color = col,
                            topLeft = Offset(cx - candleBodyW / 2f, bodyTop),
                            size = Size(candleBodyW, bodyHeight)
                        )
                    }
                }

                // Target Price dashed gold line
                val tp = config.targetPrice
                if (tp != null && tp > 0.0) {
                    val ty = yForPrice(tp)
                    drawLine(
                        color = GoldAccent,
                        start = Offset(0f, ty),
                        end = Offset(w, ty),
                        strokeWidth = 1.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                    )
                }

                // Crosshair if scrubbing
                selectedIdx?.let { idx ->
                    val c = displayCandles[idx]
                    val cx = idx * stepX + stepX / 2f
                    val cy = yForPrice(c.close)
                    drawLine(
                        color = TextMuted.copy(alpha = 0.7f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, h),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawLine(
                        color = TextMuted.copy(alpha = 0.7f),
                        start = Offset(0f, cy),
                        end = Offset(w, cy),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawCircle(color = TextPrimary, radius = 4.dp.toPx(), center = Offset(cx, cy))
                }
            }

            // Right-side min/max price labels
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = TonUtils.fmtPrice(maxPrice),
                    color = TextMuted,
                    fontSize = 9.5.sp,
                    fontFamily = JetBrainsMono
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 48.dp, end = 4.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = TonUtils.fmtPrice(minPrice),
                    color = TextMuted,
                    fontSize = 9.5.sp,
                    fontFamily = JetBrainsMono
                )
            }
            config.targetPrice?.takeIf { it > 0.0 }?.let { tp ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .background(GoldAccent, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Target ${TonUtils.fmtPrice(tp)}",
                        color = Color(0xFF1B1302),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = JetBrainsMono
                    )
                }
            }
        }
    }
}
