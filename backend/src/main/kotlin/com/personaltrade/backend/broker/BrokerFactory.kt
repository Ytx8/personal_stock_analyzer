package com.personaltrade.backend.broker

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory

object BrokerFactory {
    private val logger = LoggerFactory.getLogger(BrokerFactory::class.java)

    fun createGateway(): BrokerGateway {
        val brokerMode = System.getenv("BROKER_MODE")?.uppercase() ?: "PAPER"
        val configuredCapital = System.getenv("INITIAL_CAPITAL")?.toDoubleOrNull() ?: 100000.0
        logger.info("Instantiating broker gateway in mode: $brokerMode with base capital: ₹$configuredCapital")

        return when (brokerMode) {
            "DHAN" -> {
                val httpClient = HttpClient(CIO) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
                DhanBrokerGateway(httpClient, initialCapital = configuredCapital)
            }
            "PAPER" -> {
                PaperTradingBroker(initialCapital = configuredCapital)
            }
            else -> {
                logger.info("Defaulting to PaperTradingBroker for safe personal testing")
                PaperTradingBroker(initialCapital = configuredCapital)
            }
        }
    }
}
