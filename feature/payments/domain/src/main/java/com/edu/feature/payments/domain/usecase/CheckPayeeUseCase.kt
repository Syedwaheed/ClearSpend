package com.edu.feature.payments.domain.usecase

import com.edu.feature.payments.domain.model.PayeeCheck
import com.edu.feature.payments.domain.repository.ConfirmationOfPayee

/** Runs Confirmation of Payee once the name, sort code and account number are all valid. */
class CheckPayeeUseCase(
    private val validatePayeeDetails: ValidatePayeeDetailsUseCase,
    private val confirmationOfPayee: ConfirmationOfPayee,
) {
    suspend operator fun invoke(name: String, sortCode: String, accountNumber: String): PayeeCheck {
        val validation = validatePayeeDetails(name, sortCode, accountNumber, reference = "-")
        if (!validation.canCheckPayee) return PayeeCheck.Unverified
        return confirmationOfPayee.check(name.trim(), sortCode.filter { it.isDigit() }, accountNumber)
    }
}
