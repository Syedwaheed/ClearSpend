package com.edu.feature.payments.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edu.core.presentation.ui.rememberEndCursorField
import com.edu.core.presentation.designsystem.Error
import com.edu.core.presentation.designsystem.ErrorOnWhite
import com.edu.core.presentation.designsystem.OnSurface
import com.edu.core.presentation.designsystem.OnSurfaceVariant
import com.edu.core.presentation.designsystem.Outline
import com.edu.core.presentation.designsystem.SurfaceVariant
import com.edu.core.presentation.designsystem.Warning
import com.edu.core.presentation.designsystem.WarningOnWhite
import com.edu.feature.payments.presentation.R
import com.edu.feature.payments.presentation.SendMoneyAction
import com.edu.feature.payments.presentation.SendMoneyUiState
import com.edu.feature.payments.presentation.model.AmountKind

private val QUICK_AMOUNTS = listOf("10", "20", "50", "100")

/** Step 2: how much (screens 28-30). */
@Composable
internal fun AmountStep(state: SendMoneyUiState, onAction: (SendMoneyAction) -> Unit) {
    val account = state.accounts.firstOrNull { it.accountId == state.selectedAccountId } ?: state.accounts.firstOrNull()
    val check = state.amountCheck
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.padding(horizontal = 20.dp)) {
        SheetHeader(
            title = stringResource(R.string.send_step2_title),
            subtitle = stringResource(R.string.send_step2_subtitle, state.payeeName),
            onBack = { onAction(SendMoneyAction.BackClicked) },
        )
        Spacer(Modifier.height(28.dp))
        val amountField = rememberEndCursorField(state.amountInput) { onAction(SendMoneyAction.AmountChanged(it)) }
        BasicTextField(
            value = amountField.value,
            onValueChange = amountField.onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = if (check.kind == AmountKind.OVER_LIMIT) Error else OnSurface,
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(OnSurface),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("amount_input"),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (state.amountInput.isEmpty()) {
                        Text(
                            stringResource(R.string.send_amount_hint),
                            color = OnSurfaceVariant.tint(0.4f),
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    inner()
                }
            },
        )
        Spacer(Modifier.height(14.dp))
        if (account != null) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SurfaceVariant).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.send_available_now), color = OnSurfaceVariant, fontSize = 15.sp)
                    Text(account.availableText, color = OnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.send_plus_overdraft), color = OnSurfaceVariant, fontSize = 15.sp)
                    Text(account.overdraftText, color = OnSurfaceVariant, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (check.message.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            val warning = check.kind == AmountKind.OVERDRAFT
            val accent = if (warning) WarningOnWhite else ErrorOnWhite
            val fill = if (warning) Color(0xFFFFF6E5) else Color(0xFFFFEEEE)
            val line = if (warning) Color(0xFFFFD98A) else Color(0xFFFFC9C9)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(fill).border(1.dp, line, RoundedCornerShape(14.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(if (warning) Warning else Error), contentAlignment = Alignment.Center) {
                    Text("!", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(check.message, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
            QUICK_AMOUNTS.forEach { amount ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, Outline, RoundedCornerShape(50))
                        .clickable(role = Role.Button) { onAction(SendMoneyAction.QuickAmountClicked(amount)) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) { Text(stringResource(R.string.send_quick_amount, amount), color = OnSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(check.continueLabel, { onAction(SendMoneyAction.AmountContinueClicked) }, enabled = check.canContinue)
    }
}
