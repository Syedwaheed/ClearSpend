package com.edu.feature.payments.data.remote

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.network.buildUnauthenticatedHttpClient
import com.edu.feature.payments.data.PaymentsConfig
import com.edu.feature.payments.data.remote.dto.BeneficiaryDto
import com.edu.feature.payments.data.remote.dto.CreatePaymentRequestDto
import com.edu.feature.payments.data.remote.dto.PaymentUserDto
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BackendPayoutsApiTest {

    private var lastRequest: HttpRequestData? = null
    private var lastBody: String = ""

    private fun api(status: HttpStatusCode, body: String): BackendPayoutsApi {
        val engine = MockEngine { request ->
            lastRequest = request
            lastBody = request.body.toByteArray().decodeToString()
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val client = buildUnauthenticatedHttpClient("https://backend.test/", engine)
        return BackendPayoutsApi(client, PaymentsConfig("https://backend.test", "test-key"))
    }

    private val request = CreatePaymentRequestDto(
        amountInMinor = 100,
        currency = "GBP",
        reference = "Rent",
        user = PaymentUserDto(name = "Test User", email = "test@example.com"),
        beneficiary = BeneficiaryDto("Jane Doe", "040668", "00000871"),
    )

    private val created = """{"id":"po1","status":"pending"}"""

    @Test
    fun `Should POST to payouts`() = runTest {
        api(HttpStatusCode.Created, created).createPayment(request, "key")

        assertEquals(HttpMethod.Post to "https://backend.test/payouts", lastRequest!!.method to lastRequest!!.url.toString())
    }

    @Test
    fun `Should send the API key and idempotency key`() = runTest {
        api(HttpStatusCode.Created, created).createPayment(request, "key-1")

        assertEquals("test-key" to "key-1", lastRequest!!.headers["X-API-Key"] to lastRequest!!.headers["Idempotency-Key"])
    }

    @Test
    fun `Should send a flat payout body without the user`() = runTest {
        api(HttpStatusCode.Created, created).createPayment(request, "key")

        val body = Json.parseToJsonElement(lastBody).jsonObject
        assertEquals(
            listOf("100", "GBP", "Rent", "040668", "00000871", "Jane Doe", "false"),
            listOf(
                body["amount_in_minor"]!!.jsonPrimitive.content,
                body["currency"]!!.jsonPrimitive.content,
                body["reference"]!!.jsonPrimitive.content,
                body["beneficiary"]!!.jsonObject["sort_code"]!!.jsonPrimitive.content,
                body["beneficiary"]!!.jsonObject["account_number"]!!.jsonPrimitive.content,
                body["beneficiary"]!!.jsonObject["account_holder_name"]!!.jsonPrimitive.content,
                body.containsKey("user").toString(),
            ),
        )
    }

    @Test
    fun `Should not ask for external authorisation`() = assertFalse(api(HttpStatusCode.OK, "{}").requiresExternalAuthorisation)

    @Test
    fun `Should treat a pending payout as still authorizing`() = runTest {
        val result = api(HttpStatusCode.Created, created).createPayment(request, "key")

        assertEquals("authorizing", (result as Result.Success).data.status)
    }

    @Test
    fun `Should return the payout id as the payment id`() = runTest {
        val result = api(HttpStatusCode.Created, created).createPayment(request, "key")

        assertEquals("po1", (result as Result.Success).data.id)
    }

    @Test
    fun `Should refuse a payout with no payee`() = runTest {
        val result = api(HttpStatusCode.Created, created).createPayment(request.copy(beneficiary = null), "key")

        assertEquals(Result.Error(DataError.NetworkError.INVALID_PAYEE_NAME), result)
    }

    @Test
    fun `Should map a 422 insufficient balance to INSUFFICIENT_FUNDS`() = runTest {
        val result = api(HttpStatusCode.UnprocessableEntity, """{"error":"Insufficient wallet balance"}""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.INSUFFICIENT_FUNDS), result)
    }

    @Test
    fun `Should map a payee 400 to its field error`() = runTest {
        val result = api(HttpStatusCode.BadRequest, """{"error":"Invalid sort code"}""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.INVALID_SORT_CODE), result)
    }

    @Test
    fun `Should treat a rejected API key as UNKNOWN`() = runTest {
        val result = api(HttpStatusCode.Unauthorized, """{"error":"Unauthorized"}""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.UNKNOWN), result)
    }

    @Test
    fun `Should GET the payout status`() = runTest {
        api(HttpStatusCode.OK, """{"id":"po1","status":"executed","failure_reason":null}""").getPayment("po1")

        assertEquals("https://backend.test/payouts/po1" to "test-key", lastRequest!!.url.toString() to lastRequest!!.headers["X-API-Key"])
    }

    @Test
    fun `Should report an executed payout as executed`() = runTest {
        val result = api(HttpStatusCode.OK, """{"id":"po1","status":"executed"}""").getPayment("po1")

        assertEquals("executed", (result as Result.Success).data.status)
    }

    @Test
    fun `Should keep a failed payout's reason`() = runTest {
        val result = api(HttpStatusCode.OK, """{"id":"po1","status":"failed","failure_reason":"insufficient_funds"}""").getPayment("po1")

        assertEquals("failed" to "insufficient_funds", (result as Result.Success).data.let { it.status to it.failureReason })
    }

    @Test
    fun `Should keep polling on a status it does not know`() = runTest {
        val result = api(HttpStatusCode.OK, """{"id":"po1","status":"something_new"}""").getPayment("po1")

        assertEquals("authorizing", (result as Result.Success).data.status)
    }

    @Test
    fun `Should map an unknown payout to NOT_FOUND`() = runTest {
        val result = api(HttpStatusCode.NotFound, """{"error":"Payout not found"}""").getPayment("nope")

        assertEquals(Result.Error(DataError.NetworkError.NOT_FOUND), result)
    }
}
