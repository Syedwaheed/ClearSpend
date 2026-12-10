package com.edu.feature.analytics.domain.model

import com.edu.core.domain.model.DirectDebit
import com.edu.core.domain.model.StandingOrder
import com.edu.core.domain.model.Transaction
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/**
 * Every account's direct debits and standing orders. A list is null when that
 * call failed for every account, which is not the same as "there are none".
 */
data class RecurringPayments(
    val directDebits: List<DirectDebit>?,
    val standingOrders: List<StandingOrder>?,
    /** Some accounts answered and others did not. */
    val isIncomplete: Boolean = false,
    val offlineSince: Instant? = null,
)

/** The one 6-month fetch every Analytics value is derived from. */
data class AnalyticsData(
    /** First day requested: today − 6 months. */
    val from: LocalDate,
    val to: LocalDate,
    /** Settled transactions of every account. */
    val transactions: List<Transaction>,
    val recurring: RecurringPayments,
    /** At least one account's transactions could not be loaded, so totals are short. */
    val isIncomplete: Boolean = false,
    val offlineSince: Instant? = null,
)

/** The month switcher: the calendar months inside the fetched range. */
data class AnalyticsMonths(
    /** Oldest first; the last one is the current month. */
    val months: List<YearMonth>,
    val selected: YearMonth,
    /** The calendar month before [selected], whether or not it was fetched. */
    val previous: YearMonth,
    /** The whole of [previous] was fetched, so "vs last month" is meaningful. */
    val hasPreviousData: Boolean,
    val earlier: YearMonth?,
    val later: YearMonth?,
)

data class MonthTotals(
    val month: YearMonth,
    /** Σ CREDIT. */
    val moneyIn: BigDecimal,
    /** Σ DEBIT, as a positive number. */
    val moneyOut: BigDecimal,
) {
    val saved: BigDecimal get() = moneyIn - moneyOut
}

data class Savings(
    val saved: BigDecimal,
    /** Saved ÷ money in, whole percent. Null when there was no income. */
    val percentOfIncome: Int?,
)

/** Money in / out, each as a share (0..1) of the larger of the two. */
data class CashFlowBars(
    val moneyIn: BigDecimal,
    val moneyOut: BigDecimal,
    val inRatio: BigDecimal,
    val outRatio: BigDecimal,
)

/** A comparison with the previous month. */
sealed interface PercentChange {
    /** Whole percent; negative means down. */
    data class Of(val percent: Int) : PercentChange

    /** There was nothing in the previous month to compare against. */
    data object FromNothing : PercentChange

    /** The previous month is outside the fetched range. */
    data object Unavailable : PercentChange
}

data class CategorySlice(
    /** `transaction_classification[0]`, or "Other". */
    val name: String,
    val amount: BigDecimal,
    /** Share of the month's spending, 0..1. */
    val share: BigDecimal,
    val sharePercent: Int,
    val change: PercentChange,
    /** Rank over the whole range, so a category keeps its colour when the month changes. */
    val colorIndex: Int,
)

sealed interface CategoryInsight {
    data class BiggestChange(val category: String, val percent: Int, val amount: BigDecimal) : CategoryInsight

    /** There is no earlier month to compare with. */
    data object FirstMonth : CategoryInsight

    /** None of this month's categories had spending last month. */
    data object NothingToCompare : CategoryInsight
}

data class SpendingPace(
    val month: YearMonth,
    val previousMonth: YearMonth,
    /** Cumulative spend at the end of each day, from day 1 (up to today for the current month). */
    val current: List<BigDecimal>,
    /** Null when the previous month is outside the fetched range. */
    val previous: List<BigDecimal>?,
    /** Days along the x axis. */
    val axisDays: Int,
    /** The day the two months are compared on: mid-month, or today if earlier. */
    val comparisonDay: Int,
    /** This month − last month by [comparisonDay]; negative means spending less. */
    val difference: BigDecimal?,
)

data class TrendMonth(
    val totals: MonthTotals,
    val inRatio: BigDecimal,
    val outRatio: BigDecimal,
    val isSelected: Boolean,
)

data class BillsVsEveryday(
    /** DEBITs categorised DIRECT_DEBIT or BILL_PAYMENT. */
    val bills: BigDecimal,
    val everyday: BigDecimal,
    /** [everyday] ÷ days in the month. */
    val everydayPerDay: BigDecimal,
    /** Bills as a share of all spending, 0..1. */
    val billsShare: BigDecimal,
    /** Null when direct debits could not be loaded. */
    val activeDirectDebits: Int?,
)

data class MerchantSpend(
    val name: String,
    val amount: BigDecimal,
    val paymentCount: Int,
    /** Share of the top merchant's amount, 0..1. */
    val ratioToLargest: BigDecimal,
)

/** Everything screens 17/18 show for one month. */
data class AnalyticsReport(
    /** No transactions anywhere in the fetched range. */
    val isEmpty: Boolean,
    val months: AnalyticsMonths,
    val savings: Savings,
    val bars: CashFlowBars,
    val spendingChange: PercentChange,
    /** Null when nothing was spent in the selected month. */
    val insight: CategoryInsight?,
    val categories: List<CategorySlice>,
    val pace: SpendingPace,
    val trend: List<TrendMonth>,
    val billsVsEveryday: BillsVsEveryday,
    val topMerchants: List<MerchantSpend>,
    val isIncomplete: Boolean,
    val offlineSince: Instant?,
)
