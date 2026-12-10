package com.edu.feature.analytics.presentation.analytics

import com.edu.feature.analytics.presentation.model.AnalyticsContentUi

sealed interface AnalyticsPartialState {
    data object LoadStarted : AnalyticsPartialState

    /** A month's report is ready (first load or month switch). */
    data class ReportLoaded(val content: AnalyticsContentUi) : AnalyticsPartialState

    /** [monthKey] is what was asked for, so "Try again" loads that month. */
    data class LoadFailed(val monthKey: String?) : AnalyticsPartialState

    data class CategoryFocusChanged(val category: String?) : AnalyticsPartialState
}
