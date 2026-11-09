package com.personaltrade.shared.presentation

import com.personaltrade.shared.data.StockApiClient
import com.personaltrade.shared.domain.SharedBacktestReport
import com.personaltrade.shared.domain.SharedRunBacktestRequest
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface BacktestUiState {
    data class Config(
        val selectedSymbol: String = "RELIANCE",
        val selectedStrategy: String = "SWING",
        val initialCapital: Double = 100000.0,
        val isRunning: Boolean = false,
        val report: SharedBacktestReport? = null,
        val errorMessage: String? = null
    ) : BacktestUiState
}

class BacktestViewModel(
    private val apiClient: StockApiClient = StockApiClient(),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {

    private val _uiState = MutableStateFlow<BacktestUiState>(BacktestUiState.Config())
    val uiState: StateFlow<BacktestUiState> = _uiState.asStateFlow()

    init {
        // Automatically run initial backtest for RELIANCE Swing
        runBacktest("RELIANCE", "SWING", 100000.0)
    }

    fun runBacktest(symbol: String, strategy: String, capital: Double = 100000.0) {
        val current = _uiState.value as? BacktestUiState.Config ?: BacktestUiState.Config()
        _uiState.value = current.copy(
            selectedSymbol = symbol,
            selectedStrategy = strategy,
            initialCapital = capital,
            isRunning = true,
            errorMessage = null
        )

        scope.launch {
            try {
                val report = apiClient.runBacktest(
                    SharedRunBacktestRequest(
                        symbol = symbol,
                        strategy = strategy,
                        initialCapital = capital,
                        timeframe = "1M"
                    )
                )
                _uiState.value = current.copy(
                    selectedSymbol = symbol,
                    selectedStrategy = strategy,
                    initialCapital = capital,
                    isRunning = false,
                    report = report
                )
            } catch (e: Exception) {
                _uiState.value = current.copy(
                    isRunning = false,
                    errorMessage = e.message ?: "Failed to execute backtest"
                )
            }
        }
    }

    fun onCleared() {
        scope.cancel()
    }
}
