package com.personaltrade.compose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.personaltrade.compose.ui.screens.AIChatScreen
import com.personaltrade.compose.ui.screens.BacktestScreen
import com.personaltrade.compose.ui.screens.DashboardScreen
import com.personaltrade.compose.ui.screens.StockDetailsScreen
import com.personaltrade.compose.ui.screens.WatchlistScreen
import com.personaltrade.compose.ui.theme.*
import com.personaltrade.shared.presentation.AiChatViewModel
import com.personaltrade.shared.presentation.BacktestViewModel
import com.personaltrade.shared.presentation.DashboardViewModel
import com.personaltrade.shared.presentation.StockDetailsViewModel
import com.personaltrade.shared.presentation.WatchlistViewModel

enum class AppTab {
    DASHBOARD, WATCHLIST, BACKTEST, AI_CHAT
}

class MainActivity : ComponentActivity() {

    private val dashboardViewModel by lazy { DashboardViewModel() }
    private val watchlistViewModel by lazy { WatchlistViewModel() }
    private val stockDetailsViewModel by lazy { StockDetailsViewModel() }
    private val aiChatViewModel by lazy { AiChatViewModel() }
    private val backtestViewModel by lazy { BacktestViewModel() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StockAssistantTheme {
                var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
                var selectedStockSymbol by remember { mutableStateOf<String?>(null) }

                if (selectedStockSymbol != null) {
                    BackHandler {
                        selectedStockSymbol = null
                    }
                    StockDetailsScreen(
                        viewModel = stockDetailsViewModel,
                        onBack = { selectedStockSymbol = null }
                    )
                } else {
                    Scaffold(
                        bottomBar = {
                            NavigationBar(
                                containerColor = DarkSurface,
                                contentColor = TextPrimary
                            ) {
                                val navItemColors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyberNeonTeal,
                                    selectedTextColor = CyberNeonTeal,
                                    indicatorColor = CyberNeonTeal.copy(alpha = 0.15f),
                                    unselectedIconColor = MutedText,
                                    unselectedTextColor = MutedText
                                )

                                NavigationBarItem(
                                    selected = currentTab == AppTab.DASHBOARD,
                                    onClick = { currentTab = AppTab.DASHBOARD },
                                    icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                                    label = { Text("Dashboard") },
                                    colors = navItemColors
                                )
                                NavigationBarItem(
                                    selected = currentTab == AppTab.WATCHLIST,
                                    onClick = { currentTab = AppTab.WATCHLIST },
                                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Watchlist") },
                                    label = { Text("Watchlist") },
                                    colors = navItemColors
                                )
                                NavigationBarItem(
                                    selected = currentTab == AppTab.BACKTEST,
                                    onClick = { currentTab = AppTab.BACKTEST },
                                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Backtest") },
                                    label = { Text("Backtest") },
                                    colors = navItemColors
                                )
                                NavigationBarItem(
                                    selected = currentTab == AppTab.AI_CHAT,
                                    onClick = { currentTab = AppTab.AI_CHAT },
                                    icon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "AI Chat") },
                                    label = { Text("AI Copilot") },
                                    colors = navItemColors
                                )
                            }
                        }
                    ) { padding ->
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding),
                            color = DarkBackground
                        ) {
                            when (currentTab) {
                                AppTab.DASHBOARD -> {
                                    DashboardScreen(
                                        viewModel = dashboardViewModel,
                                        onStockSelected = { sym ->
                                            stockDetailsViewModel.loadStock(sym)
                                            selectedStockSymbol = sym
                                        }
                                    )
                                }
                                AppTab.WATCHLIST -> {
                                    WatchlistScreen(
                                        viewModel = watchlistViewModel,
                                        onStockSelected = { sym ->
                                            stockDetailsViewModel.loadStock(sym)
                                            selectedStockSymbol = sym
                                        }
                                    )
                                }
                                AppTab.BACKTEST -> {
                                    BacktestScreen(
                                        viewModel = backtestViewModel
                                    )
                                }
                                AppTab.AI_CHAT -> {
                                    AIChatScreen(
                                        viewModel = aiChatViewModel,
                                        onStockSelected = { sym ->
                                            stockDetailsViewModel.loadStock(sym)
                                            selectedStockSymbol = sym
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        dashboardViewModel.onCleared()
        watchlistViewModel.onCleared()
        stockDetailsViewModel.onCleared()
        aiChatViewModel.onCleared()
        backtestViewModel.onCleared()
    }
}
