package com.edu.clearspend.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.edu.clearspend.deeplink.PendingAuthRedirect
import com.edu.clearspend.LockState
import com.edu.clearspend.notifications.NotificationsScreen
import com.edu.clearspend.settings.SettingsScreen
import com.edu.clearspend.sync.NotificationSyncScheduler
import com.edu.core.presentation.designsystem.Navy
import com.edu.clearspend.splash.SplashScreen
import com.edu.core.presentation.ui.ClearSpendBottomNav
import com.edu.feature.accounts.presentation.accounts.AccountsScreen
import com.edu.feature.accounts.presentation.card.CardScreen
import com.edu.feature.accounts.presentation.detail.AccountDetailScreen
import com.edu.feature.analytics.presentation.analytics.AnalyticsScreen
import com.edu.feature.analytics.presentation.bills.BillsScreen
import com.edu.feature.auth.presentation.bankselection.BankSelectionScreen
import com.edu.feature.auth.presentation.biometric.BiometricScreen
import com.edu.feature.auth.presentation.connectbank.ConnectBankScreen
import com.edu.feature.auth.presentation.connecting.AuthRedirectParams
import com.edu.feature.auth.presentation.connecting.ConnectingScreen
import com.edu.feature.auth.presentation.onboarding.OnboardingScreen
import com.edu.feature.dashboard.presentation.home.DashboardScreen
import com.edu.feature.payments.presentation.SendMoneyScreen
import com.edu.feature.transactions.presentation.detail.TransactionDetailScreen
import com.edu.feature.transactions.presentation.list.TransactionsScreen
import org.koin.compose.koinInject

