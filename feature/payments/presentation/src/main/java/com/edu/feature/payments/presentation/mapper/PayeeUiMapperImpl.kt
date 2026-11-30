package com.edu.feature.payments.presentation.mapper

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.edu.core.presentation.designsystem.AccountTypeBusinessTransaction
import com.edu.core.presentation.designsystem.AccountTypeSavings
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.CategoryBillPayment
import com.edu.core.presentation.ui.formatter.IbanFormatter
import com.edu.feature.payments.domain.model.Payee
import com.edu.feature.payments.presentation.model.PayeeUi

/** Avatar letter plus a colour picked from the payee's name, so the same payee always looks the same. */
class PayeeUiMapperImpl(
    private val ibanFormatter: IbanFormatter,
) : PayeeUiMapper {

    override fun map(domain: Payee): PayeeUi = PayeeUi(
        key = "${domain.name.lowercase()}|${domain.sortCode.orEmpty()}|${domain.accountNumber.orEmpty()}",
        name = domain.name,
        initial = domain.name.firstLetter(),
        colorArgb = PALETTE[Math.floorMod(domain.name.lowercase().hashCode(), PALETTE.size)].toArgb(),
        sortCode = domain.sortCode?.let(ibanFormatter::formatSortCode),
        accountNumber = domain.accountNumber,
    )

    private companion object {
        val PALETTE: List<Color> = listOf(Blue, AccountTypeSavings, AccountTypeBusinessTransaction, CategoryBillPayment)
    }
}
