package com.edu.feature.analytics.presentation.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/** Which way a change points; decides its colour. */
enum class ChangeToneUi { UP, DOWN, NEUTRAL }

@Parcelize
data class AnalyticsHeroUi(
    val title: String,
    val formattedSaved: String,
    val savingsRateLabel: String,
    /** "Spending ↓ 16% vs May"; null when there is nothing to compare with. */
    val changeLabel: String?,
    val changeTone: ChangeToneUi,
    val formattedMoneyIn: String,
    val formattedMoneyOut: String,
    val moneyInFraction: Float,
    val moneyOutFraction: Float,
) : Parcelable

@Parcelize
data class AnalyticsInsightUi(
    val title: String,
    val detail: String,
) : Parcelable

@Parcelize
data class CategorySliceUi(
    val name: String,
    val formattedAmount: String,
    val fraction: Float,
    val percentLabel: String,
    val changeLabel: String,
    val changeTone: ChangeToneUi,
    val colorArgb: Int,
    /** Donut centre when this category is focused: "24% of spending". */
    val focusCaption: String,
    val contentDescription: String,
) : Parcelable

@Parcelize
data class CategoryDonutUi(
    val formattedTotal: String,
    val countLabel: String,
    val emptyMessage: String,
    val contentDescription: String,
) : Parcelable

@Parcelize
data class SpendingPaceUi(
    val summary: String,
    val monthLabel: String,
    /** Null when there is no previous line. */
    val previousMonthLabel: String?,
    /** Cumulative spend per day, each 0..1 of the chart height. */
    val points: List<Float>,
    val previousPoints: List<Float>,
    val axisDays: Int,
    val axisLabels: List<String>,
    val contentDescription: String,
) : Parcelable

@Parcelize
data class TrendMonthUi(
    /** "2026-06". */
    val monthKey: String,
    val label: String,
    val netLabel: String,
    val inFraction: Float,
    val outFraction: Float,
    val isSelected: Boolean,
    val contentDescription: String,
) : Parcelable

@Parcelize
data class BillsVsEverydayUi(
    val formattedBills: String,
    val billsCaption: String,
    val formattedEveryday: String,
    val perDayLabel: String,
    val billsFraction: Float,
    val hasSpending: Boolean,
    val contentDescription: String,
) : Parcelable

@Parcelize
data class MerchantUi(
    val name: String,
    val initial: String,
    val formattedAmount: String,
    val countLabel: String,
    val fraction: Float,
    val colorArgb: Int,
) : Parcelable

/** Screens 17/18 for one month. */
@Parcelize
data class AnalyticsContentUi(
    /** No transactions anywhere in the six months. */
    val isEmpty: Boolean,
    /** "2026-06". */
    val monthKey: String,
    /** "Jun 2026" in the month switcher. */
    val monthLabel: String,
    val earlierMonthKey: String?,
    val laterMonthKey: String?,
    val hero: AnalyticsHeroUi,
    val insight: AnalyticsInsightUi?,
    val donut: CategoryDonutUi,
    val categories: List<CategorySliceUi>,
    val pace: SpendingPaceUi,
    val trend: List<TrendMonthUi>,
    val billsVsEveryday: BillsVsEverydayUi,
    val merchants: List<MerchantUi>,
    val merchantsEmptyMessage: String,
    val isIncomplete: Boolean,
    val offlineSyncTime: String?,
) : Parcelable
