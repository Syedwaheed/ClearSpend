package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.model.CategoryInsight
import com.edu.feature.analytics.domain.model.CategorySlice
import com.edu.feature.analytics.domain.model.PercentChange
import kotlin.math.abs

/**
 * Insight (DESIGN_SPEC §4 · 17): the category with the largest % change, up or
 * down, vs last month. Only categories spent on this month and last month
 * compete. Ties go to the larger amount, then the name.
 */
class GetCategoryInsightUseCase {

    operator fun invoke(categories: List<CategorySlice>, hasPreviousData: Boolean): CategoryInsight? {
        if (categories.isEmpty()) return null
        if (!hasPreviousData) return CategoryInsight.FirstMonth
        val biggest = categories
            .mapNotNull { slice -> (slice.change as? PercentChange.Of)?.let { slice to it.percent } }
            .sortedWith(
                compareByDescending<Pair<CategorySlice, Int>> { abs(it.second) }
                    .thenByDescending { it.first.amount }
                    .thenBy { it.first.name },
            )
            .firstOrNull()
            ?: return CategoryInsight.NothingToCompare
        return CategoryInsight.BiggestChange(biggest.first.name, biggest.second, biggest.first.amount)
    }
}
