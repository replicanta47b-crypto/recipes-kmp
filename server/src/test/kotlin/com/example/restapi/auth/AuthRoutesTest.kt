package com.example.restapi.auth

import com.example.restapi.module
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AuthRoutesTest {

    @Test
    fun registerLoginAndMe() = testApplication {
        application { module(messaging = null, authService = AuthService.inMemory()) }

        val registered = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"maria","password":"secret1","email":"m@example.com","firstName":"Maria","lastName":"K"}""")
        }
        assertEquals(HttpStatusCode.Created, registered.status)
        assertTrue(registered.bodyAsText().contains("accessToken"))

        val duplicate = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"maria","password":"secret1"}""")
        }
        assertEquals(HttpStatusCode.Conflict, duplicate.status)

        val login = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"maria","password":"secret1"}""")
        }
        assertEquals(HttpStatusCode.OK, login.status)
        val token = Regex(""""accessToken":"([^"]+)"""").find(login.bodyAsText())!!.groupValues[1]

        val me = client.get("/auth/me") { header(HttpHeaders.Authorization, "Bearer $token") }
        assertEquals(HttpStatusCode.OK, me.status)
        assertTrue(me.bodyAsText().contains("maria"))
    }

    @Test
    fun meWithoutTokenIsUnauthorizedWithBearerChallenge() = testApplication {
        application { module(messaging = null, authService = AuthService.inMemory()) }
        val response = client.get("/auth/me")
        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertTrue(response.headers[HttpHeaders.WWWAuthenticate].orEmpty().startsWith("Bearer"))
    }

    @Test
    fun wrongPasswordIsUnauthorized() = testApplication {
        application { module(messaging = null, authService = AuthService.inMemory()) }
        val response = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"nobody","password":"whatever"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }
}
