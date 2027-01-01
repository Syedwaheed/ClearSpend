package com.edu.feature.payments.data.remote

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.network.backend.BackendConfig
import com.edu.core.network.backend.backendStatus
import com.edu.core.network.ktorclient.get
import com.edu.core.network.ktorclient.post
import com.edu.feature.payments.data.remote.dto.CreatePaymentRequestDto
import com.edu.feature.payments.data.remote.dto.CreatePaymentResponseDto
import com.edu.feature.payments.data.remote.dto.PaymentDto
import io.ktor.client.HttpClient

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
    private val config: BackendConfig,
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

    private companion object {
        const val PAYMENTS_PATH = "/payments"
        const val API_KEY_HEADER = "X-API-Key"
        const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
    }
}
