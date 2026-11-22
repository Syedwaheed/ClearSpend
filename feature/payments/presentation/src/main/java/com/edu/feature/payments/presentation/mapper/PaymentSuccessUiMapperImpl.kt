package com.edu.feature.payments.presentation.mapper

import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.presentation.model.PaymentSuccessUi

class PaymentSuccessUiMapperImpl(
    private val amountFormatter: AmountFormatter,
) : PaymentSuccessUiMapper {

    override fun map(domain: SuccessInput): PaymentSuccessUi = PaymentSuccessUi(
        title = "${amountFormatter.format(domain.amount)} on its way",
        subtitle = "to ${domain.payeeName.trim()}",
        statusText = if (domain.status == PaymentStatus.SETTLED) "Settled" else "Executed · settling",
        fromAccountName = domain.account.displayName,
        newBalanceText = domain.newBalance?.let { amountFormatter.format(it.available) },
        paymentId = domain.paymentId,
    )
}
