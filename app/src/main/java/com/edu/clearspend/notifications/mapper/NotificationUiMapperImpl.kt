package com.edu.clearspend.notifications.mapper

import com.edu.clearspend.notifications.model.NotificationGroupUi
import com.edu.clearspend.notifications.model.NotificationTone
import com.edu.clearspend.notifications.model.NotificationUi
import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.NotificationGroup
import com.edu.core.domain.model.NotificationType
import com.edu.core.presentation.ui.formatter.AmountFormatter
import com.edu.core.presentation.ui.mapper.mapList
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class NotificationUiMapperImpl(
    private val amountFormatter: AmountFormatter,
    private val clock: Clock,
) : NotificationUiMapper {

    override fun map(domain: AppNotification) = NotificationUi(
        id = domain.id,
        tone = domain.tone(),
        message = domain.message(),
        timeLabel = timeLabel(domain),
        isUnread = !domain.isRead,
    )

    private fun AppNotification.tone() = when (type) {
        NotificationType.LARGE_DEBIT, NotificationType.DEBIT, NotificationType.PAYMENT_FAILED -> NotificationTone.DEBIT
        NotificationType.CREDIT_RECEIVED -> NotificationTone.CREDIT
        NotificationType.PAYMENT_SENT -> NotificationTone.PAYMENT
        NotificationType.DIRECT_DEBIT_DUE, NotificationType.STANDING_ORDER_DUE -> NotificationTone.DUE
    }

    private fun AppNotification.message(): String {
        val money = amountFormatter.format(amount)
        return when (type) {
            NotificationType.LARGE_DEBIT, NotificationType.DEBIT -> "$money spent at $counterparty"
            NotificationType.CREDIT_RECEIVED -> "${amountFormatter.formatSigned(amount)} received from $counterparty"
            NotificationType.PAYMENT_SENT -> "Your payment of $money to $counterparty was sent"
            NotificationType.PAYMENT_FAILED -> "Your payment of $money to $counterparty failed"
            NotificationType.DIRECT_DEBIT_DUE -> "$counterparty direct debit of $money due tomorrow"
            NotificationType.STANDING_ORDER_DUE -> "$counterparty standing order of $money due tomorrow"
        }
    }

    private fun timeLabel(notification: AppNotification): String {
        val date = notification.occurredAt.atZone(clock.zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(date, LocalDate.now(clock))
        if (days == 1L) return "Yesterday"
        if (days > 1L) return "$days days ago"
        val minutes = Duration.between(notification.occurredAt, clock.instant()).toMinutes()
        return when {
            minutes < 1 -> "Just now"
            minutes < MINUTES_PER_HOUR -> plural(minutes, "minute")
            else -> plural(minutes / MINUTES_PER_HOUR, "hour")
        }
    }

    private fun plural(count: Long, unit: String) = "$count $unit${if (count == 1L) "" else "s"} ago"

    private companion object {
        const val MINUTES_PER_HOUR = 60L
    }
}

class NotificationGroupUiMapperImpl(
    private val notificationMapper: NotificationUiMapper,
) : NotificationGroupUiMapper {
    override fun map(domain: NotificationGroup) = NotificationGroupUi(
        period = domain.period,
        items = notificationMapper.mapList(domain.notifications),
    )
}
