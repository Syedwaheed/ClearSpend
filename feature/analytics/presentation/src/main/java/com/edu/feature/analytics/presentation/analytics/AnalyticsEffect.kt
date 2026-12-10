package com.edu.feature.analytics.presentation.analytics

sealed interface AnalyticsEffect {
    data object NavigateToBills : AnalyticsEffect
    data object NavigateToTransactions : AnalyticsEffect

    /** 401 after a failed refresh: consent expired (DESIGN_SPEC §7). */
    data object NavigateToConnectBank : AnalyticsEffect
}
