package com.edu.feature.payments.domain.usecase

/** Keeps typed text a valid UK account number shape: digits only, at most eight. */
class NormaliseAccountNumberUseCase {
    operator fun invoke(raw: String): String =
        raw.filter { it.isDigit() }.take(PayeeFieldLimits.ACCOUNT_NUMBER_DIGITS)
}
