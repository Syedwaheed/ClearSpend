package com.edu.clearspend.di

import com.edu.clearspend.notifications.NotificationsUiState
import com.edu.clearspend.notifications.NotificationsViewModel
import com.edu.clearspend.notifications.mapper.NotificationGroupUiMapper
import com.edu.clearspend.notifications.mapper.NotificationGroupUiMapperImpl
import com.edu.clearspend.notifications.mapper.NotificationUiMapper
import com.edu.clearspend.notifications.mapper.NotificationUiMapperImpl
import com.edu.clearspend.settings.SettingsUiState
import com.edu.clearspend.settings.SettingsViewModel
import com.edu.clearspend.settings.mapper.ProfileUiMapper
import com.edu.clearspend.settings.mapper.ProfileUiMapperImpl
import com.edu.clearspend.settings.mapper.ThresholdUiMapper
import com.edu.clearspend.settings.mapper.ThresholdUiMapperImpl
import com.edu.clearspend.sync.AndroidSystemNotifier
import com.edu.clearspend.sync.NotificationSyncRunner
import com.edu.clearspend.sync.NotificationSyncScheduler
import com.edu.clearspend.sync.NotificationSyncWorker
import com.edu.clearspend.sync.SystemNotifier
import com.edu.clearspend.sync.WorkManagerSyncScheduler
import com.edu.core.data.repository.NotificationRepositoryImpl
import com.edu.core.data.repository.TrackedPaymentRepositoryImpl
import com.edu.core.data.storage.DataStoreNotificationPreferencesStorage
import com.edu.core.data.storage.DataStoreUserDataCache
import com.edu.core.database.RoomUserDataCache
import com.edu.core.domain.cache.CacheReads
import com.edu.core.domain.cache.RoomCacheReads
import com.edu.core.domain.repository.NotificationRepository
import com.edu.core.domain.repository.PaymentStatusLookup
import com.edu.core.domain.repository.TrackedPaymentRepository
import com.edu.core.domain.storage.NotificationPreferencesStorage
import com.edu.core.domain.usecase.GetProfileUseCase
import com.edu.core.domain.usecase.GroupNotificationsUseCase
import com.edu.core.domain.usecase.SyncNotificationsUseCase
import com.edu.feature.auth.domain.usecase.ShouldRelockUseCase
import com.edu.feature.auth.domain.usecase.SignOutUseCase
import com.edu.feature.payments.data.repository.PaymentStatusLookupImpl
import org.koin.androidx.workmanager.dsl.worker
import org.koin.dsl.bind
import java.util.Locale
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.edu.clearspend.BuildConfig
import com.edu.clearspend.MainViewModel
import com.edu.clearspend.splash.SplashUiState
import com.edu.clearspend.splash.SplashViewModel
import com.edu.core.data.storage.DataStoreSyncStatusStorage
import com.edu.core.data.storage.DataStoreUserPreferencesStorage
import com.edu.core.data.storage.EncryptedDataStoreSecureStorage
import com.edu.core.domain.repository.AccountRepository
import com.edu.core.domain.repository.BalanceRepository
import com.edu.core.domain.repository.CardRepository
import com.edu.core.domain.repository.DirectDebitRepository
import com.edu.core.domain.repository.StandingOrderRepository
import com.edu.core.domain.repository.TransactionRepository
import com.edu.core.domain.repository.UserInfoRepository
import com.edu.core.domain.storage.SecureDataStorage
import com.edu.core.domain.storage.SyncStatusStorage
import com.edu.core.domain.storage.UserPreferencesStorage
import com.edu.core.domain.usecase.GetAccountsWithBalancesUseCase
import com.edu.core.domain.usecase.GetCardSummariesUseCase
import com.edu.core.domain.usecase.GetCardUtilisationUseCase
import com.edu.core.domain.usecase.GetNextPaymentDateUseCase
import com.edu.feature.analytics.data.repository.AnalyticsRepositoryImpl
import com.edu.feature.analytics.domain.repository.AnalyticsRepository
import com.edu.feature.analytics.domain.usecase.GetAnalyticsMonthsUseCase
import com.edu.feature.analytics.domain.usecase.GetAnalyticsReportUseCase
import com.edu.feature.analytics.domain.usecase.GetBillsOverviewUseCase
import com.edu.feature.analytics.domain.usecase.GetBillsVsEverydayUseCase
import com.edu.feature.analytics.domain.usecase.GetCashFlowBarsUseCase
import com.edu.feature.analytics.domain.usecase.GetCategoryBreakdownUseCase
import com.edu.feature.analytics.domain.usecase.GetCategoryInsightUseCase
import com.edu.feature.analytics.domain.usecase.GetMonthTotalsUseCase
import com.edu.feature.analytics.domain.usecase.GetMonthlyTrendUseCase
import com.edu.feature.analytics.domain.usecase.GetSavingsUseCase
import com.edu.feature.analytics.domain.usecase.GetSpendingChangeUseCase
import com.edu.feature.analytics.domain.usecase.GetSpendingPaceUseCase
import com.edu.feature.analytics.domain.usecase.GetTopMerchantsUseCase
import com.edu.feature.analytics.domain.usecase.NormaliseToMonthlyUseCase
import com.edu.feature.accounts.data.repository.AccountRepositoryImpl
import com.edu.feature.accounts.data.repository.BalanceRepositoryImpl
import com.edu.feature.accounts.data.repository.CardRepositoryImpl
import com.edu.feature.accounts.data.repository.UserInfoRepositoryImpl
import com.edu.feature.accounts.domain.usecase.GetAccountDetailUseCase
import com.edu.feature.accounts.domain.usecase.GetAccountsOverviewUseCase
import com.edu.feature.accounts.domain.usecase.GetBalanceHistoryUseCase
import com.edu.feature.accounts.domain.usecase.GetConsentDaysRemainingUseCase
import com.edu.feature.accounts.domain.usecase.GetNetPositionUseCase
import com.edu.feature.accounts.domain.usecase.GetPrimaryCardUseCase
import com.edu.feature.dashboard.data.repository.DirectDebitRepositoryImpl
import com.edu.feature.dashboard.data.repository.StandingOrderRepositoryImpl
import com.edu.feature.dashboard.domain.usecase.GetDashboardUseCase
import com.edu.feature.dashboard.domain.usecase.GetGreetingUseCase
import com.edu.feature.dashboard.domain.usecase.GetMonthlyCashFlowUseCase
import com.edu.feature.dashboard.domain.usecase.GetPaydayUseCase
import com.edu.feature.dashboard.domain.usecase.GetPendingSummaryUseCase
import com.edu.feature.dashboard.domain.usecase.GetRecentTransactionsUseCase
import com.edu.feature.dashboard.domain.usecase.GetSafeToSpendUseCase
import com.edu.feature.dashboard.domain.usecase.GetSpendingByCategoryUseCase
import com.edu.feature.dashboard.domain.usecase.GetUpcomingPaymentsUseCase
import com.edu.feature.payments.data.PaymentsConfig
import com.edu.feature.payments.data.fake.FakeConfirmationOfPayee
import com.edu.feature.payments.data.fake.FakePaymentsApi
import com.edu.feature.payments.data.fake.FakeWalletRepository
import com.edu.feature.payments.data.mapper.PaymentMapper
import com.edu.feature.payments.data.remote.PaymentsApi
import com.edu.feature.payments.data.remote.BackendPayoutsApi
import com.edu.feature.payments.data.repository.NoPaymentSimulator
import com.edu.feature.payments.data.repository.PaymentsRepositoryImpl
import com.edu.feature.payments.data.repository.WalletRepositoryImpl
import com.edu.feature.payments.data.remote.BackendWalletApi
import com.edu.core.domain.repository.WalletRepository
import com.edu.feature.payments.data.repository.SavedPayeeRepositoryImpl
import com.edu.feature.payments.data.repository.UnverifiedConfirmationOfPayee
import com.edu.feature.payments.domain.repository.ConfirmationOfPayee
import com.edu.feature.payments.domain.repository.PaymentSimulator
import com.edu.feature.payments.domain.repository.PaymentsRepository
import com.edu.feature.payments.domain.repository.SavedPayeeRepository
import com.edu.feature.payments.domain.usecase.CheckPayeeUseCase
import com.edu.feature.payments.domain.usecase.GetBankForSortCodeUseCase
import com.edu.feature.payments.domain.usecase.GetIdempotencyKeyUseCase
import com.edu.feature.payments.domain.usecase.GetPayableAccountsUseCase
import com.edu.feature.payments.domain.usecase.GetRecentPayeesUseCase
import com.edu.feature.payments.domain.usecase.MapFailureReasonUseCase
import com.edu.feature.payments.domain.usecase.NormaliseAccountNumberUseCase
import com.edu.feature.payments.domain.usecase.NormaliseSortCodeUseCase
import com.edu.feature.payments.domain.usecase.ObservePaymentStatusUseCase
import com.edu.feature.payments.domain.usecase.SanitiseAmountInputUseCase
import com.edu.feature.payments.domain.usecase.SubmitPaymentUseCase
import com.edu.feature.payments.domain.usecase.ValidateAmountUseCase
import com.edu.feature.payments.domain.usecase.ValidatePayeeDetailsUseCase
import com.edu.feature.transactions.data.repository.TransactionRepositoryImpl
import com.edu.feature.transactions.domain.usecase.GetFilteredTransactionsUseCase
import com.edu.feature.transactions.domain.usecase.GetMerchantInsightUseCase
import com.edu.feature.transactions.domain.usecase.GetPageWindowUseCase
import com.edu.feature.transactions.domain.usecase.GetPeriodBoundsUseCase
import com.edu.feature.transactions.domain.usecase.GetTransactionDayGroupsUseCase
import com.edu.feature.transactions.domain.usecase.GetTransactionDetailUseCase
import com.edu.feature.transactions.domain.usecase.GetTransactionsOverviewUseCase
import com.edu.feature.transactions.domain.usecase.GetTransactionsPageUseCase
import com.edu.feature.transactions.domain.usecase.GetTransactionsSummaryUseCase
import com.edu.core.network.ApiConstants
import com.edu.core.network.NetworkConfig
import com.edu.feature.auth.data.TrueLayerAuthConfig
import com.edu.feature.auth.data.repository.AuthRepositoryImpl
import com.edu.feature.auth.data.repository.StaticBankProviderRepository
import com.edu.feature.auth.domain.repository.AuthRepository
import com.edu.feature.auth.domain.repository.BankProviderRepository
import com.edu.feature.auth.domain.usecase.BuildAuthorizationUrlUseCase
import com.edu.feature.auth.domain.usecase.ConnectBankUseCase
import com.edu.feature.auth.domain.usecase.DetermineStartDestinationUseCase
import com.edu.feature.auth.domain.usecase.GetLoginProfileUseCase
import com.edu.feature.auth.domain.usecase.RecordSuccessfulLoginUseCase
import com.edu.feature.auth.domain.usecase.SearchBanksUseCase
import com.edu.feature.auth.domain.usecase.ValidateAuthRedirectUseCase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.time.Clock

