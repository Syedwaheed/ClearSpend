package com.edu.feature.payments.presentation.mapper

import com.edu.feature.payments.domain.model.PayeeCheckStatus
import com.edu.feature.payments.presentation.model.PayeeCheckKind
import com.edu.feature.payments.presentation.model.PayeeCheckUi

/** Green match / amber close match / grey unverified (screens 25, 26; DESIGN_SPEC §5). */
class PayeeCheckUiMapperImpl : PayeeCheckUiMapper {

    override fun map(domain: PayeeCheckInput): PayeeCheckUi = when (domain.check.status) {
        PayeeCheckStatus.MATCH -> PayeeCheckUi(
            kind = PayeeCheckKind.MATCH,
            title = "Name matches the account",
            message = domain.bankName
                ?.let { "Confirmation of Payee verified with $it." }
                ?: "Confirmation of Payee verified.",
        )
        PayeeCheckStatus.CLOSE_MATCH -> PayeeCheckUi(
            kind = PayeeCheckKind.CLOSE_MATCH,
            title = "Close match — check the name",
            message = domain.check.registeredName
                ?.let { "The account is held by $it. Sending to a mismatched name is not protected." }
                ?: "The name is close to the one on the account. Sending to a mismatched name is not protected.",
        )
        PayeeCheckStatus.UNVERIFIED -> PayeeCheckUi(
            kind = PayeeCheckKind.UNVERIFIED,
            title = "Couldn't verify the name",
            message = "Confirmation of Payee isn't available for this account. Check the details before you send.",
        )
    }
}
