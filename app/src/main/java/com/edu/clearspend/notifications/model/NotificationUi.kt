package com.edu.clearspend.notifications.model

import android.os.Parcelable
import com.edu.core.domain.model.NotificationPeriod
import kotlinx.parcelize.Parcelize

/** Dot colour of a row: money out, money in, a payment you sent, something due. */
enum class NotificationTone { DEBIT, CREDIT, PAYMENT, DUE }

@Parcelize
data class NotificationUi(
    val id: String,
    val tone: NotificationTone,
    val message: String,
    val timeLabel: String,
    val isUnread: Boolean,
) : Parcelable

@Parcelize
data class NotificationGroupUi(
    val period: NotificationPeriod,
    val items: List<NotificationUi>,
) : Parcelable
