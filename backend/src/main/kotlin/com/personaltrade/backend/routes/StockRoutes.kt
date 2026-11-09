package com.personaltrade.backend.routes

import com.personaltrade.backend.data.MarketDataProvider
import io.ktor.http.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.stockRoutes() {
    route("/api/v1/stocks") {
        get("/{symbol}") {
            val symbol = call.parameters["symbol"]?.uppercase()
                ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing symbol parameter")

            val details = MarketDataProvider.getStockDetails(symbol)
            call.respond(details)
        }

        get("/{symbol}/candles") {
            val symbol = call.parameters["symbol"]?.uppercase()
                ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing symbol parameter")

            val timeframe = call.request.queryParameters["timeframe"] ?: "1M"
            val candles = MarketDataProvider.getCandles(symbol, timeframe)
            call.respond(candles)
        }
    }
}
