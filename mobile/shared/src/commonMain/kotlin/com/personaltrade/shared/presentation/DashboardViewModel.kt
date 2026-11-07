package com.personaltrade.shared.presentation

import com.personaltrade.shared.data.StockApiClient
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DashboardViewModel(
    private val apiClient: StockApiClient = StockApiClient(),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        scope.launch {
            val currentState = _uiState.value
            if (currentState is DashboardUiState.Success) {
                _uiState.value = currentState.copy(isRefreshing = true)
            } else {
                _uiState.value = DashboardUiState.Loading
            }

            try {
                val data = apiClient.getDashboard()
                _uiState.value = DashboardUiState.Success(data = data, isRefreshing = false)
            } catch (e: Exception) {
                _uiState.value = DashboardUiState.Error(
                    message = e.message ?: "Failed to connect to Trading Assistant backend."
                )
            }
        }
    }

    fun approveSignal(signalId: String) {
        scope.launch {
            try {
                val success = apiClient.actOnSignal(signalId, "APPROVE")
                if (success) {
                    val current = _uiState.value
                    if (current is DashboardUiState.Success) {
                        _uiState.value = current.copy(bannerMessage = "Signal approved! Order submitted to broker.")
                    }
                    loadDashboard()
                } else {
                    val current = _uiState.value
                    if (current is DashboardUiState.Success) {
                        _uiState.value = current.copy(bannerMessage = "Trade vetoed by Risk Engine.")
                    }
                }
            } catch (e: Exception) {
                val current = _uiState.value
                if (current is DashboardUiState.Success) {
                    _uiState.value = current.copy(bannerMessage = "Execution error: ${e.message}")
                }
            }
        }
    }

    fun rejectSignal(signalId: String) {
        scope.launch {
            try {
                apiClient.actOnSignal(signalId, "REJECT")
                loadDashboard()
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    fun toggleEmergencyKillSwitch(activate: Boolean) {
        scope.launch {
            try {
                apiClient.toggleKillSwitch(activate)
                loadDashboard()
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    fun scanMarket() {
        scope.launch {
            val current = _uiState.value
            if (current is DashboardUiState.Success) {
                _uiState.value = current.copy(
                    isRefreshing = true,
                    bannerMessage = "Scanning 35+ top stocks for high-growth & swing setups..."
                )
            } else {
                _uiState.value = DashboardUiState.Loading
            }

            try {
                apiClient.triggerScan()
                val refreshed = apiClient.getDashboard()
                _uiState.value = DashboardUiState.Success(
                    data = refreshed,
                    isRefreshing = false,
                    bannerMessage = "Market scan complete! Found ${refreshed.activeSignals.size} active purchase recommendations."
                )
            } catch (e: Exception) {
                if (current is DashboardUiState.Success) {
                    _uiState.value = current.copy(
                        isRefreshing = false,
                        bannerMessage = "Scan error: ${e.message}"
                    )
                } else {
                    _uiState.value = DashboardUiState.Error(message = "Market scan failed: ${e.message}")
                }
            }
        }
    }

    fun clearBanner() {
        val current = _uiState.value
        if (current is DashboardUiState.Success) {
            _uiState.value = current.copy(bannerMessage = null)
        }
    }

    fun onCleared() {
        scope.cancel()
    }
}
