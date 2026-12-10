package com.edu.core.domain.repository

import com.edu.core.domain.model.AppNotification
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.EmptyResult
import com.edu.core.domain.util.Result
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    /** Visible notifications, newest first. */
    fun observeNotifications(): Flow<Result<List<AppNotification>, DataError.LocalError>>

    /** Drives the dot on the Home bell. */
    fun observeHasUnread(): Flow<Boolean>

    /** Stores each id once; returns the ones stored now that should be shown. */
    suspend fun record(notifications: List<AppNotification>): Result<List<AppNotification>, DataError.LocalError>

    suspend fun markAllRead(): EmptyResult<DataError.LocalError>

    /** Whether the account's existing history has already been recorded silently. */
    suspend fun hasBaseline(accountId: String): Boolean

    suspend fun saveBaseline(accountId: String)
}
