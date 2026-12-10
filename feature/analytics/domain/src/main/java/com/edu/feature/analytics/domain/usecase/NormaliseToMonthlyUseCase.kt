package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.StandingOrderFrequency
import com.edu.feature.analytics.domain.model.MonthlyTotal
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * "£X/month" (DESIGN_SPEC §4 · 19-20): each payment is turned into a yearly
 * figure by its frequency (52 weeks, 26 fortnights, 13 four-week periods,
 * 12 months, 4 quarters), summed, and divided by 12 once, so rounding does not
 * build up row by row. Unknown cadences are counted, not guessed.
 */
class NormaliseToMonthlyUseCase {

    operator fun invoke(payments: List<Pair<BigDecimal, StandingOrderFrequency>>): MonthlyTotal {
        var yearly = BigDecimal.ZERO
        var unknown = 0
        payments.forEach { (amount, frequency) ->
            val perYear = paymentsPerYear(frequency)
            if (perYear == null) unknown++ else yearly += amount.abs() * BigDecimal(perYear)
        }
        return MonthlyTotal(yearly.divide(MONTHS_PER_YEAR, 2, RoundingMode.HALF_UP), unknown)
    }

    private fun paymentsPerYear(frequency: StandingOrderFrequency): Int? = when (frequency) {
        StandingOrderFrequency.WEEKLY -> 52
        StandingOrderFrequency.FORTNIGHTLY -> 26
        StandingOrderFrequency.FOUR_WEEKLY -> 13
        StandingOrderFrequency.MONTHLY -> 12
        StandingOrderFrequency.QUARTERLY -> 4
        StandingOrderFrequency.ANNUALLY -> 1
        StandingOrderFrequency.OTHER -> null
    }

    private companion object {
        val MONTHS_PER_YEAR = BigDecimal(12)
    }
}
