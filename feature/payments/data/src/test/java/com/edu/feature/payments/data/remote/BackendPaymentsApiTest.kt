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

class BackendPaymentsApiTest {

    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private var lastRequest: HttpRequestData? = null
    private var lastBody: String = ""

    private fun api(status: HttpStatusCode, body: String, contentType: String = "application/json"): BackendPaymentsApi {
        val engine = MockEngine { request ->
            lastRequest = request
            lastBody = request.body.toByteArray().decodeToString()
            respond(body, status, headersOf(HttpHeaders.ContentType, contentType))
        }
        val client = buildUnauthenticatedHttpClient("https://backend.test/", engine)
        return BackendPaymentsApi(client, PaymentsConfig("https://backend.test", "test-key"))
    }

    private val request = CreatePaymentRequestDto(
        amountInMinor = 1000,
        currency = "GBP",
        reference = "test-001",
        user = PaymentUserDto(name = "Test User", email = "test@example.com"),
        beneficiary = BeneficiaryDto("Jane Doe", "12-34-56", "12345678"),
    )

    private val created = """{"id":"p1","resource_token":"tok","status":"authorization_required","user_id":"u1","hosted_page_url":null}"""

    @Test
    fun `Should POST to payments`() = runTest {
        api(HttpStatusCode.Created, created).createPayment(request, "key")

        assertEquals(HttpMethod.Post to "https://backend.test/payments", lastRequest!!.method to lastRequest!!.url.toString())
    }

    @Test
    fun `Should send the API key header on create`() = runTest {
        api(HttpStatusCode.Created, created).createPayment(request, "key")

        assertEquals("test-key", lastRequest!!.headers["X-API-Key"])
    }

    @Test
    fun `Should send the backend body shape with a flat beneficiary`() = runTest {
        api(HttpStatusCode.Created, created).createPayment(request, "key")

        val body = Json.parseToJsonElement(lastBody).jsonObject
        assertEquals(
            listOf("1000", "test-001", "Jane Doe", "12-34-56", "12345678"),
            listOf(
                body.getValue("amount_in_minor").jsonPrimitive.content,
                body.getValue("reference").jsonPrimitive.content,
                body.getValue("beneficiary").jsonObject.getValue("account_holder_name").jsonPrimitive.content,
                body.getValue("beneficiary").jsonObject.getValue("sort_code").jsonPrimitive.content,
                body.getValue("beneficiary").jsonObject.getValue("account_number").jsonPrimitive.content,
            ),
        )
    }

    @Test
    fun `Should send the idempotency key header on create`() = runTest {
        api(HttpStatusCode.Created, created).createPayment(request, "attempt-1")

        assertEquals("attempt-1", lastRequest!!.headers["Idempotency-Key"])
    }

    @Test
    fun `Should send the same idempotency key When the same attempt is retried`() = runTest {
        val api = api(HttpStatusCode.Created, created)
        api.createPayment(request, "attempt-1")
        val first = lastRequest!!.headers["Idempotency-Key"]
        api.createPayment(request, "attempt-1")

        assertEquals(first, lastRequest!!.headers["Idempotency-Key"])
    }

    @Test
    fun `Should not send null fields in the body`() = runTest {
        api(HttpStatusCode.Created, created).createPayment(request, "key")

        assertFalse(lastBody.contains("null"))
    }

    @Test
    fun `Should not send an idempotency key on a status check`() = runTest {
        api(HttpStatusCode.OK, """{"id":"p1","status":"executed"}""").getPayment("p1")

        assertFalse(lastRequest!!.headers.contains("Idempotency-Key"))
    }

    @Test
    fun `Should parse the create response including the flat user id`() = runTest {
        val result = api(HttpStatusCode.Created, created).createPayment(request, "key") as Result.Success

        assertEquals(listOf("p1", "tok", "u1"), listOf(result.data.id, result.data.resourceToken, result.data.userId))
    }

    @Test
    fun `Should GET the payment status with the API key`() = runTest {
        val result = api(HttpStatusCode.OK, """{"id":"p1","status":"executed","failure_stage":null,"failure_reason":null}""")
            .getPayment("p1") as Result.Success

        assertEquals(
            listOf("https://backend.test/payments/p1", "test-key", "executed"),
            listOf(lastRequest!!.url.toString(), lastRequest!!.headers["X-API-Key"], result.data.status),
        )
    }

    @Test
    fun `Should parse a failed status with its stage and reason`() = runTest {
        val result = api(HttpStatusCode.OK, """{"id":"p1","status":"failed","failure_stage":"authorizing","failure_reason":"canceled"}""")
            .getPayment("p1") as Result.Success

        assertEquals("authorizing" to "canceled", result.data.failureStage to result.data.failureReason)
    }

    @Test
    fun `Should not map a rejected API key to UNAUTHORIZED`() = runTest {
        val result = api(HttpStatusCode.Unauthorized, """{"error":"Unauthorized"}""").getPayment("p1")

        assertEquals(Result.Error(DataError.NetworkError.UNKNOWN), result)
    }

    @Test
    fun `Should map a missing payment to NOT_FOUND`() = runTest {
        val result = api(HttpStatusCode.NotFound, """{"error":"Payment not found"}""").getPayment("nope")

        assertEquals(Result.Error(DataError.NetworkError.NOT_FOUND), result)
    }

    @Test
    fun `Should map a 502 to SERVER_ERROR`() = runTest {
        val result = api(HttpStatusCode.BadGateway, """{"error":"Could not create payment"}""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.SERVER_ERROR), result)
    }

    @Test
    fun `Should map a 400 to UNKNOWN`() = runTest {
        val result = api(HttpStatusCode.BadRequest, """{"error":"Invalid request body"}""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.UNKNOWN), result)
    }

    @Test
    fun `Should ping health without an API key`() = runTest {
        val result = api(HttpStatusCode.OK, "ok", "text/plain").ping()

        assertEquals(listOf("https://backend.test/health", null, Result.Success("ok")), listOf(lastRequest!!.url.toString(), lastRequest!!.headers["X-API-Key"], result))
    }

    @Test
    fun `Should map an invalid payee name 400`() = runTest {
        val result = api(HttpStatusCode.BadRequest, """{"error":"Invalid payee name"}""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.INVALID_PAYEE_NAME), result)
    }

    @Test
    fun `Should map an invalid sort code 400`() = runTest {
        val result = api(HttpStatusCode.BadRequest, """{"error":"Invalid sort code"}""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.INVALID_SORT_CODE), result)
    }

    @Test
    fun `Should map an invalid account number 400`() = runTest {
        val result = api(HttpStatusCode.BadRequest, """{"error":"Invalid account number"}""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.INVALID_ACCOUNT_NUMBER), result)
    }

    @Test
    fun `Should keep a 400 with a non-object body as UNKNOWN`() = runTest {
        val result = api(HttpStatusCode.BadRequest, """["Invalid sort code"]""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.UNKNOWN), result)
    }

    @Test
    fun `Should keep other 400s as UNKNOWN`() = runTest {
        val result = api(HttpStatusCode.BadRequest, """{"error":"Invalid amount, currency or reference"}""").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.UNKNOWN), result)
    }

    @Test
    fun `Should keep a non JSON 400 as UNKNOWN`() = runTest {
        val result = api(HttpStatusCode.BadRequest, "oops", "text/plain").createPayment(request, "key")

        assertEquals(Result.Error(DataError.NetworkError.UNKNOWN), result)
    }
}
