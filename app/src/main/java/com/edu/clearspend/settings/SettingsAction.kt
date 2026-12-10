package com.edu.clearspend.settings

import com.edu.core.domain.model.NotificationPreferences
import com.edu.core.domain.model.Profile
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result

sealed interface SettingsAction {
    /** Internal: results of the profile load and of the stored preferences. */
    data object ProfileRequested : SettingsAction
    data class ProfileReceived(val result: Result<Profile, DataError>) : SettingsAction
    data class BiometricStored(val enabled: Boolean) : SettingsAction
    data class PreferencesStored(val preferences: NotificationPreferences) : SettingsAction

    data object RetryClicked : SettingsAction
    data class BiometricToggled(val enabled: Boolean) : SettingsAction
    data class TransactionAlertsToggled(val enabled: Boolean) : SettingsAction
    data class BillRemindersToggled(val enabled: Boolean) : SettingsAction
    data class LargeAlertsToggled(val enabled: Boolean) : SettingsAction
    data object ThresholdClicked : SettingsAction
    data class ThresholdSelected(val value: String) : SettingsAction
    data object ConnectedBanksClicked : SettingsAction
    data object AddBankClicked : SettingsAction
    /** A row whose feature does not exist yet. */
    data object UnavailableClicked : SettingsAction
    data object SignOutClicked : SettingsAction
    data object SignOutConfirmed : SettingsAction
    data object DeleteAccountClicked : SettingsAction
    data object DialogDismissed : SettingsAction
    data object BackClicked : SettingsAction
}
