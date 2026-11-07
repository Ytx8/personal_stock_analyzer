package com.personaltrade.backend.routes

import com.personaltrade.backend.data.MarketDataProvider
import com.personaltrade.backend.db.DatabaseFactory
import com.personaltrade.backend.db.WatchlistsTable
import com.personaltrade.backend.domain.models.AddWatchlistRequest
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.util.UUID

fun Route.watchlistRoutes() {
    route("/api/v1/watchlist") {
        get {
            val items = MarketDataProvider.getWatchlist()
            call.respond(items)
        }

        post {
            val req = call.receive<AddWatchlistRequest>()
            val symbol = req.symbol.uppercase()

            val alreadyExists = DatabaseFactory.dbQuery {
                WatchlistsTable.selectAll().where { WatchlistsTable.symbol eq symbol }.count() > 0
            }

            if (alreadyExists) {
                return@post call.respond(HttpStatusCode.Conflict, mapOf("error" to "Stock $symbol is already on watchlist"))
            }

            DatabaseFactory.dbQuery {
                WatchlistsTable.insert {
                    it[id] = UUID.randomUUID().toString()
                    it[this.symbol] = symbol
                    it[notes] = req.notes
                    it[addedAt] = System.currentTimeMillis()
                }
            }

            val updated = MarketDataProvider.getWatchlist()
            call.respond(HttpStatusCode.Created, updated)
        }

        delete("/{symbol}") {
            val symbol = call.parameters["symbol"]?.uppercase()
                ?: return@delete call.respond(HttpStatusCode.BadRequest, "Missing symbol")

            val deletedCount = DatabaseFactory.dbQuery {
                WatchlistsTable.deleteWhere { WatchlistsTable.symbol eq symbol }
            }

            if (deletedCount > 0) {
                call.respond(HttpStatusCode.OK, mapOf("status" to "REMOVED", "symbol" to symbol))
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Symbol $symbol not found in watchlist"))
            }
        }
    }
}
