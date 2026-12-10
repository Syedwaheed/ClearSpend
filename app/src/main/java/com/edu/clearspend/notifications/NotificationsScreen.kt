package com.edu.clearspend.notifications

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.edu.clearspend.notifications.model.NotificationGroupUi
import com.edu.clearspend.notifications.model.NotificationTone
import com.edu.clearspend.notifications.model.NotificationUi
import com.edu.core.domain.model.NotificationPeriod
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.Error
import com.edu.core.presentation.designsystem.OnSurface
import com.edu.core.presentation.designsystem.OnSurfaceVariant
import com.edu.core.presentation.designsystem.Outline
import com.edu.core.presentation.designsystem.Success
import com.edu.core.presentation.designsystem.Surface
import com.edu.core.presentation.designsystem.SurfaceVariant
import com.edu.core.presentation.designsystem.Warning
import com.edu.core.presentation.ui.EmptyStateScreen
import com.edu.core.presentation.ui.ErrorScreen
import com.edu.core.presentation.ui.ObserveAsEvent
import com.edu.core.presentation.ui.SkeletonBlock
import org.koin.compose.viewmodel.koinViewModel

object NotificationsTestTags {
    const val SKELETON = "notifications_skeleton"
}

@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit,
    viewModel: NotificationsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val requestPermission = rememberNotificationPermissionRequest()
    ObserveAsEvent(viewModel.effect) { effect ->
        when (effect) {
            NotificationsEffect.NavigateBack -> onNavigateBack()
            NotificationsEffect.RequestPermission -> requestPermission()
        }
    }
    NotificationsContent(state = state, onAction = viewModel::onAction)
}

@Composable
fun NotificationsContent(
    state: NotificationsUiState,
    onAction: (NotificationsAction) -> Unit,
) {
    DesignTextStyle { NotificationsBody(state, onAction) }
}

@Composable
private fun NotificationsBody(
    state: NotificationsUiState,
    onAction: (NotificationsAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        ScreenHeader(
            title = stringResource(R.string.notifications_title),
            onBack = { onAction(NotificationsAction.BackClicked) },
        )
        when {
            state.hasError -> ErrorScreen(onRetry = { onAction(NotificationsAction.RetryClicked) })
            !state.hasLoaded -> NotificationsSkeleton()
            state.groups.isEmpty() -> EmptyStateScreen(
                title = stringResource(R.string.notifications_empty_title),
                subtitle = stringResource(R.string.notifications_empty_body),
                icon = Icons.Outlined.NotificationsNone,
            )
            else -> LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                items(state.groups, key = { it.period.name }) { group -> Group(group) }
            }
        }
    }
}

@Composable
private fun Group(group: NotificationGroupUi) {
    Text(
        text = stringResource(
            when (group.period) {
                NotificationPeriod.TODAY -> R.string.notifications_today
                NotificationPeriod.YESTERDAY -> R.string.notifications_yesterday
                NotificationPeriod.THIS_WEEK -> R.string.notifications_this_week
            },
        ),
        color = OnSurfaceVariant,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        modifier = Modifier
            .padding(top = 12.dp, bottom = 8.dp)
            .semantics { heading() },
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceVariant),
    ) {
        group.items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = Outline)
            NotificationRow(item)
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun NotificationRow(item: NotificationUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(
            Modifier
                .padding(top = 5.dp)
                .size(8.dp)
                .background(item.tone.color(), CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(item.message, color = OnSurface, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(item.timeLabel, color = OnSurfaceVariant, fontSize = 11.sp)
        }
    }
}

private fun NotificationTone.color() = when (this) {
    NotificationTone.DEBIT -> Error
    NotificationTone.CREDIT -> Success
    NotificationTone.PAYMENT -> Blue
    NotificationTone.DUE -> Warning
}

@Composable
private fun NotificationsSkeleton() {
    Column(
        modifier = Modifier
            .testTag(NotificationsTestTags.SKELETON)
            .padding(horizontal = 20.dp),
    ) {
        repeat(3) {
            Spacer(Modifier.height(14.dp))
            SkeletonBlock(Modifier.width(70.dp).height(12.dp))
            Spacer(Modifier.height(10.dp))
            SkeletonBlock(Modifier.fillMaxWidth().height(66.dp))
        }
    }
}
