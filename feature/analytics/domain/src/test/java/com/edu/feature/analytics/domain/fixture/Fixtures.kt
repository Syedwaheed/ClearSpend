package com.edu.feature.analytics.domain.fixture

import com.edu.core.domain.model.DirectDebit
import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.StandingOrder
import com.edu.core.domain.model.StandingOrderFrequency
import com.edu.core.domain.model.Transaction
import com.edu.core.domain.model.TransactionCategory
import com.edu.core.domain.model.TransactionType
import com.edu.core.domain.usecase.GetNextPaymentDateUseCase
import com.edu.feature.analytics.domain.model.AnalyticsData
import com.edu.feature.analytics.domain.model.RecurringPayments
import com.edu.feature.analytics.domain.usecase.GetAnalyticsMonthsUseCase
import com.edu.feature.analytics.domain.usecase.GetAnalyticsReportUseCase
import com.edu.feature.analytics.domain.usecase.GetBillsOverviewUseCase
import com.edu.feature.analytics.domain.usecase.GetBillsVsEverydayUseCase
import com.edu.feature.analytics.domain.usecase.GetCashFlowBarsUseCase
import com.edu.feature.analytics.domain.usecase.GetCategoryBreakdownUseCase
import com.edu.feature.analytics.domain.usecase.GetCategoryInsightUseCase
import com.edu.feature.analytics.domain.usecase.GetMonthTotalsUseCase
import com.edu.feature.analytics.domain.usecase.GetMonthlyTrendUseCase
import com.edu.feature.analytics.domain.usecase.GetSavingsUseCase
import com.edu.feature.analytics.domain.usecase.GetSpendingChangeUseCase
import com.edu.feature.analytics.domain.usecase.GetSpendingPaceUseCase
import com.edu.feature.analytics.domain.usecase.GetTopMerchantsUseCase
import com.edu.feature.analytics.domain.usecase.NormaliseToMonthlyUseCase
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

fun clockAt(instant: String, zone: ZoneId = ZoneOffset.UTC): Clock = Clock.fixed(Instant.parse(instant), zone)

/** "Now" unless a test says otherwise: 30 November 2026. */
val CLOCK: Clock = clockAt("2026-11-30T12:00:00Z")
val TODAY: LocalDate = LocalDate.of(2026, 11, 30)
val FROM: LocalDate = TODAY.minusMonths(6)

val OCTOBER: YearMonth = YearMonth.of(2026, 10)
val NOVEMBER: YearMonth = YearMonth.of(2026, 11)

fun money(value: String) = BigDecimal(value)

private var nextId = 0

fun debit(
    amount: String,
    on: String,
    category: String? = "Shopping",
    merchant: String? = "Tesco",
    type: TransactionCategory = TransactionCategory.PURCHASE,
    pending: Boolean = false,
) = Transaction(
    transactionId = "t${nextId++}",
    accountId = "acc-1",
    timestamp = Instant.parse(if ('T' in on) on else "${on}T10:00:00Z"),
    description = "fixture",
    merchantName = merchant,
    amount = money(amount).abs().negate(),
    transactionType = TransactionType.DEBIT,
    transactionCategory = type,
    classification = listOfNotNull(category),
    isPending = pending,
)

fun credit(amount: String, on: String) = debit(amount, on, category = "Income", merchant = null).copy(
    amount = money(amount),
    transactionType = TransactionType.CREDIT,
    transactionCategory = TransactionCategory.CREDIT,
)

fun directDebit(
    name: String,
    amount: String? = "24.50",
    previous: String? = "2026-11-10",
    status: DirectDebitStatus = DirectDebitStatus.ACTIVE,
) = DirectDebit(
    directDebitId = name,
    accountId = "acc-1",
    name = name,
    status = status,
    previousPaymentAmount = amount?.let(::money),
    previousPaymentTimestamp = previous?.let { Instant.parse("${it}T06:00:00Z") },
)

fun standingOrder(
    payee: String,
    amount: String = "100.00",
    next: String? = "2026-12-01",
    frequency: StandingOrderFrequency = StandingOrderFrequency.MONTHLY,
    reference: String? = null,
) = StandingOrder(
    standingOrderId = payee,
    accountId = "acc-1",
    payee = payee,
    reference = reference,
    frequency = frequency,
    nextPaymentDate = next?.let(LocalDate::parse),
    nextPaymentAmount = money(amount),
)

fun analyticsData(
    transactions: List<Transaction>,
    directDebits: List<DirectDebit>? = emptyList(),
    isIncomplete: Boolean = false,
    offlineSince: Instant? = null,
) = AnalyticsData(
    from = FROM,
    to = TODAY,
    transactions = transactions,
    recurring = RecurringPayments(directDebits, emptyList()),
    isIncomplete = isIncomplete,
    offlineSince = offlineSince,
)

fun reportUseCase(clock: Clock = CLOCK): GetAnalyticsReportUseCase {
    val totals = GetMonthTotalsUseCase(clock)
    return GetAnalyticsReportUseCase(
        getMonths = GetAnalyticsMonthsUseCase(),
        getMonthTotals = totals,
        getSavings = GetSavingsUseCase(),
        getCashFlowBars = GetCashFlowBarsUseCase(),
        getSpendingChange = GetSpendingChangeUseCase(),
        getCategoryBreakdown = GetCategoryBreakdownUseCase(clock),
        getCategoryInsight = GetCategoryInsightUseCase(),
        getSpendingPace = GetSpendingPaceUseCase(clock),
        getMonthlyTrend = GetMonthlyTrendUseCase(totals),
        getBillsVsEveryday = GetBillsVsEverydayUseCase(clock),
        getTopMerchants = GetTopMerchantsUseCase(clock),
    )
}

fun billsUseCase(clock: Clock = CLOCK) =
    GetBillsOverviewUseCase(NormaliseToMonthlyUseCase(), GetNextPaymentDateUseCase(), clock)
