package com.personaltrade.backend.broker

import com.personaltrade.backend.domain.models.*
import com.personaltrade.backend.risk.IndianStatutoryTaxes
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class PaperTradingBroker(
    val initialCapital: Double = System.getenv("INITIAL_CAPITAL")?.toDoubleOrNull() ?: 100000.0
) : BrokerGateway {

    override val name: String = "PaperTradingBroker"

    private val mutex = Mutex()

    private var currentPortfolio = Portfolio(
        id = "portfolio-paper-1",
        mode = "PAPER",
        totalCapital = initialCapital,
        cashBalance = initialCapital,
        allocatedMargin = 0.0,
        realizedPnl = 0.0,
        unrealizedPnl = 0.0
    )

    fun setCapital(newCapital: Double) {
        currentPortfolio = currentPortfolio.copy(
            totalCapital = newCapital,
            cashBalance = newCapital,
            updatedAt = System.currentTimeMillis()
        )
    }

    private val orders = ConcurrentHashMap<String, Order>()
    private val positions = ConcurrentHashMap<String, Position>()
    private val executions = ConcurrentHashMap<String, TradeExecution>()
    private val idempotencySet = ConcurrentHashMap.newKeySet<String>()

    override suspend fun getPortfolio(): Portfolio = mutex.withLock {
        // Recalculate unrealized P&L and total capital dynamically
        var totalUnrealized = 0.0
        positions.values.filter { it.status == PositionStatus.OPEN }.forEach { pos ->
            totalUnrealized += (pos.currentPrice - pos.avgEntryPrice) * pos.quantity
        }
        val updatedTotalCapital = IndianStatutoryTaxes.roundTwoDecimals(
            currentPortfolio.cashBalance + currentPortfolio.allocatedMargin + currentPortfolio.realizedPnl + totalUnrealized
        )
        currentPortfolio = currentPortfolio.copy(
            unrealizedPnl = IndianStatutoryTaxes.roundTwoDecimals(totalUnrealized),
            totalCapital = updatedTotalCapital,
            updatedAt = System.currentTimeMillis()
        )
        currentPortfolio
    }

    override suspend fun getPositions(): List<Position> = mutex.withLock {
        positions.values.toList()
    }

    override suspend fun getOrders(): List<Order> = mutex.withLock {
        orders.values.sortedByDescending { it.createdAt }
    }

    override suspend fun submitOrder(order: Order): Order = mutex.withLock {
        // 1. Idempotency check
        if (!idempotencySet.add(order.idempotencyKey)) {
            val existing = orders[order.id] ?: orders.values.firstOrNull { it.idempotencyKey == order.idempotencyKey }
            return existing ?: order.copy(
                status = OrderStatus.REJECTED,
                rejectionReason = "Duplicate idempotency key detected: ${order.idempotencyKey}"
            )
        }

        // 2. Validate sufficient cash for BUY orders
        val requiredCapital = order.price * order.quantity
        if (order.transactionType == TransactionType.BUY && requiredCapital > currentPortfolio.cashBalance) {
            val rejectedOrder = order.copy(
                status = OrderStatus.REJECTED,
                rejectionReason = "Insufficient cash: Required ₹$requiredCapital, Available ₹${currentPortfolio.cashBalance}",
                updatedAt = System.currentTimeMillis()
            )
            orders[rejectedOrder.id] = rejectedOrder
            return rejectedOrder
        }

        // 3. For SELL orders, validate open position exists with sufficient quantity
        if (order.transactionType == TransactionType.SELL) {
            val existingPosition = positions[order.symbol]
            if (existingPosition == null || existingPosition.status != PositionStatus.OPEN || existingPosition.quantity < order.quantity) {
                val rejectedOrder = order.copy(
                    status = OrderStatus.REJECTED,
                    rejectionReason = "Cannot sell ${order.quantity} shares of ${order.symbol}. Position quantity is ${existingPosition?.quantity ?: 0}",
                    updatedAt = System.currentTimeMillis()
                )
                orders[rejectedOrder.id] = rejectedOrder
                return rejectedOrder
            }
        }

        // 4. Mark as SUBMITTED with a virtual broker order ID
        val submittedOrder = order.copy(
            brokerOrderId = "PAPER-" + UUID.randomUUID().toString().take(8).uppercase(),
            status = OrderStatus.SUBMITTED,
            updatedAt = System.currentTimeMillis()
        )
        orders[submittedOrder.id] = submittedOrder

        // Immediately simulate match at requested limit price for paper trading
        executeInternalMatch(submittedOrder, order.price)
    }

    private fun executeInternalMatch(order: Order, matchPrice: Double): Order {
        val charges = IndianStatutoryTaxes.calculateLegCharges(
            price = matchPrice,
            quantity = order.quantity,
            transactionType = order.transactionType,
            productType = order.productType
        )

        val execution = TradeExecution(
            id = UUID.randomUUID().toString(),
            orderId = order.id,
            symbol = order.symbol,
            quantity = order.quantity,
            executionPrice = matchPrice,
            brokerage = charges.brokerage,
            stt = charges.stt,
            exchangeCharges = charges.exchangeCharges,
            gst = charges.gst,
            stampDuty = charges.stampDuty,
            totalCharges = charges.totalCharges,
            netAmount = charges.turnover + (if (order.transactionType == TransactionType.BUY) charges.totalCharges else -charges.totalCharges),
            executedAt = System.currentTimeMillis()
        )
        executions[execution.id] = execution

        if (order.transactionType == TransactionType.BUY) {
            val totalCost = IndianStatutoryTaxes.roundTwoDecimals(charges.turnover + charges.totalCharges)
            currentPortfolio = currentPortfolio.copy(
                cashBalance = IndianStatutoryTaxes.roundTwoDecimals(currentPortfolio.cashBalance - totalCost),
                allocatedMargin = IndianStatutoryTaxes.roundTwoDecimals(currentPortfolio.allocatedMargin + charges.turnover)
            )

            val existing = positions[order.symbol]
            val newQty = (existing?.quantity ?: 0) + order.quantity
            val totalExistingCost = (existing?.quantity ?: 0) * (existing?.avgEntryPrice ?: 0.0)
            val newAvgPrice = IndianStatutoryTaxes.roundTwoDecimals((totalExistingCost + charges.turnover) / newQty)

            positions[order.symbol] = Position(
                id = existing?.id ?: UUID.randomUUID().toString(),
                portfolioId = currentPortfolio.id,
                symbol = order.symbol,
                strategy = StrategyType.SWING,
                productType = order.productType,
                quantity = newQty,
                avgEntryPrice = newAvgPrice,
                currentPrice = matchPrice,
                status = PositionStatus.OPEN
            )
        } else {
            // SELL
            val existing = positions[order.symbol]!!
            val proceeds = IndianStatutoryTaxes.roundTwoDecimals(charges.turnover - charges.totalCharges)
            val costOfSoldShares = existing.avgEntryPrice * order.quantity
            val tradePnl = IndianStatutoryTaxes.roundTwoDecimals(proceeds - costOfSoldShares)

            currentPortfolio = currentPortfolio.copy(
                cashBalance = IndianStatutoryTaxes.roundTwoDecimals(currentPortfolio.cashBalance + proceeds),
                allocatedMargin = IndianStatutoryTaxes.roundTwoDecimals(currentPortfolio.allocatedMargin - costOfSoldShares),
                realizedPnl = IndianStatutoryTaxes.roundTwoDecimals(currentPortfolio.realizedPnl + tradePnl)
            )

            val remainingQty = existing.quantity - order.quantity
            if (remainingQty <= 0) {
                positions[order.symbol] = existing.copy(
                    quantity = 0,
                    status = PositionStatus.CLOSED
                )
            } else {
                positions[order.symbol] = existing.copy(quantity = remainingQty)
            }
        }

        val filledOrder = order.copy(
            status = OrderStatus.FILLED,
            filledQty = order.quantity,
            avgPrice = matchPrice,
            updatedAt = System.currentTimeMillis()
        )
        orders[filledOrder.id] = filledOrder
        return filledOrder
    }

    override suspend fun executePaperMatch(orderId: String, executionPrice: Double): TradeExecution? = mutex.withLock {
        val order = orders[orderId] ?: return null
        if (order.status != OrderStatus.SUBMITTED) return null
        executeInternalMatch(order, executionPrice)
        executions.values.firstOrNull { it.orderId == orderId }
    }

    override suspend fun cancelOrder(orderId: String): Boolean = mutex.withLock {
        val order = orders[orderId] ?: return false
        if (order.status == OrderStatus.SUBMITTED || order.status == OrderStatus.PENDING_APPROVAL) {
            orders[orderId] = order.copy(
                status = OrderStatus.CANCELLED,
                updatedAt = System.currentTimeMillis()
            )
            return true
        }
        return false
    }

    override suspend fun getLiveQuote(symbol: String): MarketIndexQuote? {
        val pos = positions[symbol]
        val price = pos?.currentPrice ?: 1000.0
        return MarketIndexQuote(
            symbol = symbol,
            name = symbol,
            currentPrice = price,
            change = 0.0,
            changePercent = 0.0,
            high = price * 1.02,
            low = price * 0.98
        )
    }

    suspend fun updateMarketPrice(symbol: String, newPrice: Double) = mutex.withLock {
        val pos = positions[symbol]
        if (pos != null && pos.status == PositionStatus.OPEN) {
            val unrealized = IndianStatutoryTaxes.roundTwoDecimals((newPrice - pos.avgEntryPrice) * pos.quantity)
            positions[symbol] = pos.copy(
                currentPrice = newPrice,
                unrealizedPnl = unrealized
            )
        }
    }
}
