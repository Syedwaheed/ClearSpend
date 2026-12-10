package com.edu.feature.analytics.presentation.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.OnSurface
import com.edu.core.presentation.designsystem.OnSurfaceVariant
import com.edu.core.presentation.designsystem.SuccessOnWhite
import com.edu.core.presentation.designsystem.Surface
import com.edu.core.presentation.designsystem.SurfaceVariant
import com.edu.core.presentation.designsystem.WarningOnWhite
import com.edu.core.presentation.ui.EmptyStateScreen
import com.edu.core.presentation.ui.ErrorScreen
import com.edu.core.presentation.ui.ObserveAsEvent
import com.edu.core.presentation.ui.OfflineBanner
import com.edu.core.presentation.ui.SkeletonBlock
import com.edu.feature.analytics.presentation.R
import com.edu.feature.analytics.presentation.components.DesignTextStyle
import com.edu.feature.analytics.presentation.components.IncompleteBanner
import com.edu.feature.analytics.presentation.components.InitialBadge
import com.edu.feature.analytics.presentation.model.BillRowUi
import com.edu.feature.analytics.presentation.model.BillStatusUi
import com.edu.feature.analytics.presentation.model.BillsTabUi
import org.koin.compose.viewmodel.koinViewModel

private val RowShape = RoundedCornerShape(16.dp)

object BillsTestTags {
    const val LIST = "bills_list"
    const val SKELETON = "bills_skeleton"
}

@Composable
fun BillsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToConnectBank: () -> Unit,
    viewModel: BillsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveAsEvent(viewModel.effect) { effect ->
        when (effect) {
            BillsEffect.NavigateToConnectBank -> onNavigateToConnectBank()
        }
    }
    BillsContent(state = state, onAction = viewModel::onAction, onBack = onNavigateBack)
}

@Composable
fun BillsContent(
    state: BillsUiState,
    onAction: (BillsAction) -> Unit,
    onBack: () -> Unit,
) = DesignTextStyle {
    val content = state.content
    val tabContent = state.tabContent
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag(BillsTestTags.LIST),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
    ) {
        item(key = "header") {
            Header(onBack)
            Spacer(Modifier.height(16.dp))
        }
        content?.offlineSyncTime?.let { syncTime ->
            item(key = "offline") { OfflineBanner(syncTime, Modifier.padding(bottom = 12.dp)) }
        }
        if (content?.isIncomplete == true) {
            item(key = "incomplete") {
                IncompleteBanner(stringResource(R.string.bills_incomplete), Modifier.padding(bottom = 12.dp))
            }
        }
        item(key = "total") {
            when {
                tabContent != null -> Total(tabContent.formattedMonthlyTotal, state.selectedTab, tabContent.totalNote)
                content == null && !state.hasError -> SkeletonBlock(Modifier.fillMaxWidth().height(66.dp), RowShape)
            }
            Spacer(Modifier.height(16.dp))
        }
        item(key = "tabs") {
            Tabs(state.selectedTab) { onAction(BillsAction.TabSelected(it)) }
            Spacer(Modifier.height(18.dp))
        }
        when {
            // Either the whole load failed, or just the selected list.
            state.hasError || (content != null && tabContent == null) -> item(key = "error") {
                ErrorScreen(onRetry = { onAction(BillsAction.RetryClicked) }, modifier = Modifier.height(360.dp))
            }
            tabContent == null -> item(key = "skeleton") { Skeleton() }
            tabContent.rows.isEmpty() -> item(key = "empty") {
                Empty(state.selectedTab) { onAction(BillsAction.RetryClicked) }
            }
            else -> items(tabContent.rows, key = { "${state.selectedTab}-${it.id}" }) { row ->
                BillRow(row)
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(SurfaceVariant)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.bills_back),
                tint = OnSurface,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(R.string.bills_title),
            color = OnSurface,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun Total(total: String, tab: BillsTabUi, note: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceVariant, RowShape)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.bills_per_month, total), color = OnSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(
            stringResource(
                if (tab == BillsTabUi.DIRECT_DEBITS) R.string.bills_total_direct_debits else R.string.bills_total_standing_orders,
            ),
            color = OnSurfaceVariant,
            fontSize = 11.5.sp,
        )
        note?.let { Text(it, color = WarningOnWhite, fontSize = 11.sp, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun Tabs(selected: BillsTabUi, onSelect: (BillsTabUi) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceVariant, RoundedCornerShape(14.dp))
            .padding(4.dp),
    ) {
        BillsTabUi.entries.forEach { tab ->
            val isSelected = tab == selected
            Text(
                text = stringResource(
                    if (tab == BillsTabUi.DIRECT_DEBITS) R.string.bills_tab_direct_debits else R.string.bills_tab_standing_orders,
                ),
                color = if (isSelected) Blue else OnSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) Surface else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(tab) }
                    .semantics { this.selected = isSelected }
                    .padding(vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun BillRow(row: BillRowUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceVariant, RowShape)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialBadge(row.initial, row.colorArgb, 40.dp, Modifier.clearAndSetSemantics {})
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                row.name,
                color = OnSurface,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(row.schedule, color = OnSurfaceVariant, fontSize = 11.sp)
            row.reference?.let {
                Text(it, color = OnSurfaceVariant, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(row.formattedAmount, color = OnSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            row.status?.let { StatusBadge(it) }
        }
    }
}

@Composable
private fun StatusBadge(status: BillStatusUi) {
    val (label, color) = when (status) {
        BillStatusUi.ACTIVE -> R.string.bills_status_active to SuccessOnWhite
        BillStatusUi.INACTIVE -> R.string.bills_status_inactive to OnSurfaceVariant
        BillStatusUi.FAILURE_PENDING -> R.string.bills_status_failure_pending to WarningOnWhite
    }
    Text(
        text = stringResource(label),
        color = color,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun Empty(tab: BillsTabUi, onRefresh: () -> Unit) {
    val directDebits = tab == BillsTabUi.DIRECT_DEBITS
    EmptyStateScreen(
        title = stringResource(
            if (directDebits) R.string.bills_empty_direct_debits_title else R.string.bills_empty_standing_orders_title,
        ),
        subtitle = stringResource(
            if (directDebits) R.string.bills_empty_direct_debits_body else R.string.bills_empty_standing_orders_body,
        ),
        icon = Icons.Outlined.EventRepeat,
        ctaText = stringResource(R.string.bills_empty_cta),
        onCtaClick = onRefresh,
        modifier = Modifier.height(360.dp),
    )
}

@Composable
private fun Skeleton() {
    Column(
        modifier = Modifier.testTag(BillsTestTags.SKELETON),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(5) { SkeletonBlock(Modifier.fillMaxWidth().height(68.dp), RowShape) }
    }
}
