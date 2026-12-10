package com.edu.clearspend.settings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.edu.clearspend.R
import com.edu.clearspend.settings.mapper.ProfileUiMapper
import com.edu.clearspend.settings.mapper.ThresholdUiMapper
import com.edu.core.domain.cache.CacheReads
import com.edu.core.domain.cache.NoCacheReads
import com.edu.core.domain.model.NotificationPreferences
import com.edu.core.domain.model.Profile
import com.edu.core.domain.storage.NotificationPreferencesStorage
import com.edu.core.domain.storage.UserPreferencesStorage
import com.edu.core.domain.usecase.GetProfileUseCase
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.presentation.ui.UiText
import com.edu.core.presentation.ui.mapper.mapList
import com.edu.core.presentation.ui.state.MviViewModel
import com.edu.feature.auth.domain.usecase.SignOutUseCase
import com.edu.feature.auth.presentation.biometric.BiometricAvailabilityChecker
import com.edu.feature.auth.presentation.model.BiometricAvailabilityUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    savedStateHandle: SavedStateHandle,
    initialState: SettingsUiState,
    private val getProfile: GetProfileUseCase,
    private val userPreferencesStorage: UserPreferencesStorage,
    private val notificationPreferencesStorage: NotificationPreferencesStorage,
    private val signOut: SignOutUseCase,
    private val biometricAvailability: BiometricAvailabilityChecker,
    private val profileMapper: ProfileUiMapper,
    private val thresholdMapper: ThresholdUiMapper,
    private val cacheReads: CacheReads = NoCacheReads,
) : MviViewModel<SettingsUiState, SettingsPartialState, SettingsAction>(
    savedStateHandle = savedStateHandle,
    initialState = initialState,
) {

    private val _effect = Channel<SettingsEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var profileJob: Job? = null

    init {
        viewModelScope.launch {
            userPreferencesStorage.observeBiometricEnabled().collect { onAction(SettingsAction.BiometricStored(it)) }
        }
        viewModelScope.launch {
            notificationPreferencesStorage.observe().collect { onAction(SettingsAction.PreferencesStored(it)) }
        }
        // A restored profile is kept; one still loading when the process died is not.
        if (!isStateRestored || uiState.value.profile == null) onAction(SettingsAction.ProfileRequested)
    }

    override fun handleAction(action: SettingsAction): Flow<SettingsPartialState> = when (action) {
        SettingsAction.ProfileRequested, SettingsAction.RetryClicked -> loadProfile()
        is SettingsAction.ProfileReceived -> profileReceived(action.result)
        is SettingsAction.BiometricStored -> flow { emit(SettingsPartialState.BiometricChanged(action.enabled)) }
        is SettingsAction.PreferencesStored -> flow { emit(notificationsState(action.preferences)) }
        is SettingsAction.BiometricToggled -> toggleBiometric(action.enabled)
        is SettingsAction.TransactionAlertsToggled -> toggleAlerts(action.enabled) {
            notificationPreferencesStorage.setTransactionAlerts(action.enabled)
        }
        is SettingsAction.BillRemindersToggled -> toggleAlerts(action.enabled) {
            notificationPreferencesStorage.setBillReminders(action.enabled)
        }
        is SettingsAction.LargeAlertsToggled -> toggleAlerts(action.enabled) {
            notificationPreferencesStorage.setLargeTransactionAlerts(action.enabled)
        }
        SettingsAction.ThresholdClicked -> dialog(SettingsDialog.THRESHOLD)
        is SettingsAction.ThresholdSelected -> flow {
            action.value.toBigDecimalOrNull()?.let { notificationPreferencesStorage.setLargeThreshold(it) }
            emit(SettingsPartialState.DialogChanged(null))
        }
        SettingsAction.ConnectedBanksClicked -> send(SettingsEffect.NavigateToAccounts)
        SettingsAction.AddBankClicked -> send(SettingsEffect.NavigateToBankSelection)
        SettingsAction.UnavailableClicked ->
            send(SettingsEffect.ShowMessage(UiText.StringResource(R.string.settings_not_available)))
        SettingsAction.SignOutClicked -> dialog(SettingsDialog.SIGN_OUT)
        SettingsAction.SignOutConfirmed -> flow {
            // A second tap on the closing dialog must not sign out twice.
            if (uiState.value.dialog != SettingsDialog.SIGN_OUT) return@flow
            emit(SettingsPartialState.DialogChanged(null))
            profileJob?.cancel()
            signOut()
            _effect.send(SettingsEffect.NavigateToConnectBank)
        }
        SettingsAction.DeleteAccountClicked -> dialog(SettingsDialog.DELETE_ACCOUNT)
        SettingsAction.DialogDismissed -> dialog(null)
        SettingsAction.BackClicked -> send(SettingsEffect.NavigateBack)
    }

    /** Runs beside the action queue, so the toggles stay responsive while the network is slow. */
    private fun loadProfile(): Flow<SettingsPartialState> = flow {
        emit(SettingsPartialState.ProfileLoading)
        val hasProfile = uiState.value.profile != null
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            if (!hasProfile) {
                cacheReads.read { getProfile() }
                    ?.let { onAction(SettingsAction.ProfileReceived(Result.Success(it))) }
            }
            onAction(SettingsAction.ProfileReceived(getProfile()))
        }
    }

    private fun profileReceived(result: Result<Profile, DataError>): Flow<SettingsPartialState> = flow {
        when (result) {
            is Result.Success -> emit(SettingsPartialState.ProfileLoaded(profileMapper.map(result.data)))
            is Result.Error ->
                if (result.error == DataError.NetworkError.UNAUTHORIZED) {
                    _effect.send(SettingsEffect.NavigateToConnectBank)
                } else {
                    emit(SettingsPartialState.ProfileFailed)
                }
        }
    }

    private fun toggleBiometric(enabled: Boolean): Flow<SettingsPartialState> = flow {
        if (enabled && biometricAvailability.check() == BiometricAvailabilityUi.NONE) {
            _effect.send(SettingsEffect.ShowMessage(UiText.StringResource(R.string.settings_no_screen_lock)))
        } else {
            userPreferencesStorage.setBiometricEnabled(enabled)
        }
    }

    private fun toggleAlerts(enabled: Boolean, save: suspend () -> Unit): Flow<SettingsPartialState> = flow {
        save()
        if (enabled) _effect.send(SettingsEffect.RequestNotificationPermission)
    }

    private fun notificationsState(preferences: NotificationPreferences) = SettingsPartialState.NotificationsChanged(
        transactionAlerts = preferences.transactionAlerts,
        billReminders = preferences.billReminders,
        largeTransactionAlerts = preferences.largeTransactionAlerts,
        threshold = thresholdMapper.map(preferences.largeThreshold),
        thresholdOptions = thresholdMapper.mapList(NotificationPreferences.THRESHOLD_OPTIONS),
    )

    private fun dialog(dialog: SettingsDialog?): Flow<SettingsPartialState> =
        flow { emit(SettingsPartialState.DialogChanged(dialog)) }

    private fun send(effect: SettingsEffect): Flow<SettingsPartialState> = flow { _effect.send(effect) }

    override fun reduceUiState(
        previousState: SettingsUiState,
        partialState: SettingsPartialState,
    ): SettingsUiState = when (partialState) {
        SettingsPartialState.ProfileLoading -> previousState.copy(isProfileLoading = true, hasProfileError = false)
        is SettingsPartialState.ProfileLoaded ->
            previousState.copy(isProfileLoading = false, hasProfileError = false, profile = partialState.profile)
        SettingsPartialState.ProfileFailed ->
            previousState.copy(isProfileLoading = false, hasProfileError = previousState.profile == null)
        is SettingsPartialState.BiometricChanged -> previousState.copy(biometricEnabled = partialState.enabled)
        is SettingsPartialState.NotificationsChanged -> previousState.copy(
            transactionAlerts = partialState.transactionAlerts,
            billReminders = partialState.billReminders,
            largeTransactionAlerts = partialState.largeTransactionAlerts,
            threshold = partialState.threshold,
            thresholdOptions = partialState.thresholdOptions,
        )
        is SettingsPartialState.DialogChanged -> previousState.copy(dialog = partialState.dialog)
    }
}
