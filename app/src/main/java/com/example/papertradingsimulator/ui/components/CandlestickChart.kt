package com.example.papertradingsimulator.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.papertradingsimulator.R
import com.example.papertradingsimulator.domain.model.CandleStick
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CandlestickChart(
    candles: List<CandleStick>,
    selectedInterval: String,
    isLoading: Boolean,
    errorMessage: String?,
    onIntervalSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val intervals = listOf("1m", "5m", "15m", "1h", "1d")

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header & Timeframe Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.price_chart),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    intervals.forEach { interval ->
                        val isSelected = interval == selectedInterval
                        FilterChip(
                            selected = isSelected,
                            onClick = { onIntervalSelected(interval) },
                            label = {
                                Text(
                                    text = interval,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Chart Canvas Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading && candles.isEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                } else if (!errorMessage.isNullOrEmpty() && candles.isEmpty()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (candles.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_candle_data_available),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    CandleCanvas(candles = candles)
                }
            }
        }
    }
}

@Composable
private fun CandleCanvas(candles: List<CandleStick>) {
    val textMeasurer = rememberTextMeasurer()
    var selectedCandle by remember { mutableStateOf<CandleStick?>(null) }
    var touchX by remember { mutableFloatStateOf(-1f) }

    val bullColor = Color(0xFF00C853)
    val bearColor = Color(0xFFFF3D00)
    val gridColor = Color.Gray.copy(alpha = 0.2f)
    val crosshairColor = Color.White.copy(alpha = 0.6f)
    val labelStyle = TextStyle(
        fontSize = 10.sp,
        color = Color.Gray
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Active/Hovered Candle Header Tooltip
        selectedCandle?.let { candle ->
            val dateStr = remember(candle.openTime) {
                SimpleDateFormat("HH:mm:ss dd MMM", Locale.US).format(Date(candle.openTime))
            }
            val isBull = candle.close.compareTo(candle.open) >= 0
            val color = if (isBull) bullColor else bearColor

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = dateStr, fontSize = 10.sp, color = Color.Gray)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "O: $%,.2f".format(Locale.US, candle.open.toDouble()), fontSize = 10.sp, color = color)
                    Text(text = "H: $%,.2f".format(Locale.US, candle.high.toDouble()), fontSize = 10.sp, color = color)
                    Text(text = "L: $%,.2f".format(Locale.US, candle.low.toDouble()), fontSize = 10.sp, color = color)
                    Text(text = "C: $%,.2f".format(Locale.US, candle.close.toDouble()), fontSize = 10.sp, color = color)
                }
            }
        } ?: Spacer(modifier = Modifier.height(20.dp))

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 8.dp, end = 50.dp)
                .pointerInput(candles) {
                    detectTapGestures(
                        onPress = { offset ->
                            touchX = offset.x
                            val totalCandles = candles.size
                            val candleWidth = size.width.toFloat() / totalCandles
                            val index = (touchX / candleWidth).toInt().coerceIn(0, totalCandles - 1)
                            selectedCandle = candles.getOrNull(index)
                        }
                    )
                }
                .pointerInput(candles) {
                    detectTransformGestures { _, pan, _, _ ->
                        touchX += pan.x
                        val totalCandles = candles.size
                        val candleWidth = size.width.toFloat() / totalCandles
                        val index = (touchX / candleWidth).toInt().coerceIn(0, totalCandles - 1)
                        selectedCandle = candles.getOrNull(index)
                    }
                }
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            if (candles.isEmpty() || canvasWidth <= 0 || canvasHeight <= 0) return@Canvas

            var minPrice = candles.minOf { it.low.toDouble() }
            var maxPrice = candles.maxOf { it.high.toDouble() }
            if (minPrice >= maxPrice) {
                minPrice *= 0.99
                maxPrice *= 1.01
            }

            val rawRange = maxPrice - minPrice
            val priceRange = if (rawRange <= 0.0) 1.0 else rawRange

            fun priceToY(price: Double): Float {
                return (canvasHeight - ((price - minPrice) / priceRange * canvasHeight)).toFloat()
            }

            // Draw horizontal price grid lines (4 levels)
            val gridLevels = 4
            val dashPathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            for (i in 0..gridLevels) {
                val price = minPrice + (priceRange * i / gridLevels)
                val y = priceToY(price)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(canvasWidth, y),
                    strokeWidth = 1f,
                    pathEffect = dashPathEffect
                )

                // Draw Y-Axis price labels on right margin
                val priceText = "$%,.0f".format(Locale.US, price)
                drawText(
                    textMeasurer = textMeasurer,
                    text = priceText,
                    topLeft = Offset(canvasWidth + 6f, y - 12f),
                    style = labelStyle
                )
            }

            // Draw Candlesticks
            val count = candles.size
            val candleWidth = canvasWidth / count
            val bodyWidth = (candleWidth * 0.7f).coerceAtLeast(2f)

            candles.forEachIndexed { index, candle ->
                val centerX = index * candleWidth + (candleWidth / 2f)
                val isBullish = candle.close.compareTo(candle.open) >= 0
                val candleColor = if (isBullish) bullColor else bearColor

                val highY = priceToY(candle.high.toDouble())
                val lowY = priceToY(candle.low.toDouble())
                val openY = priceToY(candle.open.toDouble())
                val closeY = priceToY(candle.close.toDouble())

                // Draw Wick
                drawLine(
                    color = candleColor,
                    start = Offset(centerX, highY),
                    end = Offset(centerX, lowY),
                    strokeWidth = 2f
                )

                // Draw Body
                val topY = minOf(openY, closeY)
                val bodyHeight = maxOf(Math.abs(openY - closeY), 2f)

                drawRect(
                    color = candleColor,
                    topLeft = Offset(centerX - (bodyWidth / 2f), topY),
                    size = Size(bodyWidth, bodyHeight)
                )
            }

            // Draw Crosshair if active
            selectedCandle?.let { candle ->
                val index = candles.indexOf(candle)
                if (index != -1) {
                    val crosshairX = index * candleWidth + (candleWidth / 2f)
                    val crosshairY = priceToY(candle.close.toDouble())

                    // Vertical Crosshair line
                    drawLine(
                        color = crosshairColor,
                        start = Offset(crosshairX, 0f),
                        end = Offset(crosshairX, canvasHeight),
                        strokeWidth = 1.5f,
                        pathEffect = dashPathEffect
                    )

                    // Horizontal Crosshair line
                    drawLine(
                        color = crosshairColor,
                        start = Offset(0f, crosshairY),
                        end = Offset(canvasWidth, crosshairY),
                        strokeWidth = 1.5f,
                        pathEffect = dashPathEffect
                    )

                    // Highlight point
                    drawCircle(
                        color = Color.White,
                        radius = 4f,
                        center = Offset(crosshairX, crosshairY)
                    )
                }
            }
        }
    }
}