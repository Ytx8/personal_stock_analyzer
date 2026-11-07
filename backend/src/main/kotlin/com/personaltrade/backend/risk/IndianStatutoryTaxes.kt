package com.personaltrade.backend.risk

import com.personaltrade.backend.domain.models.ProductType
import com.personaltrade.backend.domain.models.TransactionType
import kotlin.math.min
import kotlin.math.round

/**
 * Exact, deterministic Indian Stock Market (NSE/BSE) statutory charges & transaction taxes.
 * Zero LLM-generated arithmetic.
 */
object IndianStatutoryTaxes {

    // Exchange Turnover Fee (NSE Equity) = 0.00297%
    const val NSE_TXN_RATE = 0.0000297

    // SEBI Turnover Fee = ₹10 per crore (0.0001%)
    const val SEBI_TURNOVER_RATE = 0.000001

    // GST = 18% on (Brokerage + Exchange Txn Charges + SEBI Charges)
    const val GST_RATE = 0.18

    // Stamp Duty (Charged on BUY side turnover only)
    const val STAMP_DUTY_DELIVERY = 0.00015 // 0.015%
    const val STAMP_DUTY_INTRADAY = 0.00003 // 0.003%

    // Securities Transaction Tax (STT)
    const val STT_DELIVERY_RATE = 0.001   // 0.1% on both BUY & SELL
    const val STT_INTRADAY_RATE = 0.00025 // 0.025% on SELL only

    data class TransactionCharges(
        val turnover: Double,
        val brokerage: Double,
        val stt: Double,
        val exchangeCharges: Double,
        val sebiCharges: Double,
        val stampDuty: Double,
        val gst: Double,
        val totalCharges: Double
    )

    /**
     * Calculates transaction charges for a single order leg.
     */
    fun calculateLegCharges(
        price: Double,
        quantity: Int,
        transactionType: TransactionType,
        productType: ProductType
    ): TransactionCharges {
        val turnover = price * quantity

        // Brokerage: Discount broker standard (min ₹20 or 0.05% of turnover)
        val brokerage = if (productType == ProductType.CNC) {
            0.0 // Zero brokerage on delivery (Dhan/Zerodha model)
        } else {
            min(20.0, roundTwoDecimals(turnover * 0.0005))
        }

        // STT calculation
        val stt = when (productType) {
            ProductType.CNC -> roundTwoDecimals(turnover * STT_DELIVERY_RATE)
            ProductType.MIS -> {
                if (transactionType == TransactionType.SELL) {
                    roundTwoDecimals(turnover * STT_INTRADAY_RATE)
                } else {
                    0.0
                }
            }
        }

        // Exchange charges
        val exchangeCharges = roundTwoDecimals(turnover * NSE_TXN_RATE)

        // SEBI charges
        val sebiCharges = roundTwoDecimals(turnover * SEBI_TURNOVER_RATE)

        // Stamp Duty (applied on BUY side turnover only)
        val stampDuty = if (transactionType == TransactionType.BUY) {
            when (productType) {
                ProductType.CNC -> roundTwoDecimals(turnover * STAMP_DUTY_DELIVERY)
                ProductType.MIS -> roundTwoDecimals(turnover * STAMP_DUTY_INTRADAY)
            }
        } else {
            0.0
        }

        // GST = 18% on (Brokerage + Exchange Charges + SEBI Charges)
        val gst = roundTwoDecimals((brokerage + exchangeCharges + sebiCharges) * GST_RATE)

        val totalCharges = roundTwoDecimals(brokerage + stt + exchangeCharges + sebiCharges + stampDuty + gst)

        return TransactionCharges(
            turnover = roundTwoDecimals(turnover),
            brokerage = brokerage,
            stt = stt,
            exchangeCharges = exchangeCharges,
            sebiCharges = sebiCharges,
            stampDuty = stampDuty,
            gst = gst,
            totalCharges = totalCharges
        )
    }

    /**
     * Calculates round-trip friction for a trade from Entry to Exit (Target or Stop Loss).
     */
    fun calculateRoundTripCharges(
        entryPrice: Double,
        exitPrice: Double,
        quantity: Int,
        productType: ProductType
    ): Double {
        val entryLeg = calculateLegCharges(entryPrice, quantity, TransactionType.BUY, productType)
        val exitLeg = calculateLegCharges(exitPrice, quantity, TransactionType.SELL, productType)
        return roundTwoDecimals(entryLeg.totalCharges + exitLeg.totalCharges)
    }

    fun roundTwoDecimals(value: Double): Double {
        return round(value * 100.0) / 100.0
    }
}
