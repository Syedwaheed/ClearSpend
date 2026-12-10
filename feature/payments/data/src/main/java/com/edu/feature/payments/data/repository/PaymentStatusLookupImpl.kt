package com.edu.feature.payments.data.repository

import com.edu.core.domain.model.PaymentOutcome
import com.edu.core.domain.repository.PaymentStatusLookup
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.domain.util.map
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.repository.PaymentsRepository

/** `executed` and `settled` are success (CLAUDE.md §8); `executed` is final for external payees. */
class PaymentStatusLookupImpl(
    private val paymentsRepository: PaymentsRepository,
) : PaymentStatusLookup {

    override suspend fun getOutcome(paymentId: String): Result<PaymentOutcome, DataError> =
        paymentsRepository.getPaymentStatus(paymentId).map { update ->
            when {
                update.status == PaymentStatus.FAILED -> PaymentOutcome.FAILED
                update.status.isSuccess -> PaymentOutcome.SENT
                else -> PaymentOutcome.IN_PROGRESS
            }
        }
}
