package com.edu.feature.payments.data.remote

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.payments.data.remote.dto.CreatePaymentRequestDto
import com.edu.feature.payments.data.remote.dto.CreatePaymentResponseDto
import com.edu.feature.payments.data.remote.dto.PaymentDto

/**
 * The payments seam. [BackendPaymentsApi] calls the ClearSpend payments backend
 * (which holds every TrueLayer secret); [com.edu.feature.payments.data.fake.FakePaymentsApi]
 * simulates it for debug builds without a backend API key.
 */
interface PaymentsApi {

    /** True when the user has to approve the payment in the TrueLayer SDK / their bank app. */
    val requiresExternalAuthorisation: Boolean

    suspend fun createPayment(
        body: CreatePaymentRequestDto,
        idempotencyKey: String,
    ): Result<CreatePaymentResponseDto, DataError.NetworkError>

    suspend fun getPayment(paymentId: String): Result<PaymentDto, DataError.NetworkError>
}
