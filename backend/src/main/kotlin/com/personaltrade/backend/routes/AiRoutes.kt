package com.personaltrade.backend.routes

import com.personaltrade.backend.ai.AiAssistantService
import com.personaltrade.backend.ai.AiChatRequest
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.aiRoutes() {
    route("/api/v1/ai") {
        post("/chat") {
            val req = call.receive<AiChatRequest>()
            val response = AiAssistantService.processChatQuery(req)
            call.respond(response)
        }

        get("/insights") {
            val insights = AiAssistantService.getDailyInsights()
            call.respond(insights)
        }
    }
}
