package com.edu.feature.payments.data.fake

import com.edu.feature.payments.domain.model.PayeeCheck
import com.edu.feature.payments.domain.model.PayeeCheckStatus
import com.edu.feature.payments.domain.repository.ConfirmationOfPayee
import com.edu.feature.payments.domain.usecase.MatchPayeeNameUseCase

/**
 * Debug stand-in for Confirmation of Payee so the verified (25) and close-match
 * (26) states can be reached without a real bank: account number `00000000`
 * is held by "Mr John Smith"; every other account is UNVERIFIED.
 */
class FakeConfirmationOfPayee(
    private val matchPayeeName: MatchPayeeNameUseCase = MatchPayeeNameUseCase(),
) : ConfirmationOfPayee {

    override suspend fun check(name: String, sortCode: String, accountNumber: String): PayeeCheck {
        if (accountNumber != DEMO_ACCOUNT_NUMBER) return PayeeCheck.Unverified
        val status = matchPayeeName(name, DEMO_HOLDER)
        if (status == PayeeCheckStatus.UNVERIFIED) return PayeeCheck.Unverified
        return PayeeCheck(status, registeredName = DEMO_HOLDER)
    }

    private companion object {
        const val DEMO_ACCOUNT_NUMBER = "00000000"
        const val DEMO_HOLDER = "Mr John Smith"
    }
}
