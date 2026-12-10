package com.edu.feature.auth.domain.usecase

import com.edu.core.domain.storage.UserPreferencesStorage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class ShouldRelockUseCaseTest {

    private val preferences: UserPreferencesStorage = mockk {
        every { observeBiometricEnabled() } returns flowOf(true)
    }
    private val shouldRelock = ShouldRelockUseCase(preferences, Duration.ofMinutes(5))

    @Test
    fun `Should relock At the timeout`() = runTest {
        assertEquals(true, shouldRelock(0L, 300_000L))
    }

    @Test
    fun `Should not relock Before the timeout`() = runTest {
        assertEquals(false, shouldRelock(0L, 299_999L))
    }

    @Test
    fun `Should not relock When biometric login is off`() = runTest {
        every { preferences.observeBiometricEnabled() } returns flowOf(false)

        assertEquals(false, shouldRelock(0L, 900_000L))
    }
}
