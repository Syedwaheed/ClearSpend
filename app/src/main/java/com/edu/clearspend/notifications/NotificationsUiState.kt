package com.edu.clearspend.notifications

import android.os.Parcelable
import com.edu.clearspend.notifications.model.NotificationGroupUi
import kotlinx.parcelize.Parcelize

@Parcelize
data class NotificationsUiState(
    val hasLoaded: Boolean = false,
    val groups: List<NotificationGroupUi> = emptyList(),
    val hasError: Boolean = false,
) : Parcelable
