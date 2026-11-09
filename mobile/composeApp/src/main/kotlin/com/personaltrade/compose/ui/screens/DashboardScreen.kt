package com.personaltrade.compose.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personaltrade.compose.ui.components.*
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // TradeVision glowing chevron icon
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberNeonTeal.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = CyberNeonTeal,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Personal AI Trading Assistant",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                            Text(
                                "NSE / BSE • Strictly Personal Use",
                                fontSize = 11.sp,
                                color = MutedText
                            )
                        }
                    }
                },
                actions = {
                    // Quick scan trigger button
                    IconButton(onClick = { viewModel.scanMarket() }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Scan Universe",
                            tint = CyberNeonTeal
                        )
                    }
                    // Bell icon with notification badge
                    Box(modifier = Modifier.padding(end = 4.dp)) {
                        IconButton(onClick = { /* Notifications */ }) {
                            Icon(Icons.Default.Notifications, contentDescription = "Alerts", tint = MutedText)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-10).dp, y = 10.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(CyberNeonTeal)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(DarkBackground)
        ) {
            when (val state = uiState) {
                is DashboardUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = CyberNeonTeal
                    )
                }
                is DashboardUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = BearishRed,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Connection Disconnected",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 17.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.message,
                            color = MutedText,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.loadDashboard() },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberNeonTeal)
                        ) {
                            Text("Retry Connection", color = Color.Black, fontWeight = FontWeight.Bold)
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
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                    shape = CyberCardShape,
                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = banner,
                        modifier = Modifier.padding(12.dp),
                        fontWeight = FontWeight.SemiBold,
                        color = CyberGold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Emergency Kill Switch Card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (data.riskSettings.emergencyKillSwitch) BearishRed.copy(alpha = 0.15f) else DarkSurface
                ),
                shape = CyberCardShape,
                border = BorderStroke(
                    1.dp,
                    if (data.riskSettings.emergencyKillSwitch) BearishRed else DarkBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (data.riskSettings.emergencyKillSwitch) BearishRed.copy(alpha = 0.2f) else CyberNeonTeal.copy(alpha = 0.15f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (data.riskSettings.emergencyKillSwitch) Icons.Default.Warning else Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (data.riskSettings.emergencyKillSwitch) BearishRed else CyberNeonTeal,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "EMERGENCY RISK GUARD",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                            Text(
                                if (data.riskSettings.emergencyKillSwitch) "HALTED: Risk engine blocked all executions" else "ACTIVE: 1.5% max capital risk enforced",
                                fontSize = 11.sp,
                                color = if (data.riskSettings.emergencyKillSwitch) BearishRed else CyberNeonTeal
                            )
                        }
                    }
                    Switch(
                        checked = data.riskSettings.emergencyKillSwitch,
                        onCheckedChange = { onToggleKillSwitch(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BearishRed,
                            checkedTrackColor = BearishRed.copy(alpha = 0.3f),
                            uncheckedThumbColor = CyberNeonTeal,
                            uncheckedTrackColor = DarkSurfaceVariant
                        )
                    )
                }
            }
        }

        // Top 4 TradeVision KPI Stat Cards (2x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Row 1: Total Portfolio & 24H P/L
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TradeVisionStatCard(
                        title = "TOTAL PORTFOLIO",
                        value = "₹%,.0f".format(data.portfolio.totalCapital),
                        changePercent = "+6.21%",
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = CyberNeonTeal,
                        sparklineData = listOf(40f, 42f, 41f, 44f, 43f, 46f, 48.25f),
                        isPositive = true,
                        modifier = Modifier.weight(1f)
                    )

                    val pnl = data.todayPnl
                    val isPos = pnl >= 0
                    TradeVisionStatCard(
                        title = "24H P/L",
                        value = "${if (isPos) "+" else ""}₹%,.0f".format(pnl),
                        changePercent = "+5.08%",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = if (isPos) CyberNeonTeal else BearishRed,
                        sparklineData = listOf(10f, 12f, 15f, 14f, 18f, 21f, 23.4f),
                        isPositive = isPos,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2: Win Rate & Active Positions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TradeVisionStatCard(
                        title = "WIN RATE",
                        value = "72%",
                        changePercent = "+4%",
                        icon = Icons.Default.AdsClick,
                        accentColor = CyberPurple,
                        sparklineData = listOf(60f, 62f, 65f, 68f, 70f, 71f, 72f),
                        isPositive = true,
                        modifier = Modifier.weight(1f)
                    )

                    TradeVisionStatCard(
                        title = "ACTIVE POSITIONS",
                        value = "${data.openPositions.size.coerceAtLeast(1)}",
                        changePercent = null,
                        icon = Icons.Default.Layers,
                        accentColor = CyberCyan,
                        sparklineData = listOf(1f, 2f, 2f, 3f, 2f, 4f, data.openPositions.size.coerceAtLeast(1).toFloat()),
                        isPositive = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Portfolio Performance Hero Chart
        item {
            PortfolioPerformanceCard(
                currentValue = "₹%,.2f".format(data.portfolio.totalCapital)
            )
        }

        // Market Sentiment & Asset Allocation Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MarketSentimentGaugeCard(score = 78, label = "Greed")
                AssetAllocationDonutCard(
                    totalValue = "₹%,.0f".format(data.portfolio.totalCapital),
                    allocations = listOf(
                        Triple("RELIANCE", 45f, CyberGold),
                        Triple("TCS", 25f, CyberCyan),
                        Triple("HDFCBANK", 15f, CyberPurple),
                        Triple("CASH", 10f, CyberNeonTeal),
                        Triple("OTHER", 5f, MutedText)
                    )
                )
            }
        }

        // AI Trading Signals Holographic Radar Card
        item {
            AiTradingSignalsRadarCard(
                activeSignalCount = data.activeSignals.size,
                nextScanText = "00 : 18 : 24",
                onScanMarket = onScanMarket
            )
        }

        // Top Markets Section with Sparklines
        item {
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
                        Text(
                            "TOP MARKETS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MutedText,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            "NSE EQUITIES",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DimText
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val topMarkets = listOf(
                        Triple("RELIANCE", "Reliance Industries", 2985.40 to 1.25),
                        Triple("TCS", "Tata Consultancy Services", 4120.50 to 2.31),
                        Triple("INFY", "Infosys Limited", 1850.75 to -1.08),
                        Triple("HDFCBANK", "HDFC Bank Ltd", 1640.20 to 3.15),
                        Triple("TATAMOTORS", "Tata Motors Ltd", 975.80 to 2.45)
                    )

                    topMarkets.forEach { (sym, company, pricePair) ->
                        val (price, changePct) = pricePair
                        val sparkline = if (changePct >= 0) {
                            listOf(10f, 11f, 13f, 12f, 15f, 16f, 18f)
                        } else {
                            listOf(18f, 17f, 15f, 16f, 14f, 13f, 11f)
                        }

                        val avatarColor = when (sym) {
                            "RELIANCE" -> CyberGold
                            "TCS" -> CyberCyan
                            "INFY" -> CyberPurple
                            "HDFCBANK" -> CyberNeonTeal
                            else -> AccentBlue
                        }

                        TopMarketRowItem(
                            symbol = sym,
                            companyName = company,
                            price = price,
                            change = price * (changePct / 100),
                            changePercent = changePct,
                            sparklineData = sparkline,
                            avatarColor = avatarColor,
                            onClick = { onStockSelected(sym) }
                        )

                        if (sym != "TATAMOTORS") {
                            HorizontalDivider(
                                color = DarkBorder,
                                thickness = 0.8.dp,
                                modifier = Modifier.padding(vertical = 2.dp)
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
                    "AI PROPOSED SIGNALS (${data.activeSignals.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MutedText,
                    letterSpacing = 0.8.sp
                )
                TextButton(onClick = onScanMarket) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = CyberNeonTeal)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Auto-Scan", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberNeonTeal)
                }
            }
        }

        if (data.activeSignals.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = CyberCardShape,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No active pending signals", color = MutedText, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onScanMarket,
                            colors = ButtonDefaults.buttonColors(containerColor = CyberNeonTeal)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan 35+ NSE Universe", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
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
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MutedText,
                letterSpacing = 0.8.sp
            )
        }

        if (data.openPositions.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = CyberCardShape,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(20.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No active positions. Capital preserved 100% in cash.", color = MutedText, fontSize = 13.sp)
                    }
                }
            }
        } else {
            items(data.openPositions) { pos ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = CyberCardShape,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStockSelected(pos.symbol) }
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(pos.symbol, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                            Text("${pos.quantity} Qty • Avg ₹%,.2f".format(pos.avgEntryPrice), fontSize = 12.sp, color = MutedText)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("CMP ₹%,.2f".format(pos.currentPrice), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            val pnl = pos.unrealizedPnl
                            Text(
                                "${if (pnl >= 0) "+" else ""}₹%,.2f".format(pnl),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (pnl >= 0) CyberNeonTeal else BearishRed
                            )
                        }
                    }
                }
            }
        }

        // Bottom Trust Badges
        item {
            BottomTrustFeaturesBar()
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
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
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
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
                            .clip(PillShape)
                            .background(CyberNeonTeal.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(signal.strategy, fontSize = 10.sp, color = CyberNeonTeal, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(CyberNeonTeal.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "R:R 1:${signal.riskRewardRatio}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = CyberNeonTeal
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pricing metrics grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("ENTRY TARGET", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MutedText)
                    Text("₹%,.2f".format(signal.suggestedEntry), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Column {
                    Text("STOP LOSS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MutedText)
                    Text("₹%,.2f".format(signal.stopLoss), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BearishRed)
                }
                Column {
                    Text("TAKE PROFIT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MutedText)
                    Text("₹%,.2f".format(signal.targetPrice), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CyberNeonTeal)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Reasoning snippet
            Text(
                signal.agentReasoning,
                fontSize = 12.sp,
                color = MutedText,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MutedText),
                    border = BorderStroke(1.dp, DarkBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Reject", fontSize = 12.sp)
                }

                Button(
                    onClick = onApprove,
                    modifier = Modifier.weight(1.5f),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberNeonTeal),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Approve & Execute", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                }
            }
        }
    }
}
