package com.edu.feature.payments.data.repository

import com.edu.feature.payments.domain.model.PayeeCheck
import com.edu.feature.payments.domain.repository.ConfirmationOfPayee

/** TrueLayer's sandbox has no Confirmation of Payee, so every payee is UNVERIFIED (DESIGN_SPEC §5). */
class UnverifiedConfirmationOfPayee : ConfirmationOfPayee {
    override suspend fun check(name: String, sortCode: String, accountNumber: String): PayeeCheck = PayeeCheck.Unverified
}
