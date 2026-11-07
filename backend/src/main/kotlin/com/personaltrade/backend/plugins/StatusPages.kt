package com.personaltrade.backend.plugins

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory

@Serializable
data class ErrorResponse(
    val error: String,
    val status: Int
)

fun Application.configureStatusPages() {
    val logger = LoggerFactory.getLogger("ApplicationStatusPages")
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            logger.error("Unhandled error processing request: ${call.request.local.uri}", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(
                    error = cause.message ?: "Internal Server Error",
                    status = HttpStatusCode.InternalServerError.value
                )
            )
        }
    }
}

