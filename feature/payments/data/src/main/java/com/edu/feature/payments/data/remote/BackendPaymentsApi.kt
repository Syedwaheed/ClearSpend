package com.edu.feature.payments.data.remote

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.network.ktorclient.get
import com.edu.core.network.ktorclient.post
import com.edu.feature.payments.data.PaymentsConfig
import com.edu.feature.payments.data.remote.dto.CreatePaymentRequestDto
import com.edu.feature.payments.data.remote.dto.CreatePaymentResponseDto
import com.edu.feature.payments.data.remote.dto.PaymentDto
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * [PaymentsApi] for the ClearSpend payments backend (android-integration.md):
 * `POST /payments`, `GET /payments/{id}`, `GET /health`. Every `/payments` call
 * carries `X-API-Key`. All calls go through core:network's shared `get`/`post`.
 *
 * `createPayment` sends the attempt's `Idempotency-Key`, so a retry of the same attempt
 * (timeout, dropped connection) returns the original payment instead of a duplicate.
 */
class BackendPaymentsApi(
    private val client: HttpClient,
    private val config: PaymentsConfig,
) : PaymentsApi {

    override val requiresExternalAuthorisation: Boolean = true

    override suspend fun createPayment(
        body: CreatePaymentRequestDto,
        idempotencyKey: String,
    ): Result<CreatePaymentResponseDto, DataError.NetworkError> = client.post(
        route = PAYMENTS_PATH,
        body = body,
        headers = authHeaders() + (IDEMPOTENCY_KEY_HEADER to idempotencyKey),
        statusOverride = ::backendStatus,
        errorBodyOverride = ::backendErrorBody,
    )

    override suspend fun getPayment(paymentId: String): Result<PaymentDto, DataError.NetworkError> = client.get(
        route = "$PAYMENTS_PATH/$paymentId",
        headers = authHeaders(),
        statusOverride = ::backendStatus,
    )

    /** `GET /health` (no auth). Wakes the sleeping-tier backend so the first real call is not slow. */
    suspend fun ping(): Result<String, DataError.NetworkError> = client.get(route = "/health")

    private fun authHeaders(): Map<String, String> = mapOf(API_KEY_HEADER to config.apiKey)

    /**
     * 401 here means the backend rejected our API key, NOT that the user's bank
     * consent expired, so it must not be UNAUTHORIZED (which sends the user back
     * to Connect Bank). Other statuses use the shared mapping: 404 → NOT_FOUND,
     * 502/5xx → SERVER_ERROR, 400 → UNKNOWN unless its body names a payee field.
     */
    private fun backendStatus(status: Int): DataError.NetworkError? =
        if (status == 401) DataError.NetworkError.UNKNOWN else null

    /** A payee 400 carries `{"error":"Invalid payee name" | "Invalid sort code" | "Invalid account number"}`. */
    private fun backendErrorBody(status: Int, body: String): DataError.NetworkError? {
        if (status != 400) return null
        return when (errorMessage(body)) {
            "Invalid payee name" -> DataError.NetworkError.INVALID_PAYEE_NAME
            "Invalid sort code" -> DataError.NetworkError.INVALID_SORT_CODE
            "Invalid account number" -> DataError.NetworkError.INVALID_ACCOUNT_NUMBER
            else -> null
        }
    }

    /** The body's `error` text, or null when it is not a JSON object carrying a string there. */
    private fun errorMessage(body: String): String? = try {
        Json.parseToJsonElement(body).jsonObject["error"]?.jsonPrimitive?.contentOrNull
    } catch (e: IllegalArgumentException) {
        // Covers SerializationException and a JSON element of the wrong shape.
        null
    }

    private companion object {
        const val PAYMENTS_PATH = "/payments"
        const val API_KEY_HEADER = "X-API-Key"
        const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
    }
}
