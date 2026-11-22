package com.edu.feature.payments.presentation.mapper

import com.edu.feature.payments.domain.model.PaymentFailureKind
import com.edu.feature.payments.presentation.model.FailureTone
import com.edu.feature.payments.presentation.model.PaymentFailureUi
import com.edu.feature.payments.presentation.model.SendMoneyStep

/** One title, body and primary button per failure reason (DESIGN_SPEC §5, screens 35-38). */
class PaymentFailureUiMapperImpl : PaymentFailureUiMapper {

    override fun map(domain: FailureInput): PaymentFailureUi {
        val stage = domain.stage ?: UNKNOWN
        val reason = domain.reason ?: UNKNOWN
        return when (domain.kind) {
            PaymentFailureKind.INSUFFICIENT_FUNDS -> PaymentFailureUi(
                tone = FailureTone.ERROR,
                title = "Not enough money",
                body = "Your bank declined the payment because the balance was too low when it ran.",
                stage = stage,
                reason = reason,
                primaryLabel = "Change amount",
                primaryTarget = SendMoneyStep.AMOUNT,
                secondaryLabel = "Close",
            )
            PaymentFailureKind.CANCELED -> PaymentFailureUi(
                tone = FailureTone.WARNING,
                title = "You cancelled it",
                body = "The approval was dismissed in your banking app, so nothing was sent.",
                stage = stage,
                reason = reason,
                primaryLabel = "Try again",
                primaryTarget = SendMoneyStep.CONFIRM,
                secondaryLabel = "Close",
            )
            PaymentFailureKind.INVALID_DETAILS -> PaymentFailureUi(
                tone = FailureTone.ERROR,
                title = "Those details didn't work",
                body = "The receiving bank rejected the sort code and account number combination.",
                stage = stage,
                reason = reason,
                primaryLabel = "Fix payee details",
                primaryTarget = SendMoneyStep.PAYEE,
                secondaryLabel = "Close",
            )
            PaymentFailureKind.BANK_DECLINED -> PaymentFailureUi(
                tone = FailureTone.ERROR,
                title = "Your bank declined it",
                body = "The payment was blocked by your bank, usually a security or limit check. Contacting them is the fastest fix.",
                stage = stage,
                reason = reason,
                primaryLabel = "Try again",
                primaryTarget = SendMoneyStep.CONFIRM,
                secondaryLabel = "Contact support",
                secondaryIsSupport = true,
            )
        }
    }

    private companion object {
        const val UNKNOWN = "unknown"
    }
}
