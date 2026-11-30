package com.edu.feature.analytics.presentation.bills

import com.edu.feature.analytics.presentation.model.BillsTabUi

sealed interface BillsAction {
    data object LoadData : BillsAction
    data object RetryClicked : BillsAction
    data class TabSelected(val tab: BillsTabUi) : BillsAction
}
