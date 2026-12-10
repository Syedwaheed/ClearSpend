package com.edu.feature.analytics.domain.repository

import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.analytics.domain.model.AnalyticsData
import com.edu.feature.analytics.domain.model.RecurringPayments

interface AnalyticsRepository {
    /**
     * Six months of settled transactions for every account, plus direct debits
     * and standing orders. Fetched once and then served from memory, so
     * switching month never refetches; [forceRefresh] (first load, retry)
     * fetches again.
     */
    suspend fun getAnalyticsData(forceRefresh: Boolean): Result<AnalyticsData, DataError>

    /** Direct debits and standing orders only (Bills), always re-read. */
    suspend fun getRecurringPayments(): Result<RecurringPayments, DataError>
}
