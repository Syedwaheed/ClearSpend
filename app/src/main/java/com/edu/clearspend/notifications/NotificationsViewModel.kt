package com.edu.clearspend.notifications

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.edu.clearspend.notifications.mapper.NotificationGroupUiMapper
import com.edu.core.domain.repository.NotificationRepository
import com.edu.core.domain.usecase.GroupNotificationsUseCase
import com.edu.core.domain.util.Result
import com.edu.core.presentation.ui.mapper.mapList
import com.edu.core.presentation.ui.state.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class NotificationsViewModel(
    savedStateHandle: SavedStateHandle,
    initialState: NotificationsUiState,
    private val notificationRepository: NotificationRepository,
    private val groupNotifications: GroupNotificationsUseCase,
    private val groupMapper: NotificationGroupUiMapper,
) : MviViewModel<NotificationsUiState, NotificationsPartialState, NotificationsAction>(
    savedStateHandle = savedStateHandle,
    initialState = initialState,
) {

    private val _effect = Channel<NotificationsEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var observation: Job? = null

    init {
        // A live local source, so it is observed even when state was restored.
        observe()
        if (!isStateRestored) _effect.trySend(NotificationsEffect.RequestPermission)
    }

    private fun observe() {
        observation?.cancel()
        observation = viewModelScope.launch {
            notificationRepository.observeNotifications()
                .collect { onAction(NotificationsAction.NotificationsChanged(it)) }
        }
    }

    override fun handleAction(action: NotificationsAction): Flow<NotificationsPartialState> = when (action) {
        is NotificationsAction.NotificationsChanged -> flow {
            when (val result = action.result) {
                is Result.Success -> {
                    emit(NotificationsPartialState.GroupsLoaded(groupMapper.mapList(groupNotifications(result.data))))
                    // Seeing the list reads it, which clears the dot on the Home bell.
                    if (result.data.any { !it.isRead }) notificationRepository.markAllRead()
                }
                is Result.Error -> emit(NotificationsPartialState.LoadFailed)
            }
        }
        NotificationsAction.RetryClicked -> flow {
            emit(NotificationsPartialState.Loading)
            observe()
        }
        NotificationsAction.BackClicked -> flow { _effect.send(NotificationsEffect.NavigateBack) }
    }

    override fun reduceUiState(
        previousState: NotificationsUiState,
        partialState: NotificationsPartialState,
    ): NotificationsUiState = when (partialState) {
        NotificationsPartialState.Loading -> NotificationsUiState()
        is NotificationsPartialState.GroupsLoaded ->
            previousState.copy(hasLoaded = true, groups = partialState.groups, hasError = false)
        NotificationsPartialState.LoadFailed -> previousState.copy(hasError = true)
    }
}
