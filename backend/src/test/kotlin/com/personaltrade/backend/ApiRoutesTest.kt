package com.personaltrade.backend

import com.personaltrade.backend.broker.BrokerGateway
import com.personaltrade.backend.broker.PaperTradingBroker
import com.personaltrade.backend.db.DatabaseFactory
import com.personaltrade.backend.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.config.*
import io.ktor.server.testing.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ApiRoutesTest {

    private fun testConfig(dbName: String) = MapApplicationConfig(
        "database.driver" to "org.h2.Driver",
        "database.url" to "jdbc:h2:mem:$dbName;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "database.user" to "sa",
        "database.password" to ""
    )

    @Test
    fun `test health endpoint returns 200 and healthy`() = testApplication {
        environment { config = testConfig("test_health") }
        application {
            DatabaseFactory.init(environment.config)
            val broker: BrokerGateway = PaperTradingBroker(25000.0)
            configureSerialization()
            configureSockets()
            configureRouting(broker)
        }

        val response = client.get("/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("HEALTHY"))
    }

    @Test
    fun `test dashboard endpoint returns 200 and valid structure`() = testApplication {
        environment { config = testConfig("test_dash") }
        application {
            DatabaseFactory.init(environment.config)
            val broker: BrokerGateway = PaperTradingBroker(25000.0)
            configureSerialization()
            configureSockets()
            configureRouting(broker)
        }

        val response = client.get("/api/v1/dashboard")
        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains("portfolio"))
        assertTrue(body.contains("NIFTY 50"))
        assertTrue(body.contains("totalCapital"))
    }

    @Test
    fun `test watchlist and stock details endpoints return 200`() = testApplication {
        environment { config = testConfig("test_watchlist") }
        application {
            DatabaseFactory.init(environment.config)
            val broker: BrokerGateway = PaperTradingBroker(25000.0)
            configureSerialization()
            configureSockets()
            configureRouting(broker)
        }

        // Test Watchlist
        val watchResp = client.get("/api/v1/watchlist")
        assertEquals(HttpStatusCode.OK, watchResp.status)
        assertTrue(watchResp.bodyAsText().contains("RELIANCE"))

        // Test Stock Details
        val stockResp = client.get("/api/v1/stocks/RELIANCE")
        assertEquals(HttpStatusCode.OK, stockResp.status)
        val stockBody = stockResp.bodyAsText()
        assertTrue(stockBody.contains("Reliance Industries Ltd"))
        assertTrue(stockBody.contains("peRatio"))

        // Test Candles
        val candleResp = client.get("/api/v1/stocks/RELIANCE/candles?timeframe=1M")
        assertEquals(HttpStatusCode.OK, candleResp.status)
        assertTrue(candleResp.bodyAsText().contains("open"))
    }

    @Test
    fun `test risk settings endpoint validates guardrails and accepts valid updates`() = testApplication {
        environment { config = testConfig("test_risk_validation") }
        application {
            DatabaseFactory.init(environment.config)
            val broker: BrokerGateway = PaperTradingBroker(100000.0)
            configureSerialization()
            configureSockets()
            configureRouting(broker)
        }

        // Negative risk percentage -> 400 Bad Request
        val negRiskResp = client.post("/api/v1/risk/settings") {
            contentType(ContentType.Application.Json)
            setBody(
                """
                {
                  "id": "risk-settings-1",
                  "portfolioId": "portfolio-paper-1",
                  "totalCapital": 100000.0,
                  "maxRiskPerTradePct": -0.02,
                  "maxDailyLossPct": 0.03,
                  "maxCapitalPerTradePct": 0.30,
                  "minRiskRewardRatio": 2.0,
                  "maxOpenPositions": 5,
                  "emergencyKillSwitch": false
                }
                """.trimIndent()
            )
        }
        assertEquals(HttpStatusCode.BadRequest, negRiskResp.status)
        assertTrue(negRiskResp.bodyAsText().contains("Max risk per trade"))

        // Excessive allocation (> 100%) -> 400 Bad Request
        val highAllocResp = client.post("/api/v1/risk/settings") {
            contentType(ContentType.Application.Json)
            setBody(
                """
                {
                  "id": "risk-settings-1",
                  "portfolioId": "portfolio-paper-1",
                  "totalCapital": 100000.0,
                  "maxRiskPerTradePct": 0.015,
                  "maxDailyLossPct": 0.03,
                  "maxCapitalPerTradePct": 1.50,
                  "minRiskRewardRatio": 2.0,
                  "maxOpenPositions": 5,
                  "emergencyKillSwitch": false
                }
                """.trimIndent()
            )
        }
        assertEquals(HttpStatusCode.BadRequest, highAllocResp.status)
        assertTrue(highAllocResp.bodyAsText().contains("Max allocation per stock"))

        // Invalid R:R (< 1.0) and invalid open positions (0) -> 400 Bad Request
        val badRrResp = client.post("/api/v1/risk/settings") {
            contentType(ContentType.Application.Json)
            setBody(
                """
                {
                  "id": "risk-settings-1",
                  "portfolioId": "portfolio-paper-1",
                  "totalCapital": 100000.0,
                  "maxRiskPerTradePct": 0.015,
                  "maxDailyLossPct": 0.03,
                  "maxCapitalPerTradePct": 0.30,
                  "minRiskRewardRatio": 0.5,
                  "maxOpenPositions": 5,
                  "emergencyKillSwitch": false
                }
                """.trimIndent()
            )
        }
        assertEquals(HttpStatusCode.BadRequest, badRrResp.status)
        assertTrue(badRrResp.bodyAsText().contains("Risk:Reward"))

        val badPosResp = client.post("/api/v1/risk/settings") {
            contentType(ContentType.Application.Json)
            setBody(
                """
                {
                  "id": "risk-settings-1",
                  "portfolioId": "portfolio-paper-1",
                  "totalCapital": 100000.0,
                  "maxRiskPerTradePct": 0.015,
                  "maxDailyLossPct": 0.03,
                  "maxCapitalPerTradePct": 0.30,
                  "minRiskRewardRatio": 2.0,
                  "maxOpenPositions": 0,
                  "emergencyKillSwitch": false
                }
                """.trimIndent()
            )
        }
        assertEquals(HttpStatusCode.BadRequest, badPosResp.status)
        assertTrue(badPosResp.bodyAsText().contains("Max open positions"))

        // Valid risk guardrails -> 200 OK
        val validResp = client.post("/api/v1/risk/settings") {
            contentType(ContentType.Application.Json)
            setBody(
                """
                {
                  "id": "risk-settings-1",
                  "portfolioId": "portfolio-paper-1",
                  "totalCapital": 150000.0,
                  "maxRiskPerTradePct": 0.02,
                  "maxDailyLossPct": 0.04,
                  "maxCapitalPerTradePct": 0.25,
                  "minRiskRewardRatio": 2.5,
                  "maxOpenPositions": 4,
                  "emergencyKillSwitch": false
                }
                """.trimIndent()
            )
        }
        assertEquals(HttpStatusCode.OK, validResp.status)
        assertTrue(validResp.bodyAsText().contains("150000.0"))
    }
}
