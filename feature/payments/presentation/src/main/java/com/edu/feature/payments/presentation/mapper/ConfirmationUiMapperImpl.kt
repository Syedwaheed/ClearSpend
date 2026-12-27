package com.edu.feature.payments.presentation.mapper

import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.formatter.IbanFormatter
import com.edu.feature.payments.presentation.model.ConfirmationUi

class ConfirmationUiMapperImpl(
    private val amountFormatter: AmountFormatter,
    private val ibanFormatter: IbanFormatter,
) : ConfirmationUiMapper {

    override fun map(domain: ConfirmationInput): ConfirmationUi {
        val draft = domain.draft
        val account = domain.account.account
        return ConfirmationUi(
            amountText = amountFormatter.format(draft.amount),
            payeeName = draft.beneficiaryName.trim(),
            sortCodeText = ibanFormatter.formatSortCode(draft.sortCode.filter { it.isDigit() }),
            accountNumberText = draft.accountNumber,
            referenceText = draft.reference.trim(),
            fromAccountName = account.displayName,
            approveLabel = "Send ${amountFormatter.format(draft.amount)}",
        )
    }
}
