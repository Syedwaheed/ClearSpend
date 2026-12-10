package com.edu.feature.analytics.presentation.analytics

import androidx.lifecycle.SavedStateHandle
import com.edu.core.domain.cache.CacheReads
import com.edu.core.domain.cache.NoCacheReads
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.core.presentation.ui.state.MviViewModel
import com.edu.feature.analytics.domain.repository.AnalyticsRepository
import com.edu.feature.analytics.domain.usecase.GetAnalyticsReportUseCase
import com.edu.feature.analytics.presentation.mapper.AnalyticsContentUiMapper
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import java.time.YearMonth

/**
 * Analytics (17/18). The 6-month history lives in [AnalyticsRepository], which
 * fetches it once; this only asks for it again to switch month, so no domain
 * data is held here and it survives process death by being fetched again.
 */
class AnalyticsViewModel(
    savedStateHandle: SavedStateHandle,
    initialState: AnalyticsUiState,
    private val analyticsRepository: AnalyticsRepository,
    private val getAnalyticsReport: GetAnalyticsReportUseCase,
    private val contentMapper: AnalyticsContentUiMapper,
    private val cacheReads: CacheReads = NoCacheReads,
) : MviViewModel<AnalyticsUiState, AnalyticsPartialState, AnalyticsAction>(
    savedStateHandle = savedStateHandle,
    initialState = initialState,
) {

    private val _effect = Channel<AnalyticsEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    init {
        // Skip the initial load after process death unless there was nothing to restore.
        if (!isStateRestored || uiState.value.content == null) onAction(AnalyticsAction.LoadData)
    }

    override fun handleAction(action: AnalyticsAction): Flow<AnalyticsPartialState> = when (action) {
        AnalyticsAction.LoadData, AnalyticsAction.RetryClicked -> reload()
        is AnalyticsAction.MonthSelected -> selectMonth(action.monthKey)
        is AnalyticsAction.CategoryTapped -> flow {
            val focus = action.category.takeIf { it != uiState.value.focusedCategory }
            emit(AnalyticsPartialState.CategoryFocusChanged(focus))
        }
        AnalyticsAction.CategoryFocusCleared -> flowOf(AnalyticsPartialState.CategoryFocusChanged(null))
        AnalyticsAction.BillsClicked -> sendEffect(AnalyticsEffect.NavigateToBills)
        AnalyticsAction.TransactionsClicked -> sendEffect(AnalyticsEffect.NavigateToTransactions)
    }

    override fun reduceUiState(
        previousState: AnalyticsUiState,
        partialState: AnalyticsPartialState,
    ): AnalyticsUiState = when (partialState) {
        AnalyticsPartialState.LoadStarted -> previousState.copy(isLoading = true, hasError = false)
        is AnalyticsPartialState.ReportLoaded -> previousState.copy(
            isLoading = false,
            hasError = false,
            content = partialState.content,
            selectedMonthKey = partialState.content.monthKey,
            // A reload of the same month keeps the focus; another month starts unfocused.
            focusedCategory = previousState.focusedCategory
                .takeIf { partialState.content.monthKey == previousState.selectedMonthKey },
        )
        is AnalyticsPartialState.LoadFailed -> previousState.copy(
            isLoading = false,
            hasError = true,
            content = null,
            selectedMonthKey = partialState.monthKey,
            focusedCategory = null,
        )
        is AnalyticsPartialState.CategoryFocusChanged -> previousState.copy(focusedCategory = partialState.category)
    }

    private fun reload(): Flow<AnalyticsPartialState> = flow {
        emit(AnalyticsPartialState.LoadStarted)
        val monthKey = uiState.value.selectedMonthKey
        cacheReads.read { analyticsRepository.getAnalyticsData(forceRefresh = true) }?.let { data ->
            val report = getAnalyticsReport(data, monthKey?.let(YearMonth::parse))
            emit(AnalyticsPartialState.ReportLoaded(contentMapper.map(report)))
        }
        emitReport(uiState.value.selectedMonthKey, forceRefresh = true)
    }

    private fun selectMonth(monthKey: String): Flow<AnalyticsPartialState> {
        if (monthKey == uiState.value.selectedMonthKey) return emptyFlow()
        return flow { emitReport(monthKey, forceRefresh = false) }
    }

    private suspend fun FlowCollector<AnalyticsPartialState>.emitReport(monthKey: String?, forceRefresh: Boolean) {
        when (val result = analyticsRepository.getAnalyticsData(forceRefresh)) {
            is Result.Success -> {
                val report = getAnalyticsReport(result.data, monthKey?.let(YearMonth::parse))
                emit(AnalyticsPartialState.ReportLoaded(contentMapper.map(report)))
            }
            is Result.Error -> {
                if (result.error == DataError.NetworkError.UNAUTHORIZED) _effect.send(AnalyticsEffect.NavigateToConnectBank)
                emit(AnalyticsPartialState.LoadFailed(monthKey))
            }
        }
    }

    private fun sendEffect(effect: AnalyticsEffect): Flow<AnalyticsPartialState> = flow {
        _effect.send(effect)
    }
}
