package com.edu.feature.analytics.presentation.mapper

import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.formatter.DateFormatter
import com.edu.feature.analytics.domain.model.SpendingPace
import com.edu.feature.analytics.domain.usecase.GetSpendingPaceUseCase
import com.edu.feature.analytics.presentation.model.SpendingPaceUi
import java.math.BigDecimal

class SpendingPaceUiMapperImpl(
    private val amountFormatter: AmountFormatter,
    private val dateFormatter: DateFormatter,
) : SpendingPaceUiMapper {

    override fun map(domain: SpendingPace): SpendingPaceUi {
        val month = dateFormatter.formatMonthName(domain.month)
        val previousMonth = domain.previous?.let { dateFormatter.formatMonthName(domain.previousMonth) }
        val summary = summaryOf(domain, previousMonth)
        val highest = listOfNotNull(domain.current.lastOrNull(), domain.previous?.lastOrNull())
            .fold(BigDecimal.ZERO, BigDecimal::max)
        // A little headroom keeps the highest point inside the chart.
        val ceiling = highest.toFloat() * HEADROOM
        fun scale(values: List<BigDecimal>) = values.map { if (ceiling > 0f) it.toFloat() / ceiling else 0f }

        val total = amountFormatter.format(domain.current.lastOrNull() ?: BigDecimal.ZERO)
        val previousTotal = domain.previous?.lastOrNull()?.let(amountFormatter::format)
        return SpendingPaceUi(
            summary = summary,
            monthLabel = month,
            previousMonthLabel = previousMonth,
            points = scale(domain.current),
            previousPoints = scale(domain.previous.orEmpty()),
            axisDays = domain.axisDays,
            axisLabels = listOf(1, 8, 15, 22, domain.axisDays).map(Int::toString),
            contentDescription = buildString {
                append("Spending pace chart. $month: $total by day ${domain.current.size}.")
                if (previousTotal != null) append(" $previousMonth: $previousTotal in total. $summary.")
            },
        )
    }

    private fun summaryOf(domain: SpendingPace, previousMonth: String?): String {
        val difference = domain.difference
        if (difference == null || previousMonth == null) return "Cumulative spending through the month"
        val by = if (domain.comparisonDay == GetSpendingPaceUseCase.MID_MONTH_DAY) "mid-month" else "day ${domain.comparisonDay}"
        return when (difference.signum()) {
            -1 -> "${amountFormatter.format(difference.abs())} less than $previousMonth by $by"
            1 -> "${amountFormatter.format(difference)} more than $previousMonth by $by"
            else -> "Level with $previousMonth by $by"
        }
    }

    private companion object {
        const val HEADROOM = 1.08f
    }
}
