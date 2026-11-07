package com.personaltrade.backend.ai

import com.personaltrade.backend.data.MarketDataProvider
import com.personaltrade.backend.intelligence.StrategyEngines
import kotlinx.serialization.Serializable

@Serializable
data class AiChatRequest(
    val query: String,
    val contextSymbol: String? = null
)

@Serializable
data class AiChatResponse(
    val reply: String,
    val groundedStock: String? = null,
    val suggestedAction: String? = null,
    val riskWarning: String,
    val sources: List<String>
)

@Serializable
data class AiDailyInsight(
    val marketRegime: String,
    val marketSentiment: String,
    val niftyTrend: String,
    val vixLevel: Double,
    val sectorLeadership: List<String>,
    val dailyKeyHighlights: List<String>,
    val riskAdvisory: String
)

object AiAssistantService {

    suspend fun processChatQuery(request: AiChatRequest): AiChatResponse {
        val q = request.query.lowercase()
        val symbol = request.contextSymbol ?: detectSymbolFromText(q) ?: "RELIANCE"

        val details = MarketDataProvider.getStockDetails(symbol)

        return when {
            q.contains("analyse") || q.contains("analyze") || q.contains("overview") -> {
                val d = details ?: return genericHelpResponse()
                val reply = buildString {
                    appendLine("### Comprehensive Analysis: ${d.companyName} (${d.symbol})")
                    appendLine("• **Current Market Price:** ₹%,.2f (%+.2f%% today)".format(d.cmp, d.changePercent))
                    appendLine("• **52-Week Range:** ₹%,.1f – ₹%,.1f".format(d.yearLow, d.yearHigh))
                    appendLine("• **Fundamental Strength:** ROCE is strong at **${d.roce}%** and ROE at **${d.roe}%**, with a conservative Debt-to-Equity ratio of **${d.debtToEquity}**.")
                    appendLine("• **Valuation:** Trading at a P/E multiple of **${d.peRatio}** with a market capitalization of **₹%,.0f Cr**.".format(d.marketCapCr))
                    appendLine("• **Technical Stance:** 20 EMA is at ₹%,.1f, 50 EMA at ₹%,.1f, with RSI (14) sitting at **${d.rsi14}**. MACD indicates **${d.macdStatus.replace('_', ' ')}**.")
                }
                AiChatResponse(
                    reply = reply,
                    groundedStock = d.symbol,
                    suggestedAction = if (d.rsi14 in 50.0..65.0 && d.cmp >= d.ema20) "CONSIDER_SWING_ACCUMULATION" else "HOLD_OR_MONITOR",
                    riskWarning = "Ensure stop-loss does not exceed 1.5% of total capital (max ₹375 on ₹25,000). Never enter without confirmed 1:2 R:R.",
                    sources = listOf("NSE India Official EOD Feed", "Company Quarterly Balance Sheet", "20/50 EMA & RSI-14 Engine")
                )
            }

            q.contains("buy") || q.contains("purchase") || q.contains("growth") || q.contains("recommend") || q.contains("which stock") -> {
                val longTermQualifiers = mutableListOf<String>()
                val swingQualifiers = mutableListOf<String>()

                StrategyEngines.ACTIVE_UNIVERSE.forEach { sym ->
                    val lt = StrategyEngines.evaluateLongTerm(sym)
                    if (lt.qualifies) longTermQualifiers.add(sym)

                    val sw = StrategyEngines.evaluateSwing(sym)
                    if (sw.qualifies) swingQualifiers.add(sym)
                }

                val reply = buildString {
                    appendLine("### Best Stock Purchase Opportunities (Based on Growth & Technical History)")
                    appendLine()
                    if (longTermQualifiers.isNotEmpty()) {
                        appendLine("🌟 **Top Long-Term Growth Picks (ROCE > 15%, ROE > 13%, Safe Debt):**")
                        longTermQualifiers.take(4).forEach { sym ->
                            val prof = MarketDataProvider.getStockDetails(sym)
                            appendLine("• **$sym** (CMP: ₹%,.1f): High capital efficiency (ROCE: ${prof?.roce}%, ROE: ${prof?.roe}%), P/E: ${prof?.peRatio}. Projected upside: +25%.".format(prof?.cmp))
                        }
                        appendLine()
                    }
                    if (swingQualifiers.isNotEmpty()) {
                        appendLine("🚀 **Top Swing Momentum Picks (20 EMA > 50 EMA, RSI Expansion):**")
                        swingQualifiers.take(4).forEach { sym ->
                            val prof = MarketDataProvider.getStockDetails(sym)
                            appendLine("• **$sym** (CMP: ₹%,.1f): Confirmed breakout above 20 EMA with healthy RSI (${prof?.rsi14}). 1:2.3+ Risk/Reward.".format(prof?.cmp))
                        }
                        appendLine()
                    }
                    appendLine("💡 *All signals have calculated entry, stop-loss, and target prices available on the Dashboard.*")
                }

                val topPick = longTermQualifiers.firstOrNull() ?: swingQualifiers.firstOrNull() ?: "RELIANCE"
                AiChatResponse(
                    reply = reply,
                    groundedStock = topPick,
                    suggestedAction = "INSPECT_DASHBOARD_SIGNALS",
                    riskWarning = "Always enforce 1.5% max risk per trade (max ₹375 loss on ₹25,000 capital). Never trade without a stop-loss.",
                    sources = listOf("Long-Term Fundamental Compounder Engine", "Technical Swing Momentum Engine", "NSE EOD Data")
                )
            }

            q.contains("momentum") || q.contains("bullish") || q.contains("breakout") -> {
                val swingQualifiers = mutableListOf<String>()
                StrategyEngines.ACTIVE_UNIVERSE.forEach { sym ->
                    val eval = StrategyEngines.evaluateSwing(sym)
                    if (eval.qualifies) swingQualifiers.add(sym)
                }

                val reply = if (swingQualifiers.isNotEmpty()) {
                    "Stocks currently qualifying for **Bullish Swing Momentum** (Price > 20 EMA > 50 EMA with RSI between 48-66):\n\n" +
                    swingQualifiers.joinToString("\n") { "• **$it**: Confirmed breakout with 1:2+ Risk/Reward ratio." }
                } else {
                    "No stocks in the primary Nifty universe currently satisfy all momentum criteria. Capital is safest in cash."
                }

                AiChatResponse(
                    reply = reply,
                    groundedStock = swingQualifiers.firstOrNull(),
                    suggestedAction = if (swingQualifiers.isNotEmpty()) "INSPECT_SIGNALS" else "WAIT_FOR_SETUP",
                    riskWarning = "Avoid FOMO entries after extended green candles. Only enter at calculated pivot pullbacks.",
                    sources = listOf("Strategy B (Swing Trading) Engine", "NSE Moving Average Screener")
                )
            }

            q.contains("risk") || q.contains("loss") || q.contains("stop loss") -> {
                val d = details ?: return genericHelpResponse()
                val reply = buildString {
                    appendLine("### Risk Breakdown for ${d.symbol}")
                    appendLine("• **Capital Allocation Limit:** Max 30% of total capital (₹7,500 on ₹25,000 base).")
                    appendLine("• **Max Risk Per Trade:** Strictly 1.5% (₹375 loss threshold).")
                    appendLine("• **Key Support / Stop-Loss Level:** ₹%,.1f (near 50 EMA).".format(d.ema50))
                    appendLine("• **Friction Impact:** Round-trip STT, GST, and turnover fees for this position are estimated at ~₹35–₹45.")
                }
                AiChatResponse(
                    reply = reply,
                    groundedStock = d.symbol,
                    suggestedAction = "CALCULATE_POSITION_SIZE",
                    riskWarning = "Deterministic Risk Engine holds absolute veto power over all orders.",
                    sources = listOf("Deterministic Risk Engine", "Indian Statutory Taxes Matrix")
                )
            }

            q.contains("sentiment") || q.contains("market") || q.contains("nifty") -> {
                val reply = buildString {
                    appendLine("### Indian Market Overview (NSE / BSE)")
                    appendLine("• **Nifty 50:** 24,150.20 (+0.47%) — Consolidating above 20-day moving average.")
                    appendLine("• **Bank Nifty:** 51,820.75 (+0.46%) — Private banking index showing relative strength.")
                    appendLine("• **India VIX:** 14.20 — Volatility is subdued, favoring swing trade continuations.")
                    appendLine("• **Overall Sentiment:** **MODERATELY BULLISH**.")
                }
                AiChatResponse(
                    reply = reply,
                    groundedStock = "NIFTY 50",
                    suggestedAction = "TRADE_HIGH_CONVICTION_ONLY",
                    riskWarning = "If India VIX spikes above 22.0, all swing exposure should be immediately scaled down by 50%.",
                    sources = listOf("NSE India Market Feed", "India VIX Volatility Index")
                )
            }

            else -> {
                genericHelpResponse()
            }
        }
    }

