package com.personaltrade.backend.plugins

import com.personaltrade.backend.broker.BrokerGateway
import com.personaltrade.backend.routes.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

import kotlinx.serialization.Serializable

@Serializable
data class HealthStatus(
    val status: String,
    val timestamp: Long,
    val broker: String
)

fun Application.configureRouting(brokerGateway: BrokerGateway) {
    routing {
        get("/") {
            call.respondText(
                "Personal AI Trading Assistant API (NSE/BSE) - Status: ONLINE",
                ContentType.Text.Plain
            )
        }

        get("/health") {
            call.respond(
                HealthStatus(
                    status = "HEALTHY",
                    timestamp = System.currentTimeMillis(),
                    broker = brokerGateway.name
                )
            )
        }

        dashboardRoutes(brokerGateway)
        signalRoutes(brokerGateway)
        orderRoutes(brokerGateway)
        portfolioRoutes(brokerGateway)
        riskRoutes()
        watchlistRoutes()
        stockRoutes()
        intelligenceRoutes()
        aiRoutes()
        backtestRoutes()
        webSocketRoutes(brokerGateway)
    }
}