/**
 * Navigation3 host. Feature screens expose callbacks; this is the only place
 * that maps them to [Route]s (CLAUDE.md §10).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearSpendNavHost(
    pendingRedirect: PendingAuthRedirect?,
    onRedirectConsumed: () -> Unit,
    lockState: LockState = LockState.UNLOCKED,
    onLockHandled: () -> Unit = {},
) {
    val backStack = rememberNavBackStack(Route.Splash)
    val activity = LocalActivity.current
    val bottomSheetStrategy = remember { BottomSheetSceneStrategy<NavKey>() }

    // Each bottom-nav tab keeps its own back stack; these survive config changes and process death.
    val homeHistory = rememberNavBackStack(Route.Dashboard)
    val accountsHistory = rememberNavBackStack(Route.Accounts)
    val transactionsHistory = rememberNavBackStack(Route.Transactions)
    val analyticsHistory = rememberNavBackStack(Route.Analytics)
    val tabHistories: Map<Route, MutableList<NavKey>> = mapOf(
        Route.Dashboard to homeHistory,
        Route.Accounts to accountsHistory,
        Route.Transactions to transactionsHistory,
        Route.Analytics to analyticsHistory,
    )

    // A TrueLayer redirect always lands on Connecting (07).
    LaunchedEffect(pendingRedirect) {
        if (pendingRedirect != null && backStack.lastOrNull() != Route.Connecting) {
            backStack.add(Route.Connecting)
        }
    }

    // Back from a long spell in the background: biometrics again, on top of where the user was.
    LaunchedEffect(lockState) {
        if (lockState != LockState.LOCK_REQUIRED) return@LaunchedEffect
        if (pendingRedirect == null && backStack.needsLock()) backStack.add(Route.BiometricLogin)
        onLockHandled()
    }
    StatusBarIcons(onNavy = backStack.hasNavyTop())

    // Consent expired / refresh failed (401): the ONE path back to the auth flow (DESIGN_SPEC §7).
    val toConnectBank: () -> Unit = {
        tabHistories.forEach { (tab, history) -> history.replaceAll(tab) }
        backStack.replaceAll(Route.ConnectBank)
    }
    val openSendSheet: () -> Unit = { if (backStack.lastOrNull() != Route.SendMoney) backStack.add(Route.SendMoney) }
    val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    val switchTab: (Route) -> Unit = { tab -> backStack.switchTab(tab, tabHistories) }

    Box(Modifier.fillMaxSize()) {
        NavDisplay(
            backStack = backStack,
            onBack = {
                // Back must never get past the lock screen.
                val locked = backStack.lastOrNull() == Route.BiometricLogin
                if (backStack.size > 1 && !locked) backStack.removeAt(backStack.lastIndex) else activity?.finish()
            },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            sceneStrategies = listOf(bottomSheetStrategy),
            entryProvider = entryProvider {
                // --- Start-up -----------------------------------------------------
                entry<Route.Splash> {
                    SplashScreen(
                        onNavigateToOnboarding = { backStack.replaceAll(Route.Onboarding) },
                        onNavigateToConnectBank = { backStack.replaceAll(Route.ConnectBank) },
                        onNavigateToBiometric = { backStack.replaceAll(Route.BiometricLogin) },
                        onNavigateToDashboard = { backStack.replaceAll(Route.Dashboard) },
                    )
                }
                entry<Route.Onboarding> {
                    OnboardingScreen(
                        onNavigateToConnectBank = { backStack.replaceAll(Route.ConnectBank) },
                        // Signing in = granting bank consent again (no app account exists).
                        onNavigateToSignIn = { backStack.replaceAll(Route.ConnectBank) },
                    )
                }

                // --- Auth -----------------------------------------------------------
                entry<Route.ConnectBank> {
                    ConnectBankScreen(onNavigateToBankSelection = { backStack.add(Route.BankSelection) })
                }
                entry<Route.BankSelection> {
                    // Reached from Connect Bank (05) or, when already connected, from
                    // "Connect another bank" / "Renew" on Home and Accounts: back returns there.
                    BankSelectionScreen(
                        onNavigateBack = {
                            if (Route.ConnectBank in backStack) backStack.popTo(Route.ConnectBank) else goBack()
                        },
                    )
                }
                entry<Route.Connecting> {
                    ConnectingScreen(
                        redirect = pendingRedirect?.let { AuthRedirectParams(it.code, it.state, it.error) },
                        onRedirectConsumed = onRedirectConsumed,
                        onNavigateToDashboard = { backStack.replaceAll(Route.Dashboard) },
                        onNavigateToConnectBank = { backStack.popTo(Route.ConnectBank) },
                    )
                }
                entry<Route.BiometricLogin> {
                    BiometricScreen(
                        onNavigateToDashboard = { backStack.unlock() },
                        onNavigateToConnectBank = toConnectBank,
                    )
                }

                // --- Main (Phase 3) -------------------------------------------------
                entry<Route.Dashboard> {
                    val syncScheduler = koinInject<NotificationSyncScheduler>()
                    LaunchedEffect(Unit) { syncScheduler.schedule() }
                    DashboardScreen(
                        onNavigateToSettings = { backStack.add(Route.Settings) },
                        onNavigateToNotifications = { backStack.add(Route.Notifications) },
                        onNavigateToAccount = { accountId -> backStack.add(Route.AccountDetail(accountId)) },
                        onNavigateToBankSelection = { backStack.add(Route.BankSelection) },
                        onOpenSendMoney = openSendSheet,
                        onNavigateToAnalytics = { switchTab(Route.Analytics) },
                        onNavigateToTransactions = { switchTab(Route.Transactions) },
                        onNavigateToBills = { backStack.add(Route.Bills) },
                        onNavigateToCard = { backStack.add(Route.Card) },
                        onNavigateToTransaction = { transactionId -> backStack.add(Route.TransactionDetail(transactionId)) },
                        onNavigateToConnectBank = toConnectBank,
                        isSendMoneyOpen = Route.SendMoney in backStack,
                    )
                }
                entry<Route.Accounts> {
                    AccountsScreen(
                        onNavigateToAccount = { accountId -> backStack.add(Route.AccountDetail(accountId)) },
                        onNavigateToCard = { backStack.add(Route.Card) },
                        onNavigateToBankSelection = { backStack.add(Route.BankSelection) },
                        onNavigateToConnectBank = toConnectBank,
                    )
                }
                entry<Route.AccountDetail> { route ->
                    AccountDetailScreen(
                        accountId = route.accountId,
                        onNavigateBack = goBack,
                        onNavigateToTransaction = { transactionId -> backStack.add(Route.TransactionDetail(transactionId)) },
                        onNavigateToTransactions = { switchTab(Route.Transactions) },
                        onNavigateToConnectBank = toConnectBank,
                    )
                }
                entry<Route.Card> {
                    CardScreen(onNavigateBack = goBack, onNavigateToConnectBank = toConnectBank)
                }
                entry<Route.SendMoney>(
                    metadata = BottomSheetSceneStrategy.bottomSheet(
                        // The sheet is its own window: white status icons over the dimmed screen.
                        ModalBottomSheetProperties(isAppearanceLightStatusBars = false, isAppearanceLightNavigationBars = true),
                    ),
                ) {
                    SendMoneyScreen(
                        onClose = goBack,
                        onNavigateToTransactions = { switchTab(Route.Transactions) },
                        onNavigateToHome = { switchTab(Route.Dashboard) },
                        onNavigateToConnectBank = toConnectBank,
                    )
                }

                // --- Transactions (Phase 4) -------------------------------------------
                entry<Route.Transactions> {
                    TransactionsScreen(
                        onNavigateToTransaction = { transactionId -> backStack.add(Route.TransactionDetail(transactionId)) },
                        onNavigateToConnectBank = toConnectBank,
                    )
                }
                entry<Route.TransactionDetail> { route ->
                    TransactionDetailScreen(
                        transactionId = route.transactionId,
                        onNavigateBack = goBack,
                        onNavigateToBills = { backStack.add(Route.Bills) },
                        onNavigateToConnectBank = toConnectBank,
                    )
                }

                // --- Analytics & Bills (Phase 6) --------------------------------------
                entry<Route.Analytics> {
                    AnalyticsScreen(
                        onNavigateToBills = { backStack.add(Route.Bills) },
                        onNavigateToTransactions = { switchTab(Route.Transactions) },
                        onNavigateToConnectBank = toConnectBank,
                    )
                }
                entry<Route.Bills> {
                    BillsScreen(onNavigateBack = goBack, onNavigateToConnectBank = toConnectBank)
                }

                // --- Notifications & Settings (Phase 7) -------------------------------
                entry<Route.Notifications> { NotificationsScreen(onNavigateBack = goBack) }
                entry<Route.Settings> {
                    SettingsScreen(
                        onNavigateBack = goBack,
                        onNavigateToAccounts = { switchTab(Route.Accounts) },
                        onNavigateToBankSelection = { backStack.add(Route.BankSelection) },
                        onNavigateToConnectBank = toConnectBank,
                    )
                }
            },
        )

        // Navy-headed screens scroll: this keeps the white status-bar icons legible.
        if (backStack.keepsNavyStatusBar()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(Navy),
            )
        }

        if (backStack.showsBottomNav()) {
            ClearSpendBottomNav(
                selectedTab = backStack.currentTabIndex(),
                onTabSelected = { index ->
                    when (val tab = bottomNavTabs[index]) {
                        Route.SendMoney -> openSendSheet()
                        else -> switchTab(tab)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
            )
        }
        // Hide the content while deciding whether to lock.
        if (lockState != LockState.UNLOCKED) Box(Modifier.fillMaxSize().background(Navy))
    }
}

@Composable
private fun StatusBarIcons(onNavy: Boolean) {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    SideEffect { WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !onNavy }
}

