package com.edu.feature.payments.presentation.mapper

import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.presentation.model.PaymentProgressUi
import com.edu.feature.payments.presentation.model.TimelineStepState
import com.edu.feature.payments.presentation.model.TimelineStepUi

/**
 * The status timeline (screens 32, 33):
 * `authorization_required → authorizing → authorized → executed`.
 * `authorization_required` and `authorizing` share one screen ("Approving in
 * your bank app"); `authorized` is "Sent over Faster Payments".
 */
class PaymentProgressUiMapperImpl : PaymentProgressUiMapper {

    override fun map(domain: PaymentStatus): PaymentProgressUi {
        val current = when (domain) {
            PaymentStatus.AUTHORIZATION_REQUIRED, PaymentStatus.AUTHORIZING, PaymentStatus.FAILED -> 1
            PaymentStatus.AUTHORIZED -> 3
            PaymentStatus.EXECUTED, PaymentStatus.SETTLED -> STEP_TITLES.size
        }
        val steps = STEP_TITLES.mapIndexed { index, (title, code) ->
            TimelineStepUi(
                title = title,
                code = code,
                state = when {
                    index < current -> TimelineStepState.DONE
                    index == current -> TimelineStepState.CURRENT
                    else -> TimelineStepState.PENDING
                },
            )
        }
        return if (current == 3) {
            PaymentProgressUi(
                title = "Sent over Faster Payments",
                body = "Almost there, no need to do anything else.",
                steps = steps,
            )
        } else {
            PaymentProgressUi(
                title = "Approving in your bank app",
                body = "Approve the payment in your banking app — we'll pick it up automatically.",
                steps = steps,
            )
        }
    }

    private companion object {
        val STEP_TITLES = listOf(
            "Payment created" to "authorization_required",
            "Approving in your bank app" to "authorizing",
            "Approved by you" to "authorized",
            "Sent over Faster Payments" to "executed",
        )
    }
}
