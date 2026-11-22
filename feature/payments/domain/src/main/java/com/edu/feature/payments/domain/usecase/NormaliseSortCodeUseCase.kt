package com.edu.feature.payments.domain.usecase

/** Turns typed text into the `00-00-00` shape: digits only, at most six, dashes after pairs. */
class NormaliseSortCodeUseCase {

    operator fun invoke(raw: String): String =
        raw.filter { it.isDigit() }.take(SORT_CODE_DIGITS).chunked(2).joinToString("-")

    private companion object {
        const val SORT_CODE_DIGITS = 6
    }
}
