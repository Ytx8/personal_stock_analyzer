package com.personaltrade.backend

import com.personaltrade.backend.broker.PaperTradingBroker
import com.personaltrade.backend.domain.models.*
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.util.UUID

class PaperTradingBrokerTest {

    @Test
    fun `test paper buy order updates cash and creates open position`() = runBlocking {
        val broker = PaperTradingBroker(initialCapital = 25000.0)
        val initialPortfolio = broker.getPortfolio()
        assertEquals(25000.0, initialPortfolio.cashBalance)

        val order = Order(
            id = "order-1",
            portfolioId = initialPortfolio.id,
            idempotencyKey = UUID.randomUUID().toString(),
            symbol = "RELIANCE",
            transactionType = TransactionType.BUY,
            productType = ProductType.CNC,
            orderType = OrderType.LIMIT,
            quantity = 5,
            price = 1200.0
        )

        val submitted = broker.submitOrder(order)
        assertEquals(OrderStatus.FILLED, submitted.status)
        assertEquals(5, submitted.filledQty)

        val updatedPortfolio = broker.getPortfolio()
        assertTrue(updatedPortfolio.cashBalance < 25000.0, "Cash balance must be deducted")

        val positions = broker.getPositions()
        assertEquals(1, positions.size)
        assertEquals("RELIANCE", positions[0].symbol)
        assertEquals(5, positions[0].quantity)
        assertEquals(PositionStatus.OPEN, positions[0].status)
    }

    @Test
    fun `test duplicate idempotency key is rejected`() = runBlocking {
        val broker = PaperTradingBroker(initialCapital = 25000.0)
        val idempotencyKey = "duplicate-test-key-123"

        val order1 = Order(
            id = "order-10",
            portfolioId = "portfolio-paper-1",
            idempotencyKey = idempotencyKey,
            symbol = "TCS",
            transactionType = TransactionType.BUY,
            productType = ProductType.CNC,
            quantity = 2,
            price = 3000.0
        )
        val result1 = broker.submitOrder(order1)
        assertEquals(OrderStatus.FILLED, result1.status)

        val order2 = Order(
            id = "order-11",
            portfolioId = "portfolio-paper-1",
            idempotencyKey = idempotencyKey,
            symbol = "TCS",
            transactionType = TransactionType.BUY,
            productType = ProductType.CNC,
            quantity = 2,
            price = 3000.0
        )
        val result2 = broker.submitOrder(order2)
        assertEquals(OrderStatus.FILLED, result2.status, "Must return existing order without double-executing")
        assertEquals(order1.id, result2.id, "Must return original order instance")
    }

    @Test
    fun `test paper buy and sell realizes PnL correctly`() = runBlocking {
        val broker = PaperTradingBroker(initialCapital = 25000.0)

        // Buy 5 shares @ 1000
        val buyOrder = Order(
            id = "buy-1",
            portfolioId = "portfolio-paper-1",
            idempotencyKey = "buy-key-1",
            symbol = "INFY",
            transactionType = TransactionType.BUY,
            productType = ProductType.CNC,
            quantity = 5,
            price = 1000.0
        )
        broker.submitOrder(buyOrder)

        // Sell 5 shares @ 1050 (Gross profit = 250 minus taxes)
        val sellOrder = Order(
            id = "sell-1",
            portfolioId = "portfolio-paper-1",
            idempotencyKey = "sell-key-1",
            symbol = "INFY",
            transactionType = TransactionType.SELL,
            productType = ProductType.CNC,
            quantity = 5,
            price = 1050.0
        )
        broker.submitOrder(sellOrder)

        val finalPortfolio = broker.getPortfolio()
        assertTrue(finalPortfolio.realizedPnl > 200.0, "Realized P&L must be net positive after taxes")

        val positions = broker.getPositions()
        assertEquals(PositionStatus.CLOSED, positions[0].status)
    }
}
