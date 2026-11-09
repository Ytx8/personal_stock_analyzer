package com.personaltrade.shared.presentation

import com.personaltrade.shared.data.StockApiClient
import com.personaltrade.shared.domain.SharedCandle
import com.personaltrade.shared.domain.SharedStockDetails
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface StockDetailsUiState {
    data object Loading : StockDetailsUiState
    data class Success(
        val details: SharedStockDetails,
        val candles: List<SharedCandle>,
        val selectedTimeframe: String = "1M",
        val isWatched: Boolean = false,
        val isCandleLoading: Boolean = false,
        val bannerMessage: String? = null
    ) : StockDetailsUiState
    data class Error(val message: String) : StockDetailsUiState
}

class StockDetailsViewModel(
    private val apiClient: StockApiClient = StockApiClient(),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {

    private val _uiState = MutableStateFlow<StockDetailsUiState>(StockDetailsUiState.Loading)
    val uiState: StateFlow<StockDetailsUiState> = _uiState.asStateFlow()

    private var currentSymbol: String = "RELIANCE"
    val currentStockSymbol: String get() = currentSymbol

    fun loadStock(symbol: String, timeframe: String = "1M") {
        currentSymbol = symbol.uppercase()
        scope.launch {
            _uiState.value = StockDetailsUiState.Loading
            try {
                supervisorScope {
                    val detailsDeferred = async { apiClient.getStockDetails(currentSymbol) }
                    val candlesDeferred = async {
                        try {
                            apiClient.getCandles(currentSymbol, timeframe)
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }

                    val details = detailsDeferred.await()
                    val candles = candlesDeferred.await()

                    _uiState.value = StockDetailsUiState.Success(
                        details = details,
                        candles = candles,
                        selectedTimeframe = timeframe,
                        isWatched = details.isWatched
                    )
                }
            } catch (e: Exception) {
                _uiState.value = StockDetailsUiState.Error(
                    e.message ?: "Failed to load stock details. Please check connection."
                )
            }
        }
    }

    fun setTimeframe(timeframe: String) {
        val current = _uiState.value
        if (current is StockDetailsUiState.Success && current.selectedTimeframe != timeframe) {
            _uiState.value = current.copy(isCandleLoading = true, selectedTimeframe = timeframe)
            scope.launch {
                try {
                    val candles = apiClient.getCandles(currentSymbol, timeframe)
                    _uiState.value = current.copy(
                        candles = candles,
                        selectedTimeframe = timeframe,
                        isCandleLoading = false
                    )
                } catch (e: Exception) {
                    _uiState.value = current.copy(isCandleLoading = false)
                }
            }
        }
    }

    fun toggleWatchlist() {
        val current = _uiState.value
        if (current is StockDetailsUiState.Success) {
            val currentlyWatched = current.isWatched
            scope.launch {
                try {
                    if (currentlyWatched) {
                        apiClient.removeFromWatchlist(currentSymbol)
                        _uiState.value = current.copy(
                            isWatched = false,
                            bannerMessage = "Removed $currentSymbol from watchlist"
                        )
                    } else {
                        apiClient.addToWatchlist(currentSymbol)
                        _uiState.value = current.copy(
                            isWatched = true,
                            bannerMessage = "Added $currentSymbol to watchlist"
                        )
                    }
                } catch (e: Exception) {
                    // handle error
                }
            }
        }
    }

    fun onCleared() {
        scope.cancel()
    }
}
