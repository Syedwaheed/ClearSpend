package com.edu.core.data.repository

import com.edu.core.database.dao.NotificationDao
import com.edu.core.database.entity.NotificationEntity
import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.NotificationType
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class NotificationRepositoryImplTest {

    private val dao: NotificationDao = mockk(relaxUnitFun = true)
    private val repository = NotificationRepositoryImpl(dao, Clock.fixed(Instant.parse("2026-09-16T12:00:00Z"), ZoneOffset.UTC))

    private fun notification(id: String, hidden: Boolean = false) = AppNotification(
        id = id,
        type = NotificationType.LARGE_DEBIT,
        occurredAt = Instant.parse("2026-09-16T10:00:00Z"),
        amount = BigDecimal("550.00"),
        counterparty = "Shop",
        isHidden = hidden,
    )

    private val row = NotificationEntity("a", "LARGE_DEBIT", 1_789_552_800_000L, "550.00", "Shop", false, false)

    @Test
    fun `Should return only the new visible notifications`() = runTest {
        coEvery { dao.insertNew(any()) } returns listOf(1L, -1L, 2L)

        val result = repository.record(listOf(notification("a"), notification("b"), notification("c", hidden = true)))

        assertEquals(Result.Success(listOf(notification("a"))), result)
    }

    @Test
    fun `Should map stored rows to domain`() = runTest {
        every { dao.observeVisible() } returns flowOf(listOf(row))

        val expected = notification("a").copy(occurredAt = Instant.ofEpochMilli(row.occurredAtEpochMillis))
        assertEquals(Result.Success(listOf(expected)), repository.observeNotifications().first())
    }

    @Test
    fun `Should turn a database failure into an error`() = runTest {
        every { dao.observeVisible() } returns flow { error("corrupt") }

        assertEquals(Result.Error(DataError.LocalError.DISKFULL), repository.observeNotifications().first())
    }

    @Test
    fun `Should report unread When the count is above zero`() = runTest {
        every { dao.observeUnreadCount() } returns flowOf(2)

        assertEquals(true, repository.observeHasUnread().first())
    }
}
