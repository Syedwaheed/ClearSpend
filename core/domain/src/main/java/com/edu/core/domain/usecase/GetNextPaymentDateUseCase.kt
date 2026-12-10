package com.edu.core.domain.usecase

import com.edu.core.domain.model.StandingOrderFrequency
import java.time.LocalDate

/**
 * The next date a recurring payment falls due on or after `today`. Shared by
 * Home's upcoming payments and Bills (features cannot depend on each other).
 *
 * Every step is counted from the original date, so a month-end payment keeps
 * its day: 31 Jan → 29 Feb → 31 Mar, not 29 Mar.
 */
class GetNextPaymentDateUseCase {

    /**
     * The Data API gives a direct debit no next date: it is
     * `previous_payment_timestamp` + 1 month (DESIGN_SPEC §4 · 19), rolled
     * forward by whole months while that is already in the past.
     */
    fun forDirectDebit(previousPayment: LocalDate, today: LocalDate): LocalDate {
        var months = 1L
        while (previousPayment.plusMonths(months).isBefore(today)) months++
        return previousPayment.plusMonths(months)
    }

    /**
     * A standing order's `next_payment_date`, rolled forward by its frequency
     * when stale. Null when it is stale and the cadence is unknown.
     */
    fun forStandingOrder(nextPaymentDate: LocalDate, frequency: StandingOrderFrequency, today: LocalDate): LocalDate? {
        var steps = 0L
        var date = nextPaymentDate
        while (date.isBefore(today)) {
            steps++
            date = advance(nextPaymentDate, frequency, steps) ?: return null
        }
        return date
    }

    private fun advance(from: LocalDate, frequency: StandingOrderFrequency, steps: Long): LocalDate? = when (frequency) {
        StandingOrderFrequency.WEEKLY -> from.plusWeeks(steps)
        StandingOrderFrequency.FORTNIGHTLY -> from.plusWeeks(2 * steps)
        StandingOrderFrequency.FOUR_WEEKLY -> from.plusWeeks(4 * steps)
        StandingOrderFrequency.MONTHLY -> from.plusMonths(steps)
        StandingOrderFrequency.QUARTERLY -> from.plusMonths(3 * steps)
        StandingOrderFrequency.ANNUALLY -> from.plusYears(steps)
        StandingOrderFrequency.OTHER -> null
    }
}
