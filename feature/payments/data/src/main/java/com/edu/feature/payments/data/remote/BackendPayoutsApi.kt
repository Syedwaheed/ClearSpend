package com.edu.feature.payments.data.remote

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.domain.util.map
import com.edu.core.network.backend.BackendConfig
import com.edu.core.network.backend.backendStatus
import com.edu.core.network.ktorclient.get
import com.edu.core.network.ktorclient.post
import com.edu.feature.payments.data.remote.dto.CreatePaymentRequestDto
import com.edu.feature.payments.data.remote.dto.CreatePaymentResponseDto
import com.edu.feature.payments.data.remote.dto.CreatePayoutRequestDto
import com.edu.feature.payments.data.remote.dto.CreatePayoutResponseDto
import com.edu.feature.payments.data.remote.dto.PaymentDto
import com.edu.feature.payments.data.remote.dto.PayoutDto
import io.ktor.client.HttpClient

/**
 * [PaymentsApi] that sends money out of the ClearSpend wallet: `POST /payouts` and
 * `GET /payouts/{id}`, both with `X-API-Key`. The wallet owns the money, so there is no
 * bank approval step ([requiresExternalAuthorisation] is false) and the user's name and
 * email are not sent. A payout's statuses are mapped onto the payment ones the flow already
 * polls: pending → authorizing, authorized, executed (final success) and failed.
 */
class BackendPayoutsApi(
    private val client: HttpClient,
    private val config: BackendConfig,
) : PaymentsApi {

    override val requiresExternalAuthorisation: Boolean = false

    override suspend fun createPayment(
        body: CreatePaymentRequestDto,
        idempotencyKey: String,
    ): Result<CreatePaymentResponseDto, DataError.NetworkError> {
        val beneficiary = body.beneficiary ?: return Result.Error(DataError.NetworkError.INVALID_PAYEE_NAME)
        return client.post<CreatePayoutRequestDto, CreatePayoutResponseDto>(
            route = PAYOUTS_PATH,
            body = CreatePayoutRequestDto(body.amountInMinor, body.currency, body.reference, beneficiary),
            headers = mapOf(API_KEY_HEADER to config.apiKey, IDEMPOTENCY_KEY_HEADER to idempotencyKey),
            statusOverride = ::backendStatus,
            errorBodyOverride = ::backendErrorBody,
        ).map { CreatePaymentResponseDto(id = it.id, resourceToken = "", status = paymentStatusOf(it.status)) }
    }

    override suspend fun getPayment(paymentId: String): Result<PaymentDto, DataError.NetworkError> =
        client.get<PayoutDto>(
            route = "$PAYOUTS_PATH/$paymentId",
            headers = mapOf(API_KEY_HEADER to config.apiKey),
            statusOverride = ::backendStatus,
        ).map { PaymentDto(id = it.id, status = paymentStatusOf(it.status), failureReason = it.failureReason) }

    /** An unrecognised payout status counts as still in progress, so polling carries on. */
    private fun paymentStatusOf(payoutStatus: String): String = when (payoutStatus.lowercase()) {
        "authorized" -> "authorized"
        "executed" -> "executed"
        "failed" -> "failed"
        else -> "authorizing"
    }

    private companion object {
        const val PAYOUTS_PATH = "/payouts"
        const val API_KEY_HEADER = "X-API-Key"
        const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
    }
}
