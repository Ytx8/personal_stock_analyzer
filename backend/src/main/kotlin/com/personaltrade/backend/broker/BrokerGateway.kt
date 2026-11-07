package com.personaltrade.backend.broker

import com.personaltrade.backend.domain.models.*

interface BrokerGateway {
    val name: String

    suspend fun getPortfolio(): Portfolio
    suspend fun getPositions(): List<Position>
    suspend fun getOrders(): List<Order>
    suspend fun submitOrder(order: Order): Order
    suspend fun cancelOrder(orderId: String): Boolean
    suspend fun getLiveQuote(symbol: String): MarketIndexQuote?
    suspend fun executePaperMatch(orderId: String, executionPrice: Double): TradeExecution?
}
