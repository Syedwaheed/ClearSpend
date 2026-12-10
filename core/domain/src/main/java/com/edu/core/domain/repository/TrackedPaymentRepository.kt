package com.edu.core.domain.repository

import com.edu.core.domain.model.PaymentOutcome
import com.edu.core.domain.model.TrackedPayment
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result

interface TrackedPaymentRepository {
    /** Never fails the caller: a payment that cannot be tracked was still made. */
    suspend fun track(payment: TrackedPayment)
    suspend fun getTracked(): List<TrackedPayment>
    suspend fun stopTracking(paymentId: String)
}

/** The current status of a payment, for the background sync. Implemented by the payments feature. */
interface PaymentStatusLookup {
    suspend fun getOutcome(paymentId: String): Result<PaymentOutcome, DataError>
}
