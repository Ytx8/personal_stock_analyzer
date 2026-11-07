package com.personaltrade.compose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.personaltrade.compose.ui.screens.DashboardScreen
import com.personaltrade.compose.ui.screens.StockDetailsScreen
import com.personaltrade.compose.ui.screens.WatchlistScreen
import com.personaltrade.compose.ui.theme.DarkSurface
import com.personaltrade.compose.ui.theme.StockAssistantTheme
import com.personaltrade.shared.presentation.DashboardViewModel
import com.personaltrade.shared.presentation.StockDetailsViewModel
import com.personaltrade.shared.presentation.WatchlistViewModel

enum class AppTab {
    DASHBOARD, WATCHLIST
}

class MainActivity : ComponentActivity() {

    private val dashboardViewModel by lazy { DashboardViewModel() }
    private val watchlistViewModel by lazy { WatchlistViewModel() }
    private val stockDetailsViewModel by lazy { StockDetailsViewModel() }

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
                                containerColor = DarkSurface
                            ) {
                                NavigationBarItem(
                                    selected = currentTab == AppTab.DASHBOARD,
                                    onClick = { currentTab = AppTab.DASHBOARD },
                                    icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                                    label = { Text("Dashboard") }
                                )
                                NavigationBarItem(
                                    selected = currentTab == AppTab.WATCHLIST,
                                    onClick = { currentTab = AppTab.WATCHLIST },
                                    icon = { Icon(Icons.Default.List, contentDescription = "Watchlist") },
                                    label = { Text("Watchlist") }
                                )
                            }
                        }
                    ) { padding ->
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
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
    }
}
