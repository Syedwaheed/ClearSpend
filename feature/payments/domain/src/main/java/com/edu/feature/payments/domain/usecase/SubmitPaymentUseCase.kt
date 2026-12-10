package com.edu.feature.payments.domain.usecase

import com.edu.core.domain.model.TrackedPayment
import com.edu.core.domain.repository.TrackedPaymentRepository
import com.edu.core.domain.repository.UserInfoRepository
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.payments.domain.model.PaymentCreated
import com.edu.feature.payments.domain.model.PaymentRequest
import com.edu.feature.payments.domain.repository.PaymentsRepository
import java.math.BigDecimal
import java.time.Clock

/** What the user confirmed on screen 31. [sortCode] may carry dashes. */
data class SubmitPaymentCommand(
    val amount: BigDecimal,
    val beneficiaryName: String,
    val sortCode: String,
    val accountNumber: String,
    val reference: String,
)

/**
 * Creates the payment: adds the paying user's name and email (from the info
 * scope) to the request and sends it with the attempt's idempotency key.
 * The backend needs a name plus an email, so nothing is sent unless both are
 * present: a failed user-info call returns that error, and an incomplete
 * profile returns [DataError.UserError.INCOMPLETE_PROFILE].
 */
class SubmitPaymentUseCase(
    private val userInfoRepository: UserInfoRepository,
    private val paymentsRepository: PaymentsRepository,
    private val trackedPaymentRepository: TrackedPaymentRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        command: SubmitPaymentCommand,
        idempotencyKey: String,
    ): Result<PaymentCreated, DataError> {
        val userInfo = when (val result = userInfoRepository.getUserInfo()) {
            is Result.Success -> result.data
            is Result.Error -> return result
        }
        val userName = userInfo.fullName.trim().takeIf { it.isNotEmpty() }
        val userEmail = userInfo.emails.firstOrNull { it.isNotBlank() }?.trim()
        if (userName == null || userEmail == null) return Result.Error(DataError.UserError.INCOMPLETE_PROFILE)
        val result = paymentsRepository.createPayment(
            request = PaymentRequest(
                amount = command.amount,
                beneficiaryName = command.beneficiaryName.trim(),
                sortCode = command.sortCode.filter { it.isDigit() },
                accountNumber = command.accountNumber,
                reference = command.reference.trim(),
                userName = userName,
                userEmail = userEmail,
            ),
            idempotencyKey = idempotencyKey,
        )
        // Watched by the background sync, which notifies when it is sent or fails.
        if (result is Result.Success) {
            trackedPaymentRepository.track(
                TrackedPayment(
                    paymentId = result.data.paymentId,
                    amount = command.amount,
                    payeeName = command.beneficiaryName.trim(),
                    createdAt = clock.instant(),
                ),
            )
        }
        return result
    }
}
