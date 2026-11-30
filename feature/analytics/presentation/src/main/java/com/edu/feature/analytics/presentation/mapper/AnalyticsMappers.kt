package com.edu.feature.analytics.presentation.mapper

import com.edu.core.presentation.ui.mapper.UiMapper
import com.edu.feature.analytics.domain.model.AnalyticsReport
import com.edu.feature.analytics.domain.model.BillsOverview
import com.edu.feature.analytics.domain.model.CategorySlice
import com.edu.feature.analytics.domain.model.DirectDebitBill
import com.edu.feature.analytics.domain.model.MerchantSpend
import com.edu.feature.analytics.domain.model.SpendingPace
import com.edu.feature.analytics.domain.model.StandingOrderBill
import com.edu.feature.analytics.domain.model.TrendMonth
import com.edu.feature.analytics.presentation.model.AnalyticsContentUi
import com.edu.feature.analytics.presentation.model.BillRowUi
import com.edu.feature.analytics.presentation.model.BillsContentUi
import com.edu.feature.analytics.presentation.model.CategorySliceUi
import com.edu.feature.analytics.presentation.model.MerchantUi
import com.edu.feature.analytics.presentation.model.SpendingPaceUi
import com.edu.feature.analytics.presentation.model.TrendMonthUi

interface AnalyticsContentUiMapper : UiMapper<AnalyticsReport, AnalyticsContentUi>
interface CategorySliceUiMapper : UiMapper<CategorySlice, CategorySliceUi>
interface SpendingPaceUiMapper : UiMapper<SpendingPace, SpendingPaceUi>
interface TrendMonthUiMapper : UiMapper<TrendMonth, TrendMonthUi>
interface MerchantUiMapper : UiMapper<MerchantSpend, MerchantUi>
interface BillsContentUiMapper : UiMapper<BillsOverview, BillsContentUi>
interface DirectDebitRowUiMapper : UiMapper<DirectDebitBill, BillRowUi>
interface StandingOrderRowUiMapper : UiMapper<StandingOrderBill, BillRowUi>
