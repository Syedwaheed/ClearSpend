package com.edu.feature.payments.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edu.core.presentation.designsystem.AccountTypeSavings
import com.edu.core.presentation.designsystem.Error
import com.edu.core.presentation.designsystem.OnSurface
import com.edu.core.presentation.designsystem.OnSurfaceVariant
import com.edu.core.presentation.designsystem.Success
import com.edu.core.presentation.designsystem.Warning
import com.edu.core.presentation.designsystem.WarningOnWhite
import com.edu.feature.payments.presentation.R
import com.edu.feature.payments.presentation.SendMoneyAction
import com.edu.feature.payments.presentation.SendMoneyUiState
import com.edu.feature.payments.presentation.model.FailureTone

/** Step 5: success (screen 34). */
@Composable
internal fun SuccessStep(state: SendMoneyUiState, onAction: (SendMoneyAction) -> Unit) {
    val success = state.success
    Column(Modifier.padding(horizontal = 20.dp).padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(Success.tint(0.14f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Success, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(success.title, color = OnSurface, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(success.subtitle, color = OnSurfaceVariant, fontSize = 16.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        SoftCard {
            DetailRow(stringResource(R.string.send_status), success.statusText, valueColor = AccountTypeSavings)
            DetailRow(stringResource(R.string.send_from), success.fromAccountName)
            success.newBalanceText?.let { DetailRow(stringResource(R.string.send_new_balance), it) }
            DetailRow(stringResource(R.string.send_payment_id), success.paymentId, valueFontFamily = MonoFamily, valueFontSize = 13)
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(stringResource(R.string.send_view_transaction), { onAction(SendMoneyAction.ViewTransactionClicked) })
        Spacer(Modifier.height(12.dp))
        OutlinedPillButton(stringResource(R.string.send_send_another), { onAction(SendMoneyAction.SendAnotherClicked) })
        TextLinkButton(stringResource(R.string.send_back_to_home), { onAction(SendMoneyAction.BackToHomeClicked) })
    }
}

/** Step 6: failure, one layout for the four reasons (screens 35-38). */
@Composable
internal fun FailureStep(state: SendMoneyUiState, onAction: (SendMoneyAction) -> Unit) {
    val failure = state.failure
    val accent = if (failure.tone == FailureTone.WARNING) Warning else Error
    val reasonColor = if (failure.tone == FailureTone.WARNING) WarningOnWhite else Error
    Column(Modifier.padding(horizontal = 20.dp).padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(accent.tint(0.14f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Close, contentDescription = null, tint = if (failure.tone == FailureTone.WARNING) WarningOnWhite else Error, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(failure.title, color = OnSurface, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(failure.body, color = OnSurfaceVariant, fontSize = 16.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        SoftCard {
            DetailRow(stringResource(R.string.send_failure_stage), failure.stage, valueFontFamily = MonoFamily, valueFontSize = 14)
            DetailRow(stringResource(R.string.send_failure_reason), failure.reason, valueColor = reasonColor, valueFontFamily = MonoFamily, valueFontSize = 14)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.send_no_money_left),
            color = AccountTypeSavings, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton(failure.primaryLabel, { onAction(SendMoneyAction.FailurePrimaryClicked) })
        TextLinkButton(failure.secondaryLabel, { onAction(SendMoneyAction.FailureSecondaryClicked) })
    }
}
