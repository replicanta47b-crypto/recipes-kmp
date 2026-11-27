package com.example.restapi.auth

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

/**
 * POST /auth/register, POST /auth/login, POST /auth/refresh, GET /auth/me:
 * the same paths and shapes as dummyjson, so the app switches by changing one address.
 */
fun Route.authRoutes(service: AuthService) {
    route("/auth") {
        post("/register") {
            call.guard { call.respond(HttpStatusCode.Created, service.register(call.receive<RegisterRequest>())) }
        }
        post("/login") {
            call.guard { call.respond(service.login(call.receive<LoginRequest>())) }
        }
        post("/refresh") {
            call.guard { call.respond(service.refresh(call.receive<RefreshRequest>())) }
        }
        get("/me") {
            call.guard {
                val header = call.request.headers[HttpHeaders.Authorization].orEmpty()
                val token = if (header.startsWith("Bearer ", ignoreCase = true)) header.substring(7).trim() else ""
                call.respond(service.me(token))
            }
        }
    }
}

private suspend fun ApplicationCall.guard(block: suspend () -> Unit) {
    try {
        block()
    } catch (e: AuthException) {
        val status = when (e.error) {
            AuthError.InvalidRequest -> HttpStatusCode.BadRequest
            AuthError.UsernameTaken -> HttpStatusCode.Conflict
            AuthError.InvalidCredentials, AuthError.InvalidToken -> HttpStatusCode.Unauthorized
        }
        // The bearer scheme asks for a token this way; the HTTP client of the app reacts to it by refreshing the token.
        if (e.error == AuthError.InvalidToken) response.header(HttpHeaders.WWWAuthenticate, "Bearer realm=\"recipe-book\"")
        respond(status, ErrorResponse(e.error.code))
    }
}
