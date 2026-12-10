package com.edu.clearspend.settings

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.edu.clearspend.settings.mapper.ProfileUiMapper
import com.edu.clearspend.settings.mapper.ThresholdUiMapper
import com.edu.clearspend.settings.model.ProfileUi
import com.edu.clearspend.settings.model.ThresholdUi
import com.edu.clearspend.util.MainDispatcherRule
import com.edu.core.domain.model.NotificationPreferences
import com.edu.core.domain.model.Profile
import com.edu.core.domain.storage.NotificationPreferencesStorage
import com.edu.core.domain.storage.UserPreferencesStorage
import com.edu.core.domain.usecase.GetProfileUseCase
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.auth.domain.usecase.SignOutUseCase
import com.edu.feature.auth.presentation.biometric.BiometricAvailabilityChecker
import com.edu.feature.auth.presentation.model.BiometricAvailabilityUi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profileUi = ProfileUi("J", "Jane", "j@x.test", "Jan 2025", 1, null)
    private val getProfile: GetProfileUseCase = mockk {
        coEvery { this@mockk.invoke() } returns Result.Success(Profile("Jane", null, null, null, null as Instant?))
    }
    private val biometric = MutableStateFlow(false)
    private val userPreferences: UserPreferencesStorage = mockk(relaxUnitFun = true) {
        every { observeBiometricEnabled() } returns biometric
    }
    private val preferences = MutableStateFlow(NotificationPreferences())
    private val notificationPreferences: NotificationPreferencesStorage = mockk(relaxUnitFun = true) {
        every { observe() } returns preferences
    }
    private val signOut: SignOutUseCase = mockk(relaxed = true)
    private var availability = BiometricAvailabilityUi.BIOMETRIC_READY

    private fun createViewModel(initialState: SettingsUiState = SettingsUiState()) = SettingsViewModel(
        savedStateHandle = SavedStateHandle(),
        initialState = initialState,
        getProfile = getProfile,
        userPreferencesStorage = userPreferences,
        notificationPreferencesStorage = notificationPreferences,
        signOut = signOut,
        biometricAvailability = BiometricAvailabilityChecker { availability },
        profileMapper = object : ProfileUiMapper {
            override fun map(domain: Profile) = profileUi
        },
        thresholdMapper = object : ThresholdUiMapper {
            override fun map(domain: BigDecimal) = ThresholdUi(domain.toPlainString(), "£$domain")
        },
    )

    @Test
    fun `Should show the profile When it loads`() = runTest {
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertEquals(profileUi, viewModel.uiState.value.profile)
    }

    @Test
    fun `Should show the profile error When the load fails`() = runTest {
        coEvery { getProfile() } returns Result.Error(DataError.NetworkError.NO_INTERNET)
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasProfileError)
    }

    @Test
    fun `Should go to Connect Bank When the consent is gone`() = runTest {
        coEvery { getProfile() } returns Result.Error(DataError.NetworkError.UNAUTHORIZED)
        val viewModel = createViewModel()

        viewModel.effect.test { assertEquals(SettingsEffect.NavigateToConnectBank, awaitItem()) }
    }

    @Test
    fun `Should reflect the stored notification toggles`() = runTest {
        preferences.value = NotificationPreferences(billReminders = false)
        val viewModel = createViewModel()

        advanceUntilIdle()

        assertEquals(false, viewModel.uiState.value.billReminders)
    }

    @Test
    fun `Should store biometric login When the phone can lock`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SettingsAction.BiometricToggled(true))
        advanceUntilIdle()

        coVerify(exactly = 1) { userPreferences.setBiometricEnabled(true) }
    }

    @Test
    fun `Should not enable biometric login Without a screen lock`() = runTest {
        availability = BiometricAvailabilityUi.NONE
        val viewModel = createViewModel()

        viewModel.onAction(SettingsAction.BiometricToggled(true))
        advanceUntilIdle()

        coVerify(exactly = 0) { userPreferences.setBiometricEnabled(any()) }
    }

    @Test
    fun `Should store the chosen threshold`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SettingsAction.ThresholdSelected("250"))
        advanceUntilIdle()

        coVerify(exactly = 1) { notificationPreferences.setLargeThreshold(BigDecimal("250")) }
    }

    @Test
    fun `Should ask before signing out`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SettingsAction.SignOutClicked)
        advanceUntilIdle()

        assertEquals(SettingsDialog.SIGN_OUT, viewModel.uiState.value.dialog)
    }

    @Test
    fun `Should sign out once When confirmed twice`() = runTest {
        val viewModel = createViewModel(SettingsUiState(dialog = SettingsDialog.SIGN_OUT))

        viewModel.onAction(SettingsAction.SignOutConfirmed)
        viewModel.onAction(SettingsAction.SignOutConfirmed)
        advanceUntilIdle()

        coVerify(exactly = 1) { signOut() }
    }
}
