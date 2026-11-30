package com.edu.feature.payments.domain.usecase

import com.edu.feature.payments.domain.model.PaymentFailureKind

/** `failure_reason` → one of the four failure screens (DESIGN_SPEC §5 table). */
class MapFailureReasonUseCase {

    operator fun invoke(failureReason: String?): PaymentFailureKind = when (failureReason?.lowercase()) {
        "insufficient_funds" -> PaymentFailureKind.INSUFFICIENT_FUNDS
        "canceled", "cancelled", "canceled_by_user" -> PaymentFailureKind.CANCELED
        "invalid_account_details", "invalid_account_holder_name" -> PaymentFailureKind.INVALID_DETAILS
        else -> PaymentFailureKind.BANK_DECLINED
    }
}
