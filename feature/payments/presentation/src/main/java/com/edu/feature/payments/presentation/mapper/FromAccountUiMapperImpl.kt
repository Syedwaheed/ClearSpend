package com.edu.feature.payments.presentation.mapper

import androidx.compose.ui.graphics.toArgb
import com.edu.core.domain.model.AccountWithBalance
import com.edu.core.presentation.designsystem.AccountTypeTransaction
import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.formatter.IbanFormatter
import com.edu.feature.payments.presentation.model.FromAccountUi
import java.math.BigDecimal

class FromAccountUiMapperImpl(
    private val amountFormatter: AmountFormatter,
    private val ibanFormatter: IbanFormatter,
) : FromAccountUiMapper {

    override fun map(domain: AccountWithBalance): FromAccountUi {
        val account = domain.account
        val balance = domain.balance
        return FromAccountUi(
            accountId = account.accountId,
            displayName = account.displayName,
            providerName = account.provider.displayName,
            initial = account.provider.displayName.firstLetter(),
            colorArgb = AccountTypeTransaction.toArgb(),
            sortCodeText = account.accountNumber.sortCode?.let(ibanFormatter::formatSortCode).orEmpty(),
            maskedNumberText = account.accountNumber.number?.let(ibanFormatter::maskAccountNumber).orEmpty(),
            availableText = amountFormatter.format(balance?.available ?: BigDecimal.ZERO),
            overdraftText = amountFormatter.format(balance?.overdraft ?: BigDecimal.ZERO),
        )
    }
}

internal fun String.firstLetter(): String = trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "?"
