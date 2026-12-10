package com.edu.clearspend.settings

import com.edu.core.presentation.ui.UiText

sealed interface SettingsEffect {
    data object NavigateBack : SettingsEffect
    data object NavigateToAccounts : SettingsEffect
    data object NavigateToBankSelection : SettingsEffect
    data object NavigateToConnectBank : SettingsEffect
    data object RequestNotificationPermission : SettingsEffect
    data class ShowMessage(val message: UiText) : SettingsEffect
}
