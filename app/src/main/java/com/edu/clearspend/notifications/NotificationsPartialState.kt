package com.edu.clearspend.notifications

import com.edu.clearspend.notifications.model.NotificationGroupUi

sealed interface NotificationsPartialState {
    data object Loading : NotificationsPartialState
    data class GroupsLoaded(val groups: List<NotificationGroupUi>) : NotificationsPartialState
    data object LoadFailed : NotificationsPartialState
}
