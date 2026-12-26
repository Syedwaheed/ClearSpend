package com.edu.core.presentation.ui.mapper

import com.edu.core.domain.model.Wallet
import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.model.WalletUi

class WalletUiMapperImpl(
    private val amountFormatter: AmountFormatter,
) : WalletUiMapper {

    override fun map(domain: Wallet): WalletUi = WalletUi(
        walletId = domain.walletId,
        formattedAvailable = amountFormatter.format(domain.available),
        formattedCurrent = amountFormatter.format(domain.current),
    )
}
