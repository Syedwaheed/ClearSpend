package com.edu.core.domain.usecase

import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.NotificationGroup
import com.edu.core.domain.model.NotificationPeriod
import java.time.Clock
import java.time.LocalDate

/** Today / Yesterday / This Week (the 5 days before yesterday); anything older is not listed. */
class GroupNotificationsUseCase(
    private val clock: Clock,
) {
    operator fun invoke(notifications: List<AppNotification>): List<NotificationGroup> {
        val today = LocalDate.now(clock)
        return notifications
            .filter { !it.isHidden }
            .sortedByDescending { it.occurredAt }
            .mapNotNull { notification ->
                val date = notification.occurredAt.atZone(clock.zone).toLocalDate()
                val period = when {
                    !date.isBefore(today) -> NotificationPeriod.TODAY
                    date == today.minusDays(1) -> NotificationPeriod.YESTERDAY
                    date.isAfter(today.minusDays(WEEK_DAYS)) -> NotificationPeriod.THIS_WEEK
                    else -> return@mapNotNull null
                }
                period to notification
            }
            .groupBy({ it.first }, { it.second })
            .map { (period, items) -> NotificationGroup(period, items) }
            .sortedBy { it.period }
    }

    private companion object {
        const val WEEK_DAYS = 7L
    }
}
