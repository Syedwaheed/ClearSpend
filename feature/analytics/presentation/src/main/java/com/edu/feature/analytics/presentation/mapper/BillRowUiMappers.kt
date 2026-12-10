package com.edu.feature.analytics.presentation.mapper

import com.edu.core.domain.model.DirectDebitStatus
import com.edu.core.domain.model.StandingOrderFrequency
import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.formatter.DateFormatter
import com.edu.feature.analytics.domain.model.DirectDebitBill
import com.edu.feature.analytics.domain.model.StandingOrderBill
import com.edu.feature.analytics.presentation.model.BillRowUi
import com.edu.feature.analytics.presentation.model.BillStatusUi
import java.time.LocalDate

private fun schedule(frequency: String, nextDate: LocalDate?, dateFormatter: DateFormatter): String =
    listOfNotNull(frequency, nextDate?.let { "Next ${dateFormatter.formatDayMonth(it)}" }).joinToString(" · ")

class DirectDebitRowUiMapperImpl(
    private val amountFormatter: AmountFormatter,
    private val dateFormatter: DateFormatter,
) : DirectDebitRowUiMapper {

    override fun map(domain: DirectDebitBill): BillRowUi = BillRowUi(
        id = domain.id,
        name = domain.name,
        initial = initialFor(domain.name),
        colorArgb = badgeColorFor(domain.name),
        // The API gives a direct debit no frequency: it is treated as monthly.
        schedule = schedule("Monthly", domain.nextDate, dateFormatter),
        reference = null,
        formattedAmount = domain.amount?.let(amountFormatter::format) ?: "—",
        status = when (domain.status) {
            DirectDebitStatus.ACTIVE -> BillStatusUi.ACTIVE
            DirectDebitStatus.INACTIVE -> BillStatusUi.INACTIVE
            DirectDebitStatus.FAILURE_PENDING -> BillStatusUi.FAILURE_PENDING
        },
    )
}

class StandingOrderRowUiMapperImpl(
    private val amountFormatter: AmountFormatter,
    private val dateFormatter: DateFormatter,
) : StandingOrderRowUiMapper {

    override fun map(domain: StandingOrderBill): BillRowUi = BillRowUi(
        id = domain.id,
        name = domain.payee,
        initial = initialFor(domain.payee),
        colorArgb = badgeColorFor(domain.payee),
        schedule = schedule(label(domain.frequency), domain.nextDate, dateFormatter),
        reference = domain.reference,
        formattedAmount = amountFormatter.format(domain.amount),
        status = null,
    )

    private fun label(frequency: StandingOrderFrequency): String = when (frequency) {
        StandingOrderFrequency.WEEKLY -> "Weekly"
        StandingOrderFrequency.FORTNIGHTLY -> "Fortnightly"
        StandingOrderFrequency.FOUR_WEEKLY -> "Every 4 weeks"
        StandingOrderFrequency.MONTHLY -> "Monthly"
        StandingOrderFrequency.QUARTERLY -> "Quarterly"
        StandingOrderFrequency.ANNUALLY -> "Yearly"
        StandingOrderFrequency.OTHER -> "Recurring"
    }
}
