package com.edu.feature.analytics.presentation.di

import com.edu.feature.analytics.presentation.analytics.AnalyticsUiState
import com.edu.feature.analytics.presentation.analytics.AnalyticsViewModel
import com.edu.feature.analytics.presentation.bills.BillsUiState
import com.edu.feature.analytics.presentation.bills.BillsViewModel
import com.edu.feature.analytics.presentation.mapper.AnalyticsContentUiMapper
import com.edu.feature.analytics.presentation.mapper.AnalyticsContentUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.BillsContentUiMapper
import com.edu.feature.analytics.presentation.mapper.BillsContentUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.CategorySliceUiMapper
import com.edu.feature.analytics.presentation.mapper.CategorySliceUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.DirectDebitRowUiMapper
import com.edu.feature.analytics.presentation.mapper.DirectDebitRowUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.MerchantUiMapper
import com.edu.feature.analytics.presentation.mapper.MerchantUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.SpendingPaceUiMapper
import com.edu.feature.analytics.presentation.mapper.SpendingPaceUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.StandingOrderRowUiMapper
import com.edu.feature.analytics.presentation.mapper.StandingOrderRowUiMapperImpl
import com.edu.feature.analytics.presentation.mapper.TrendMonthUiMapper
import com.edu.feature.analytics.presentation.mapper.TrendMonthUiMapperImpl
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Analytics (17/18) and Bills (19/20). The repository and use cases come from :app. */
val analyticsPresentationModule = module {
    factory { AnalyticsUiState() }
    factory { BillsUiState() }

    factory<CategorySliceUiMapper> { CategorySliceUiMapperImpl(amountFormatter = get()) }
    factory<SpendingPaceUiMapper> { SpendingPaceUiMapperImpl(amountFormatter = get(), dateFormatter = get()) }
    factory<TrendMonthUiMapper> { TrendMonthUiMapperImpl(amountFormatter = get(), dateFormatter = get()) }
    factory<MerchantUiMapper> { MerchantUiMapperImpl(amountFormatter = get()) }
    factory<AnalyticsContentUiMapper> {
        AnalyticsContentUiMapperImpl(
            categoryMapper = get(),
            paceMapper = get(),
            trendMapper = get(),
            merchantMapper = get(),
            amountFormatter = get(),
            dateFormatter = get(),
            syncTimeMapper = get(),
        )
    }
    factory<DirectDebitRowUiMapper> { DirectDebitRowUiMapperImpl(amountFormatter = get(), dateFormatter = get()) }
    factory<StandingOrderRowUiMapper> { StandingOrderRowUiMapperImpl(amountFormatter = get(), dateFormatter = get()) }
    factory<BillsContentUiMapper> {
        BillsContentUiMapperImpl(
            directDebitMapper = get(),
            standingOrderMapper = get(),
            amountFormatter = get(),
            syncTimeMapper = get(),
        )
    }

    viewModel {
        AnalyticsViewModel(
            savedStateHandle = get(),
            initialState = get(),
            analyticsRepository = get(),
            getAnalyticsReport = get(),
            contentMapper = get(),
            cacheReads = get(),
        )
    }
    viewModel {
        BillsViewModel(
            savedStateHandle = get(),
            initialState = get(),
            analyticsRepository = get(),
            getBillsOverview = get(),
            contentMapper = get(),
            cacheReads = get(),
        )
    }
}
