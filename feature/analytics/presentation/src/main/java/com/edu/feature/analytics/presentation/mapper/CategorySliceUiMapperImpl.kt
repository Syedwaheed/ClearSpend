package com.edu.feature.analytics.presentation.mapper

import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.feature.analytics.domain.model.CategorySlice
import com.edu.feature.analytics.domain.model.PercentChange
import com.edu.feature.analytics.presentation.model.CategorySliceUi

class CategorySliceUiMapperImpl(
    private val amountFormatter: AmountFormatter,
) : CategorySliceUiMapper {

    override fun map(domain: CategorySlice): CategorySliceUi {
        val amount = amountFormatter.format(domain.amount)
        val change = domain.change
        return CategorySliceUi(
            name = domain.name,
            formattedAmount = amount,
            fraction = domain.share.toFraction(),
            percentLabel = "${domain.sharePercent}%",
            changeLabel = when (change) {
                is PercentChange.Of -> arrowPercent(change.percent)
                PercentChange.FromNothing -> "New"
                PercentChange.Unavailable -> "—"
            },
            changeTone = change.tone(),
            colorArgb = CategoryPalette[Math.floorMod(domain.colorIndex, CategoryPalette.size)],
            focusCaption = "${domain.sharePercent}% of spending",
            contentDescription = "${domain.name}, $amount, ${domain.sharePercent}% of spending" + spoken(change),
        )
    }

    private fun spoken(change: PercentChange): String = when (change) {
        is PercentChange.Of -> when {
            change.percent > 0 -> ", up ${change.percent}% on last month"
            change.percent < 0 -> ", down ${-change.percent}% on last month"
            else -> ", unchanged on last month"
        }
        PercentChange.FromNothing -> ", new this month"
        PercentChange.Unavailable -> ""
    }
}
