package com.edu.feature.analytics.domain.model

import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.StandingOrderFrequency
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/** A list of recurring payments normalised to one month. */
data class MonthlyTotal(
    val amount: BigDecimal,
    /** Payments left out because their cadence cannot be normalised. */
    val unknownFrequencyCount: Int = 0,
)

data class DirectDebitBill(
    val id: String,
    val name: String,
    val status: DirectDebitStatus,
    /** `previous_payment_amount`; null for a mandate that never paid. */
    val amount: BigDecimal?,
    /** Derived; null unless the debit is active and has paid before. */
    val nextDate: LocalDate?,
)

data class StandingOrderBill(
    val id: String,
    val payee: String,
    val reference: String?,
    val frequency: StandingOrderFrequency,
    val amount: BigDecimal,
    val nextDate: LocalDate?,
)

data class DirectDebitSummary(
    val rows: List<DirectDebitBill>,
    /** Active debits only: cancelled mandates do not recur. */
    val monthlyTotal: MonthlyTotal,
)

data class StandingOrderSummary(
    val rows: List<StandingOrderBill>,
    val monthlyTotal: MonthlyTotal,
)

/** Screens 19/20. A null tab could not be loaded. */
data class BillsOverview(
    val directDebits: DirectDebitSummary?,
    val standingOrders: StandingOrderSummary?,
    val isIncomplete: Boolean,
    val offlineSince: Instant?,
)
