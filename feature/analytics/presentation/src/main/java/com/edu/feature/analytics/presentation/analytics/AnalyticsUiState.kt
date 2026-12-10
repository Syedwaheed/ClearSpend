package com.edu.feature.analytics.presentation.analytics

import android.os.Parcelable
import com.edu.feature.analytics.presentation.model.AnalyticsContentUi
import com.edu.feature.analytics.presentation.model.CategorySliceUi
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize

@Parcelize
data class AnalyticsUiState(
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    /** "2026-06"; null = the current month. */
    val selectedMonthKey: String? = null,
    /** The category tapped in the donut or list (screen 18); null = none. */
    val focusedCategory: String? = null,
    val content: AnalyticsContentUi? = null,
) : Parcelable {

    @IgnoredOnParcel
    val focusedSlice: CategorySliceUi? = content?.categories?.firstOrNull { it.name == focusedCategory }
}
