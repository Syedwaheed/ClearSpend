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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edu.core.presentation.designsystem.AccountTypeSavings
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.ErrorOnWhite
import com.edu.core.presentation.designsystem.OnSurface
import com.edu.core.presentation.designsystem.OnSurfaceVariant
import com.edu.core.presentation.designsystem.Outline
import com.edu.core.presentation.designsystem.SurfaceVariant
import com.edu.core.presentation.designsystem.WarningOnWhite
import com.edu.core.presentation.ui.dashedBorder
import com.edu.feature.payments.presentation.R
import com.edu.feature.payments.presentation.SendMoneyAction
import com.edu.feature.payments.presentation.SendMoneyUiState
import com.edu.feature.payments.presentation.model.FromAccountUi
import com.edu.feature.payments.presentation.model.PayeeCheckKind
import com.edu.feature.payments.presentation.model.PayeeCheckUi
import com.edu.feature.payments.presentation.model.PayeeUi

/** Step 1: from account, recent payees and payee details (screens 24-27). */
@Composable
internal fun PayeeStep(state: SendMoneyUiState, onAction: (SendMoneyAction) -> Unit) {
    val selected = state.accounts.firstOrNull { it.accountId == state.selectedAccountId } ?: state.accounts.firstOrNull()
    Column(Modifier.padding(horizontal = 20.dp)) {
        SheetHeader(
            title = stringResource(R.string.send_title),
            subtitle = stringResource(R.string.send_step1_subtitle),
            onClose = { onAction(SendMoneyAction.CloseClicked) },
        )
        Spacer(Modifier.height(20.dp))
        SectionLabel(stringResource(R.string.send_from_account))
        Spacer(Modifier.height(8.dp))
        if (selected != null) {
            FromAccountCard(selected) { onAction(SendMoneyAction.AccountPickerToggled) }
            if (state.isAccountPickerOpen) {
                Spacer(Modifier.height(8.dp))
                AccountPicker(state.accounts, selected.accountId) { onAction(SendMoneyAction.AccountSelected(it)) }
            }
        }
        Spacer(Modifier.height(20.dp))
        SectionLabel(stringResource(R.string.send_recent_payees))
        Spacer(Modifier.height(10.dp))
        RecentPayees(
            payees = state.recentPayees,
            onPayee = { onAction(SendMoneyAction.RecentPayeeSelected(it)) },
            onNew = { onAction(SendMoneyAction.NewPayeeClicked) },
        )
        Spacer(Modifier.height(20.dp))
        SectionLabel(stringResource(R.string.send_payee_details))
        Spacer(Modifier.height(10.dp))
        FormField(
            value = state.payeeName,
            hint = stringResource(R.string.send_hint_name),
            onChange = { onAction(SendMoneyAction.PayeeNameChanged(it)) },
            isError = state.payeeErrors.name,
            tag = "payee_name",
        )
        if (state.payeeCheck.kind != PayeeCheckKind.NONE) {
            Spacer(Modifier.height(10.dp))
            PayeeCheckCard(state.payeeCheck)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(
                value = state.sortCode,
                hint = stringResource(R.string.send_hint_sort_code),
                onChange = { onAction(SendMoneyAction.SortCodeChanged(it)) },
                modifier = Modifier.weight(1f),
                mono = true,
                numeric = true,
                isError = state.payeeErrors.sortCode,
                tag = "payee_sort_code",
            )
            FormField(
                value = state.accountNumber,
                hint = stringResource(R.string.send_hint_account_number),
                onChange = { onAction(SendMoneyAction.AccountNumberChanged(it)) },
                modifier = Modifier.weight(1f),
                mono = true,
                numeric = true,
                isError = state.payeeErrors.accountNumber,
                tag = "payee_account_number",
            )
        }
        state.bankName?.let { bank ->
            Row(Modifier.padding(start = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(Blue),
                    contentAlignment = Alignment.Center,
                ) { Text(bank.take(1), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.send_sort_code_belongs_to) + " ", color = OnSurfaceVariant, fontSize = 13.sp)
                Text(bank, color = OnSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        FormField(
            value = state.reference,
            hint = stringResource(R.string.send_hint_reference),
            onChange = { onAction(SendMoneyAction.ReferenceChanged(it)) },
            isError = state.payeeErrors.reference,
            tag = "payee_reference",
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Switch(
                checked = state.saveAsPayee,
                onCheckedChange = { onAction(SendMoneyAction.SaveAsPayeeChanged(it)) },
                colors = SwitchDefaults.colors(checkedTrackColor = Blue, checkedThumbColor = Color.White),
            )
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.send_save_payee), color = OnSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
        PrimaryButton(stringResource(R.string.send_continue), { onAction(SendMoneyAction.PayeeContinueClicked) })
    }
}

@Composable
private fun FromAccountCard(account: FromAccountUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccountAvatar(account)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(account.displayName, color = OnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(
                listOf(account.sortCodeText, account.maskedNumberText).filter { it.isNotEmpty() }.joinToString(" · "),
                color = OnSurfaceVariant, fontSize = 12.sp, fontFamily = MonoFamily, maxLines = 1,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(account.availableText, color = OnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.send_available), color = OnSurfaceVariant, fontSize = 12.sp)
        }
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun AccountAvatar(account: FromAccountUi) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color(account.colorArgb)),
        contentAlignment = Alignment.Center,
    ) { Text(account.initial, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun AccountPicker(accounts: List<FromAccountUi>, selectedId: String, onSelect: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, Outline, RoundedCornerShape(16.dp)),
    ) {
        accounts.forEachIndexed { index, account ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(if (account.accountId == selectedId) Blue.tint(0.07f) else Color.White)
                    .clickable(role = Role.Button) { onSelect(account.accountId) }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color(account.colorArgb)),
                    contentAlignment = Alignment.Center,
                ) { Text(account.initial, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(12.dp))
                Text(account.displayName, color = OnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                Text(account.availableText, color = OnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            if (index < accounts.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(Outline))
        }
    }
}

@Composable
private fun RecentPayees(payees: List<PayeeUi>, onPayee: (PayeeUi) -> Unit, onNew: () -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(payees, key = { it.key }) { payee ->
            Column(
                Modifier.width(60.dp).clickable(role = Role.Button) { onPayee(payee) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color(payee.colorArgb)), contentAlignment = Alignment.Center) {
                    Text(payee.initial, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(payee.name, color = OnSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
            }
        }
        item {
            Column(Modifier.width(60.dp).clickable(role = Role.Button, onClick = onNew), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(48.dp).dashedBorder(cornerRadius = 24.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Blue)
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.send_new_payee), color = OnSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PayeeCheckCard(check: PayeeCheckUi) {
    val (background, border, titleColor) = when (check.kind) {
        PayeeCheckKind.MATCH -> Triple(AccountTypeSavings.tint(0.09f), AccountTypeSavings.tint(0.35f), AccountTypeSavings)
        PayeeCheckKind.CLOSE_MATCH -> Triple(Color(0xFFFFF6E5), Color(0xFFFFD98A), WarningOnWhite)
        else -> Triple(SurfaceVariant, Outline, OnSurfaceVariant)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(titleColor), contentAlignment = Alignment.Center) {
            if (check.kind == PayeeCheckKind.MATCH) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            } else {
                Text("!", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(check.title, color = titleColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(check.message, color = OnSurface.tint(0.75f), fontSize = 13.sp)
        }
    }
}

/**
 * A `surfaceVariant` text field; [mono] is for sort codes and account numbers.
 *
 * [value] comes back through the ViewModel, which may rewrite what was typed (a sort code
 * gains dashes). The field keeps its own [TextFieldValue] so the cursor is under its control:
 * when [value] changes to text the field does not already show, the cursor moves to the END.
 * A plain `String` value would leave the cursor where it was, so digits typed after an
 * auto-inserted dash landed in the wrong place.
 */
@Composable
internal fun FormField(
    value: String,
    hint: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    numeric: Boolean = false,
    isError: Boolean = false,
    tag: String = "",
) {
    val shape = RoundedCornerShape(14.dp)
    val textStyle = TextStyle(
        color = OnSurface,
        fontSize = 16.sp,
        fontFamily = if (mono) MonoFamily else FontFamily.Default,
    )
    var fieldValue by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    var lastValue by remember { mutableStateOf(value) }
    if (value != lastValue) {
        lastValue = value
        if (fieldValue.text != value) fieldValue = TextFieldValue(value, TextRange(value.length))
    }
    BasicTextField(
        value = fieldValue,
        onValueChange = { updated ->
            val textChanged = updated.text != fieldValue.text
            fieldValue = updated
            if (textChanged) onChange(updated.text)
        },
        singleLine = true,
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
        modifier = modifier.fillMaxWidth().let { if (tag.isNotEmpty()) it.testTag(tag) else it },
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(shape)
                    .background(SurfaceVariant)
                    .let { if (isError) it.border(1.5.dp, ErrorOnWhite, shape) else it }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(hint, color = OnSurfaceVariant.tint(0.75f), fontSize = 16.sp, fontFamily = textStyle.fontFamily, maxLines = 1)
                }
                inner()
            }
        },
    )
}