private val USER_PREFERENCES = named("user_preferences_datastore")
private const val DEFAULT_REDIRECT_URI = "clearspend://callback"

/**
 * The fake payments stack (FakePaymentsApi + fake Confirmation of Payee + the
 * debug failure chips) is used ONLY in debug builds with no backend API key
 * configured. Anything else talks to the ClearSpend payments backend.
 */
internal fun useFakePayments(isDebug: Boolean, apiKey: String): Boolean = isDebug && apiKey.isBlank()

/**
 * The ONLY place repository implementations are bound and use cases are
 * registered (CLAUDE.md §4 Koin Setup). Credentials come from BuildConfig ←
 * local.properties (sandbox only, CLAUDE.md §1).
 */
val appModule = module {
    single<Clock> { Clock.systemDefaultZone() }

    // --- Config -------------------------------------------------------------
    single {
        NetworkConfig(
            baseUrl = (if (BuildConfig.TRUELAYER_SANDBOX) ApiConstants.SANDBOX_DATA_BASE_URL else ApiConstants.PRODUCTION_DATA_BASE_URL) + "/",
        )
    }
    single {
        TrueLayerAuthConfig(
            authBaseUrl = if (BuildConfig.TRUELAYER_SANDBOX) ApiConstants.SANDBOX_AUTH_BASE_URL else ApiConstants.PRODUCTION_AUTH_BASE_URL,
            clientId = BuildConfig.TRUELAYER_CLIENT_ID,
            clientSecret = BuildConfig.TRUELAYER_CLIENT_SECRET,
            redirectUri = BuildConfig.TRUELAYER_REDIRECT_URI.ifBlank { DEFAULT_REDIRECT_URI },
        )
    }

    single {
        PaymentsConfig(
            baseUrl = BuildConfig.BACKEND_BASE_URL,
            apiKey = BuildConfig.BACKEND_API_KEY,
        )
    }

    // --- Storage (core:data) -----------------------------------------------
    single<SecureDataStorage> { EncryptedDataStoreSecureStorage(androidContext()) }
    single<DataStore<Preferences>>(USER_PREFERENCES) {
        PreferenceDataStoreFactory.create { androidContext().preferencesDataStoreFile("user_preferences") }
    }
    single<UserPreferencesStorage> { DataStoreUserPreferencesStorage(get(USER_PREFERENCES)) }
    single { DataStoreSyncStatusStorage(dataStore = get(USER_PREFERENCES), clock = get()) } bind SyncStatusStorage::class
    single<NotificationPreferencesStorage> { DataStoreNotificationPreferencesStorage(get(USER_PREFERENCES)) }
    single { DataStoreUserDataCache(get(USER_PREFERENCES)) }
    single<CacheReads> { RoomCacheReads }

    // --- Repositories --------------------------------------------------------
    single<AuthRepository> {
        AuthRepositoryImpl(
            authApi = get(),
            userInfoRepository = get(),
            tokenStore = get(),
            tokenManager = get(),
            tokenMapper = get(),
            authUrlBuilder = get(),
            stateGenerator = get(),
            userPreferencesStorage = get(),
            clock = get(),
        )
    }
    single<BankProviderRepository> { StaticBankProviderRepository() }

    // Phase 3 — accounts / cards / info (feature:accounts:data), transactions
    // (feature:transactions:data), direct debits + standing orders (feature:dashboard:data).
    single<AccountRepository> { AccountRepositoryImpl(api = get(), accountDao = get(), syncStatus = get()) }
    single<BalanceRepository> { BalanceRepositoryImpl(api = get(), balanceDao = get(), syncStatus = get(), clock = get()) }
    single<CardRepository> { CardRepositoryImpl(api = get(), cardDao = get(), cardBalanceDao = get(), syncStatus = get()) }
    single<UserInfoRepository> { UserInfoRepositoryImpl(api = get(), secureStorage = get(), syncStatus = get()) }
    single<TransactionRepository> { TransactionRepositoryImpl(api = get(), transactionDao = get(), syncStatus = get(), clock = get()) }
    single<DirectDebitRepository> { DirectDebitRepositoryImpl(api = get(), directDebitDao = get(), syncStatus = get()) }
    single<StandingOrderRepository> { StandingOrderRepositoryImpl(api = get(), standingOrderDao = get(), syncStatus = get()) }

    // Phase 6 — analytics (feature:analytics:data), built on the repositories above. A single,
    // so the 6-month history is fetched once and reused while switching month.
    single {
        AnalyticsRepositoryImpl(
            accountRepository = get(),
            transactionRepository = get(),
            directDebitRepository = get(),
            standingOrderRepository = get(),
            syncStatus = get(),
            clock = get(),
        )
    } bind AnalyticsRepository::class

    // Phase 7 — notifications (core:data) and the payment status the background sync reads.
    single<NotificationRepository> { NotificationRepositoryImpl(dao = get(), clock = get()) }
    single<TrackedPaymentRepository> { TrackedPaymentRepositoryImpl(dao = get()) }
    single<PaymentStatusLookup> { PaymentStatusLookupImpl(paymentsRepository = get()) }

    // Phase 5 — payments (feature:payments:data). The fake stands in only for debug builds without a backend API key.
    single<PaymentsApi> {
        if (useFakePayments(BuildConfig.DEBUG, BuildConfig.BACKEND_API_KEY)) get<FakePaymentsApi>() else get<BackendPayoutsApi>()
    }
    single<PaymentSimulator> {
        if (useFakePayments(BuildConfig.DEBUG, BuildConfig.BACKEND_API_KEY)) get<FakePaymentsApi>() else get<NoPaymentSimulator>()
    }
    single<ConfirmationOfPayee> {
        if (useFakePayments(BuildConfig.DEBUG, BuildConfig.BACKEND_API_KEY)) get<FakeConfirmationOfPayee>() else get<UnverifiedConfirmationOfPayee>()
    }
    single<PaymentsRepository> { PaymentsRepositoryImpl(api = get(), mapper = get<PaymentMapper>()) }
    single<WalletRepository> {
        if (useFakePayments(BuildConfig.DEBUG, BuildConfig.BACKEND_API_KEY)) {
            get<FakeWalletRepository>()
        } else {
            WalletRepositoryImpl(api = get<BackendWalletApi>(), mapper = get())
        }
    }
    single<SavedPayeeRepository> { SavedPayeeRepositoryImpl(dao = get(), clock = get()) }

    // --- Use cases (only those with real logic) -----------------------------
    factory { DetermineStartDestinationUseCase(authRepository = get(), userPreferencesStorage = get()) }
    factory { BuildAuthorizationUrlUseCase(authRepository = get(), isSandbox = BuildConfig.TRUELAYER_SANDBOX) }
    factory { ValidateAuthRedirectUseCase(authRepository = get()) }
    factory { RecordSuccessfulLoginUseCase(userPreferencesStorage = get(), clock = get()) }
    factory { ConnectBankUseCase(authRepository = get(), recordSuccessfulLogin = get()) }
    factory { GetLoginProfileUseCase(authRepository = get(), userPreferencesStorage = get()) }
    factory { SearchBanksUseCase(bankProviderRepository = get()) }

    // Phase 3 — shared (core:domain)
    factory { GetCardUtilisationUseCase() }
    factory { GetNextPaymentDateUseCase() }
    factory { GetAccountsWithBalancesUseCase(accountRepository = get(), balanceRepository = get()) }
    factory { GetCardSummariesUseCase(cardRepository = get(), getCardUtilisation = get()) }

    // Phase 3 — dashboard (feature:dashboard:domain)
    factory { GetGreetingUseCase(clock = get()) }
    factory { GetPaydayUseCase(clock = get()) }
    factory { GetUpcomingPaymentsUseCase(clock = get(), getNextPaymentDate = get()) }
    factory { GetSafeToSpendUseCase(clock = get()) }
    factory { GetMonthlyCashFlowUseCase(clock = get()) }
    factory { GetPendingSummaryUseCase() }
    factory { GetSpendingByCategoryUseCase(clock = get()) }
    factory { GetRecentTransactionsUseCase() }
    factory {
        GetDashboardUseCase(
            getAccountsWithBalances = get(),
            getCardSummaries = get(),
            transactionRepository = get(),
            directDebitRepository = get(),
            standingOrderRepository = get(),
            userInfoRepository = get(),
            walletRepository = get(),
            syncStatus = get(),
            getGreeting = get(),
            getPayday = get(),
            getUpcomingPayments = get(),
            getSafeToSpend = get(),
            getMonthlyCashFlow = get(),
            getPendingSummary = get(),
            getSpendingByCategory = get(),
            getRecentTransactions = get(),
            clock = get(),
        )
    }

    // Phase 3 — accounts (feature:accounts:domain)
    factory { GetNetPositionUseCase() }
    factory { GetBalanceHistoryUseCase(clock = get()) }
    factory { GetConsentDaysRemainingUseCase(userPreferencesStorage = get(), clock = get()) }
    factory {
        GetAccountsOverviewUseCase(
            getAccountsWithBalances = get(),
            getCardSummaries = get(),
            transactionRepository = get(),
            getNetPosition = get(),
            getBalanceHistory = get(),
            getConsentDaysRemaining = get(),
            syncStatus = get(),
            clock = get(),
        )
    }
    factory {
        GetAccountDetailUseCase(
            accountRepository = get(),
            balanceRepository = get(),
            transactionRepository = get(),
            syncStatus = get(),
            clock = get(),
        )
    }
    factory { GetPrimaryCardUseCase(getCardSummaries = get(), syncStatus = get()) }

    // Phase 4 — transactions (feature:transactions:domain)
    factory { GetPeriodBoundsUseCase(clock = get()) }
    factory { GetPageWindowUseCase() }
    factory { GetFilteredTransactionsUseCase() }
    factory { GetTransactionDayGroupsUseCase(clock = get()) }
    factory { GetTransactionsSummaryUseCase() }
    factory {
        GetTransactionsOverviewUseCase(
            getPeriodBounds = get(),
            getFilteredTransactions = get(),
            getDayGroups = get(),
            getSummary = get(),
            clock = get(),
        )
    }
    factory { GetTransactionsPageUseCase(accountRepository = get(), transactionRepository = get(), syncStatus = get()) }
    factory { GetMerchantInsightUseCase(clock = get()) }
    factory {
        GetTransactionDetailUseCase(
            transactionRepository = get(),
            accountRepository = get(),
            getMerchantInsight = get(),
            syncStatus = get(),
            clock = get(),
        )
    }

    // Phase 5 — payments (feature:payments:domain)
    factory { ValidateAmountUseCase() }
    factory { SanitiseAmountInputUseCase() }
    factory { NormaliseSortCodeUseCase() }
    factory { NormaliseAccountNumberUseCase() }
    factory { ValidatePayeeDetailsUseCase() }
    factory { GetBankForSortCodeUseCase() }
    factory { MapFailureReasonUseCase() }
    factory { GetIdempotencyKeyUseCase(keyProvider = get()) }
    factory { CheckPayeeUseCase(validatePayeeDetails = get(), confirmationOfPayee = get()) }
    factory { GetPayableAccountsUseCase(walletRepository = get(), clock = get()) }
    factory { GetRecentPayeesUseCase(transactionRepository = get(), savedPayeeRepository = get(), clock = get()) }
    factory {
        SubmitPaymentUseCase(
            userInfoRepository = get(),
            paymentsRepository = get(),
            trackedPaymentRepository = get(),
            clock = get(),
        )
    }
    factory { ObservePaymentStatusUseCase(paymentsRepository = get()) }

    // Phase 6 — analytics and bills (feature:analytics:domain)
    factory { GetAnalyticsMonthsUseCase() }
    factory { GetMonthTotalsUseCase(clock = get()) }
    factory { GetSavingsUseCase() }
    factory { GetCashFlowBarsUseCase() }
    factory { GetSpendingChangeUseCase() }
    factory { GetCategoryBreakdownUseCase(clock = get()) }
    factory { GetCategoryInsightUseCase() }
    factory { GetSpendingPaceUseCase(clock = get()) }
    factory { GetMonthlyTrendUseCase(getMonthTotals = get()) }
    factory { GetBillsVsEverydayUseCase(clock = get()) }
    factory { GetTopMerchantsUseCase(clock = get()) }
    factory {
        GetAnalyticsReportUseCase(
            getMonths = get(),
            getMonthTotals = get(),
            getSavings = get(),
            getCashFlowBars = get(),
            getSpendingChange = get(),
            getCategoryBreakdown = get(),
            getCategoryInsight = get(),
            getSpendingPace = get(),
            getMonthlyTrend = get(),
            getBillsVsEveryday = get(),
            getTopMerchants = get(),
        )
    }
    factory { NormaliseToMonthlyUseCase() }
    factory { GetBillsOverviewUseCase(normaliseToMonthly = get(), getNextPaymentDate = get(), clock = get()) }

    // Phase 7 — notifications, profile, sign-out and re-lock
    factory {
        SyncNotificationsUseCase(
            accountRepository = get(),
            balanceRepository = get(),
            transactionRepository = get(),
            directDebitRepository = get(),
            standingOrderRepository = get(),
            notificationRepository = get(),
            trackedPaymentRepository = get(),
            paymentStatusLookup = get(),
            preferencesStorage = get(),
            getNextPaymentDate = get(),
            clock = get(),
        )
    }
    factory { GroupNotificationsUseCase(clock = get()) }
    factory {
        GetProfileUseCase(
            userInfoRepository = get(),
            accountRepository = get(),
            userPreferencesStorage = get(),
            syncStatus = get(),
        )
    }
    factory {
        SignOutUseCase(
            authRepository = get(),
            // The sync is stopped first so it cannot write the data back.
            caches = listOf(
                get<NotificationSyncScheduler>(),
                get<RoomUserDataCache>(),
                get<DataStoreSyncStatusStorage>(),
                get<DataStoreUserDataCache>(),
                get<AnalyticsRepositoryImpl>(),
            ),
        )
    }
    factory { ShouldRelockUseCase(userPreferencesStorage = get()) }

    // --- :app background sync -------------------------------------------------
    single<SystemNotifier> { AndroidSystemNotifier(androidContext()) }
    single<NotificationSyncScheduler> { WorkManagerSyncScheduler(context = androidContext(), notifier = get()) }
    factory { NotificationSyncRunner(authRepository = get(), syncNotifications = get(), mapper = get(), notifier = get()) }
    worker { NotificationSyncWorker(context = get(), parameters = get(), runner = get()) }

    // --- :app screens ---------------------------------------------------------
    factory<NotificationUiMapper> { NotificationUiMapperImpl(amountFormatter = get(), clock = get()) }
    factory<NotificationGroupUiMapper> { NotificationGroupUiMapperImpl(notificationMapper = get()) }
    factory<ProfileUiMapper> { ProfileUiMapperImpl(dateFormatter = get(), syncTimeMapper = get(), locale = Locale.UK) }
    factory<ThresholdUiMapper> { ThresholdUiMapperImpl(amountFormatter = get()) }
    factory { NotificationsUiState() }
    factory { SettingsUiState() }
    viewModel {
        NotificationsViewModel(
            savedStateHandle = get(),
            initialState = get(),
            notificationRepository = get(),
            groupNotifications = get(),
            groupMapper = get(),
        )
    }
    viewModel {
        SettingsViewModel(
            savedStateHandle = get(),
            initialState = get(),
            getProfile = get(),
            userPreferencesStorage = get(),
            notificationPreferencesStorage = get(),
            signOut = get(),
            biometricAvailability = get(),
            profileMapper = get(),
            thresholdMapper = get(),
            cacheReads = get(),
        )
    }
    factory { SplashUiState() }
    viewModel {
        SplashViewModel(
            savedStateHandle = get(),
            initialState = get(),
            determineStartDestination = get(),
        )
    }
    viewModel { MainViewModel(savedStateHandle = get(), shouldRelock = get()) }
}
