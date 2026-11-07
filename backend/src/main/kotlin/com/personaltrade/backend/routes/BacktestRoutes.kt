package com.personaltrade.backend.routes

import com.personaltrade.backend.backtest.BacktestEngine
import com.personaltrade.backend.backtest.RunBacktestRequest
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.backtestRoutes() {
    route("/api/v1/backtest") {
        post("/run") {
            val req = call.receive<RunBacktestRequest>()
            val report = BacktestEngine.runBacktest(req)
            call.respond(report)
        }
    }
}
