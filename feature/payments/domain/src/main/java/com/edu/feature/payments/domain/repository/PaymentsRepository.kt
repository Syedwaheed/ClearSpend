package com.edu.feature.payments.domain.repository

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.payments.domain.model.PaymentCreated
import com.edu.feature.payments.domain.model.PaymentRequest
import com.edu.feature.payments.domain.model.PaymentStatusUpdate

/** Payments via the ClearSpend backend (wraps TrueLayer Payments v3). The `*:data` implementation sits behind a `PaymentsApi` seam. */
interface PaymentsRepository {

    /** Creates the payment. The same [idempotencyKey] can be re-sent safely after a network failure. */
    suspend fun createPayment(
        request: PaymentRequest,
        idempotencyKey: String,
    ): Result<PaymentCreated, DataError>

    suspend fun getPaymentStatus(paymentId: String): Result<PaymentStatusUpdate, DataError>
}
