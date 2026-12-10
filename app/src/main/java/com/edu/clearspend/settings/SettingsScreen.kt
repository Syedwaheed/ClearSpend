package com.edu.clearspend.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edu.clearspend.R
import com.edu.clearspend.components.DesignTextStyle
import com.edu.clearspend.components.ScreenHeader
import com.edu.clearspend.components.rememberNotificationPermissionRequest
import com.edu.clearspend.settings.model.ProfileUi
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.ErrorOnWhite
import com.edu.core.presentation.designsystem.Navy
import com.edu.core.presentation.designsystem.OnSurface
import com.edu.core.presentation.designsystem.OnSurfaceVariant
import com.edu.core.presentation.designsystem.Outline
import com.edu.core.presentation.designsystem.Surface
import com.edu.core.presentation.designsystem.SurfaceVariant
import com.edu.core.presentation.ui.ObserveAsEvent
import com.edu.core.presentation.ui.OfflineBanner
import com.edu.core.presentation.ui.SkeletonBlock
import org.koin.compose.viewmodel.koinViewModel

object SettingsTestTags {
    const val CONTENT = "settings_content"
    const val SKELETON = "settings_profile_skeleton"
}

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAccounts: () -> Unit,
    onNavigateToBankSelection: () -> Unit,
    onNavigateToConnectBank: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val requestPermission = rememberNotificationPermissionRequest()
    ObserveAsEvent(viewModel.effect) { effect ->
        when (effect) {
            SettingsEffect.NavigateBack -> onNavigateBack()
            SettingsEffect.NavigateToAccounts -> onNavigateToAccounts()
            SettingsEffect.NavigateToBankSelection -> onNavigateToBankSelection()
            SettingsEffect.NavigateToConnectBank -> onNavigateToConnectBank()
            SettingsEffect.RequestNotificationPermission -> requestPermission()
            is SettingsEffect.ShowMessage ->
                Toast.makeText(context, effect.message.asString(context), Toast.LENGTH_SHORT).show()
        }
    }
    SettingsContent(state = state, onAction = viewModel::onAction)
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
) {
    DesignTextStyle { SettingsBody(state, onAction) }
}

@Composable
private fun SettingsBody(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        ScreenHeader(
            title = stringResource(R.string.settings_title),
            onBack = { onAction(SettingsAction.BackClicked) },
        )
        Column(
            modifier = Modifier
                .testTag(SettingsTestTags.CONTENT)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        ) {
            state.profile?.offlineSyncTime?.let { OfflineBanner(it, Modifier.padding(bottom = 8.dp)) }
            ProfileHeader(state, onRetry = { onAction(SettingsAction.RetryClicked) })

            SectionLabel(stringResource(R.string.settings_security))
            Group {
                ToggleRow(stringResource(R.string.settings_biometric), state.biometricEnabled) {
                    onAction(SettingsAction.BiometricToggled(it))
                }
                Divider()
                LinkRow(stringResource(R.string.settings_change_pin)) { onAction(SettingsAction.UnavailableClicked) }
                Divider()
                LinkRow(stringResource(R.string.settings_two_factor)) { onAction(SettingsAction.UnavailableClicked) }
            }

            SectionLabel(stringResource(R.string.settings_accounts))
            Group {
                val count = state.profile?.connectedBankCount
                LinkRow(
                    if (count == null) {
                        stringResource(R.string.settings_connected_banks)
                    } else {
                        stringResource(R.string.settings_connected_banks_count, count)
                    },
                ) { onAction(SettingsAction.ConnectedBanksClicked) }
                Divider()
                LinkRow(stringResource(R.string.settings_add_bank)) { onAction(SettingsAction.AddBankClicked) }
            }

            SectionLabel(stringResource(R.string.settings_notifications))
            Group {
                ToggleRow(stringResource(R.string.settings_transaction_alerts), state.transactionAlerts) {
                    onAction(SettingsAction.TransactionAlertsToggled(it))
                }
                Divider()
                ToggleRow(stringResource(R.string.settings_bill_reminders), state.billReminders) {
                    onAction(SettingsAction.BillRemindersToggled(it))
                }
                Divider()
                ToggleRow(stringResource(R.string.settings_large_alerts), state.largeTransactionAlerts) {
                    onAction(SettingsAction.LargeAlertsToggled(it))
                }
                val threshold = state.threshold
                if (state.largeTransactionAlerts && threshold != null) {
                    Divider()
                    ValueRow(stringResource(R.string.settings_large_threshold), threshold.label) {
                        onAction(SettingsAction.ThresholdClicked)
                    }
                }
            }

            SectionLabel(stringResource(R.string.settings_preferences))
            Group {
                ValueRow(stringResource(R.string.settings_currency), stringResource(R.string.settings_currency_value))
                Divider()
                ToggleRow(stringResource(R.string.settings_dark_mode), checked = false) {
                    onAction(SettingsAction.UnavailableClicked)
                }
                Divider()
                ValueRow(stringResource(R.string.settings_language), stringResource(R.string.settings_language_value))
            }

            SectionLabel(stringResource(R.string.settings_support))
            Group {
                LinkRow(stringResource(R.string.settings_help)) { onAction(SettingsAction.UnavailableClicked) }
                Divider()
                LinkRow(stringResource(R.string.settings_contact)) { onAction(SettingsAction.UnavailableClicked) }
                Divider()
                LinkRow(stringResource(R.string.settings_report_bug)) { onAction(SettingsAction.UnavailableClicked) }
            }

            SectionLabel(stringResource(R.string.settings_danger_zone), color = ErrorOnWhite)
            Group {
                DangerRow(stringResource(R.string.settings_sign_out)) { onAction(SettingsAction.SignOutClicked) }
                Divider()
                DangerRow(stringResource(R.string.settings_delete_account)) { onAction(SettingsAction.DeleteAccountClicked) }
            }
        }
    }
    SettingsDialogs(state, onAction)
}

