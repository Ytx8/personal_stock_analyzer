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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personaltrade.compose.ui.components.MiniSparkline
import com.personaltrade.compose.ui.theme.*
import com.personaltrade.shared.domain.SharedWatchlistItem
import com.personaltrade.shared.presentation.WatchlistUiState
import com.personaltrade.shared.presentation.WatchlistViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreen(
    viewModel: WatchlistViewModel,
    onStockSelected: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Watchlist", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.White)
                        Text("35+ Tracked NSE Equities", fontSize = 11.sp, color = MutedText)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadWatchlist() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = CyberNeonTeal)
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
                is WatchlistUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = CyberNeonTeal)
                }
                is WatchlistUiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Error Loading Watchlist", fontWeight = FontWeight.Bold, color = BearishRed)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.message, color = MutedText, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.loadWatchlist() },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberNeonTeal)
                        ) {
                            Text("Retry", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                is WatchlistUiState.Success -> {
                    WatchlistContent(
                        state = state,
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onStockSelected = onStockSelected,
                        onAdd = { viewModel.addToWatchlist(it) },
                        onRemove = { viewModel.removeFromWatchlist(it) }
                    )
                }
            }
        }
    }
}

@Composable
fun WatchlistContent(
    state: WatchlistUiState.Success,
    onSearchChange: (String) -> Unit,
    onStockSelected: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val nsePool = listOf(
        "RELIANCE", "TCS", "INFY", "HDFCBANK", "ICICIBANK", "TATAMOTORS",
        "BHARTIARTL", "LT", "SBIN", "BAJFINANCE", "TITAN", "SUNPHARMA",
        "TRENT", "HAL", "BEL", "NTPC", "POWERGRID", "ONGC",
        "M&M", "COALINDIA", "ASIANPAINT", "ITC", "AXISBANK", "KOTAKBANK",
        "MARUTI", "HCLTECH", "ULTRACEMCO", "WIPRO", "JSWSTEEL", "NESTLEIND",
        "DIVISLAB", "ZOMATO", "VBL", "JIOFIN", "BAJAJ-AUTO"
    )
    val watchedSymbols = state.items.map { it.symbol }.toSet()
    val availableToAdd = nsePool.filter { it !in watchedSymbols }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Bar with cyber styling
        item {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search by symbol, company, or sector...", fontSize = 13.sp, color = DimText) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MutedText) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = MutedText)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface,
                    focusedBorderColor = CyberNeonTeal,
                    unfocusedBorderColor = DarkBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Quick Add Suggested Stocks
        if (availableToAdd.isNotEmpty()) {
            item {
                Column {
                    Text("QUICK ADD STOCKS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MutedText, letterSpacing = 0.8.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableToAdd) { sym ->
                            AssistChip(
                                onClick = { onAdd(sym) },
                                label = { Text("+ $sym", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = Color.White
                                ),
                                border = BorderStroke(1.dp, DarkBorder),
                                shape = PillShape
                            )
                        }
                    }
                }
            }
        }

        // Watchlist Count Header
        item {
            Text(
                "WATCHED EQUITIES (${state.filteredItems.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MutedText,
                letterSpacing = 0.8.sp
            )
        }

        if (state.filteredItems.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = CyberCardShape,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(32.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            if (state.searchQuery.isNotEmpty()) "No stocks match '${state.searchQuery}'" else "Watchlist is empty. Tap a chip above to add stocks.",
                            color = MutedText,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(state.filteredItems) { item ->
                WatchlistRowItem(
                    item = item,
                    onClick = { onStockSelected(item.symbol) },
                    onRemove = { onRemove(item.symbol) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun WatchlistRowItem(
    item: SharedWatchlistItem,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val isPos = item.change >= 0
    val badgeColor = if (isPos) CyberNeonTeal else BearishRed
    val avatarColor = when (item.symbol) {
        "RELIANCE" -> CyberGold
        "TCS" -> CyberCyan
        "INFY" -> CyberPurple
        "HDFCBANK" -> CyberNeonTeal
        "ICICIBANK" -> AccentBlue
        else -> CyberNeonTeal
    }

    val sparkline = if (isPos) {
        listOf(10f, 12f, 11f, 14f, 16f, 18f)
    } else {
        listOf(18f, 16f, 15f, 16f, 13f, 11f)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = CyberCardShape,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Stock Avatar and Details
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
                        item.symbol.take(2),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = avatarColor
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.symbol, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        item.sector?.let {
                            Box(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .background(DarkSurfaceVariant)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(it, fontSize = 9.sp, color = MutedText, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        item.companyName,
                        fontSize = 11.sp,
                        color = MutedText,
                        maxLines = 1
                    )
                }
            }

            // Price and badge
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "₹%,.2f".format(item.cmp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White
                )

                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(badgeColor.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        "${if (isPos) "+" else ""}${item.change} (${item.changePercent}%)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Mini Sparkline
            MiniSparkline(
                data = sparkline,
                color = badgeColor,
                modifier = Modifier
                    .width(46.dp)
                    .height(22.dp)
            )

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Remove",
                    tint = DimText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
