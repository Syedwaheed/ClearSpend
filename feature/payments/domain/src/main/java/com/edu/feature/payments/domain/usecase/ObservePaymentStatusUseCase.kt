package com.edu.feature.payments.domain.usecase

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.payments.domain.model.PaymentStatusUpdate
import com.edu.feature.payments.domain.repository.PaymentsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Polls `GET /v3/payments/{id}` every [pollIntervalMillis] and emits each time
 * the status CHANGES, finishing on EXECUTED / SETTLED / FAILED. A few failed
 * polls in a row (or [timeoutMillis] without a final status) end the flow with
 * an error, so the screen never spins forever.
 */
class ObservePaymentStatusUseCase(
    private val paymentsRepository: PaymentsRepository,
    private val pollIntervalMillis: Long = DEFAULT_POLL_INTERVAL_MILLIS,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val maxConsecutiveErrors: Int = DEFAULT_MAX_CONSECUTIVE_ERRORS,
) {
    operator fun invoke(paymentId: String): Flow<Result<PaymentStatusUpdate, DataError>> = flow {
        var elapsed = 0L
        var consecutiveErrors = 0
        var lastEmitted: PaymentStatusUpdate? = null
        while (true) {
            when (val result = paymentsRepository.getPaymentStatus(paymentId)) {
                is Result.Success -> {
                    consecutiveErrors = 0
                    if (result.data.status != lastEmitted?.status) {
                        emit(result)
                        lastEmitted = result.data
                    }
                    if (result.data.status.isTerminal) return@flow
                }
                is Result.Error -> {
                    consecutiveErrors++
                    val fatal = result.error == DataError.NetworkError.UNAUTHORIZED ||
                        result.error == DataError.NetworkError.NOT_FOUND
                    if (fatal || consecutiveErrors >= maxConsecutiveErrors) {
                        emit(result)
                        return@flow
                    }
                }
            }
            if (elapsed >= timeoutMillis) {
                emit(Result.Error(DataError.NetworkError.REQUEST_TIMEOUT))
                return@flow
            }
            delay(pollIntervalMillis)
            elapsed += pollIntervalMillis
        }
    }

    companion object {
        const val DEFAULT_POLL_INTERVAL_MILLIS = 2_000L
        const val DEFAULT_TIMEOUT_MILLIS = 300_000L
        const val DEFAULT_MAX_CONSECUTIVE_ERRORS = 3
    }
}
