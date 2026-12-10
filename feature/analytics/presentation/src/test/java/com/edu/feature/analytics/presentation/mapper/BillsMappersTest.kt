package com.edu.feature.analytics.presentation.mapper

import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.StandingOrderFrequency
import com.edu.feature.analytics.domain.model.BillsOverview
import com.edu.feature.analytics.domain.model.DirectDebitBill
import com.edu.feature.analytics.domain.model.DirectDebitSummary
import com.edu.feature.analytics.domain.model.MonthlyTotal
import com.edu.feature.analytics.domain.model.StandingOrderBill
import com.edu.feature.analytics.presentation.fake.amountFormatter
import com.edu.feature.analytics.presentation.fake.dateFormatter
import com.edu.feature.analytics.presentation.fake.syncTimeMapper
import com.edu.feature.analytics.presentation.model.BillStatusUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class DirectDebitRowUiMapperImplTest {

    private val mapper = DirectDebitRowUiMapperImpl(amountFormatter, dateFormatter)
    private val bill = DirectDebitBill("1", "EDF Energy", DirectDebitStatus.ACTIVE, BigDecimal("24.50"), LocalDate.of(2026, 12, 10))

    @Test
    fun `Should show the schedule with the next date`() {
        assertEquals("Monthly · Next 10 Dec", mapper.map(bill).schedule)
    }

    @Test
    fun `Should include the year for a date next year`() {
        assertEquals("Monthly · Next 4 Jan 2027", mapper.map(bill.copy(nextDate = LocalDate.of(2027, 1, 4))).schedule)
    }

    @Test
    fun `Should omit a missing next date`() {
        assertEquals("Monthly", mapper.map(bill.copy(nextDate = null)).schedule)
    }

    @Test
    fun `Should dash a missing amount`() {
        assertEquals("—", mapper.map(bill.copy(amount = null)).formattedAmount)
    }

    @Test
    fun `Should badge a pending failure`() {
        assertEquals(BillStatusUi.FAILURE_PENDING, mapper.map(bill.copy(status = DirectDebitStatus.FAILURE_PENDING)).status)
    }
}

class StandingOrderRowUiMapperImplTest {

    private val mapper = StandingOrderRowUiMapperImpl(amountFormatter, dateFormatter)
    private val bill = StandingOrderBill(
        "1", "Rent — Landlord", "FLAT 2", StandingOrderFrequency.FOUR_WEEKLY, BigDecimal("850.00"), LocalDate.of(2026, 12, 1),
    )

    @Test
    fun `Should word the frequency`() {
        assertEquals("Every 4 weeks · Next 1 Dec", mapper.map(bill).schedule)
    }

    @Test
    fun `Should keep the reference`() {
        assertEquals("FLAT 2", mapper.map(bill).reference)
    }

    @Test
    fun `Should format the amount`() {
        assertEquals("£850.00", mapper.map(bill).formattedAmount)
    }

    @Test
    fun `Should give a standing order no status badge`() {
        assertNull(mapper.map(bill).status)
    }
}

class BillsContentUiMapperImplTest {

    private val mapper = BillsContentUiMapperImpl(
        DirectDebitRowUiMapperImpl(amountFormatter, dateFormatter),
        StandingOrderRowUiMapperImpl(amountFormatter, dateFormatter),
        amountFormatter,
        syncTimeMapper,
    )

    private fun overview(total: MonthlyTotal) =
        BillsOverview(DirectDebitSummary(emptyList(), total), standingOrders = null, isIncomplete = false, offlineSince = null)

    @Test
    fun `Should format the monthly total`() {
        assertEquals("£104.80", mapper.map(overview(MonthlyTotal(BigDecimal("104.80")))).directDebits?.formattedMonthlyTotal)
    }

    @Test
    fun `Should note payments left out of the total`() {
        assertEquals(
            "Excludes 2 payments with an unknown frequency",
            mapper.map(overview(MonthlyTotal(BigDecimal.ZERO, 2))).directDebits?.totalNote,
        )
    }

    @Test
    fun `Should keep a failed list missing`() {
        assertNull(mapper.map(overview(MonthlyTotal(BigDecimal.ZERO))).standingOrders)
    }
}
