package com.personaltrade.backend.routes

import com.personaltrade.backend.broker.BrokerGateway
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

object WebSocketHub {
    private val logger = LoggerFactory.getLogger(WebSocketHub::class.java)
    val activeSessions = ConcurrentHashMap.newKeySet<DefaultWebSocketServerSession>()

    suspend fun broadcast(event: String) {
        activeSessions.forEach { session ->
            try {
                if (session.isActive) {
                    session.send(Frame.Text(event))
                }
            } catch (e: Exception) {
                logger.warn("Failed to send WebSocket event to session: ${e.message}")
            }
        }
    }
}

fun Route.webSocketRoutes(brokerGateway: BrokerGateway) {
    webSocket("/ws/live") {
        WebSocketHub.activeSessions.add(this)
        try {
            send(Frame.Text("""{"type":"CONNECTED","message":"Subscribed to live market and dashboard stream"}"""))

            // Periodic heartbeat / simulated tick broadcast
            while (isActive) {
                val quote = brokerGateway.getLiveQuote("RELIANCE")
                if (quote != null) {
                    val json = Json.encodeToString(mapOf("type" to "TICK", "data" to Json.encodeToString(quote)))
                    send(Frame.Text(json))
                }
                delay(3000)
            }
        } catch (e: Exception) {
            // Client disconnected
        } finally {
            WebSocketHub.activeSessions.remove(this)
        }
    }
}
