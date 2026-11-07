package com.personaltrade.backend.risk

import com.personaltrade.backend.domain.models.*
import kotlin.math.abs
import kotlin.math.floor

data class RiskValidationResult(
    val isValid: Boolean,
    val calculatedQuantity: Int = 0,
    val calculatedPositionValue: Double = 0.0,
    val riskAmount: Double = 0.0,
    val rewardAmount: Double = 0.0,
    val actualRiskRewardRatio: Double = 0.0,
    val estimatedRoundTripFriction: Double = 0.0,
    val netExpectedProfit: Double = 0.0,
    val rejectionReason: String? = null
)

object DeterministicRiskEngine {

    /**
     * Fully deterministic risk gatekeeper with VETO power.
     * Evaluates whether a proposed trading signal qualifies under configured risk limits.
     */
    fun validateTradeSignal(
        signal: TradingSignal,
        portfolio: Portfolio,
        settings: UserRiskSettings,
        currentOpenPositionsCount: Int
    ): RiskValidationResult {

        // 1. Emergency Kill Switch Check
        if (settings.emergencyKillSwitch) {
            return RiskValidationResult(
                isValid = false,
                rejectionReason = "VETO: Emergency Kill Switch is currently active. All trading operations are halted."
            )
        }

        // 2. Open Position Capacity Check
        if (currentOpenPositionsCount >= settings.maxOpenPositions) {
            return RiskValidationResult(
                isValid = false,
                rejectionReason = "VETO: Maximum simultaneous open positions limit (${settings.maxOpenPositions}) reached."
            )
        }

        // 3. Price Validation
        if (signal.suggestedEntry <= 0.0 || signal.stopLoss <= 0.0 || signal.targetPrice <= 0.0) {
            return RiskValidationResult(
                isValid = false,
                rejectionReason = "VETO: Invalid price parameters (Entry, SL, or Target <= 0)."
            )
        }

        val riskPerShare = abs(signal.suggestedEntry - signal.stopLoss)
        val rewardPerShare = abs(signal.targetPrice - signal.suggestedEntry)

        if (riskPerShare <= 0.001) {
            return RiskValidationResult(
                isValid = false,
                rejectionReason = "VETO: Stop Loss is too close to entry price (zero or near-zero risk distance)."
            )
        }

        // Directional sanity check
        if (signal.direction == TransactionType.BUY) {
            if (signal.stopLoss >= signal.suggestedEntry) {
                return RiskValidationResult(
                    isValid = false,
                    rejectionReason = "VETO: For BUY trades, Stop Loss (${signal.stopLoss}) must be lower than Entry (${signal.suggestedEntry})."
                )
            }
            if (signal.targetPrice <= signal.suggestedEntry) {
                return RiskValidationResult(
                    isValid = false,
                    rejectionReason = "VETO: For BUY trades, Target (${signal.targetPrice}) must be higher than Entry (${signal.suggestedEntry})."
                )
            }
        }

        // 4. Risk / Reward Ratio Check
        val calculatedRR = IndianStatutoryTaxes.roundTwoDecimals(rewardPerShare / riskPerShare)
        if (calculatedRR < settings.minRiskRewardRatio) {
            return RiskValidationResult(
                isValid = false,
                actualRiskRewardRatio = calculatedRR,
                rejectionReason = "VETO: Risk/Reward ratio ($calculatedRR) is below the minimum threshold (${settings.minRiskRewardRatio})."
            )
        }

        // 5. Position Sizing based on Max Risk Per Trade (e.g. 1.5% of total capital)
        val maxAllowedRiskCapital = portfolio.totalCapital * settings.maxRiskPerTradePct
        var quantity = floor(maxAllowedRiskCapital / riskPerShare).toInt()

        if (quantity < 1) {
            return RiskValidationResult(
                isValid = false,
                rejectionReason = "VETO: Risk per share (₹$riskPerShare) exceeds allowed max risk capital (₹$maxAllowedRiskCapital). Cannot allocate even 1 share."
            )
        }

        // 6. Capital Allocation Ceiling (e.g. max 30% of total capital in a single stock)
        val maxAllowedStockCapital = portfolio.totalCapital * settings.maxCapitalPerTradePct
        val requiredCapital = quantity * signal.suggestedEntry

        if (requiredCapital > maxAllowedStockCapital) {
            quantity = floor(maxAllowedStockCapital / signal.suggestedEntry).toInt()
        }

        // 7. Available Cash Balance Check
        if (quantity * signal.suggestedEntry > portfolio.cashBalance) {
            quantity = floor(portfolio.cashBalance / signal.suggestedEntry).toInt()
        }

        if (quantity < 1) {
            return RiskValidationResult(
                isValid = false,
                rejectionReason = "VETO: Insufficient cash balance (₹${portfolio.cashBalance}) to buy at entry price ₹${signal.suggestedEntry}."
            )
        }

        val finalPositionValue = IndianStatutoryTaxes.roundTwoDecimals(quantity * signal.suggestedEntry)
        val totalRiskAmount = IndianStatutoryTaxes.roundTwoDecimals(quantity * riskPerShare)
        val totalRewardAmount = IndianStatutoryTaxes.roundTwoDecimals(quantity * rewardPerShare)

        // 8. Indian Statutory Friction & Friction-to-Reward Ratio Check
        val productType = when (signal.strategy) {
            StrategyType.INTRADAY -> ProductType.MIS
            StrategyType.SWING, StrategyType.LONG_TERM -> ProductType.CNC
        }

        val estimatedFriction = IndianStatutoryTaxes.calculateRoundTripCharges(
            entryPrice = signal.suggestedEntry,
            exitPrice = signal.targetPrice,
            quantity = quantity,
            productType = productType
        )

        val netExpectedProfit = IndianStatutoryTaxes.roundTwoDecimals(totalRewardAmount - estimatedFriction)

        // Rule: Expected reward must be at least 3x the round-trip transaction friction
        if (netExpectedProfit < (3.0 * estimatedFriction)) {
            return RiskValidationResult(
                isValid = false,
                calculatedQuantity = quantity,
                calculatedPositionValue = finalPositionValue,
                riskAmount = totalRiskAmount,
                rewardAmount = totalRewardAmount,
                actualRiskRewardRatio = calculatedRR,
                estimatedRoundTripFriction = estimatedFriction,
                netExpectedProfit = netExpectedProfit,
                rejectionReason = "VETO: High transaction friction drag. Round-trip charges (₹$estimatedFriction) eat > 25% of expected gross reward (₹$totalRewardAmount)."
            )
        }

        return RiskValidationResult(
            isValid = true,
            calculatedQuantity = quantity,
            calculatedPositionValue = finalPositionValue,
            riskAmount = totalRiskAmount,
            rewardAmount = totalRewardAmount,
            actualRiskRewardRatio = calculatedRR,
            estimatedRoundTripFriction = estimatedFriction,
            netExpectedProfit = netExpectedProfit,
            rejectionReason = null
        )
    }
}
