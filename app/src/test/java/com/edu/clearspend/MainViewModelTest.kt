package com.edu.clearspend

import androidx.lifecycle.SavedStateHandle
import com.edu.clearspend.deeplink.PendingAuthRedirect
import com.edu.clearspend.util.MainDispatcherRule
import com.edu.core.domain.storage.UserPreferencesStorage
import com.edu.feature.auth.domain.usecase.ShouldRelockUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val redirect = PendingAuthRedirect("code", "state", null)

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val preferences: UserPreferencesStorage = mockk {
        every { observeBiometricEnabled() } returns flowOf(true)
    }

    private fun viewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        MainViewModel(savedStateHandle, ShouldRelockUseCase(preferences))

    @Test
    fun `Should hold a received redirect`() {
        val viewModel = viewModel()

        viewModel.onRedirectReceived(redirect)

        assertEquals(redirect, viewModel.pendingRedirect.value)
    }

    @Test
    fun `Should drop the redirect once consumed`() {
        val viewModel = viewModel()
        viewModel.onRedirectReceived(redirect)

        viewModel.onRedirectConsumed()

        assertNull(viewModel.pendingRedirect.value)
    }

    @Test
    fun `Should restore a pending redirect After process death`() {
        val viewModel = viewModel(SavedStateHandle(mapOf("pending_auth_redirect" to redirect)))

        assertEquals(redirect, viewModel.pendingRedirect.value)
    }

    @Test
    fun `Should require the lock When back after five minutes`() = runTest {
        val viewModel = viewModel()
        viewModel.onBackgrounded(1_000L)

        viewModel.onForegrounded(1_000L + 5 * 60_000L)
        advanceUntilIdle()

        assertEquals(LockState.LOCK_REQUIRED, viewModel.lockState.value)
    }

    @Test
    fun `Should stay unlocked When back before five minutes`() = runTest {
        val viewModel = viewModel()
        viewModel.onBackgrounded(1_000L)

        viewModel.onForegrounded(1_000L + 5 * 60_000L - 1)
        advanceUntilIdle()

        assertEquals(LockState.UNLOCKED, viewModel.lockState.value)
    }

    @Test
    fun `Should stay unlocked When biometric login is off`() = runTest {
        every { preferences.observeBiometricEnabled() } returns flowOf(false)
        val viewModel = viewModel()
        viewModel.onBackgrounded(0L)

        viewModel.onForegrounded(60 * 60_000L)
        advanceUntilIdle()

        assertEquals(LockState.UNLOCKED, viewModel.lockState.value)
    }

    @Test
    fun `Should still lock When the process was killed in the background`() = runTest {
        val viewModel = viewModel(SavedStateHandle(mapOf("backgrounded_at" to 0L)))

        viewModel.onForegrounded(60 * 60_000L)
        advanceUntilIdle()

        assertEquals(LockState.LOCK_REQUIRED, viewModel.lockState.value)
    }
}
