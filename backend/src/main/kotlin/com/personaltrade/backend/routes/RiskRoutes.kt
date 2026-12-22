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
            val validationError = validateRiskSettings(updated)
            if (validationError != null) {
                return@post call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to validationError)
                )
            }

            val rowsUpdated = DatabaseFactory.dbQuery {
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
            if (rowsUpdated == 0) {
                return@post call.respond(
                    HttpStatusCode.NotFound,
                    mapOf("error" to "Risk settings profile '${updated.id}' not found.")
                )
            }
            call.respond(HttpStatusCode.OK, updated)
        }
    }
}

/**
 * Validates user risk guardrails before persisting to the database so the
 * deterministic risk engine never operates on negative, NaN, or out-of-bounds limits.
 */
fun validateRiskSettings(settings: UserRiskSettings): String? {
    return when {
        !settings.totalCapital.isFinite() || settings.totalCapital < 100.0 || settings.totalCapital > 100_000_000.0 -> "Total capital must be between ₹100 and ₹10,00,00,000."
        !settings.maxRiskPerTradePct.isFinite() || settings.maxRiskPerTradePct < 0.001 || settings.maxRiskPerTradePct > 0.25 -> "Max risk per trade must be between 0.1% and 25%."
        !settings.maxDailyLossPct.isFinite() || settings.maxDailyLossPct < 0.001 || settings.maxDailyLossPct > 0.50 -> "Max daily loss must be between 0.1% and 50%."
        !settings.maxCapitalPerTradePct.isFinite() || settings.maxCapitalPerTradePct < 0.01 || settings.maxCapitalPerTradePct > 1.0 -> "Max allocation per stock must be between 1% and 100%."
        settings.maxRiskPerTradePct > settings.maxCapitalPerTradePct -> "Max risk per trade cannot exceed max allocation per stock."
        !settings.minRiskRewardRatio.isFinite() || settings.minRiskRewardRatio < 1.0 || settings.minRiskRewardRatio > 20.0 -> "Minimum Risk:Reward ratio must be between 1.0 and 20.0."
        settings.maxOpenPositions !in 1..50 -> "Max open positions must be a whole number between 1 and 50."
        else -> null
    }
}
