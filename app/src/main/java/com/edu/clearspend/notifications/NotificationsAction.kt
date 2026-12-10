package com.edu.clearspend.notifications

import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result

sealed interface NotificationsAction {
    /** Internal: the stored notifications changed. */
    data class NotificationsChanged(
        val result: Result<List<AppNotification>, DataError.LocalError>,
    ) : NotificationsAction

    data object RetryClicked : NotificationsAction
    data object BackClicked : NotificationsAction
}
