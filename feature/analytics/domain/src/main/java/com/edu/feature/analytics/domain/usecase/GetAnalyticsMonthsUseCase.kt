package com.edu.feature.analytics.domain.usecase

import com.edu.feature.analytics.domain.model.AnalyticsMonths
import java.time.LocalDate
import java.time.YearMonth

/**
 * Month switcher (DESIGN_SPEC §4 · 17): the current month and the five before
 * it, all of which a "today − 6 months" fetch covers from their first day. The
 * month before those is only partly fetched, so the oldest selectable month
 * has nothing to be compared with (unless the fetch started on its 1st).
 */
class GetAnalyticsMonthsUseCase {

    operator fun invoke(from: LocalDate, to: LocalDate, selected: YearMonth?): AnalyticsMonths {
        val current = YearMonth.from(to)
        val months = (MONTH_COUNT - 1L downTo 0L).map(current::minusMonths)
        val chosen = when {
            selected == null || selected > current -> current
            selected < months.first() -> months.first()
            else -> selected
        }
        val previous = chosen.minusMonths(1)
        return AnalyticsMonths(
            months = months,
            selected = chosen,
            previous = previous,
            hasPreviousData = !previous.atDay(1).isBefore(from),
            earlier = chosen.minusMonths(1).takeIf { it in months },
            later = chosen.plusMonths(1).takeIf { it in months },
        )
    }

    companion object {
        const val MONTH_COUNT = 6
    }
}
