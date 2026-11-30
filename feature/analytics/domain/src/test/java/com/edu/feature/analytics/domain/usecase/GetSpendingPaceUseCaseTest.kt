package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.fixture.CLOCK
import com.edu.feature.analytics.domain.fixture.NOVEMBER
import com.edu.feature.analytics.domain.fixture.OCTOBER
import com.edu.feature.analytics.domain.fixture.clockAt
import com.edu.feature.analytics.domain.fixture.credit
import com.edu.feature.analytics.domain.fixture.debit
import com.edu.feature.analytics.domain.fixture.money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class GetSpendingPaceUseCaseTest {

    private val transactions = listOf(
        debit("10.00", "2026-11-01"),
        debit("5.00", "2026-11-03"),
        debit("100.00", "2026-11-20"),
        credit("999.00", "2026-11-02"),
        debit("40.00", "2026-10-14"),
        debit("1.00", "2026-10-31"),
    )

    private fun pace(month: YearMonth = NOVEMBER, now: String = "2026-11-30T12:00:00Z", hasPrevious: Boolean = true) =
        GetSpendingPaceUseCase(clockAt(now))(transactions, month, hasPrevious)

    @Test
    fun `Should accumulate debits day by day`() {
        assertEquals(listOf("10.00", "10.00", "15.00").map(::money), pace().current.take(3))
    }

    @Test
    fun `Should stop the current month's line at today`() {
        assertEquals(10, pace(now = "2026-11-10T12:00:00Z").current.size)
    }

    @Test
    fun `Should run a finished month to its last day`() {
        assertEquals(31, pace(month = OCTOBER).current.size)
    }

    @Test
    fun `Should run the previous month in full`() {
        assertEquals(31, pace().previous!!.size)
    }

    @Test
    fun `Should make the axis as long as the longer month`() {
        assertEquals(31, pace().axisDays)
    }

    @Test
    fun `Should compare the two months by mid-month`() {
        assertEquals(money("-25.00"), pace().difference)
    }

    @Test
    fun `Should compare by today before mid-month`() {
        assertEquals(10, pace(now = "2026-11-10T12:00:00Z").comparisonDay)
    }

    @Test
    fun `Should have no previous line without the previous month`() {
        assertNull(pace(hasPrevious = false).previous)
    }

    @Test
    fun `Should cover 29 days in a leap February`() {
        val leap = GetSpendingPaceUseCase(CLOCK)(emptyList(), YearMonth.of(2028, 2), true)

        assertEquals(29, leap.current.size)
    }

    @Test
    fun `Should stay flat at zero for an empty month`() {
        val empty = GetSpendingPaceUseCase(CLOCK)(emptyList(), NOVEMBER, true)

        assertEquals(money("0"), empty.current.last())
    }
}
