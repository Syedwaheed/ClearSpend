package com.edu.clearspend.notifications

sealed interface NotificationsEffect {
    data object NavigateBack : NotificationsEffect
    data object RequestPermission : NotificationsEffect
}
