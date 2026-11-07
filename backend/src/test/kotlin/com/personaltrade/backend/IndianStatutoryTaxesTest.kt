package com.personaltrade.backend

import com.personaltrade.backend.domain.models.ProductType
import com.personaltrade.backend.domain.models.TransactionType
import com.personaltrade.backend.risk.IndianStatutoryTaxes
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class IndianStatutoryTaxesTest {

    @Test
    fun `test intraday sell leg includes STT but buy leg has zero STT`() {
        val buyLeg = IndianStatutoryTaxes.calculateLegCharges(
            price = 1000.0,
            quantity = 10,
            transactionType = TransactionType.BUY,
            productType = ProductType.MIS
        )
        assertEquals(0.0, buyLeg.stt, "Intraday BUY leg must have 0 STT")
        assertTrue(buyLeg.stampDuty > 0.0, "Intraday BUY leg must include stamp duty")

        val sellLeg = IndianStatutoryTaxes.calculateLegCharges(
            price = 1050.0,
            quantity = 10,
            transactionType = TransactionType.SELL,
            productType = ProductType.MIS
        )
        assertTrue(sellLeg.stt > 0.0, "Intraday SELL leg must include STT (0.025%)")
        assertEquals(0.0, sellLeg.stampDuty, "SELL leg must have 0 stamp duty")
    }

    @Test
    fun `test delivery CNC charges include 0_1 percent STT on both legs`() {
        val buyLeg = IndianStatutoryTaxes.calculateLegCharges(
            price = 500.0,
            quantity = 20,
            transactionType = TransactionType.BUY,
            productType = ProductType.CNC
        )
        // Turnover = 10,000. 0.1% of 10,000 = 10.0
        assertEquals(10.0, buyLeg.stt, 0.01)
        assertEquals(0.0, buyLeg.brokerage, "Delivery brokerage is ₹0")

        val sellLeg = IndianStatutoryTaxes.calculateLegCharges(
            price = 550.0,
            quantity = 20,
            transactionType = TransactionType.SELL,
            productType = ProductType.CNC
        )
        // Turnover = 11,000. 0.1% of 11,000 = 11.0
        assertEquals(11.0, sellLeg.stt, 0.01)
    }

    @Test
    fun `test round trip charges calculation`() {
        val roundTrip = IndianStatutoryTaxes.calculateRoundTripCharges(
            entryPrice = 1200.0,
            exitPrice = 1260.0,
            quantity = 10,
            productType = ProductType.CNC
        )
        assertTrue(roundTrip > 0.0)
    }
}
