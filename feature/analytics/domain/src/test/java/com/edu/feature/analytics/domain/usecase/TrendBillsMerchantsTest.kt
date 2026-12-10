package com.edu.feature.analytics.domain.usecase

import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.TransactionCategory
import com.edu.feature.analytics.domain.fixture.CLOCK
import com.edu.feature.analytics.domain.fixture.NOVEMBER
import com.edu.feature.analytics.domain.fixture.OCTOBER
import com.edu.feature.analytics.domain.fixture.credit
import com.edu.feature.analytics.domain.fixture.debit
import com.edu.feature.analytics.domain.fixture.directDebit
import com.edu.feature.analytics.domain.fixture.money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class GetMonthlyTrendUseCaseTest {

    private val useCase = GetMonthlyTrendUseCase(GetMonthTotalsUseCase(CLOCK))
    private val months = (6..11).map { YearMonth.of(2026, it) }
    private val trend = useCase(
        listOf(credit("200.00", "2026-11-01"), debit("50.00", "2026-11-02"), debit("100.00", "2026-10-02")),
        months,
        selected = OCTOBER,
    )

    @Test
    fun `Should keep the six months in order`() {
        assertEquals(months, trend.map { it.totals.month })
    }

    @Test
    fun `Should compute saved per month`() {
        assertEquals(money("-100.00"), trend[4].totals.saved)
    }

    @Test
    fun `Should scale bars to the largest value of any month`() {
        assertEquals(money("0.5000"), trend[4].outRatio)
    }

    @Test
    fun `Should mark the selected month`() {
        assertEquals(listOf(OCTOBER), trend.filter { it.isSelected }.map { it.totals.month })
    }

    @Test
    fun `Should give empty months empty bars`() {
        assertEquals(0, trend.first().inRatio.signum())
    }

    @Test
    fun `Should not divide by zero when every month is empty`() {
        assertTrue(useCase(emptyList(), months, NOVEMBER).all { it.inRatio.signum() == 0 && it.outRatio.signum() == 0 })
    }
}

class GetBillsVsEverydayUseCaseTest {

    private val useCase = GetBillsVsEverydayUseCase(CLOCK)
    private val transactions = listOf(
        debit("24.50", "2026-11-02", type = TransactionCategory.DIRECT_DEBIT),
        debit("25.50", "2026-11-03", type = TransactionCategory.BILL_PAYMENT),
        debit("100.00", "2026-11-04", type = TransactionCategory.PURCHASE),
        debit("50.00", "2026-11-05", type = TransactionCategory.TRANSFER),
    )

    @Test
    fun `Should count direct debits and bill payments as bills`() {
        assertEquals(money("50.00"), useCase(transactions, NOVEMBER, emptyList()).bills)
    }

    @Test
    fun `Should count every other debit as everyday`() {
        assertEquals(money("150.00"), useCase(transactions, NOVEMBER, emptyList()).everyday)
    }

    @Test
    fun `Should divide everyday spending by the days in the month`() {
        assertEquals(money("5.00"), useCase(transactions, NOVEMBER, emptyList()).everydayPerDay)
    }

    @Test
    fun `Should divide by 29 in a leap February`() {
        val spend = listOf(debit("290.00", "2028-02-10"))

        assertEquals(money("10.00"), useCase(spend, YearMonth.of(2028, 2), emptyList()).everydayPerDay)
    }

    @Test
    fun `Should give the bills share of all spending`() {
        assertEquals(money("0.2500"), useCase(transactions, NOVEMBER, emptyList()).billsShare)
    }

    @Test
    fun `Should not divide by zero for an empty month`() {
        assertEquals(money("0"), useCase(emptyList(), NOVEMBER, emptyList()).billsShare)
    }

    @Test
    fun `Should count only active direct debits`() {
        val debits = listOf(directDebit("A"), directDebit("B", status = DirectDebitStatus.INACTIVE))

        assertEquals(1, useCase(transactions, NOVEMBER, debits).activeDirectDebits)
    }

    @Test
    fun `Should not claim a count when direct debits failed to load`() {
        assertNull(useCase(transactions, NOVEMBER, null).activeDirectDebits)
    }
}

class GetTopMerchantsUseCaseTest {

    private val useCase = GetTopMerchantsUseCase(CLOCK)

    private fun spend(merchant: String?, amount: String) = debit(amount, "2026-11-02", merchant = merchant)

    @Test
    fun `Should sum and count payments per merchant`() {
        val top = useCase(listOf(spend("Tesco", "10.00"), spend("Tesco", "5.50")), NOVEMBER).single()

        assertEquals(money("15.50") to 2, top.amount to top.paymentCount)
    }

    @Test
    fun `Should keep only the top five`() {
        val rows = (1..7).map { spend("M$it", "$it.00") }

        assertEquals(listOf("M7", "M6", "M5", "M4", "M3"), useCase(rows, NOVEMBER).map { it.name })
    }

    @Test
    fun `Should rank equal amounts by payment count`() {
        val rows = listOf(spend("Alpha", "10.00"), spend("Zulu", "5.00"), spend("Zulu", "5.00"))

        assertEquals(listOf("Zulu", "Alpha"), useCase(rows, NOVEMBER).map { it.name })
    }

    @Test
    fun `Should rank a full tie by name`() {
        val rows = listOf(spend("beta", "10.00"), spend("Alpha", "10.00"))

        assertEquals(listOf("Alpha", "beta"), useCase(rows, NOVEMBER).map { it.name })
    }

    @Test
    fun `Should cut a tie at fifth place by name`() {
        val rows = listOf("F", "E", "D", "C", "B", "A").map { spend(it, "1.00") }

        assertEquals(listOf("A", "B", "C", "D", "E"), useCase(rows, NOVEMBER).map { it.name })
    }

    @Test
    fun `Should merge names differing only by case`() {
        assertEquals(1, useCase(listOf(spend("TESCO", "1.00"), spend("Tesco", "1.00")), NOVEMBER).size)
    }

    @Test
    fun `Should leave out debits without a merchant name`() {
        assertTrue(useCase(listOf(spend(null, "10.00"), spend("  ", "10.00")), NOVEMBER).isEmpty())
    }

    @Test
    fun `Should scale each bar to the top merchant`() {
        val top = useCase(listOf(spend("A", "20.00"), spend("B", "5.00")), NOVEMBER)

        assertEquals(money("0.2500"), top[1].ratioToLargest)
    }
}
