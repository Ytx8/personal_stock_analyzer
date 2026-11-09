package com.personaltrade.compose.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personaltrade.compose.ui.theme.*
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
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(activeCandle.timestamp))
                        Text(
                            dateStr,
                            fontSize = 11.sp,
                            color = MutedText
                        )
                    }
                }

                // Timeframe Selector Pills
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    timeframes.forEach { tf ->
                        val isSelected = (tf == selectedTimeframe)
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(if (isSelected) CyberNeonTeal.copy(alpha = 0.2f) else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                tf,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) CyberNeonTeal else MutedText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (candles.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CyberNeonTeal)
                }
            } else {
                val minPrice = candles.minOf { it.low }
                val maxPrice = candles.maxOf { it.high }
                val priceRange = if (maxPrice - minPrice > 0) maxPrice - minPrice else 1.0
                val isBullish = candles.last().close >= candles.first().open
                val chartColor = if (isBullish) CyberNeonTeal else BearishRed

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
                    val h = size.height * 0.75f
                    val volH = size.height * 0.20f
                    val stepX = w / (candles.size - 1).coerceAtLeast(1)

                    val points = candles.mapIndexed { i, candle ->
                        val x = i * stepX
                        val normalizedPrice = (candle.close - minPrice) / priceRange
                        val y = h - (normalizedPrice.toFloat() * h)
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.size - 1) {
                            val p0 = points[i]
                            val p1 = points[i + 1]
                            val midX = (p0.x + p1.x) / 2
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }

                    // Ambient gradient under the curve
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(chartColor.copy(alpha = 0.35f), Color.Transparent),
                            startY = 0f,
                            endY = h
                        )
                    )

                    // Ambient glow stroke
                    drawPath(
                        path = linePath,
                        color = chartColor.copy(alpha = 0.3f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Main crisp price line
                    drawPath(
                        path = linePath,
                        color = chartColor,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Volume Bars at bottom
                    val maxVol = candles.maxOf { it.volume }.coerceAtLeast(1L).toFloat()
                    val barWidth = (w / candles.size) * 0.65f
                    candles.forEachIndexed { i, candle ->
                        val x = i * stepX - (barWidth / 2)
                        val barH = (candle.volume / maxVol) * volH
                        val isUp = candle.close >= candle.open
                        drawRect(
                            color = if (isUp) CyberNeonTeal.copy(alpha = 0.35f) else BearishRed.copy(alpha = 0.35f),
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barWidth, barH)
                        )
                    }

                    // Interactive touch scrub cursor & glowing pin
                    scrubIndex?.let { idx ->
                        if (idx in points.indices) {
                            val pt = points[idx]
                            drawLine(
                                color = Color.White.copy(alpha = 0.4f),
                                start = Offset(pt.x, 0f),
                                end = Offset(pt.x, size.height),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawCircle(
                                color = chartColor.copy(alpha = 0.4f),
                                radius = 9.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 4.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Portfolio Performance Area Chart card matching the hero chart in the reference image.
 */
@Composable
fun PortfolioPerformanceCard(
    currentValue: String = "₹48,250",
    timeframe: String = "1M",
    onTimeframeSelected: (String) -> Unit = {},
    points: List<Float> = listOf(28f, 32f, 30f, 36f, 34f, 42f, 38f, 45f, 48.25f),
    dates: List<String> = listOf("Apr 28", "May 5", "May 12", "May 19", "May 26"),
    modifier: Modifier = Modifier
) {
    val timeframes = listOf("1H", "1D", "1W", "1M", "3M", "1Y")

    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "PORTFOLIO PERFORMANCE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MutedText,
                    letterSpacing = 0.8.sp
                )

                // Timeframe Selector Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    timeframes.forEach { tf ->
                        val isSelected = (tf == timeframe)
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(if (isSelected) CyberNeonTeal.copy(alpha = 0.2f) else Color.Transparent)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                tf,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) CyberNeonTeal else DimText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Chart Canvas with Pin Tooltip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height - 20f
                    val minVal = points.minOrNull() ?: 0f
                    val maxVal = points.maxOrNull() ?: 1f
                    val range = if (maxVal - minVal == 0f) 1f else maxVal - minVal
                    val stepX = w / (points.size - 1)

                    val coords = points.mapIndexed { idx, v ->
                        val x = idx * stepX
                        val normY = (v - minVal) / range
                        val y = h - (normY * (h - 15f)) - 10f
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.size - 1) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }

                    // Soft glowing green gradient fill
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(CyberNeonTeal.copy(alpha = 0.32f), Color.Transparent),
                            startY = 0f,
                            endY = h
                        )
                    )

                    // Ambient glow stroke
                    drawPath(
                        path = linePath,
                        color = CyberNeonTeal.copy(alpha = 0.35f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Sharp neon green line
                    drawPath(
                        path = linePath,
                        color = CyberNeonTeal,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // End point glowing pin
                    val lastPt = coords.last()
                    drawCircle(color = CyberNeonTeal.copy(alpha = 0.3f), radius = 8.dp.toPx(), center = lastPt)
                    drawCircle(color = CyberNeonTeal, radius = 4.dp.toPx(), center = lastPt)
                }

                // Hover pin card preview at top-right
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-24).dp, y = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkSurfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Today", fontSize = 9.sp, color = MutedText)
                        Text(currentValue, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // X-Axis Dates
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dates.forEach { dt ->
                    Text(dt, fontSize = 10.sp, color = DimText)
                }
            }
        }
    }
}
