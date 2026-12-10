package com.edu.clearspend.settings

import android.os.Parcelable
import com.edu.clearspend.settings.model.ProfileUi
import com.edu.clearspend.settings.model.ThresholdUi
import kotlinx.parcelize.Parcelize

enum class SettingsDialog { SIGN_OUT, THRESHOLD, DELETE_ACCOUNT }

@Parcelize
data class SettingsUiState(
    val isProfileLoading: Boolean = false,
    val hasProfileError: Boolean = false,
    val profile: ProfileUi? = null,
    val biometricEnabled: Boolean = false,
    val transactionAlerts: Boolean = true,
    val billReminders: Boolean = true,
    val largeTransactionAlerts: Boolean = false,
    val threshold: ThresholdUi? = null,
    val thresholdOptions: List<ThresholdUi> = emptyList(),
    val dialog: SettingsDialog? = null,
) : Parcelable
