package com.personaltrade.backend.routes

import com.personaltrade.backend.broker.BrokerGateway
import com.personaltrade.backend.domain.models.*
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.orderRoutes(brokerGateway: BrokerGateway) {
    route("/api/v1/orders") {
        get {
            val orders = brokerGateway.getOrders()
            call.respond(orders)
        }

        post {
            val order = call.receive<Order>()
            val result = brokerGateway.submitOrder(order)
            call.respond(HttpStatusCode.Created, result)
        }

        delete("/{id}") {
            val id = call.parameters["id"] ?: return@delete call.respond(HttpStatusCode.BadRequest, "Missing order id")
            val cancelled = brokerGateway.cancelOrder(id)
            if (cancelled) {
                call.respond(HttpStatusCode.OK, mapOf("status" to "CANCELLED", "id" to id))
            } else {
                call.respond(HttpStatusCode.NotFound, "Order not found or cannot be cancelled")
            }
        }
    }
}
