package com.personaltrade.shared.data

import com.personaltrade.shared.domain.*
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*

expect fun createPlatformHttpClient(): HttpClient

class StockApiClient(
    private val preferredBaseUrl: String? = null
) {
    companion object {
        var customCloudUrl: String? = null
    }

    private val client: HttpClient = createPlatformHttpClient()

    // Host candidates to automatically resolve whether running on Render cloud, Wi-Fi server, USB, or Emulator:
    private val candidateUrls: List<String>
        get() = listOfNotNull(
            preferredBaseUrl,
            customCloudUrl,
            "https://personal-stock-analyzer.onrender.com", // Default Render deployment URL
            "http://192.168.0.249:8085",                     // Mac's Wi-Fi LAN IP (Local wireless server)
            "http://127.0.0.1:8085",                        // Localhost over USB cable
            "http://10.0.2.2:8085"                          // Android Studio Emulator loopback
        ).distinct()

    private var activeBaseUrl: String = preferredBaseUrl ?: candidateUrls.first()

    private suspend fun <T> executeWithFallback(action: suspend (String) -> T): T {
        try {
            return action(activeBaseUrl)
        } catch (initialEx: Exception) {
            // If primary candidate fails or times out, try remaining candidates
            for (candidate in candidateUrls) {
                if (candidate == activeBaseUrl) continue
                try {
                    val result = action(candidate)
                    activeBaseUrl = candidate // Cached working host
                    return result
                } catch (_: Exception) {
                    // Try next candidate
                }
            }
            throw initialEx
        }
    }

    suspend fun getDashboard(): SharedDashboardData = executeWithFallback { baseUrl ->
        val response = client.get("$baseUrl/api/v1/dashboard") {
            contentType(ContentType.Application.Json)
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to load dashboard: HTTP ${response.status.value}")
        }
        response.body()
    }

    suspend fun getSignals(): List<SharedTradingSignal> = executeWithFallback { baseUrl ->
        val response = client.get("$baseUrl/api/v1/signals") {
            contentType(ContentType.Application.Json)
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to load signals: HTTP ${response.status.value}")
        }
        response.body()
    }

    suspend fun actOnSignal(signalId: String, action: String): Boolean = executeWithFallback { baseUrl ->
        val response = client.post("$baseUrl/api/v1/signals/action") {
            contentType(ContentType.Application.Json)
            setBody(SharedSignalActionRequest(signalId = signalId, action = action))
        }
        response.status.isSuccess()
    }

    suspend fun toggleKillSwitch(activate: Boolean): Boolean = executeWithFallback { baseUrl ->
        val response = client.post("$baseUrl/api/v1/risk/kill-switch") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("activate" to activate))
        }
        response.status.isSuccess()
    }

    suspend fun getWatchlist(): List<SharedWatchlistItem> = executeWithFallback { baseUrl ->
        val response = client.get("$baseUrl/api/v1/watchlist") {
            contentType(ContentType.Application.Json)
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to load watchlist: HTTP ${response.status.value}")
        }
        response.body()
    }

    suspend fun addToWatchlist(symbol: String, notes: String? = null): List<SharedWatchlistItem> = executeWithFallback { baseUrl ->
        val response = client.post("$baseUrl/api/v1/watchlist") {
            contentType(ContentType.Application.Json)
            setBody(SharedAddWatchlistRequest(symbol = symbol, notes = notes))
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Could not add $symbol: HTTP ${response.status.value}")
        }
        response.body()
    }

    suspend fun removeFromWatchlist(symbol: String): Boolean = executeWithFallback { baseUrl ->
        val response = client.delete("$baseUrl/api/v1/watchlist/$symbol")
        response.status.isSuccess()
    }

    suspend fun getStockDetails(symbol: String): SharedStockDetails = executeWithFallback { baseUrl ->
        val response = client.get("$baseUrl/api/v1/stocks/$symbol") {
            contentType(ContentType.Application.Json)
        }
        if (!response.status.isSuccess()) {
            if (response.status == HttpStatusCode.NotFound) {
                throw NoSuchElementException("Stock '$symbol' details not found on server.")
            }
            throw IllegalStateException("Server returned HTTP ${response.status.value}. Please retry.")
        }
        response.body()
    }

    suspend fun getCandles(symbol: String, timeframe: String = "1M"): List<SharedCandle> = executeWithFallback { baseUrl ->
        val response = client.get("$baseUrl/api/v1/stocks/$symbol/candles?timeframe=$timeframe") {
            contentType(ContentType.Application.Json)
        }
        if (!response.status.isSuccess()) {
            return@executeWithFallback emptyList()
        }
        response.body()
    }

    suspend fun askAi(query: String, contextSymbol: String? = null): SharedAiChatResponse = executeWithFallback { baseUrl ->
        val response = client.post("$baseUrl/api/v1/ai/chat") {
            contentType(ContentType.Application.Json)
            setBody(SharedAiChatRequest(query = query, contextSymbol = contextSymbol))
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("AI Service returned HTTP ${response.status.value}")
        }
        response.body()
    }

    suspend fun getAiInsights(): SharedAiDailyInsight = executeWithFallback { baseUrl ->
        val response = client.get("$baseUrl/api/v1/ai/insights") {
            contentType(ContentType.Application.Json)
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("AI Insights returned HTTP ${response.status.value}")
        }
        response.body()
    }

    suspend fun runBacktest(request: SharedRunBacktestRequest): SharedBacktestReport = executeWithFallback { baseUrl ->
        val response = client.post("$baseUrl/api/v1/backtest/run") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Backtest returned HTTP ${response.status.value}")
        }
        response.body()
    }

    suspend fun triggerScan(): Boolean = executeWithFallback { baseUrl ->
        val resp = client.post("$baseUrl/api/v1/intelligence/trigger-scan")
        resp.status.isSuccess()
    }
}
