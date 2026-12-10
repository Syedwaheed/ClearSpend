package com.edu.clearspend.settings

import com.edu.clearspend.settings.model.ProfileUi
import com.edu.clearspend.settings.model.ThresholdUi

sealed interface SettingsPartialState {
    data object ProfileLoading : SettingsPartialState
    data class ProfileLoaded(val profile: ProfileUi) : SettingsPartialState
    data object ProfileFailed : SettingsPartialState
    data class BiometricChanged(val enabled: Boolean) : SettingsPartialState
    data class NotificationsChanged(
        val transactionAlerts: Boolean,
        val billReminders: Boolean,
        val largeTransactionAlerts: Boolean,
        val threshold: ThresholdUi,
        val thresholdOptions: List<ThresholdUi>,
    ) : SettingsPartialState
    data class DialogChanged(val dialog: SettingsDialog?) : SettingsPartialState
}
