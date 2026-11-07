package com.personaltrade.backend

import com.personaltrade.backend.domain.models.*
import com.personaltrade.backend.risk.DeterministicRiskEngine
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class DeterministicRiskEngineTest {

    private val basePortfolio = Portfolio(
        id = "test-portfolio",
        mode = "PAPER",
        totalCapital = 25000.0,
        cashBalance = 25000.0
    )

    private val baseSettings = UserRiskSettings(
        id = "test-settings",
        portfolioId = "test-portfolio",
        totalCapital = 25000.0,
        maxRiskPerTradePct = 0.015,     // 1.5% = ₹375
        maxDailyLossPct = 0.030,
        maxCapitalPerTradePct = 0.30,   // 30% = ₹7,500
        minRiskRewardRatio = 2.0,       // 1:2
        maxOpenPositions = 3,
        emergencyKillSwitch = false
    )

    @Test
    fun `test emergency kill switch vetoes all trades`() {
        val killSwitchSettings = baseSettings.copy(emergencyKillSwitch = true)
        val signal = TradingSignal(
            id = "sig-1",
            symbol = "RELIANCE",
            strategy = StrategyType.SWING,
            cmp = 1200.0,
            suggestedEntry = 1200.0,
            stopLoss = 1180.0,
            targetPrice = 1250.0,
            riskRewardRatio = 2.5,
            confidenceScore = 0.85,
            agentReasoning = "Test"
        )

        val result = DeterministicRiskEngine.validateTradeSignal(signal, basePortfolio, killSwitchSettings, 0)
        assertFalse(result.isValid)
        assertTrue(result.rejectionReason!!.contains("Emergency Kill Switch"))
    }

    @Test
    fun `test risk reward below 2_0 is vetoed`() {
        val signal = TradingSignal(
            id = "sig-2",
            symbol = "TCS",
            strategy = StrategyType.SWING,
            cmp = 3000.0,
            suggestedEntry = 3000.0,
            stopLoss = 2950.0, // 50 risk
            targetPrice = 3050.0, // 50 reward -> 1.0 R:R
            riskRewardRatio = 1.0,
            confidenceScore = 0.70,
            agentReasoning = "Low RR"
        )

        val result = DeterministicRiskEngine.validateTradeSignal(signal, basePortfolio, baseSettings, 0)
        assertFalse(result.isValid)
        assertTrue(result.rejectionReason!!.contains("Risk/Reward ratio"))
    }

    @Test
    fun `test valid signal calculates correct sizing within capital boundaries`() {
        // Entry: 1000, SL: 975 (Risk per share = 25).
        // Target: 1060 (Reward per share = 60). RR = 2.4 (>= 2.0).
        // Max risk allowed = 25,000 * 1.5% = 375.
        // Quantity by risk = 375 / 25 = 15 shares.
        // Value = 15 * 1000 = 15,000.
        // But max capital per stock = 30% of 25,000 = 7,500.
        // So quantity capped by capital ceiling: 7,500 / 1000 = 7 shares!
        val signal = TradingSignal(
            id = "sig-3",
            symbol = "INFY",
            strategy = StrategyType.SWING,
            cmp = 1000.0,
            suggestedEntry = 1000.0,
            stopLoss = 975.0,
            targetPrice = 1060.0,
            riskRewardRatio = 2.4,
            confidenceScore = 0.80,
            agentReasoning = "Valid setup"
        )

        val result = DeterministicRiskEngine.validateTradeSignal(signal, basePortfolio, baseSettings, 0)
        assertTrue(result.isValid, "Signal should be valid: ${result.rejectionReason}")
        assertEquals(7, result.calculatedQuantity, "Quantity should be capped to 7 by 30% capital ceiling")
        assertTrue(result.calculatedPositionValue <= 7500.0, "Position value must not exceed ₹7,500")
        assertTrue(result.netExpectedProfit > 0.0)
    }

    @Test
    fun `test max open positions limit vetoes extra trades`() {
        val signal = TradingSignal(
            id = "sig-4",
            symbol = "HDFCBANK",
            strategy = StrategyType.SWING,
            cmp = 1500.0,
            suggestedEntry = 1500.0,
            stopLoss = 1470.0,
            targetPrice = 1580.0,
            riskRewardRatio = 2.66,
            confidenceScore = 0.85,
            agentReasoning = "Test"
        )

        val result = DeterministicRiskEngine.validateTradeSignal(signal, basePortfolio, baseSettings, currentOpenPositionsCount = 3)
        assertFalse(result.isValid)
        assertTrue(result.rejectionReason!!.contains("Maximum simultaneous open positions limit"))
    }
}