@Composable
private fun SettingsDialogs(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    val dismiss = { onAction(SettingsAction.DialogDismissed) }
    when (state.dialog) {
        null -> Unit
        SettingsDialog.SIGN_OUT -> AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.settings_sign_out_title)) },
            text = { Text(stringResource(R.string.settings_sign_out_body)) },
            confirmButton = {
                TextButton(onClick = { onAction(SettingsAction.SignOutConfirmed) }) {
                    Text(stringResource(R.string.settings_sign_out), color = ErrorOnWhite)
                }
            },
            dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.cancel)) } },
        )
        SettingsDialog.DELETE_ACCOUNT -> AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.settings_delete_account)) },
            text = { Text(stringResource(R.string.settings_delete_account_body)) },
            confirmButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.ok)) } },
        )
        SettingsDialog.THRESHOLD -> AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.settings_threshold_title)) },
            text = {
                Column {
                    state.thresholdOptions.forEach { option ->
                        val selected = option == state.threshold
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(selected = selected, role = Role.RadioButton) {
                                    onAction(SettingsAction.ThresholdSelected(option.value))
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(option.label, color = OnSurface)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun ProfileHeader(state: SettingsUiState, onRetry: () -> Unit) {
    val profile = state.profile
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            profile != null -> {
                Avatar(profile)
                Spacer(Modifier.height(14.dp))
                profile.name?.let { Text(it, color = OnSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                profile.email?.let { Text(it, color = OnSurfaceVariant, fontSize = 13.sp) }
                profile.memberSince?.let {
                    Text(stringResource(R.string.settings_member_since, it), color = OnSurfaceVariant, fontSize = 11.sp)
                }
            }
            state.hasProfileError -> {
                Text(stringResource(R.string.settings_profile_error), color = OnSurface, fontSize = 14.sp)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.try_again), color = Blue) }
            }
            else -> Column(
                modifier = Modifier.testTag(SettingsTestTags.SKELETON),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBlock(Modifier.size(72.dp).clip(CircleShape))
                SkeletonBlock(Modifier.size(width = 140.dp, height = 18.dp))
                SkeletonBlock(Modifier.size(width = 180.dp, height = 14.dp))
            }
        }
    }
}

@Composable
private fun Avatar(profile: ProfileUi) {
    Box(Modifier.size(72.dp).background(Navy, CircleShape), contentAlignment = Alignment.Center) {
        if (profile.initial.isEmpty()) {
            Icon(Icons.Outlined.Person, contentDescription = null, tint = Blue, modifier = Modifier.size(32.dp))
        } else {
            Text(profile.initial, color = Blue, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionLabel(text: String, color: Color = OnSurfaceVariant) {
    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        modifier = Modifier
            .padding(top = 16.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceVariant),
    ) { content() }
}

@Composable
private fun Divider() = HorizontalDivider(color = Outline)

@Composable
private fun SettingRow(modifier: Modifier, label: String, color: Color = OnSurface, trailing: @Composable () -> Unit) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = color, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun LinkRow(label: String, onClick: () -> Unit) {
    SettingRow(Modifier.clickable(role = Role.Button, onClick = onClick), label) {
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = OnSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ValueRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    val modifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }
    SettingRow(modifier, label) { Text(value, color = OnSurfaceVariant, fontSize = 13.sp) }
}

@Composable
private fun DangerRow(label: String, onClick: () -> Unit) {
    SettingRow(Modifier.clickable(role = Role.Button, onClick = onClick), label, color = ErrorOnWhite) {}
}

/** The whole row toggles, so TalkBack reads the label with the on/off state. */
@Composable
private fun ToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    SettingRow(Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onToggle), label) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 24.dp)
                .background(if (checked) Blue else Outline, RoundedCornerShape(12.dp))
                .padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .size(18.dp)
                    .shadow(1.dp, CircleShape)
                    .background(Color.White, CircleShape),
            )
        }
    }
}
