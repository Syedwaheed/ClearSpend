package com.edu.feature.analytics.presentation.bills

import androidx.lifecycle.SavedStateHandle
import com.edu.core.domain.cache.CacheReads
import com.edu.core.domain.cache.NoCacheReads
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.presentation.ui.state.MviViewModel
import com.edu.feature.analytics.domain.repository.AnalyticsRepository
import com.edu.feature.analytics.domain.usecase.GetBillsOverviewUseCase
import com.edu.feature.analytics.presentation.mapper.BillsContentUiMapper
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow

/** Bills & Subscriptions (19/20). */
class BillsViewModel(
    savedStateHandle: SavedStateHandle,
    initialState: BillsUiState,
    private val analyticsRepository: AnalyticsRepository,
    private val getBillsOverview: GetBillsOverviewUseCase,
    private val contentMapper: BillsContentUiMapper,
    private val cacheReads: CacheReads = NoCacheReads,
) : MviViewModel<BillsUiState, BillsPartialState, BillsAction>(
    savedStateHandle = savedStateHandle,
    initialState = initialState,
) {

    private val _effect = Channel<BillsEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    init {
        // Skip the initial load after process death unless there was nothing to restore.
        if (!isStateRestored || uiState.value.content == null) onAction(BillsAction.LoadData)
    }

    override fun handleAction(action: BillsAction): Flow<BillsPartialState> = when (action) {
        BillsAction.LoadData, BillsAction.RetryClicked -> load()
        is BillsAction.TabSelected -> flowOf(BillsPartialState.TabChanged(action.tab))
    }

    override fun reduceUiState(previousState: BillsUiState, partialState: BillsPartialState): BillsUiState =
        when (partialState) {
            BillsPartialState.LoadStarted -> previousState.copy(isLoading = true, hasError = false, content = null)
            is BillsPartialState.BillsLoaded -> previousState.copy(isLoading = false, hasError = false, content = partialState.content)
            BillsPartialState.LoadFailed -> previousState.copy(isLoading = false, hasError = true)
            is BillsPartialState.TabChanged -> previousState.copy(selectedTab = partialState.tab)
        }

    private fun load(): Flow<BillsPartialState> = flow {
        emit(BillsPartialState.LoadStarted)
        cacheReads.read { analyticsRepository.getRecurringPayments() }
            ?.let { emit(BillsPartialState.BillsLoaded(contentMapper.map(getBillsOverview(it)))) }
        when (val result = analyticsRepository.getRecurringPayments()) {
            is Result.Success -> emit(BillsPartialState.BillsLoaded(contentMapper.map(getBillsOverview(result.data))))
            is Result.Error -> {
                if (result.error == DataError.NetworkError.UNAUTHORIZED) _effect.send(BillsEffect.NavigateToConnectBank)
                emit(BillsPartialState.LoadFailed)
            }
        }
    }
}
