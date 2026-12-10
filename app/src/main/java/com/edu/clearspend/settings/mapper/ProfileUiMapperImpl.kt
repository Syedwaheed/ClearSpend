package com.edu.clearspend.settings.mapper

import com.edu.clearspend.settings.model.ProfileUi
import com.edu.clearspend.settings.model.ThresholdUi
import com.edu.core.domain.model.Profile
import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.formatter.DateFormatter
import com.edu.core.presentation.ui.mapper.SyncTimeUiMapper
import java.math.BigDecimal
import java.time.YearMonth
import java.util.Locale

class ProfileUiMapperImpl(
    private val dateFormatter: DateFormatter,
    private val syncTimeMapper: SyncTimeUiMapper,
    private val locale: Locale,
) : ProfileUiMapper {
    override fun map(domain: Profile) = ProfileUi(
        initial = domain.fullName?.trim()?.take(1)?.uppercase(locale).orEmpty(),
        name = domain.fullName,
        email = domain.email,
        memberSince = domain.memberSince?.let {
            val month = YearMonth.from(it)
            "${dateFormatter.formatMonthShort(month)} ${month.year}"
        },
        connectedBankCount = domain.connectedBanks?.size,
        offlineSyncTime = domain.offlineSince?.let(syncTimeMapper::map),
    )
}

class ThresholdUiMapperImpl(
    private val amountFormatter: AmountFormatter,
) : ThresholdUiMapper {
    override fun map(domain: BigDecimal) = ThresholdUi(
        value = domain.toPlainString(),
        label = amountFormatter.format(domain),
    )
}
