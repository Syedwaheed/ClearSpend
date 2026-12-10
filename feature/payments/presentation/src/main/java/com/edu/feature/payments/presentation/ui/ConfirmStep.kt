package com.edu.feature.payments.presentation.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edu.core.presentation.designsystem.AccountTypeSavings
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.OnSurface
import com.edu.core.presentation.designsystem.OnSurfaceVariant
import com.edu.core.presentation.designsystem.Outline
import com.edu.core.presentation.designsystem.SurfaceVariant
import com.edu.feature.payments.domain.model.SimulatedOutcome
import com.edu.feature.payments.presentation.R
import com.edu.feature.payments.presentation.SendMoneyAction
import com.edu.feature.payments.presentation.SendMoneyUiState

/** Step 3: check and send (screen 31). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConfirmStep(state: SendMoneyUiState, onAction: (SendMoneyAction) -> Unit) {
    val summary = state.confirmation
    Column(Modifier.padding(horizontal = 20.dp)) {
        SheetHeader(
            title = stringResource(R.string.send_step3_title),
            subtitle = stringResource(R.string.send_step3_subtitle),
            onBack = { onAction(SendMoneyAction.BackClicked) },
        )
        Spacer(Modifier.height(20.dp))
        Text(summary.amountText, color = OnSurface, fontSize = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.send_confirm_to, summary.payeeName), color = OnSurfaceVariant, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(18.dp))
        SoftCard {
            DetailRow(stringResource(R.string.send_sort_code), summary.sortCodeText, valueFontFamily = MonoFamily)
            DetailRow(stringResource(R.string.send_account_number), summary.accountNumberText, valueFontFamily = MonoFamily)
            DetailRow(stringResource(R.string.send_reference), summary.referenceText)
            DetailRow(stringResource(R.string.send_from), summary.fromAccountName)
            HorizontalDivider(Modifier.padding(vertical = 6.dp), color = Outline)
            DetailRow(stringResource(R.string.send_scheme), stringResource(R.string.send_scheme_value))
            DetailRow(stringResource(R.string.send_fee), stringResource(R.string.send_fee_value), valueColor = AccountTypeSavings)
            DetailRow(stringResource(R.string.send_arrives), stringResource(R.string.send_arrives_value), valueColor = AccountTypeSavings)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SurfaceVariant).padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = Blue, modifier = Modifier.padding(top = 2.dp).width(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.send_approval_note), color = OnSurface.tint(0.75f), fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = if (state.isSubmitting) stringResource(R.string.send_sending) else summary.approveLabel,
            onClick = { onAction(SendMoneyAction.ApproveClicked) },
            enabled = !state.isSubmitting,
        )
        TextLinkButton(stringResource(R.string.send_cancel), { onAction(SendMoneyAction.CloseClicked) })
        if (state.simulationOptions.isNotEmpty()) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.simulationOptions.forEach { outcome ->
                    val selected = state.selectedSimulation == outcome
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Blue.tint(0.12f) else androidx.compose.ui.graphics.Color.Transparent)
                            .border(1.dp, if (selected) Blue else Outline, RoundedCornerShape(50))
                            .clickable(role = Role.Button) {
                                onAction(SendMoneyAction.SimulationSelected(if (selected) null else outcome))
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(outcome.chipLabel(), color = if (selected) Blue else OnSurfaceVariant, fontSize = 12.sp, fontFamily = MonoFamily)
                    }
                }
            }
        }
    }
}

/** Labels as printed on screen 31's debug chips. */
private fun SimulatedOutcome.chipLabel(): String = when (this) {
    SimulatedOutcome.INSUFFICIENT_FUNDS -> "insufficient_funds"
    SimulatedOutcome.CANCELED -> "canceled_by_user"
    SimulatedOutcome.INVALID_ACCOUNT_DETAILS -> "invalid_account_details"
    SimulatedOutcome.PROVIDER_REJECTED -> "provider_rejected"
}
