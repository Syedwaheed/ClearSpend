package com.edu.core.network.ktorclient

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.network.BaseUrlKey
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

@Serializable
private data class PingDto(val value: String)

private fun clientRespondingWith(status: HttpStatusCode, body: String = "{}"): HttpClient {
    val mockEngine = MockEngine { _ ->
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )
    }
    return HttpClient(mockEngine) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }.apply {
        attributes.put(BaseUrlKey, "https://example.com/")
    }
}

class HttpClientExtTest {

    @Test
    fun `get returns Success When response is 200`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.OK, """{"value":"ok"}""")

        val result = client.get<PingDto>("/ping")

        assertEquals(Result.Success(PingDto("ok")), result)
    }

    @Test
    fun `get maps 401 to UNAUTHORIZED`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.Unauthorized)

        val result = client.get<PingDto>("/ping")

        assertEquals(Result.Error(DataError.NetworkError.UNAUTHORIZED), result)
    }

    @Test
    fun `get maps 404 to NOT_FOUND`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.NotFound)

        val result = client.get<PingDto>("/ping")

        assertEquals(Result.Error(DataError.NetworkError.NOT_FOUND), result)
    }

    @Test
    fun `get maps 408 to REQUEST_TIMEOUT`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.RequestTimeout)

        val result = client.get<PingDto>("/ping")

        assertEquals(Result.Error(DataError.NetworkError.REQUEST_TIMEOUT), result)
    }

    @Test
    fun `get maps 409 to CONFLICT`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.Conflict)

        val result = client.get<PingDto>("/ping")

        assertEquals(Result.Error(DataError.NetworkError.CONFLICT), result)
    }

    @Test
    fun `get maps 500 to SERVER_ERROR`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.InternalServerError)

        val result = client.get<PingDto>("/ping")

        assertEquals(Result.Error(DataError.NetworkError.SERVER_ERROR), result)
    }

    @Test
    fun `get maps malformed body on 200 to SERIALIZATION error`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.OK, "not-json")

        val result = client.get<PingDto>("/ping")

        assertEquals(Result.Error(DataError.NetworkError.SERIALIZATION), result)
    }

    @Test
    fun `get maps 429 to TOO_MANY_REQUESTS`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.TooManyRequests)

        val result = client.get<PingDto>("/ping")

        assertEquals(Result.Error(DataError.NetworkError.TOO_MANY_REQUESTS), result)
    }

    @Test
    fun `get maps 413 to PAYLOAD_TOO_LARGE`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.PayloadTooLarge)

        val result = client.get<PingDto>("/ping")

        assertEquals(Result.Error(DataError.NetworkError.PAYLOAD_TOO_LARGE), result)
    }

    @Test
    fun `safeCall statusOverride takes precedence over the default status mapping`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.BadRequest)

        val result = safeCall<PingDto>(
            statusOverride = { status -> if (status == 400) DataError.NetworkError.UNAUTHORIZED else null },
        ) {
            client.get { url(client.constructRoute("/ping")) }
        }

        assertEquals(Result.Error(DataError.NetworkError.UNAUTHORIZED), result)
    }

    @Test
    fun `safeCall statusOverride returning null falls back to default mapping`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.NotFound)

        val result = safeCall<PingDto>(statusOverride = { null }) {
            client.get { url(client.constructRoute("/ping")) }
        }

        assertEquals(Result.Error(DataError.NetworkError.NOT_FOUND), result)
    }

    @Test
    fun `get sends the extra headers`() = runTest {
        var seen: String? = null
        val client = HttpClient(
            MockEngine { request ->
                seen = request.headers["Authorization"]
                respond("""{"value":"ok"}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            },
        ) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
            .apply { attributes.put(BaseUrlKey, "https://example.com/") }

        client.get<PingDto>("/ping", headers = mapOf("Authorization" to "Bearer abc"))

        assertEquals("Bearer abc", seen)
    }

    @Test
    fun `post sends the extra headers and a text body untouched`() = runTest {
        var header: String? = null
        var sentBody: String? = null
        val client = HttpClient(
            MockEngine { request ->
                header = request.headers["Idempotency-Key"]
                sentBody = (request.body as io.ktor.http.content.TextContent).text
                respond("""{"value":"ok"}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            },
        ) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
            .apply { attributes.put(BaseUrlKey, "https://example.com/") }

        client.post<io.ktor.http.content.TextContent, PingDto>(
            route = "/pay",
            body = io.ktor.http.content.TextContent("""{"a": 1}""", ContentType.Application.Json),
            headers = mapOf("Idempotency-Key" to "key-1"),
        )

        assertEquals("key-1" to """{"a": 1}""", header to sentBody)
    }

    @Test
    fun `get applies a statusOverride`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.Unauthorized)

        val result = client.get<PingDto>(
            route = "/ping",
            statusOverride = { status -> if (status == 401) DataError.NetworkError.UNKNOWN else null },
        )

        assertEquals(Result.Error(DataError.NetworkError.UNKNOWN), result)
    }

    @Test
    fun `post applies a statusOverride`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.Forbidden)

        val result = client.post<PingDto, PingDto>(
            route = "/ping",
            body = PingDto("x"),
            statusOverride = { status -> if (status == 403) DataError.NetworkError.UNKNOWN else null },
        )

        assertEquals(Result.Error(DataError.NetworkError.UNKNOWN), result)
    }

    @Test
    fun `post sends a typed body as JSON with a JSON content type`() = runTest {
        var contentType: String? = null
        var sentBody = ""
        val engine = MockEngine { request ->
            contentType = request.body.contentType?.withoutParameters()?.toString()
            sentBody = request.body.toByteArray().decodeToString()
            respond("""{"value":"ok"}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }.apply { attributes.put(BaseUrlKey, "https://example.test/") }

        client.post<PingDto, PingDto>(route = "/ping", body = PingDto("x"))

        assertEquals("application/json" to """{"value":"x"}""", contentType to sentBody)
    }

    @Test
    fun `get maps an error body with errorBodyOverride`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.BadRequest, """{"error":"Invalid sort code"}""")

        val result = client.get<PingDto>(
            route = "/ping",
            errorBodyOverride = { status, body ->
                if (status == 400 && body.contains("sort code")) DataError.NetworkError.INVALID_SORT_CODE else null
            },
        )

        assertEquals(Result.Error(DataError.NetworkError.INVALID_SORT_CODE), result)
    }

    @Test
    fun `get falls back to the status mapping When errorBodyOverride returns null`() = runTest {
        val client = clientRespondingWith(HttpStatusCode.NotFound, "{}")

        val result = client.get<PingDto>(route = "/ping", errorBodyOverride = { _, _ -> null })

        assertEquals(Result.Error(DataError.NetworkError.NOT_FOUND), result)
    }
}
