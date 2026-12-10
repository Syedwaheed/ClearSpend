package com.edu.feature.analytics.presentation.analytics

sealed interface AnalyticsAction {
    data object LoadData : AnalyticsAction
    data object RetryClicked : AnalyticsAction

    /** A switcher arrow or a column of the 6-month chart. */
    data class MonthSelected(val monthKey: String) : AnalyticsAction

    /** A donut segment or a category row; tapping the focused one clears it. */
    data class CategoryTapped(val category: String) : AnalyticsAction

    /** A tap on the donut outside its segments. */
    data object CategoryFocusCleared : AnalyticsAction

    data object BillsClicked : AnalyticsAction

    /** "See all" under Top merchants, or the Everyday tile. */
    data object TransactionsClicked : AnalyticsAction
}
