package com.edu.feature.analytics.presentation.bills

import android.os.Parcelable
import com.edu.feature.analytics.presentation.model.BillsContentUi
import com.edu.feature.analytics.presentation.model.BillsTabContentUi
import com.edu.feature.analytics.presentation.model.BillsTabUi
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize

@Parcelize
data class BillsUiState(
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    val selectedTab: BillsTabUi = BillsTabUi.DIRECT_DEBITS,
    val content: BillsContentUi? = null,
) : Parcelable {

    /** Null while loading, or when the selected list could not be loaded. */
    @IgnoredOnParcel
    val tabContent: BillsTabContentUi? = when (selectedTab) {
        BillsTabUi.DIRECT_DEBITS -> content?.directDebits
        BillsTabUi.STANDING_ORDERS -> content?.standingOrders
    }
}
