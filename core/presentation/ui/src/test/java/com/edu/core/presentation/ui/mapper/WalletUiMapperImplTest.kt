package com.edu.core.presentation.ui.mapper

import com.edu.core.domain.model.Wallet
import com.edu.core.presentation.ui.formatter.AmountFormatterImpl
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class WalletUiMapperImplTest {

    private val mapper = WalletUiMapperImpl(AmountFormatterImpl(Locale.UK))

    private fun wallet(available: String = "1029.00", current: String = "1031.00") =
        Wallet("w1", BigDecimal(available), BigDecimal(current))

    @Test
    fun `Should format the available balance`() = assertEquals("£1,029.00", mapper.map(wallet()).formattedAvailable)

    @Test
    fun `Should format the current balance`() = assertEquals("£1,031.00", mapper.map(wallet()).formattedCurrent)

    @Test
    fun `Should format a zero balance`() = assertEquals("£0.00", mapper.map(wallet(available = "0.00")).formattedAvailable)

    @Test
    fun `Should keep the wallet id`() = assertEquals("w1", mapper.map(wallet()).walletId)
}
