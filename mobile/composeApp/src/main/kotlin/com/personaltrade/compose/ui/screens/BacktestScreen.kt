package com.personaltrade.compose.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personaltrade.compose.ui.theme.*
import com.personaltrade.shared.domain.SharedBacktestReport
import com.personaltrade.shared.domain.SharedBacktestTrade
import com.personaltrade.shared.presentation.BacktestUiState
import com.personaltrade.shared.presentation.BacktestViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BacktestScreen(viewModel: BacktestViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val state = uiState as? BacktestUiState.Config ?: return

    val stocks = listOf(
        "RELIANCE", "TCS", "INFY", "HDFCBANK", "ICICIBANK", "TATAMOTORS",
        "BHARTIARTL", "LT", "SBIN", "BAJFINANCE", "TITAN", "SUNPHARMA",
        "TRENT", "HAL", "BEL", "ITC", "M&M", "HCLTECH", "MARUTI", "ZOMATO"
    )
    val strategies = listOf("SWING", "LONG_TERM", "INTRADAY")
    val capitalTiers = listOf(50000.0, 100000.0, 250000.0, 500000.0, 1000000.0)

    var selectedSym by remember { mutableStateOf(state.selectedSymbol) }
    var selectedStrat by remember { mutableStateOf(state.selectedStrategy) }
    var selectedCap by remember { mutableStateOf(state.initialCapital) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Strategy Backtesting", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.White)
                        Text("Realistic Slippage & Indian Tax Friction", fontSize = 11.sp, color = MutedText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(DarkBackground)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Parameter Selection Card
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = CyberCardShape,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("SELECT EQUITY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MutedText, letterSpacing = 0.8.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(stocks) { sym ->
                                val isSelected = (sym == selectedSym)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedSym = sym },
                                    label = { Text(sym, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyberNeonTeal,
                                        selectedLabelColor = Color.Black,
                                        containerColor = DarkSurfaceVariant,
                                        labelColor = Color.White
                                    ),
                                    border = BorderStroke(1.dp, if (isSelected) CyberNeonTeal else DarkBorder),
                                    shape = PillShape
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("SELECT STRATEGY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MutedText, letterSpacing = 0.8.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(strategies) { strat ->
                                val isSelected = (strat == selectedStrat)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedStrat = strat },
                                    label = { Text(strat, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyberCyan,
                                        selectedLabelColor = Color.Black,
                                        containerColor = DarkSurfaceVariant,
                                        labelColor = Color.White
                                    ),
                                    border = BorderStroke(1.dp, if (isSelected) CyberCyan else DarkBorder),
                                    shape = PillShape
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("SELECT PORTFOLIO CAPITAL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MutedText, letterSpacing = 0.8.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(capitalTiers) { cap ->
                                val isSelected = (cap == selectedCap)
                                val label = when (cap) {
                                    50000.0 -> "₹50,000"
                                    100000.0 -> "₹1 Lakh"
                                    250000.0 -> "₹2.5 Lakh"
                                    500000.0 -> "₹5 Lakh"
                                    1000000.0 -> "₹10 Lakh"
                                    else -> "₹%,.0f".format(cap)
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCap = cap },
                                    label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyberPurple,
                                        selectedLabelColor = Color.Black,
                                        containerColor = DarkSurfaceVariant,
                                        labelColor = Color.White
                                    ),
                                    border = BorderStroke(1.dp, if (isSelected) CyberPurple else DarkBorder),
                                    shape = PillShape
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.runBacktest(selectedSym, selectedStrat, selectedCap) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isRunning,
                            colors = ButtonDefaults.buttonColors(containerColor = CyberNeonTeal),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (state.isRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Simulating Trades...", color = Color.Black, fontWeight = FontWeight.Bold)
                            } else {
                                Text("Run Backtest Simulation", fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                    }
                }
            }

            // Results Section
            val report = state.report
            if (report != null) {
                item {
                    BacktestReportOverview(report)
                }

                item {
                    Text(
                        "EXECUTED TRADES LEDGER (${report.trades.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedText,
                        letterSpacing = 0.8.sp
                    )
                }

                items(report.trades) { trade ->
                    TradeLedgerItem(trade)
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun BacktestReportOverview(report: SharedBacktestReport) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("FINAL SIMULATED EQUITY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MutedText)
                    Text("₹%,.2f".format(report.finalEquity), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }

                val isProfitable = report.netProfit >= 0
                val badgeColor = if (isProfitable) CyberNeonTeal else BearishRed
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(badgeColor.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        "${if (isProfitable) "+" else ""}₹%,.2f (%+.2f%%)".format(report.netProfit, report.roiPercent),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(modifier = Modifier.height(14.dp))

            // Metrics row 1
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricColumn("Total Trades", "${report.totalTrades}")
                MetricColumn("Win Rate", "%.1f%%".format(report.winRatePercent), isHighlight = report.winRatePercent >= 50)
                MetricColumn("Profit Factor", "%.2f".format(report.profitFactor), isHighlight = report.profitFactor > 1.5)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Metrics row 2
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricColumn("Max Drawdown", "%.1f%%".format(report.maxDrawdownPercent), isNegative = true)
                MetricColumn("Taxes & Brokerage", "₹%,.2f".format(report.totalChargesPaid))
                MetricColumn("Sharpe Ratio", "%.2f".format(report.sharpeRatio))
            }
        }
    }
}

@Composable
fun MetricColumn(label: String, value: String, isHighlight: Boolean = false, isNegative: Boolean = false) {
    Column {
        Text(label, fontSize = 11.sp, color = MutedText)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                isHighlight -> CyberNeonTeal
                isNegative -> BearishRed
                else -> Color.White
            }
        )
    }
}

@Composable
fun TradeLedgerItem(trade: SharedBacktestTrade) {
    val isWin = trade.netPnl >= 0
    val badgeColor = if (isWin) CyberNeonTeal else BearishRed

    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(badgeColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(trade.outcome, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = badgeColor)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Trade #${trade.tradeNumber}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${trade.quantity} Qty", fontSize = 12.sp, color = MutedText)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Entry: ₹%,.2f • Exit: ₹%,.2f".format(trade.entryPrice, trade.exitPrice), fontSize = 11.sp, color = DimText)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${if (isWin) "+" else ""}₹%,.2f".format(trade.netPnl),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = badgeColor
                )
                Text(
                    "${if (trade.returnPct >= 0) "+" else ""}%.2f%%".format(trade.returnPct),
                    fontSize = 10.sp,
                    color = badgeColor
                )
            }
        }
    }
}
