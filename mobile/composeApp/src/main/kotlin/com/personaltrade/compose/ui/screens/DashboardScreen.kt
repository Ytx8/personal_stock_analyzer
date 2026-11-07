package com.personaltrade.compose.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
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
import com.personaltrade.shared.domain.*
import com.personaltrade.shared.presentation.DashboardUiState
import com.personaltrade.shared.presentation.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onStockSelected: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Personal AI Trading Assistant",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "NSE / BSE • Strictly Personal Use",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { viewModel.scanMarket() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan Market", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { viewModel.loadDashboard() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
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
                is DashboardUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is DashboardUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Connection Error",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadDashboard() }) {
                            Text("Retry Connection")
                        }
                    }
                }
                is DashboardUiState.Success -> {
                    DashboardContent(
                        data = state.data,
                        banner = state.bannerMessage,
                        onApprove = { viewModel.approveSignal(it) },
                        onReject = { viewModel.rejectSignal(it) },
                        onToggleKillSwitch = { viewModel.toggleEmergencyKillSwitch(it) },
                        onScanMarket = { viewModel.scanMarket() },
                        onStockSelected = onStockSelected
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardContent(
    data: SharedDashboardData,
    banner: String?,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    onToggleKillSwitch: (Boolean) -> Unit,
    onScanMarket: () -> Unit = {},
    onStockSelected: (String) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner notification if any
        if (banner != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = banner,
                        modifier = Modifier.padding(12.dp),
                        fontWeight = FontWeight.SemiBold,
                        color = WarningAmber
                    )
                }
            }
        }

        // Emergency Kill Switch Card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (data.riskSettings.emergencyKillSwitch) BearishRed.copy(alpha = 0.15f) else DarkSurfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (data.riskSettings.emergencyKillSwitch) BearishRed else BullishGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Emergency Kill Switch",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                if (data.riskSettings.emergencyKillSwitch) "HALTED: All executions blocked" else "ACTIVE: Risk controls nominal",
                                fontSize = 11.sp,
                                color = if (data.riskSettings.emergencyKillSwitch) BearishRed else BullishGreen
                            )
                        }
                    }
                    Switch(
                        checked = data.riskSettings.emergencyKillSwitch,
                        onCheckedChange = { onToggleKillSwitch(it) }
                    )
                }
            }
        }

        // Portfolio Valuation Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "TOTAL PORTFOLIO EQUITY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        "₹%,.2f".format(data.portfolio.totalCapital),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Available Cash", fontSize = 11.sp, color = Color.Gray)
                            Text("₹%,.2f".format(data.portfolio.cashBalance), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column {
                            Text("Allocated Margin", fontSize = 11.sp, color = Color.Gray)
                            Text("₹%,.2f".format(data.portfolio.allocatedMargin), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column {
                            Text("Today's P&L", fontSize = 11.sp, color = Color.Gray)
                            val pnl = data.todayPnl
                            Text(
                                "${if (pnl >= 0) "+" else ""}₹%,.2f".format(pnl),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (pnl >= 0) BullishGreen else BearishRed
                            )
                        }
                    }
                }
            }
        }

        // Market Indices Carousel
        item {
            Text(
                "KEY MARKET INDICES",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(data.indices) { index ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        modifier = Modifier.width(150.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(index.symbol, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("₹%,.2f".format(index.currentPrice), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            val isPos = index.change >= 0
                            Text(
                                "${if (isPos) "+" else ""}${index.change} (${index.changePercent}%)",
                                fontSize = 11.sp,
                                color = if (isPos) BullishGreen else BearishRed
                            )
                        }
                    }
                }
            }
        }

        // Active AI Trading Signals
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "AI PURCHASE SIGNALS (${data.activeSignals.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                TextButton(
                    onClick = onScanMarket,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Scan", modifier = Modifier.size(13.dp), tint = AccentBlue)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Auto-Scan Now", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentBlue)
                }
            }
        }

        if (data.activeSignals.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No active signals right now.", color = Color.Gray, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(onClick = onScanMarket) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan 35+ Top Indian Stocks", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(data.activeSignals) { signal ->
                SignalCard(
                    signal = signal,
                    onApprove = { onApprove(signal.id) },
                    onReject = { onReject(signal.id) },
                    onStockSelected = onStockSelected
                )
            }
        }

        // Open Positions Section
        item {
            Text(
                "OPEN POSITIONS (${data.openPositions.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }

        if (data.openPositions.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(20.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No active open positions. Capital is 100% preserved in cash.", color = Color.Gray, fontSize = 13.sp)
                    }
                }
            }
        } else {
            items(data.openPositions) { pos ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStockSelected(pos.symbol) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(pos.symbol, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("${pos.quantity} Qty • Avg ₹%,.2f".format(pos.avgEntryPrice), fontSize = 12.sp, color = Color.Gray)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("CMP ₹%,.2f".format(pos.currentPrice), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            val pnl = pos.unrealizedPnl
                            Text(
                                "${if (pnl >= 0) "+" else ""}₹%,.2f".format(pnl),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (pnl >= 0) BullishGreen else BearishRed
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
fun SignalCard(
    signal: SharedTradingSignal,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onStockSelected: (String) -> Unit = {}
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onStockSelected(signal.symbol) }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        signal.symbol,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentBlue.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(signal.strategy, fontSize = 10.sp, color = AccentBlue, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    "R:R 1:${signal.riskRewardRatio}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = BullishGreen
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pricing metrics grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Entry Target", fontSize = 10.sp, color = Color.Gray)
                    Text("₹%,.2f".format(signal.suggestedEntry), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text("Stop Loss", fontSize = 10.sp, color = Color.Gray)
                    Text("₹%,.2f".format(signal.stopLoss), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BearishRed)
                }
                Column {
                    Text("Take Profit", fontSize = 10.sp, color = Color.Gray)
                    Text("₹%,.2f".format(signal.targetPrice), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BullishGreen)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Reasoning snippet
            Text(
                signal.agentReasoning,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Explicit human action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray)
                ) {
                    Text("Reject", fontSize = 13.sp)
                }

                Button(
                    onClick = onApprove,
                    modifier = Modifier.weight(1.5f),
                    colors = ButtonDefaults.buttonColors(containerColor = BullishGreen)
                ) {
                    Text("Approve & Execute", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}
