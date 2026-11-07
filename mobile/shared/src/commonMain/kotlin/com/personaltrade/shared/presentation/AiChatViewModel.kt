package com.personaltrade.shared.presentation

import com.personaltrade.shared.data.StockApiClient
import com.personaltrade.shared.domain.SharedAiChatResponse
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val groundedStock: String? = null,
    val riskWarning: String? = null,
    val sources: List<String> = emptyList(),
    val timestamp: Long = 0L
)

sealed interface AiChatUiState {
    data class Content(
        val messages: List<ChatMessage>,
        val isTyping: Boolean = false,
        val suggestedPrompts: List<String> = listOf(
            "Analyse Reliance Industries",
            "Find stocks showing bullish momentum",
            "What is the current market sentiment?",
            "What are the risks of trading TCS?"
        )
    ) : AiChatUiState
}

class AiChatViewModel(
    private val apiClient: StockApiClient = StockApiClient(),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {

    private var messageIdCounter = 0L

    private val _uiState = MutableStateFlow<AiChatUiState>(
        AiChatUiState.Content(
            messages = listOf(
                ChatMessage(
                    id = "welcome",
                    isUser = false,
                    text = "Welcome to your Personal AI Trading Assistant. How can I assist with your Indian market research or portfolio management today?",
                    riskWarning = "All financial math is enforced deterministically. Max 1.5% risk per trade.",
                    sources = listOf("Personal AI Trading Engine")
                )
            )
        )
    )
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()

    fun sendMessage(query: String, contextSymbol: String? = null) {
        if (query.isBlank()) return
        val current = _uiState.value as? AiChatUiState.Content ?: return

        val userMsg = ChatMessage(
            id = "user-${++messageIdCounter}",
            isUser = true,
            text = query
        )

        _uiState.value = current.copy(
            messages = current.messages + userMsg,
            isTyping = true
        )

        scope.launch {
            try {
                val response: SharedAiChatResponse = apiClient.askAi(query, contextSymbol)
                val aiMsg = ChatMessage(
                    id = "ai-${++messageIdCounter}",
                    isUser = false,
                    text = response.reply,
                    groundedStock = response.groundedStock,
                    riskWarning = response.riskWarning,
                    sources = response.sources
                )
                val updated = _uiState.value as? AiChatUiState.Content
                if (updated != null) {
                    _uiState.value = updated.copy(
                        messages = updated.messages + aiMsg,
                        isTyping = false
                    )
                }
            } catch (e: Exception) {
                val errorMsg = ChatMessage(
                    id = "err-${++messageIdCounter}",
                    isUser = false,
                    text = "Could not connect to AI service: ${e.message}"
                )
                val updated = _uiState.value as? AiChatUiState.Content
                if (updated != null) {
                    _uiState.value = updated.copy(
                        messages = updated.messages + errorMsg,
                        isTyping = false
                    )
                }
            }
        }
    }

    fun onCleared() {
        scope.cancel()
    }
}
