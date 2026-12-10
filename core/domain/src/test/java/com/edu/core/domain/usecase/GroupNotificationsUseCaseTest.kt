package com.edu.core.domain.usecase

import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.NotificationPeriod
import com.edu.core.domain.model.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class GroupNotificationsUseCaseTest {

    private val group = GroupNotificationsUseCase(Clock.fixed(Instant.parse("2026-09-16T12:00:00Z"), ZoneOffset.UTC))

    private fun at(id: String, time: String, hidden: Boolean = false) = AppNotification(
        id = id,
        type = NotificationType.CREDIT_RECEIVED,
        occurredAt = Instant.parse(time),
        amount = BigDecimal.ONE,
        counterparty = "x",
        isHidden = hidden,
    )

    private fun grouped(vararg items: AppNotification) =
        group(items.toList()).map { g -> g.period to g.notifications.map { it.id } }

    @Test
    fun `Should group by today, yesterday and this week in that order`() {
        assertEquals(
            listOf(
                NotificationPeriod.TODAY to listOf("b", "a"),
                NotificationPeriod.YESTERDAY to listOf("c"),
                NotificationPeriod.THIS_WEEK to listOf("d"),
            ),
            grouped(
                at("d", "2026-09-10T00:00:00Z"),
                at("a", "2026-09-16T00:00:00Z"),
                at("c", "2026-09-15T23:59:00Z"),
                at("b", "2026-09-16T11:00:00Z"),
            ),
        )
    }

    @Test
    fun `Should leave out anything a week old`() {
        assertEquals(emptyList<Any>(), grouped(at("a", "2026-09-09T23:59:00Z")))
    }

    @Test
    fun `Should leave out hidden notifications`() {
        assertEquals(emptyList<Any>(), grouped(at("a", "2026-09-16T09:00:00Z", hidden = true)))
    }
}
