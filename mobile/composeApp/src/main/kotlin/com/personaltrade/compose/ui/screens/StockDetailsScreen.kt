package com.personaltrade.compose.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personaltrade.compose.ui.components.InteractivePriceChart
import com.personaltrade.compose.ui.theme.*
import com.personaltrade.shared.domain.SharedStockDetails
import com.personaltrade.shared.presentation.StockDetailsUiState
import com.personaltrade.shared.presentation.StockDetailsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailsScreen(
    viewModel: StockDetailsViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = when (val state = uiState) {
                        is StockDetailsUiState.Success -> state.details.symbol
                        else -> "Stock Details"
                    }
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val isWatched = (uiState as? StockDetailsUiState.Success)?.isWatched ?: false
                    IconButton(onClick = { viewModel.toggleWatchlist() }) {
                        Icon(
                            imageVector = if (isWatched) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Watchlist",
                            tint = if (isWatched) BearishRed else Color.Gray
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (val state = uiState) {
                is StockDetailsUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is StockDetailsUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Stock Data Unavailable", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(state.message, color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(18.dp))
                        FilledTonalButton(onClick = { viewModel.loadStock(viewModel.currentStockSymbol) }) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry Connection", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                is StockDetailsUiState.Success -> {
                    StockDetailsContent(
                        details = state.details,
                        candles = state.candles,
                        selectedTimeframe = state.selectedTimeframe,
                        onTimeframeSelected = { viewModel.setTimeframe(it) }
                    )
                }
            }
        }
    }
}

@Composable
fun StockDetailsContent(
    details: SharedStockDetails,
    candles: List<com.personaltrade.shared.domain.SharedCandle>,
    selectedTimeframe: String,
    onTimeframeSelected: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Stock Header Overview
        item {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        details.companyName,
                        fontSize = 14.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    details.sector?.let {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AccentBlue.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(it, fontSize = 10.sp, color = AccentBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "₹%,.2f".format(details.cmp),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )

                    val isPos = details.change >= 0
                    val sign = if (isPos) "+" else ""
                    val formattedChange = "%,.2f".format(details.change)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isPos) BullishGreen.copy(alpha = 0.2f) else BearishRed.copy(alpha = 0.2f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "$sign₹$formattedChange (${details.changePercent}%)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPos) BullishGreen else BearishRed
                        )
                    }
                }
            }
        }

        // Interactive Price Chart
        item {
            InteractivePriceChart(
                candles = candles,
                selectedTimeframe = selectedTimeframe,
                onTimeframeSelected = onTimeframeSelected
            )
        }

        // 52-Week & Day Range Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PRICE RANGES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))

                    RangeBar(
                        label = "Day Range",
                        low = details.dayLow,
                        high = details.dayHigh,
                        current = details.cmp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    RangeBar(
                        label = "52-Week Range",
                        low = details.yearLow,
                        high = details.yearHigh,
                        current = details.cmp
                    )
                }
            }
        }

        // Key Fundamentals Grid
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("KEY FUNDAMENTALS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatItem("P/E Ratio", "%.1f".format(details.peRatio))
                        StatItem("Market Cap", "₹%,.0f Cr".format(details.marketCapCr))
                        StatItem("Debt/Equity", "%.2f".format(details.debtToEquity))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatItem("ROCE", "%.1f%%".format(details.roce), isHighlight = details.roce > 15.0)
                        StatItem("ROE", "%.1f%%".format(details.roe), isHighlight = details.roe > 15.0)
                        StatItem("Volume", "%,d".format(details.volume))
                    }
                }
            }
        }

        // Key Technical Indicators Grid
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("TECHNICAL INDICATORS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatItem("20 EMA", "₹%,.1f".format(details.ema20))
                        StatItem("50 EMA", "₹%,.1f".format(details.ema50))
                        StatItem(
                            "RSI (14)",
                            "%.1f".format(details.rsi14),
                            isHighlight = details.rsi14 in 50.0..65.0
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "MACD: ${details.macdStatus.replace('_', ' ')}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentBlue
                    )
                }
            }
        }

        // Summary Note
        item {
            Text(
                details.summary,
                fontSize = 12.sp,
                color = Color.Gray,
                lineHeight = 17.sp,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
    }
}

@Composable
fun RangeBar(label: String, low: Double, high: Double, current: Double) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text("₹%,.1f".format(current), fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        val range = (high - low).coerceAtLeast(0.01)
        val progress = ((current - low) / range).coerceIn(0.0, 1.0).toFloat()

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = AccentBlue,
            trackColor = DarkSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Low: ₹%,.1f".format(low), fontSize = 10.sp, color = Color.Gray)
            Text("High: ₹%,.1f".format(high), fontSize = 10.sp, color = Color.Gray)
        }
    }
}

@Composable
fun StatItem(label: String, value: String, isHighlight: Boolean = false) {
    Column(modifier = Modifier.width(95.dp)) {
        Text(label, fontSize = 11.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isHighlight) BullishGreen else Color.White
        )
    }
}
