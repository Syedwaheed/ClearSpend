package com.edu.feature.analytics.presentation.mapper

import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.mapper.SyncTimeUiMapper
import com.edu.core.presentation.ui.mapper.mapList
import com.edu.feature.analytics.domain.model.BillsOverview
import com.edu.feature.analytics.domain.model.MonthlyTotal
import com.edu.feature.analytics.presentation.model.BillRowUi
import com.edu.feature.analytics.presentation.model.BillsContentUi
import com.edu.feature.analytics.presentation.model.BillsTabContentUi

class BillsContentUiMapperImpl(
    private val directDebitMapper: DirectDebitRowUiMapper,
    private val standingOrderMapper: StandingOrderRowUiMapper,
    private val amountFormatter: AmountFormatter,
    private val syncTimeMapper: SyncTimeUiMapper,
) : BillsContentUiMapper {

    override fun map(domain: BillsOverview): BillsContentUi = BillsContentUi(
        directDebits = domain.directDebits?.let { tab(it.monthlyTotal, directDebitMapper.mapList(it.rows)) },
        standingOrders = domain.standingOrders?.let { tab(it.monthlyTotal, standingOrderMapper.mapList(it.rows)) },
        isIncomplete = domain.isIncomplete,
        offlineSyncTime = domain.offlineSince?.let(syncTimeMapper::map),
    )

    private fun tab(total: MonthlyTotal, rows: List<BillRowUi>) = BillsTabContentUi(
        formattedMonthlyTotal = amountFormatter.format(total.amount),
        totalNote = when (val unknown = total.unknownFrequencyCount) {
            0 -> null
            1 -> "Excludes 1 payment with an unknown frequency"
            else -> "Excludes $unknown payments with an unknown frequency"
        },
        rows = rows,
    )
}
