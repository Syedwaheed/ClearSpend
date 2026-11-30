package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.DirectDebit
import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.Transaction
import com.edu.core.domain.model.TransactionCategory
import com.edu.feature.analytics.domain.model.BillsVsEveryday
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Clock
import java.time.YearMonth

/**
 * Bills vs everyday (DESIGN_SPEC §4 · 17): DEBITs categorised DIRECT_DEBIT or
 * BILL_PAYMENT against the rest; per day = everyday ÷ days in the month.
 */
class GetBillsVsEverydayUseCase(
    private val clock: Clock,
) {

    operator fun invoke(transactions: List<Transaction>, month: YearMonth, directDebits: List<DirectDebit>?): BillsVsEveryday {
        val (billRows, everydayRows) = transactions.settledIn(month, clock.zone).debits()
            .partition { it.transactionCategory in BILL_CATEGORIES }
        val bills = billRows.total()
        val everyday = everydayRows.total()
        return BillsVsEveryday(
            bills = bills,
            everyday = everyday,
            everydayPerDay = everyday.divide(BigDecimal(month.lengthOfMonth()), 2, RoundingMode.HALF_UP),
            billsShare = ratioOf(bills, bills + everyday),
            activeDirectDebits = directDebits?.count { it.status == DirectDebitStatus.ACTIVE },
        )
    }

    private companion object {
        val BILL_CATEGORIES = setOf(TransactionCategory.DIRECT_DEBIT, TransactionCategory.BILL_PAYMENT)
    }
}
