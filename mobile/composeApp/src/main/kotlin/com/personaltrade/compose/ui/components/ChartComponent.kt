package com.personaltrade.compose.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personaltrade.compose.ui.theme.BullishGreen
import com.personaltrade.compose.ui.theme.BearishRed
import com.personaltrade.compose.ui.theme.DarkSurface
import com.personaltrade.shared.domain.SharedCandle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InteractivePriceChart(
    candles: List<SharedCandle>,
    selectedTimeframe: String,
    onTimeframeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var scrubIndex by remember { mutableStateOf<Int?>(null) }

    val timeframes = listOf("1D", "1W", "1M", "1Y")

    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Scrub price display if user is touching chart
            val activeCandle = scrubIndex?.let { idx ->
                if (idx in candles.indices) candles[idx] else null
            } ?: candles.lastOrNull()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    if (activeCandle != null) {
                        Text(
                            "₹%,.2f".format(activeCandle.close),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(activeCandle.timestamp))
                        Text(
                            dateStr,
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }

                // Timeframe Selector Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    timeframes.forEach { tf ->
                        val isSelected = (tf == selectedTimeframe)
                        TextButton(
                            onClick = { onTimeframeSelected(tf) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray
                            )
                        ) {
                            Text(tf, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (candles.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val minPrice = candles.minOf { it.low }
                val maxPrice = candles.maxOf { it.high }
                val priceRange = if (maxPrice - minPrice > 0) maxPrice - minPrice else 1.0
                val isBullish = candles.last().close >= candles.first().open
                val chartColor = if (isBullish) BullishGreen else BearishRed

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .pointerInput(candles) {
                            detectTapGestures(
                                onPress = { offset ->
                                    val idx = ((offset.x / size.width) * candles.size).toInt().coerceIn(0, candles.size - 1)
                                    scrubIndex = idx
                                    tryAwaitRelease()
                                    scrubIndex = null
                                }
                            )
                        }
                        .pointerInput(candles) {
                            detectDragGestures(
                                onDragEnd = { scrubIndex = null },
                                onDragCancel = { scrubIndex = null },
                                onDrag = { change, _ ->
                                    val idx = ((change.position.x / size.width) * candles.size).toInt().coerceIn(0, candles.size - 1)
                                    scrubIndex = idx
                                }
                            )
                        }
                ) {
                    val w = size.width
                    val h = size.height * 0.75f // Top 75% for price line
                    val volH = size.height * 0.20f // Bottom 20% for volume
                    val volY = size.height - volH

                    val stepX = w / (candles.size - 1).coerceAtLeast(1)

                    val linePath = Path()
                    val fillPath = Path()

                    candles.forEachIndexed { i, candle ->
                        val x = i * stepX
                        val normalizedPrice = (candle.close - minPrice) / priceRange
                        val y = h - (normalizedPrice.toFloat() * h)

                        if (i == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }

                    fillPath.lineTo(w, h)
                    fillPath.close()

                    // Draw gradient area
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(chartColor.copy(alpha = 0.35f), chartColor.copy(alpha = 0.0f)),
                            startY = 0f,
                            endY = h
                        )
                    )

                    // Draw price line
                    drawPath(
                        path = linePath,
                        color = chartColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Draw Volume Bars at bottom
                    val maxVol = candles.maxOf { it.volume }.coerceAtLeast(1L).toFloat()
                    val barWidth = (w / candles.size) * 0.65f
                    candles.forEachIndexed { i, candle ->
                        val x = i * stepX - (barWidth / 2)
                        val barH = (candle.volume / maxVol) * volH
                        val isUp = candle.close >= candle.open
                        drawRect(
                            color = if (isUp) BullishGreen.copy(alpha = 0.4f) else BearishRed.copy(alpha = 0.4f),
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barWidth, barH)
                        )
                    }

                    // Draw scrub crosshair line if user touches chart
                    scrubIndex?.let { idx ->
                        if (idx in candles.indices) {
                            val scrubX = idx * stepX
                            drawLine(
                                color = Color.White.copy(alpha = 0.5f),
                                start = Offset(scrubX, 0f),
                                end = Offset(scrubX, size.height),
                                strokeWidth = 1.dp.toPx()
                            )

                            val candle = candles[idx]
                            val normY = (candle.close - minPrice) / priceRange
                            val scrubY = h - (normY.toFloat() * h)
                            drawCircle(
                                color = Color.White,
                                radius = 4.dp.toPx(),
                                center = Offset(scrubX, scrubY)
                            )
                        }
                    }
                }
            }
        }
    }
}
