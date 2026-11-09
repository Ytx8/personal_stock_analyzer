package com.personaltrade.compose.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personaltrade.compose.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sleek glowing mini-sparkline for KPI cards and stock rows.
 */
@Composable
fun MiniSparkline(
    data: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    showFill: Boolean = true
) {
    if (data.size < 2) return

    val minVal = data.minOrNull() ?: 0f
    val maxVal = data.maxOrNull() ?: 1f
    val range = if (maxVal - minVal == 0f) 1f else maxVal - minVal

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val stepX = width / (data.size - 1)

        val points = data.mapIndexed { index, value ->
            val x = index * stepX
            val normalizedY = (value - minVal) / range
            val y = height - (normalizedY * (height - 8f)) - 4f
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

        if (showFill) {
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(color.copy(alpha = 0.28f), Color.Transparent),
                    startY = 0f,
                    endY = height
                )
            )
        }

        // Ambient glow stroke
        drawPath(
            path = linePath,
            color = color.copy(alpha = 0.35f),
            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Main crisp line
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * TradeVision KPI Metric Card (Total Portfolio, 24H P/L, Win Rate, Active Positions).
 */
@Composable
fun TradeVisionStatCard(
    title: String,
    value: String,
    changePercent: String?,
    icon: ImageVector,
    accentColor: Color,
    sparklineData: List<Float>,
    isPositive: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedText,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (changePercent != null) {
                    val badgeColor = if (isPositive) CyberNeonTeal else BearishRed
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(badgeColor.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = changePercent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                MiniSparkline(
                    data = sparklineData,
                    color = accentColor,
                    modifier = Modifier
                        .width(70.dp)
                        .height(26.dp)
                )
            }
        }
    }
}

/**
 * Half-circle Market Sentiment (Fear & Greed) Gauge from the reference image.
 */
@Composable
fun MarketSentimentGaugeCard(
    score: Int = 78,
    label: String = "Greed",
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "MARKET SENTIMENT",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MutedText,
                letterSpacing = 0.8.sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(190.dp, 100.dp)) {
                    val strokeWidth = 14.dp.toPx()
                    val arcSize = Size(size.width - strokeWidth, (size.height * 2) - strokeWidth)
                    val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

                    // Background track
                    drawArc(
                        color = DarkSurfaceVariant,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    // Rainbow sentiment gradient
                    val gradient = Brush.sweepGradient(
                        colors = listOf(
                            BearishRed,
                            CyberGold,
                            CyberNeonTeal
                        ),
                        center = Offset(size.width / 2, size.height)
                    )

                    val activeSweep = (score / 100f).coerceIn(0f, 1f) * 180f
                    drawArc(
                        brush = gradient,
                        startAngle = 180f,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                // Center score & label
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset(y = 12.dp)
                ) {
                    Text(
                        text = "$score",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CyberNeonTeal
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0", fontSize = 11.sp, color = DimText)
                Text("100", fontSize = 11.sp, color = DimText)
            }
        }
    }
}

/**
 * Asset Allocation Donut Chart Card from reference image.
 */
