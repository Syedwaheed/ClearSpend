package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.fixture.CLOCK
import com.edu.feature.analytics.domain.fixture.NOVEMBER
import com.edu.feature.analytics.domain.fixture.credit
import com.edu.feature.analytics.domain.fixture.debit
import com.edu.feature.analytics.domain.fixture.money
import com.edu.feature.analytics.domain.model.CategoryInsight
import com.edu.feature.analytics.domain.model.CategorySlice
import com.edu.feature.analytics.domain.model.PercentChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GetCategoryBreakdownUseCaseTest {

    private val useCase = GetCategoryBreakdownUseCase(CLOCK)

    private val transactions = listOf(
        debit("60.00", "2026-11-02", category = "Shopping"),
        debit("15.00", "2026-11-03", category = "Food"),
        debit("25.00", "2026-11-04", category = "Food"),
        credit("500.00", "2026-11-05"),
        debit("80.00", "2026-10-02", category = "Shopping"),
        debit("500.00", "2026-09-02", category = "Travel"),
    )

    private fun november() = useCase(transactions, NOVEMBER, hasPreviousData = true)

    @Test
    fun `Should group debits by the first classification, largest first`() {
        assertEquals(listOf("Shopping" to money("60.00"), "Food" to money("40.00")), november().map { it.name to it.amount })
    }

    @Test
    fun `Should give each category its share of the month`() {
        assertEquals(listOf(60, 40), november().map { it.sharePercent })
    }

    @Test
    fun `Should compare a category with last month`() {
        assertEquals(PercentChange.Of(-25), november().first().change)
    }

    @Test
    fun `Should mark a category new when last month had none`() {
        assertEquals(PercentChange.FromNothing, november()[1].change)
    }

    @Test
    fun `Should not compare without the previous month`() {
        assertEquals(PercentChange.Unavailable, useCase(transactions, NOVEMBER, hasPreviousData = false).first().change)
    }

    @Test
    fun `Should rank colours over the whole range`() {
        // Travel (500) > Shopping (140) > Food (40), although November has no Travel.
        assertEquals(listOf(1, 2), november().map { it.colorIndex })
    }

    @Test
    fun `Should call an unclassified debit Other`() {
        val slices = useCase(listOf(debit("1.00", "2026-11-02", category = null)), NOVEMBER, hasPreviousData = true)

        assertEquals("Other", slices.single().name)
    }

    @Test
    fun `Should break equal amounts by name`() {
        val slices = useCase(
            listOf(debit("5.00", "2026-11-02", category = "Zoo"), debit("5.00", "2026-11-02", category = "Art")),
            NOVEMBER,
            hasPreviousData = true,
        )

        assertEquals(listOf("Art", "Zoo"), slices.map { it.name })
    }

    @Test
    fun `Should be empty for a month without spending`() {
        assertTrue(useCase(listOf(credit("10.00", "2026-11-02")), NOVEMBER, hasPreviousData = true).isEmpty())
    }
}

class GetCategoryInsightUseCaseTest {

    private val useCase = GetCategoryInsightUseCase()

    private fun slice(name: String, amount: String, change: PercentChange) =
        CategorySlice(name, money(amount), money("0.5"), 50, change, 0)

    private fun biggest(vararg slices: CategorySlice) =
        (useCase(slices.toList(), hasPreviousData = true) as CategoryInsight.BiggestChange).category

    @Test
    fun `Should pick the largest change even when it is a fall`() {
        assertEquals("Food", biggest(slice("Shopping", "200", PercentChange.Of(13)), slice("Food", "100", PercentChange.Of(-31))))
    }

    @Test
    fun `Should break an equal change by the larger amount`() {
        assertEquals("Shopping", biggest(slice("Food", "100", PercentChange.Of(-20)), slice("Shopping", "200", PercentChange.Of(20))))
    }

    @Test
    fun `Should break an equal change and amount by name`() {
        assertEquals("Art", biggest(slice("Zoo", "100", PercentChange.Of(20)), slice("Art", "100", PercentChange.Of(20))))
    }

    @Test
    fun `Should ignore categories that had nothing last month`() {
        assertEquals("Food", biggest(slice("Gifts", "900", PercentChange.FromNothing), slice("Food", "100", PercentChange.Of(1))))
    }

    @Test
    fun `Should say there is nothing to compare when every category is new`() {
        val insight = useCase(listOf(slice("Gifts", "900", PercentChange.FromNothing)), hasPreviousData = true)

        assertEquals(CategoryInsight.NothingToCompare, insight)
    }

    @Test
    fun `Should call the oldest month the first`() {
        val insight = useCase(listOf(slice("Food", "100", PercentChange.Unavailable)), hasPreviousData = false)

        assertEquals(CategoryInsight.FirstMonth, insight)
    }

    @Test
    fun `Should have no insight without spending`() {
        assertNull(useCase(emptyList(), hasPreviousData = true))
    }
}
