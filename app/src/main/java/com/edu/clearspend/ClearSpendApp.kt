package com.edu.clearspend

import android.app.Application
import com.edu.clearspend.di.appModule
import com.edu.clearspend.di.useFakePayments
import com.edu.core.database.di.databaseModule
import com.edu.core.network.di.networkModule
import com.edu.core.presentation.ui.di.coreUiModule
import com.edu.feature.accounts.data.di.accountsDataModule
import com.edu.feature.accounts.presentation.di.accountsPresentationModule
import com.edu.feature.analytics.presentation.di.analyticsPresentationModule
import com.edu.feature.auth.data.di.authDataModule
import com.edu.feature.auth.presentation.di.authPresentationModule
import com.edu.feature.dashboard.data.di.dashboardDataModule
import com.edu.feature.dashboard.presentation.di.dashboardPresentationModule
import com.edu.feature.payments.data.di.paymentsDataModule
import com.edu.feature.payments.data.remote.BackendPaymentsApi
import com.edu.feature.payments.presentation.di.paymentsPresentationModule
import com.edu.feature.payments.presentation.sdk.TrueLayerPaymentsSdk
import com.edu.feature.transactions.data.di.transactionsDataModule
import com.edu.feature.transactions.presentation.di.transactionsPresentationModule
import com.edu.feature.wallet.data.di.walletDataModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import timber.log.Timber

class ClearSpendApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        startKoin {
            androidContext(this@ClearSpendApp)
            workManagerFactory()
            modules(
                appModule,
                networkModule,
                coreUiModule,
                authDataModule,
                authPresentationModule,
                databaseModule,
                accountsDataModule,
                transactionsDataModule,
                dashboardDataModule,
                dashboardPresentationModule,
                accountsPresentationModule,
                transactionsPresentationModule,
                paymentsDataModule,
                walletDataModule,
                paymentsPresentationModule,
                analyticsPresentationModule,
            )
        }
        TrueLayerPaymentsSdk.initialise(this, sandbox = BuildConfig.TRUELAYER_SANDBOX)
        warmUpPaymentsBackend()
    }

    /**
     * The payments backend sleeps when idle and can take ~50s to answer the first call
     * (android-integration.md), so ping `/health` at launch. The result is ignored: this
     * only wakes it, and failures never block the app.
     */
    private fun warmUpPaymentsBackend() {
        if (useFakePayments(BuildConfig.DEBUG, BuildConfig.BACKEND_API_KEY)) return
        val api = GlobalContext.get().get<BackendPaymentsApi>()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { api.ping() }
    }
}
