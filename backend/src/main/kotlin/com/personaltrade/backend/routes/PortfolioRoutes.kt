package com.personaltrade.backend.routes

import com.personaltrade.backend.broker.BrokerGateway
import io.ktor.server.response.*
import io.ktor.server.routing.*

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
    }
}
