package com.personaltrade.shared.presentation

import com.personaltrade.shared.data.StockApiClient
import com.personaltrade.shared.domain.SharedWatchlistItem
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface WatchlistUiState {
    data object Loading : WatchlistUiState
    data class Success(
        val items: List<SharedWatchlistItem>,
        val searchQuery: String = "",
        val filteredItems: List<SharedWatchlistItem> = items,
        val bannerMessage: String? = null
    ) : WatchlistUiState
    data class Error(val message: String) : WatchlistUiState
}

class WatchlistViewModel(
    private val apiClient: StockApiClient = StockApiClient(),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {

    private val _uiState = MutableStateFlow<WatchlistUiState>(WatchlistUiState.Loading)
    val uiState: StateFlow<WatchlistUiState> = _uiState.asStateFlow()

    init {
        loadWatchlist()
    }

    fun loadWatchlist() {
        scope.launch {
            _uiState.value = WatchlistUiState.Loading
            try {
                val list = apiClient.getWatchlist()
                _uiState.value = WatchlistUiState.Success(items = list, filteredItems = list)
            } catch (e: Exception) {
                _uiState.value = WatchlistUiState.Error(e.message ?: "Failed to load watchlist")
            }
        }
    }

    fun setSearchQuery(query: String) {
        val current = _uiState.value
        if (current is WatchlistUiState.Success) {
            val filtered = if (query.isBlank()) {
                current.items
            } else {
                current.items.filter {
                    it.symbol.contains(query, ignoreCase = true) ||
                    it.companyName.contains(query, ignoreCase = true) ||
                    (it.sector?.contains(query, ignoreCase = true) == true)
                }
            }
            _uiState.value = current.copy(searchQuery = query, filteredItems = filtered)
        }
    }

    fun addToWatchlist(symbol: String) {
        scope.launch {
            try {
                val updated = apiClient.addToWatchlist(symbol)
                _uiState.value = WatchlistUiState.Success(
                    items = updated,
                    filteredItems = updated,
                    bannerMessage = "Added $symbol to watchlist"
                )
            } catch (e: Exception) {
                val current = _uiState.value
                if (current is WatchlistUiState.Success) {
                    _uiState.value = current.copy(bannerMessage = "Could not add $symbol: ${e.message}")
                }
            }
        }
    }

    fun removeFromWatchlist(symbol: String) {
        scope.launch {
            try {
                val success = apiClient.removeFromWatchlist(symbol)
                if (success) {
                    val current = _uiState.value
                    if (current is WatchlistUiState.Success) {
                        val remaining = current.items.filter { it.symbol != symbol }
                        _uiState.value = current.copy(
                            items = remaining,
                            filteredItems = remaining.filter {
                                current.searchQuery.isBlank() ||
                                it.symbol.contains(current.searchQuery, ignoreCase = true)
                            },
                            bannerMessage = "Removed $symbol from watchlist"
                        )
                    }
                }
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    fun clearBanner() {
        val current = _uiState.value
        if (current is WatchlistUiState.Success) {
            _uiState.value = current.copy(bannerMessage = null)
        }
    }

    fun onCleared() {
        scope.cancel()
    }
}
