package com.edu.feature.analytics.presentation.bills

sealed interface BillsEffect {
    /** 401 after a failed refresh: consent expired (DESIGN_SPEC §7). */
    data object NavigateToConnectBank : BillsEffect
}
