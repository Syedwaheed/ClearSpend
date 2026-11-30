package com.edu.feature.analytics.presentation.mapper

import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.formatter.DateFormatter
import com.edu.feature.analytics.domain.model.TrendMonth
import com.edu.feature.analytics.presentation.model.TrendMonthUi

class TrendMonthUiMapperImpl(
    private val amountFormatter: AmountFormatter,
    private val dateFormatter: DateFormatter,
) : TrendMonthUiMapper {

    override fun map(domain: TrendMonth): TrendMonthUi {
        val totals = domain.totals
        return TrendMonthUi(
            monthKey = totals.month.toString(),
            label = dateFormatter.formatMonthShort(totals.month),
            netLabel = amountFormatter.formatSignedWhole(totals.saved),
            inFraction = domain.inRatio.toFraction(),
            outFraction = domain.outRatio.toFraction(),
            isSelected = domain.isSelected,
            contentDescription = "${dateFormatter.formatMonthYear(totals.month)}: " +
                "money in ${amountFormatter.format(totals.moneyIn)}, " +
                "money out ${amountFormatter.format(totals.moneyOut)}, " +
                "saved ${amountFormatter.formatSigned(totals.saved)}",
        )
    }
}
