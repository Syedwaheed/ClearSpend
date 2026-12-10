package com.edu.feature.analytics.presentation.mapper

import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.feature.analytics.domain.model.MerchantSpend
import com.edu.feature.analytics.presentation.model.MerchantUi

class MerchantUiMapperImpl(
    private val amountFormatter: AmountFormatter,
) : MerchantUiMapper {

    override fun map(domain: MerchantSpend): MerchantUi = MerchantUi(
        name = domain.name,
        initial = initialFor(domain.name),
        formattedAmount = amountFormatter.format(domain.amount),
        countLabel = if (domain.paymentCount == 1) "1 payment" else "${domain.paymentCount} payments",
        fraction = domain.ratioToLargest.toFraction(),
        colorArgb = badgeColorFor(domain.name),
    )
}
