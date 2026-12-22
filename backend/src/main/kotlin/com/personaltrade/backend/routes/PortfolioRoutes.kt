package com.personaltrade.backend.routes

import com.personaltrade.backend.broker.BrokerGateway
import com.personaltrade.backend.broker.PaperTradingBroker
import com.personaltrade.backend.db.DatabaseFactory
import com.personaltrade.backend.db.PortfoliosTable
import com.personaltrade.backend.db.UserRiskSettingsTable
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.sql.update
import java.math.BigDecimal

fun Route.portfolioRoutes(brokerGateway: BrokerGateway) {
    route("/api/v1/portfolio") {
        get {
            val portfolio = brokerGateway.getPortfolio()
            call.respond(portfolio)
        }

        get("/positions") {
            val positions = brokerGateway.getPositions()
            call.respond(positions)
        }

        post("/capital") {
            val req = call.receive<Map<String, Double>>()
            val newCapital = req["capital"]
            if (newCapital == null || !newCapital.isFinite() || newCapital < 100.0 || newCapital > 100_000_000.0) {
                return@post call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to "Portfolio capital must be between ₹100 and ₹10,00,00,000.")
                )
            }
            if (brokerGateway is PaperTradingBroker) {
                brokerGateway.setCapital(newCapital)
            }
            DatabaseFactory.dbQuery {
                PortfoliosTable.update {
                    it[totalCapital] = BigDecimal.valueOf(newCapital)
                    it[cashBalance] = BigDecimal.valueOf(newCapital)
                }
                UserRiskSettingsTable.update {
                    it[totalCapital] = BigDecimal.valueOf(newCapital)
                }
            }
            call.respond(HttpStatusCode.OK, mapOf("status" to "UPDATED", "totalCapital" to newCapital))
        }
    }
}
