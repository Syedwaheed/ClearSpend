package com.edu.feature.payments.presentation

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edu.core.presentation.designsystem.ClearSpendTheme
import com.edu.core.presentation.designsystem.Surface
import com.edu.core.presentation.ui.EmptyStateScreen
import com.edu.core.presentation.ui.ErrorScreen
import com.edu.core.presentation.ui.ObserveAsEvent
import com.edu.core.presentation.ui.SkeletonBlock
import com.edu.feature.payments.presentation.model.SendMoneyLoadStatus
import com.edu.feature.payments.presentation.model.SendMoneyStep
import com.edu.feature.payments.presentation.sdk.TrueLayerPaymentsSdk
import com.edu.feature.payments.presentation.ui.AmountStep
import com.edu.feature.payments.presentation.ui.ConfirmStep
import com.edu.feature.payments.presentation.ui.FailureStep
import com.edu.feature.payments.presentation.ui.PayeeStep
import com.edu.feature.payments.presentation.ui.ProgressStep
import com.edu.feature.payments.presentation.ui.SuccessStep
import com.truelayer.payments.ui.screens.processor.ProcessorActivityContract
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * The Send Money sheet content (screens 24-38). :app wraps it in a
 * ModalBottomSheet and maps the callbacks to routes; this never sees `Route`.
 */
@Composable
fun SendMoneyScreen(
    onClose: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToConnectBank: () -> Unit,
    viewModel: SendMoneyViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHost = remember { SnackbarHostState() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val sdkLauncher = rememberLauncherForActivityResult(ProcessorActivityContract()) { result ->
        viewModel.onAction(SendMoneyAction.AuthorisationFinished(TrueLayerPaymentsSdk.outcomeOf(result)))
    }
    val supportSubject = stringResource(R.string.send_support_subject)
    val supportChooser = stringResource(R.string.send_support_chooser)
    ObserveAsEvent(viewModel.effect) { effect ->
        when (effect) {
            SendMoneyEffect.Close -> onClose()
            SendMoneyEffect.NavigateToTransactions -> onNavigateToTransactions()
            SendMoneyEffect.NavigateToHome -> onNavigateToHome()
            SendMoneyEffect.NavigateToConnectBank -> onNavigateToConnectBank()
            is SendMoneyEffect.LaunchAuthorisation ->
                sdkLauncher.launch(TrueLayerPaymentsSdk.contextFor(effect.paymentId, effect.resourceToken))
            is SendMoneyEffect.OpenSupport -> {
                val body = effect.paymentId?.let { "Payment ID: $it" }.orEmpty()
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                    putExtra(Intent.EXTRA_SUBJECT, supportSubject)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                // The chooser always resolves, even with no mail app installed.
                context.startActivity(Intent.createChooser(intent, supportChooser))
            }
            is SendMoneyEffect.ShowMessage -> {
                val message = effect.message.asString(context)
                scope.launch { snackbarHost.showSnackbar(message) }
            }
        }
    }
    SendMoneyContent(state = state, onAction = viewModel::onAction, snackbarHost = snackbarHost)
}

@Composable
fun SendMoneyContent(
    state: SendMoneyUiState,
    onAction: (SendMoneyAction) -> Unit,
    snackbarHost: SnackbarHostState = remember { SnackbarHostState() },
) {
    Box(Modifier.fillMaxWidth().background(Surface)) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            val paymentSteps = setOf(SendMoneyStep.AUTHORISING, SendMoneyStep.SUCCESS, SendMoneyStep.FAILURE)
            when {
                state.step in paymentSteps -> when (state.step) {
                    SendMoneyStep.AUTHORISING -> ProgressStep(state, onAction)
                    SendMoneyStep.SUCCESS -> SuccessStep(state, onAction)
                    else -> FailureStep(state, onAction)
                }
                state.loadStatus == SendMoneyLoadStatus.LOADING && state.accounts.isEmpty() -> PayeeSkeleton()
                state.loadStatus == SendMoneyLoadStatus.ERROR && state.accounts.isEmpty() ->
                    ErrorScreen(onRetry = { onAction(SendMoneyAction.RetryClicked) }, modifier = Modifier.height(320.dp))
                state.loadStatus == SendMoneyLoadStatus.EMPTY && state.accounts.isEmpty() -> EmptyStateScreen(
                    title = stringResource(R.string.send_empty_title),
                    subtitle = stringResource(R.string.send_empty_body),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    modifier = Modifier.height(320.dp),
                )
                else -> when (state.step) {
                    SendMoneyStep.PAYEE -> PayeeStep(state, onAction)
                    SendMoneyStep.AMOUNT -> AmountStep(state, onAction)
                    else -> ConfirmStep(state, onAction)
                }
            }
        }
        SnackbarHost(snackbarHost, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** Loading: blocks shaped like step 1 (DESIGN_SPEC §7). */
@Composable
private fun PayeeSkeleton() {
    Column(Modifier.padding(horizontal = 20.dp)) {
        SkeletonBlock(Modifier.fillMaxWidth(0.5f).height(28.dp))
        Spacer(Modifier.height(24.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(64.dp))
        Spacer(Modifier.height(24.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(64.dp))
        Spacer(Modifier.height(24.dp))
        repeat(3) {
            SkeletonBlock(Modifier.fillMaxWidth().height(50.dp))
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(10.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(52.dp))
    }
}

@Preview(widthDp = 412)
@Composable
private fun SendMoneyLoadingPreview() {
    ClearSpendTheme { SendMoneyContent(SendMoneyUiState(), onAction = {}) }
}