@Composable
fun AssetAllocationDonutCard(
    totalValue: String = "₹48,250",
    allocations: List<Triple<String, Float, Color>> = listOf(
        Triple("RELIANCE", 45f, CyberGold),
        Triple("TCS", 25f, CyberCyan),
        Triple("HDFCBANK", 15f, CyberPurple),
        Triple("CASH", 10f, CyberNeonTeal),
        Triple("OTHER", 5f, MutedText)
    ),
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "ASSET ALLOCATION",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MutedText,
                letterSpacing = 0.8.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Donut Chart on the Left
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(110.dp)) {
                        val strokeWidth = 18.dp.toPx()
                        var currentAngle = -90f
                        val total = allocations.sumOf { it.second.toDouble() }.toFloat()

                        allocations.forEach { (_, percent, color) ->
                            val sweep = (percent / total) * 360f
                            drawArc(
                                color = color,
                                startAngle = currentAngle + 2f,
                                sweepAngle = (sweep - 4f).coerceAtLeast(1f),
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            currentAngle += sweep
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Total", fontSize = 10.sp, color = MutedText)
                        Text(
                            totalValue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Legend on the Right
                Column(
                    modifier = Modifier.padding(start = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allocations.forEach { (name, percent, color) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.width(150.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                            Text(
                                "${percent.toInt()}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cyber AI Trading Radar Widget with pulsating scanner effect.
 */
@Composable
fun AiTradingSignalsRadarCard(
    activeSignalCount: Int = 3,
    nextScanText: String = "00 : 18 : 24",
    onScanMarket: () -> Unit = {},
    onViewAll: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "RadarSweep")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "AI TRADING SIGNALS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MutedText,
                    letterSpacing = 0.8.sp
                )
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(CyberNeonTeal.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        "$activeSignalCount ACTIVE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberNeonTeal
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Holographic Concentric Radar Rings
            Box(
                modifier = Modifier.size(110.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2, size.height / 2)

                    // Outer faint ring
                    drawCircle(
                        color = CyberNeonTeal.copy(alpha = 0.15f),
                        radius = size.width / 2 - 2f,
                        style = Stroke(width = 1.5f)
                    )

                    // Pulsing middle ring
                    drawCircle(
                        color = CyberNeonTeal.copy(alpha = pulseAlpha * 0.4f),
                        radius = size.width / 3,
                        style = Stroke(width = 2f)
                    )

                    // Inner bright ring
                    drawCircle(
                        color = CyberNeonTeal.copy(alpha = 0.6f),
                        radius = size.width / 5,
                        style = Stroke(width = 1.5f)
                    )

                    // Crosshairs
                    drawLine(
                        color = CyberNeonTeal.copy(alpha = 0.2f),
                        start = Offset(center.x, 0f),
                        end = Offset(center.x, size.height),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = CyberNeonTeal.copy(alpha = 0.2f),
                        start = Offset(0f, center.y),
                        end = Offset(size.width, center.y),
                        strokeWidth = 1f
                    )
                }

                // Center glowing emblem
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CyberNeonTeal.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = CyberNeonTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Next Scan / Signal Refresh", fontSize = 11.sp, color = MutedText)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = nextScanText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 2.sp
            )
            Text(
                "HRS   MIN   SEC",
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = DimText,
                letterSpacing = 3.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onScanMarket,
                colors = ButtonDefaults.buttonColors(containerColor = CyberNeonTeal),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Scan 35+ NSE Stocks",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

/**
 * Top Market Stock Row Item with Logo Avatar, Ticker, Price, Change Badge & Mini Sparkline.
 */
@Composable
fun TopMarketRowItem(
    symbol: String,
    companyName: String,
    price: Double,
    change: Double,
    changePercent: Double,
    sparklineData: List<Float>,
    avatarColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPos = change >= 0
    val badgeColor = if (isPos) CyberNeonTeal else BearishRed

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Stock Avatar & Info
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1.3f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = symbol.take(2),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = avatarColor
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                    text = symbol,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White
                )
                Text(
                    text = companyName,
                    fontSize = 11.sp,
                    color = MutedText,
                    maxLines = 1
                )
            }
        }

        // Price
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "₹%,.2f".format(price),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White
            )
            Box(
                modifier = Modifier
                    .clip(PillShape)
                    .background(badgeColor.copy(alpha = 0.12f))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${if (isPos) "+" else ""}${changePercent}%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Mini Sparkline
        MiniSparkline(
            data = sparklineData,
            color = badgeColor,
            modifier = Modifier
                .width(60.dp)
                .height(26.dp)
        )
    }
}

/**
 * Bottom trust/feature indicators from the bottom of the reference image.
 */
@Composable
fun BottomTrustFeaturesBar(modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrustItem(icon = Icons.AutoMirrored.Filled.TrendingUp, text = "REAL-TIME\nNSE DATA")
            TrustItem(icon = Icons.Default.AutoAwesome, text = "AI QUANT\nANALYTICS")
            TrustItem(icon = Icons.Default.Shield, text = "SMART RISK\nENGINE")
            TrustItem(icon = Icons.Default.Lock, text = "ENCRYPTED\n& SECURE")
        }
    }
}

@Composable
private fun TrustItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CyberNeonTeal,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = MutedText,
            lineHeight = 11.sp,
            letterSpacing = 0.5.sp
        )
    }
}
