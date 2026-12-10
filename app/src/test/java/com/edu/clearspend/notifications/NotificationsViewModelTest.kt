package com.edu.clearspend.notifications

import androidx.lifecycle.SavedStateHandle
import com.edu.clearspend.notifications.mapper.NotificationGroupUiMapper
import com.edu.clearspend.notifications.model.NotificationGroupUi
import com.edu.clearspend.util.MainDispatcherRule
import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.NotificationGroup
import com.edu.core.domain.model.NotificationPeriod
import com.edu.core.domain.model.NotificationType
import com.edu.core.domain.repository.NotificationRepository
import com.edu.core.domain.usecase.GroupNotificationsUseCase
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = Instant.parse("2026-09-16T12:00:00Z")
    private val unread = AppNotification("n", NotificationType.CREDIT_RECEIVED, now, BigDecimal.ONE, "x")
    private val repository: NotificationRepository = mockk(relaxed = true) {
        every { observeNotifications() } returns flowOf(Result.Success(listOf(unread)))
    }

    private fun createViewModel() = NotificationsViewModel(
        savedStateHandle = SavedStateHandle(),
        initialState = NotificationsUiState(),
        notificationRepository = repository,
        groupNotifications = GroupNotificationsUseCase(Clock.fixed(now, ZoneOffset.UTC)),
        groupMapper = object : NotificationGroupUiMapper {
            override fun map(domain: NotificationGroup) = NotificationGroupUi(domain.period, emptyList())
        },
    )

    @Test
    fun `Should show the grouped notifications`() = runTest {
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertEquals(listOf(NotificationPeriod.TODAY), viewModel.uiState.value.groups.map { it.period })
    }

    @Test
    fun `Should mark them read When shown`() = runTest {
        createViewModel()

        advanceUntilIdle()

        coVerify(exactly = 1) { repository.markAllRead() }
    }

    @Test
    fun `Should show an error When the store cannot be read`() = runTest {
        every { repository.observeNotifications() } returns flowOf(Result.Error(DataError.LocalError.DISKFULL))
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasError)
    }
}
