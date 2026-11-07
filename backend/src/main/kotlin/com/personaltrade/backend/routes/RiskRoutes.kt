package com.personaltrade.backend.routes

import com.personaltrade.backend.db.DatabaseFactory
import com.personaltrade.backend.db.UserRiskSettingsTable
import com.personaltrade.backend.domain.models.UserRiskSettings
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.math.BigDecimal

fun Route.riskRoutes() {
    route("/api/v1/risk") {
        get("/settings") {
            val settings = DatabaseFactory.dbQuery {
                UserRiskSettingsTable.selectAll().firstOrNull()?.let { row ->
                    UserRiskSettings(
                        id = row[UserRiskSettingsTable.id],
                        portfolioId = row[UserRiskSettingsTable.portfolioId],
                        totalCapital = row[UserRiskSettingsTable.totalCapital].toDouble(),
                        maxRiskPerTradePct = row[UserRiskSettingsTable.maxRiskPerTradePct].toDouble(),
                        maxDailyLossPct = row[UserRiskSettingsTable.maxDailyLossPct].toDouble(),
                        maxCapitalPerTradePct = row[UserRiskSettingsTable.maxCapitalPerTradePct].toDouble(),
                        minRiskRewardRatio = row[UserRiskSettingsTable.minRiskRewardRatio].toDouble(),
                        maxOpenPositions = row[UserRiskSettingsTable.maxOpenPositions],
                        emergencyKillSwitch = row[UserRiskSettingsTable.emergencyKillSwitch]
                    )
                } ?: UserRiskSettings(id = "default", portfolioId = "portfolio-paper-1")
            }
            call.respond(settings)
        }

        post("/kill-switch") {
            val request = call.receive<Map<String, Boolean>>()
            val activate = request["activate"] ?: false

            DatabaseFactory.dbQuery {
                UserRiskSettingsTable.update {
                    it[emergencyKillSwitch] = activate
                }
            }

            call.respond(
                HttpStatusCode.OK,
                mapOf(
                    "status" to "UPDATED",
                    "emergencyKillSwitch" to activate,
                    "message" to if (activate) "EMERGENCY KILL SWITCH ACTIVATED! All trades blocked." else "Kill switch deactivated."
                )
            )
        }

        post("/settings") {
            val updated = call.receive<UserRiskSettings>()
            DatabaseFactory.dbQuery {
                UserRiskSettingsTable.update({ UserRiskSettingsTable.id eq updated.id }) {
                    it[totalCapital] = BigDecimal.valueOf(updated.totalCapital)
                    it[maxRiskPerTradePct] = BigDecimal.valueOf(updated.maxRiskPerTradePct)
                    it[maxDailyLossPct] = BigDecimal.valueOf(updated.maxDailyLossPct)
                    it[maxCapitalPerTradePct] = BigDecimal.valueOf(updated.maxCapitalPerTradePct)
                    it[minRiskRewardRatio] = BigDecimal.valueOf(updated.minRiskRewardRatio)
                    it[maxOpenPositions] = updated.maxOpenPositions
                    it[emergencyKillSwitch] = updated.emergencyKillSwitch
                }
            }
            call.respond(HttpStatusCode.OK, updated)
        }
    }
}
