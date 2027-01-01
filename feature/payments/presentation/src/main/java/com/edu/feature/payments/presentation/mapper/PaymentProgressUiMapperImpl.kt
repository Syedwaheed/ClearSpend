package com.edu.feature.payments.presentation.mapper

import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.presentation.model.PaymentProgressUi
import com.edu.feature.payments.presentation.model.TimelineStepState
import com.edu.feature.payments.presentation.model.TimelineStepUi

/**
 * The status timeline (screens 32, 33) for a payout from the wallet:
 * `pending → authorized → executed`. Nobody has to approve a payout, so it simply
 * shows as processing until it has been sent.
 */
class PaymentProgressUiMapperImpl : PaymentProgressUiMapper {

    override fun map(domain: PaymentStatus): PaymentProgressUi {
        val current = when (domain) {
            PaymentStatus.AUTHORIZATION_REQUIRED, PaymentStatus.AUTHORIZING, PaymentStatus.FAILED -> 1
            PaymentStatus.AUTHORIZED -> 2
            PaymentStatus.EXECUTED, PaymentStatus.SETTLED -> STEP_TITLES.size
        }
        return PaymentProgressUi(
            title = "Processing your payment",
            body = "This can take a few minutes. We'll update this screen when it's sent.",
            steps = STEP_TITLES.mapIndexed { index, (title, code) ->
                TimelineStepUi(
                    title = title,
                    code = code,
                    state = when {
                        index < current -> TimelineStepState.DONE
                        index == current -> TimelineStepState.CURRENT
                        else -> TimelineStepState.PENDING
                    },
                )
            },
        )
    }

    private companion object {
        val STEP_TITLES = listOf(
            "Payment created" to "pending",
            "Processing" to "authorized",
            "Sent over Faster Payments" to "executed",
        )
    }
}
