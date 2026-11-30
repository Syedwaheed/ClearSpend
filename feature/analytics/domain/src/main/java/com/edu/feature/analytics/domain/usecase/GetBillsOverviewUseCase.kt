package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.DirectDebit
import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.StandingOrder
import com.edu.core.domain.model.StandingOrderFrequency
import com.edu.core.domain.usecase.GetNextPaymentDateUseCase
import com.edu.feature.analytics.domain.model.BillsOverview
import com.edu.feature.analytics.domain.model.DirectDebitBill
import com.edu.feature.analytics.domain.model.DirectDebitSummary
import com.edu.feature.analytics.domain.model.RecurringPayments
import com.edu.feature.analytics.domain.model.StandingOrderBill
import com.edu.feature.analytics.domain.model.StandingOrderSummary
import java.time.Clock
import java.time.LocalDate

/** Rows and monthly totals for Bills (screens 19/20), in the order the bank returns them. */
class GetBillsOverviewUseCase(
    private val normaliseToMonthly: NormaliseToMonthlyUseCase,
    private val getNextPaymentDate: GetNextPaymentDateUseCase,
    private val clock: Clock,
) {

    operator fun invoke(payments: RecurringPayments): BillsOverview {
        val today = LocalDate.now(clock)
        return BillsOverview(
            directDebits = payments.directDebits?.let { directDebitSummary(it, today) },
            standingOrders = payments.standingOrders?.let { standingOrderSummary(it, today) },
            isIncomplete = payments.isIncomplete,
            offlineSince = payments.offlineSince,
        )
    }

    private fun directDebitSummary(directDebits: List<DirectDebit>, today: LocalDate): DirectDebitSummary {
        val rows = directDebits.map { debit ->
            val previous = debit.previousPaymentTimestamp?.atZone(clock.zone)?.toLocalDate()
            DirectDebitBill(
                id = debit.directDebitId,
                name = debit.name,
                status = debit.status,
                amount = debit.previousPaymentAmount?.abs(),
                nextDate = previous
                    ?.takeIf { debit.status == DirectDebitStatus.ACTIVE }
                    ?.let { getNextPaymentDate.forDirectDebit(it, today) },
            )
        }
        // The API gives a direct debit no frequency: it is treated as monthly.
        val recurring = rows
            .filter { it.status == DirectDebitStatus.ACTIVE }
            .mapNotNull { row -> row.amount?.let { it to StandingOrderFrequency.MONTHLY } }
        return DirectDebitSummary(rows, normaliseToMonthly(recurring))
    }

    private fun standingOrderSummary(standingOrders: List<StandingOrder>, today: LocalDate): StandingOrderSummary {
        val rows = standingOrders.map { order ->
            StandingOrderBill(
                id = order.standingOrderId,
                payee = order.payee,
                reference = order.reference,
                frequency = order.frequency,
                amount = order.nextPaymentAmount.abs(),
                nextDate = order.nextPaymentDate?.let { getNextPaymentDate.forStandingOrder(it, order.frequency, today) },
            )
        }
        return StandingOrderSummary(rows, normaliseToMonthly(rows.map { it.amount to it.frequency }))
    }
}
