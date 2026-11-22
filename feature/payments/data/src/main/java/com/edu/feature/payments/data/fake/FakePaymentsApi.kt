package com.edu.feature.payments.data.fake

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.payments.data.remote.PaymentsApi
import com.edu.feature.payments.data.remote.dto.CreatePaymentRequestDto
import com.edu.feature.payments.data.remote.dto.CreatePaymentResponseDto
import com.edu.feature.payments.data.remote.dto.PaymentDto
import com.edu.feature.payments.domain.model.SimulatedOutcome
import com.edu.feature.payments.domain.repository.PaymentSimulator
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Debug-build stand-in for the payments backend (bound in :app only when `BuildConfig.DEBUG`
 * and no backend API key is configured). It needs no credentials, approves the
 * payment by itself and walks through the v3 statuses one poll at a time:
 * `authorization_required → authorizing → authorizing → authorized → executed`.
 * [simulate] forces `insufficient_funds`, `canceled`, `invalid_account_details`
 * or `provider_rejected` for payments created afterwards.
 */
class FakePaymentsApi(
    private val idGenerator: () -> String = { "pay_" + UUID.randomUUID().toString().replace("-", "").take(16) },
) : PaymentsApi, PaymentSimulator {

    override val requiresExternalAuthorisation: Boolean = false
    override val isAvailable: Boolean = true

    @Volatile
    private var selected: SimulatedOutcome? = null
    private val payments = ConcurrentHashMap<String, FakePayment>()
    private val createdByKey = ConcurrentHashMap<String, CreatePaymentResponseDto>()

    override fun simulate(outcome: SimulatedOutcome?) {
        selected = outcome
    }

    override suspend fun createPayment(
        body: CreatePaymentRequestDto,
        idempotencyKey: String,
    ): Result<CreatePaymentResponseDto, DataError.NetworkError> {
        // Like the real API: the same Idempotency-Key returns the original payment, never a second one.
        val response = createdByKey.getOrPut(idempotencyKey) {
            val id = idGenerator()
            payments[id] = FakePayment(outcome = selected)
            CreatePaymentResponseDto(
                id = id,
                resourceToken = "fake-resource-token",
                userId = "fake-user",
                status = "authorization_required",
            )
        }
        return Result.Success(response)
    }

    override suspend fun getPayment(paymentId: String): Result<PaymentDto, DataError.NetworkError> {
        // After process death the in-memory payment is gone; carry on as a fresh successful one.
        val payment = payments.getOrPut(paymentId) { FakePayment(outcome = null) }
        val poll = payment.polls.incrementAndGet()
        val outcome = payment.outcome
        val dto = when {
            outcome != null && poll >= FAIL_ON_POLL -> PaymentDto(
                id = paymentId,
                status = "failed",
                failureStage = outcome.stage,
                failureReason = outcome.reason,
            )
            poll <= 1 -> PaymentDto(paymentId, "authorizing")
            poll == 2 -> PaymentDto(paymentId, "authorizing")
            poll == 3 -> PaymentDto(paymentId, "authorized")
            else -> PaymentDto(paymentId, "executed")
        }
        return Result.Success(dto)
    }

    private class FakePayment(val outcome: SimulatedOutcome?) {
        val polls = java.util.concurrent.atomic.AtomicInteger(0)
    }

    private val SimulatedOutcome.reason: String
        get() = when (this) {
            SimulatedOutcome.INSUFFICIENT_FUNDS -> "insufficient_funds"
            SimulatedOutcome.CANCELED -> "canceled"
            SimulatedOutcome.INVALID_ACCOUNT_DETAILS -> "invalid_account_details"
            SimulatedOutcome.PROVIDER_REJECTED -> "provider_rejected"
        }

    /** The stage each failure happens in, as shown on screens 35-38. */
    private val SimulatedOutcome.stage: String
        get() = when (this) {
            SimulatedOutcome.INSUFFICIENT_FUNDS, SimulatedOutcome.INVALID_ACCOUNT_DETAILS -> "authorization_required"
            SimulatedOutcome.CANCELED -> "authorizing"
            SimulatedOutcome.PROVIDER_REJECTED -> "authorized"
        }

    private companion object {
        const val FAIL_ON_POLL = 2
    }
}
