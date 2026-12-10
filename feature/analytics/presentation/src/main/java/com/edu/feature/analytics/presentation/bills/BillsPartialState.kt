package com.edu.feature.analytics.presentation.bills

import com.edu.feature.analytics.presentation.model.BillsContentUi
import com.edu.feature.analytics.presentation.model.BillsTabUi

sealed interface BillsPartialState {
    data object LoadStarted : BillsPartialState
    data class BillsLoaded(val content: BillsContentUi) : BillsPartialState
    data object LoadFailed : BillsPartialState
    data class TabChanged(val tab: BillsTabUi) : BillsPartialState
}
