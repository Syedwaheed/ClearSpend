package com.edu.feature.payments.data.repository

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.domain.util.map
import com.edu.feature.payments.data.mapper.PaymentMapper
import com.edu.feature.payments.data.remote.PaymentsApi
import com.edu.feature.payments.domain.model.PaymentCreated
import com.edu.feature.payments.domain.model.PaymentRequest
import com.edu.feature.payments.domain.model.PaymentStatusUpdate
import com.edu.feature.payments.domain.repository.PaymentsRepository

class PaymentsRepositoryImpl(
    private val api: PaymentsApi,
    private val mapper: PaymentMapper,
) : PaymentsRepository {

    override suspend fun createPayment(
        request: PaymentRequest,
        idempotencyKey: String,
    ): Result<PaymentCreated, DataError> =
        api.createPayment(mapper.toDto(request), idempotencyKey)
            .map { mapper.toDomain(it, api.requiresExternalAuthorisation) }

    override suspend fun getPaymentStatus(paymentId: String): Result<PaymentStatusUpdate, DataError> =
        api.getPayment(paymentId).map(mapper::toDomain)
}
