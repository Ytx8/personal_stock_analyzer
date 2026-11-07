package com.personaltrade.shared.presentation

import com.personaltrade.shared.domain.SharedDashboardData

sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Success(
        val data: SharedDashboardData,
        val isRefreshing: Boolean = false,
        val bannerMessage: String? = null
    ) : DashboardUiState
    data class Error(val message: String) : DashboardUiState
}
