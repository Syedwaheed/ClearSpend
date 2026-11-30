package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.Transaction
import com.edu.core.domain.model.TransactionType
import com.edu.feature.analytics.domain.model.PercentChange
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

// Rules every analytics derivation shares: settled rows only, calendar months in
// the user's zone, and a transaction's direction taken from `transaction_type`.

internal fun Transaction.localDate(zone: ZoneId): LocalDate = timestamp.atZone(zone).toLocalDate()

internal fun List<Transaction>.settledIn(month: YearMonth, zone: ZoneId): List<Transaction> =
    filter { !it.isPending && YearMonth.from(it.localDate(zone)) == month }

internal fun List<Transaction>.debits(): List<Transaction> = filter { it.transactionType == TransactionType.DEBIT }

internal fun List<Transaction>.credits(): List<Transaction> = filter { it.transactionType == TransactionType.CREDIT }

/** Σ of the amounts' size; the API sends debits as negative numbers. */
internal fun List<Transaction>.total(): BigDecimal = fold(BigDecimal.ZERO) { sum, t -> sum + t.amount.abs() }

/** `transaction_classification[0]`. */
internal val Transaction.topCategory: String
    get() = classification.firstOrNull()?.trim()?.takeIf(String::isNotEmpty) ?: OTHER_CATEGORY

internal const val OTHER_CATEGORY = "Other"

private const val RATIO_SCALE = 4
private val HUNDRED = BigDecimal(100)

/** [part] ÷ [whole] at 4 dp; zero when [whole] is zero. */
internal fun ratioOf(part: BigDecimal, whole: BigDecimal): BigDecimal =
    if (whole.signum() == 0) BigDecimal.ZERO else part.divide(whole, RATIO_SCALE, RoundingMode.HALF_UP)

/** [part] as a whole percent of a non-zero [whole]. */
internal fun wholePercent(part: BigDecimal, whole: BigDecimal): Int =
    part.multiply(HUNDRED).divide(whole, 0, RoundingMode.HALF_UP).toInt()

/** How [current] compares with [previous]; never divides by zero. */
internal fun percentChange(current: BigDecimal, previous: BigDecimal, hasPreviousData: Boolean): PercentChange = when {
    !hasPreviousData -> PercentChange.Unavailable
    previous.signum() == 0 -> PercentChange.FromNothing
    else -> PercentChange.Of(wholePercent(current - previous, previous))
}
