package com.edu.feature.payments.data.remote

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.network.buildUnauthenticatedHttpClient
import com.edu.feature.payments.data.PaymentsConfig
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackendWalletApiTest {

    private var lastRequest: HttpRequestData? = null

    private fun api(status: HttpStatusCode, body: String): BackendWalletApi {
        val engine = MockEngine { request ->
            lastRequest = request
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val client = buildUnauthenticatedHttpClient("https://backend.test/", engine)
        return BackendWalletApi(client, PaymentsConfig("https://backend.test", "test-key"))
    }

    private val wallet = """{"id":"w1","currency":"GBP","available_balance_in_minor":102900,"current_balance_in_minor":103100}"""

    @Test
    fun `Should GET the wallet with the API key`() = runTest {
        api(HttpStatusCode.OK, wallet).getWallet()

        assertEquals("https://backend.test/wallet" to "test-key", lastRequest!!.url.toString() to lastRequest!!.headers["X-API-Key"])
    }

    @Test
    fun `Should parse the wallet balances`() = runTest {
        val result = api(HttpStatusCode.OK, wallet).getWallet()

        assertEquals(102900L, (result as Result.Success).data.availableBalanceInMinor)
    }

    @Test
    fun `Should treat a rejected API key as UNKNOWN and not UNAUTHORIZED`() = runTest {
        val result = api(HttpStatusCode.Unauthorized, """{"error":"Unauthorized"}""").getWallet()

        assertEquals(Result.Error(DataError.NetworkError.UNKNOWN), result)
    }

    @Test
    fun `Should map a backend 502 to SERVER_ERROR`() = runTest {
        val result = api(HttpStatusCode.BadGateway, """{"error":"Could not fetch wallet"}""").getWallet()

        assertEquals(Result.Error(DataError.NetworkError.SERVER_ERROR), result)
    }

    @Test
    fun `Should send the range as query parameters`() = runTest {
        api(HttpStatusCode.OK, """{"items":[],"next_cursor":null}""")
            .getTransactions("2026-12-01T00:00:00Z", "2026-12-26T00:00:00Z", null)

        assertEquals(
            "2026-12-01T00:00:00Z" to "2026-12-26T00:00:00Z",
            lastRequest!!.url.parameters["from"] to lastRequest!!.url.parameters["to"],
        )
    }

    @Test
    fun `Should omit the cursor on the first page`() = runTest {
        api(HttpStatusCode.OK, """{"items":[]}""").getTransactions("a", "b", null)

        assertNull(lastRequest!!.url.parameters["cursor"])
    }

    @Test
    fun `Should send the cursor for later pages`() = runTest {
        api(HttpStatusCode.OK, """{"items":[]}""").getTransactions("a", "b", "next-1")

        assertEquals("next-1", lastRequest!!.url.parameters["cursor"])
    }

    @Test
    fun `Should parse entries and the next cursor`() = runTest {
        val body = """{"items":[{"id":"t1","type":"payout","direction":"debit","currency":"GBP","amount_in_minor":100,"status":"executed","created_at":"2026-12-26T22:24:23Z"}],"next_cursor":"c"}"""

        val result = api(HttpStatusCode.OK, body).getTransactions("a", "b", null)

        assertEquals("c", (result as Result.Success).data.nextCursor)
    }
}
