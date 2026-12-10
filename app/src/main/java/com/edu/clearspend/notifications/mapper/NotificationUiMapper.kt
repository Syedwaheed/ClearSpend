package com.edu.clearspend.notifications.mapper

import com.edu.clearspend.notifications.model.NotificationGroupUi
import com.edu.clearspend.notifications.model.NotificationUi
import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.model.NotificationGroup
import com.edu.core.presentation.ui.mapper.UiMapper

interface NotificationUiMapper : UiMapper<AppNotification, NotificationUi>

interface NotificationGroupUiMapper : UiMapper<NotificationGroup, NotificationGroupUi>
