package com.personaltrade.compose.ui.screens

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

    var selectedSym by remember { mutableStateOf(state.selectedSymbol) }
    var selectedStrat by remember { mutableStateOf(state.selectedStrategy) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Strategy Backtesting", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Realistic Slippage & Indian Tax Friction", fontSize = 11.sp, color = Color.Gray)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Parameter Selection Card
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("SELECT STOCK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(stocks) { sym ->
                                val isSelected = (sym == selectedSym)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedSym = sym },
                                    label = { Text(sym, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("SELECT STRATEGY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(strategies) { strat ->
                                val isSelected = (strat == selectedStrat)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedStrat = strat },
                                    label = { Text(strat, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AccentBlue,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.runBacktest(selectedSym, selectedStrat) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isRunning,
                            colors = ButtonDefaults.buttonColors(containerColor = BullishGreen)
                        ) {
                            if (state.isRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Simulating Trades...")
                            } else {
                                Text("Run Backtest Simulation", fontWeight = FontWeight.Bold)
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                }

                items(report.trades) { trade ->
                    TradeLedgerItem(trade)
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

@Composable
fun BacktestReportOverview(report: SharedBacktestReport) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("FINAL SIMULATED EQUITY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Text("₹%,.2f".format(report.finalEquity), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }

                val isProfitable = report.netProfit >= 0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isProfitable) BullishGreen.copy(alpha = 0.2f) else BearishRed.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        "${if (isProfitable) "+" else ""}₹%,.2f (%+.2f%%)".format(report.netProfit, report.roiPercent),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isProfitable) BullishGreen else BearishRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(14.dp))

            // Metrics Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatMetric("Win Rate", "%.1f%%".format(report.winRatePercent), isHighlight = report.winRatePercent >= 50.0)
                StatMetric("Profit Factor", "%.2f".format(report.profitFactor), isHighlight = report.profitFactor >= 1.5)
                StatMetric("Sharpe Ratio", "%.2f".format(report.sharpeRatio), isHighlight = report.sharpeRatio >= 1.2)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatMetric("Max Drawdown", "%.1f%%".format(report.maxDrawdownPercent), isNegative = report.maxDrawdownPercent > 10.0)
                StatMetric("Trades", "${report.totalTrades} (${report.winningTrades}W / ${report.losingTrades}L)")
                StatMetric("Taxes Paid", "₹%,.1f".format(report.totalChargesPaid))
            }
        }
    }
}

@Composable
fun StatMetric(label: String, value: String, isHighlight: Boolean = false, isNegative: Boolean = false) {
    Column(modifier = Modifier.width(95.dp)) {
        Text(label, fontSize = 10.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isHighlight) BullishGreen else if (isNegative) BearishRed else Color.White
        )
    }
}

@Composable
fun TradeLedgerItem(trade: SharedBacktestTrade) {
    val isWin = trade.netPnl >= 0
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Trade #${trade.tradeNumber}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(trade.outcome.replace('_', ' '), fontSize = 10.sp, color = if (isWin) BullishGreen else BearishRed, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Entry ₹%,.1f • Exit ₹%,.1f (${trade.quantity} Qty)".format(trade.entryPrice, trade.exitPrice),
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${if (isWin) "+" else ""}₹%,.2f".format(trade.netPnl),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isWin) BullishGreen else BearishRed
                )
                Text("Txn Fees: ₹%,.1f".format(trade.transactionCharges), fontSize = 10.sp, color = Color.Gray)
            }
        }
    }
}
