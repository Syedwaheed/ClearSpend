package com.edu.feature.dashboard.data.mapper

import com.edu.core.data.time.parseTrueLayerDate
import com.edu.core.database.entity.StandingOrderEntity
import com.edu.core.domain.model.StandingOrder
import com.edu.core.domain.model.StandingOrderFrequency
import com.edu.feature.dashboard.data.remote.dto.StandingOrderDto
import java.math.BigDecimal
import java.time.LocalDate

/** StandingOrderDto / StandingOrderEntity ↔ domain [StandingOrder]. */
class StandingOrderMapper {

    /** Null for inactive orders and rows without a payee or amount. */
    fun toDomain(accountId: String, dto: StandingOrderDto): StandingOrder? {
        if (dto.status.equals("Inactive", ignoreCase = true)) return null
        val payee = dto.payee?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val amount = dto.nextPaymentAmount?.abs() ?: return null
        val reference = dto.reference?.trim()?.takeIf { it.isNotEmpty() }
        return StandingOrder(
            // The API has no id: derive a stable one from what identifies the order.
            standingOrderId = "so-${"$accountId|$payee|${reference.orEmpty()}|${dto.frequency.orEmpty()}".hashCode().toUInt()}",
            accountId = accountId,
            payee = payee,
            reference = reference,
            frequency = frequencyOf(dto.frequency),
            nextPaymentDate = parseTrueLayerDate(dto.nextPaymentDate),
            nextPaymentAmount = amount,
            currency = dto.currency ?: "GBP",
        )
    }

    fun toEntity(domain: StandingOrder): StandingOrderEntity = StandingOrderEntity(
        standingOrderId = domain.standingOrderId,
        accountId = domain.accountId,
        payee = domain.payee,
        reference = domain.reference,
        frequency = domain.frequency.name,
        nextPaymentDateEpochDay = domain.nextPaymentDate?.toEpochDay(),
        nextPaymentAmount = domain.nextPaymentAmount.toPlainString(),
        currency = domain.currency,
    )

    fun fromEntity(entity: StandingOrderEntity): StandingOrder = StandingOrder(
        standingOrderId = entity.standingOrderId,
        accountId = entity.accountId,
        payee = entity.payee,
        reference = entity.reference,
        frequency = StandingOrderFrequency.entries.firstOrNull { it.name == entity.frequency } ?: StandingOrderFrequency.OTHER,
        nextPaymentDate = entity.nextPaymentDateEpochDay?.let(LocalDate::ofEpochDay),
        nextPaymentAmount = BigDecimal(entity.nextPaymentAmount),
        currency = entity.currency,
    )

    /**
     * TrueLayer passes the provider's frequency code through, e.g.
     * `IntrvlWkDay:02:03` (every 2 weeks), `IntrvlMnthDay:03:15` (every 3
     * months), `QtrDay:ENGLISH`, `EvryWorkgDay`, or plain words. Cadences the
     * app cannot normalise to a monthly figure become OTHER.
     */
    private fun frequencyOf(raw: String?): StandingOrderFrequency {
        val value = raw?.trim()?.lowercase().orEmpty()
        val parts = value.split(':')
        val interval = parts.getOrNull(1)?.toIntOrNull()
        return when {
            parts.first() == "intrvlwkday" -> weekly(interval)
            parts.first() == "intrvlmnthday" -> monthly(interval)
            parts.first() == "wkinmnthday" -> StandingOrderFrequency.MONTHLY
            parts.first() == "qtrday" || "quarter" in value -> StandingOrderFrequency.QUARTERLY
            "fortnight" in value -> StandingOrderFrequency.FORTNIGHTLY
            "four" in value && "week" in value || "4 week" in value || "4week" in value -> StandingOrderFrequency.FOUR_WEEKLY
            "week" in value -> StandingOrderFrequency.WEEKLY
            "month" in value -> StandingOrderFrequency.MONTHLY
            "year" in value || "annual" in value -> StandingOrderFrequency.ANNUALLY
            else -> StandingOrderFrequency.OTHER
        }
    }

    private fun weekly(interval: Int?): StandingOrderFrequency = when (interval) {
        null, 1 -> StandingOrderFrequency.WEEKLY
        2 -> StandingOrderFrequency.FORTNIGHTLY
        4 -> StandingOrderFrequency.FOUR_WEEKLY
        else -> StandingOrderFrequency.OTHER
    }

    private fun monthly(interval: Int?): StandingOrderFrequency = when (interval) {
        null, 1 -> StandingOrderFrequency.MONTHLY
        3 -> StandingOrderFrequency.QUARTERLY
        12 -> StandingOrderFrequency.ANNUALLY
        else -> StandingOrderFrequency.OTHER
    }
}
