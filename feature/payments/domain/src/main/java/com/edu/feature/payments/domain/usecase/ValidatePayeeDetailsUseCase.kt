package com.edu.feature.payments.domain.usecase

import com.edu.feature.payments.domain.model.PayeeDetailsValidation

/** Limits for the payee form (TrueLayer / Faster Payments). */
object PayeeFieldLimits {
    const val NAME_MAX = 140
    const val REFERENCE_MAX = 18
    const val SORT_CODE_DIGITS = 6
    const val ACCOUNT_NUMBER_DIGITS = 8
}

/** UK sort code (6 digits) and account number (8 digits), a name and a reference are required. */
class ValidatePayeeDetailsUseCase {

    operator fun invoke(
        name: String,
        sortCode: String,
        accountNumber: String,
        reference: String,
    ): PayeeDetailsValidation = PayeeDetailsValidation(
        nameValid = name.trim().length in 2..PayeeFieldLimits.NAME_MAX,
        sortCodeValid = sortCode.filter { it.isDigit() }.let {
            it.length == PayeeFieldLimits.SORT_CODE_DIGITS && it.length == sortCode.count { c -> c != '-' }
        },
        accountNumberValid = accountNumber.length == PayeeFieldLimits.ACCOUNT_NUMBER_DIGITS && accountNumber.all { it.isDigit() },
        referenceValid = reference.trim().length in 1..PayeeFieldLimits.REFERENCE_MAX,
    )
}
