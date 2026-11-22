package com.edu.feature.payments.presentation.mapper

import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.feature.payments.domain.model.AmountCheck
import com.edu.feature.payments.domain.model.AmountStatus
import com.edu.feature.payments.presentation.model.AmountCheckUi
import com.edu.feature.payments.presentation.model.AmountKind

class AmountCheckUiMapperImpl(
    private val amountFormatter: AmountFormatter,
) : AmountCheckUiMapper {

    override fun map(domain: AmountCheck): AmountCheckUi = when (domain.status) {
        AmountStatus.INVALID -> AmountCheckUi()
        AmountStatus.OK -> AmountCheckUi(kind = AmountKind.OK, canContinue = true)
        AmountStatus.OVERDRAFT -> AmountCheckUi(
            kind = AmountKind.OVERDRAFT,
            message = "This dips ${amountFormatter.format(domain.overdraftUsed)} into your arranged overdraft. Interest may apply.",
            canContinue = true,
        )
        AmountStatus.OVER_LIMIT -> AmountCheckUi(
            kind = AmountKind.OVER_LIMIT,
            message = "Over your limit by ${amountFormatter.format(domain.overLimitBy)}. Your bank would reject this payment.",
            canContinue = false,
            continueLabel = "Amount too high",
        )
    }
}
