package com.edu.clearspend.notifications

import com.edu.clearspend.notifications.mapper.NotificationUiMapperImpl
import com.edu.clearspend.notifications.model.NotificationTone
import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.NotificationType
import com.edu.core.presentation.ui.formatter.AmountFormatterImpl
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

class NotificationUiMapperImplTest {

    private val mapper = NotificationUiMapperImpl(
        AmountFormatterImpl(Locale.UK),
        Clock.fixed(Instant.parse("2026-09-16T12:00:00Z"), ZoneOffset.UTC),
    )

    private fun map(
        type: NotificationType = NotificationType.LARGE_DEBIT,
        time: String = "2026-09-16T10:00:00Z",
        amount: String = "550",
        counterparty: String = "Shop",
    ) = mapper.map(AppNotification("n", type, Instant.parse(time), BigDecimal(amount), counterparty))

    @Test
    fun `Should word a large debit`() {
        assertEquals("£550.00 spent at Shop", map().message)
    }

    @Test
    fun `Should sign a credit received`() {
        assertEquals(
            "+£1,450.42 received from Shop",
            map(NotificationType.CREDIT_RECEIVED, amount = "1450.42").message,
        )
    }

    @Test
    fun `Should word a sent payment`() {
        assertEquals(
            "Your payment of £50.00 to John was sent",
            map(NotificationType.PAYMENT_SENT, amount = "50", counterparty = "John").message,
        )
    }

    @Test
    fun `Should word a direct debit due`() {
        assertEquals(
            "Energy direct debit of £24.50 due tomorrow",
            map(NotificationType.DIRECT_DEBIT_DUE, amount = "24.50", counterparty = "Energy").message,
        )
    }

    @Test
    fun `Should colour a due bill amber`() {
        assertEquals(NotificationTone.DUE, map(NotificationType.STANDING_ORDER_DUE).tone)
    }

    @Test
    fun `Should show hours for earlier today`() {
        assertEquals("2 hours ago", map().timeLabel)
    }

    @Test
    fun `Should use the singular for one minute`() {
        assertEquals("1 minute ago", map(time = "2026-09-16T11:59:00Z").timeLabel)
    }

    @Test
    fun `Should say Yesterday`() {
        assertEquals("Yesterday", map(time = "2026-09-15T23:00:00Z").timeLabel)
    }

    @Test
    fun `Should count older days`() {
        assertEquals("2 days ago", map(time = "2026-09-14T09:00:00Z").timeLabel)
    }
}