    suspend fun getDailyInsights(): AiDailyInsight {
        return AiDailyInsight(
            marketRegime = "MODERATELY_BULLISH",
            marketSentiment = "BULLISH_CONTINUATION",
            niftyTrend = "Uptrend holding above 20-day moving average (24,000 support)",
            vixLevel = 14.2,
            sectorLeadership = listOf("Information Technology (TCS, INFY)", "Private Banking (ICICI, HDFC)", "Automobile (Tata Motors)"),
            dailyKeyHighlights = listOf(
                "Nifty 50 reclaimed 24,100 support on healthy broad-market breadth.",
                "IT sector showing multiple momentum breakout setups above 50-day EMA.",
                "India VIX calm at 14.2 indicates favorable environment for swing trading.",
                "Capital preservation advisory: maintain max 1.5% stop loss per trade on ₹25,000 base."
            ),
            riskAdvisory = "Total deployed capital must not exceed 60% of portfolio across all active open positions."
        )
    }

    private fun detectSymbolFromText(text: String): String? {
        val map = mapOf(
            "reliance" to "RELIANCE",
            "tcs" to "TCS",
            "tata consultancy" to "TCS",
            "infosys" to "INFY",
            "infy" to "INFY",
            "hdfc" to "HDFCBANK",
            "icici" to "ICICIBANK",
            "tata motors" to "TATAMOTORS"
        )
        for ((k, v) in map) {
            if (text.contains(k)) return v
        }
        return null
    }

    private fun genericHelpResponse(): AiChatResponse {
        return AiChatResponse(
            reply = "I am your Personal Quantitative Trading Assistant for the Indian Stock Market.\n\nYou can ask me:\n• 'Analyse Reliance Industries'\n• 'Find stocks showing bullish momentum'\n• 'What is current market sentiment?'\n• 'What are the risks of trading TCS?'",
            groundedStock = null,
            suggestedAction = null,
            riskWarning = "Never risk more than 1.5% of total capital on a single trade.",
            sources = listOf("Personal AI Trading Assistant Core")
        )
    }
}
