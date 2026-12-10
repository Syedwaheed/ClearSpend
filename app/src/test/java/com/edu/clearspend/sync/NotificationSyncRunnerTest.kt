package com.edu.clearspend.sync

import com.edu.clearspend.notifications.mapper.NotificationUiMapper
import com.edu.core.domain.usecase.SyncNotificationsUseCase
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.auth.domain.model.SessionState
import com.edu.feature.auth.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationSyncRunnerTest {

    private val auth: AuthRepository = mockk { coEvery { getSessionState() } returns SessionState.ACTIVE }
    private val sync: SyncNotificationsUseCase = mockk { coEvery { this@mockk.invoke() } returns Result.Success(emptyList()) }
    private val mapper: NotificationUiMapper = mockk()
    private val notifier: SystemNotifier = mockk(relaxed = true)
    private val runner = NotificationSyncRunner(auth, sync, mapper, notifier)

    @Test
    fun `Should not sync When signed out`() = runTest {
        coEvery { auth.getSessionState() } returns SessionState.NO_SESSION

        runner.run()

        coVerify(exactly = 0) { sync() }
    }

    @Test
    fun `Should retry When offline`() = runTest {
        coEvery { sync() } returns Result.Error(DataError.NetworkError.NO_INTERNET)

        assertEquals(NotificationSyncRunner.Outcome.RETRY, runner.run())
    }

    @Test
    fun `Should stop When the consent is gone`() = runTest {
        coEvery { sync() } returns Result.Error(DataError.NetworkError.UNAUTHORIZED)

        assertEquals(NotificationSyncRunner.Outcome.DONE, runner.run())
    }
}
