package com.edu.clearspend.sync

import com.edu.clearspend.notifications.mapper.NotificationUiMapper
import com.edu.core.domain.usecase.SyncNotificationsUseCase
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.presentation.ui.mapper.mapList
import com.edu.feature.auth.domain.model.SessionState
import com.edu.feature.auth.domain.repository.AuthRepository

/** One background run, free of WorkManager types so it is unit-testable. */
class NotificationSyncRunner(
    private val authRepository: AuthRepository,
    private val syncNotifications: SyncNotificationsUseCase,
    private val mapper: NotificationUiMapper,
    private val notifier: SystemNotifier,
) {
    enum class Outcome { DONE, RETRY }

    suspend fun run(): Outcome {
        if (authRepository.getSessionState() == SessionState.NO_SESSION) return Outcome.DONE
        return when (val result = syncNotifications()) {
            is Result.Success -> {
                notifier.show(mapper.mapList(result.data))
                Outcome.DONE
            }
            // The consent is gone; the next screen the user opens sends them to Connect Bank.
            is Result.Error ->
                if (result.error == DataError.NetworkError.UNAUTHORIZED) Outcome.DONE else Outcome.RETRY
        }
    }
}
