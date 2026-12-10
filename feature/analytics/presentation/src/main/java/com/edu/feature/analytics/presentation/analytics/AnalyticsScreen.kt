package com.edu.feature.analytics.presentation.analytics

import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.ErrorOnWhite
import com.edu.core.presentation.designsystem.Mint
import com.edu.core.presentation.designsystem.Navy
import com.edu.core.presentation.designsystem.OnNavy
import com.edu.core.presentation.designsystem.OnSurface
import com.edu.core.presentation.designsystem.OnSurfaceVariant
import com.edu.core.presentation.designsystem.SuccessOnWhite
import com.edu.core.presentation.designsystem.Surface
import com.edu.core.presentation.designsystem.SurfaceVariant
import com.edu.core.presentation.ui.EmptyStateScreen
import com.edu.core.presentation.ui.ErrorScreen
import com.edu.core.presentation.ui.ObserveAsEvent
import com.edu.core.presentation.ui.OfflineBanner
import com.edu.core.presentation.ui.SkeletonBlock
import com.edu.feature.analytics.presentation.R
import com.edu.feature.analytics.presentation.components.DesignTextStyle
import com.edu.feature.analytics.presentation.components.DonutChart
import com.edu.feature.analytics.presentation.components.GroupedBars
import com.edu.feature.analytics.presentation.components.IncompleteBanner
import com.edu.feature.analytics.presentation.components.InitialBadge
import com.edu.feature.analytics.presentation.components.PaceChart
import com.edu.feature.analytics.presentation.components.ProgressBar
import com.edu.feature.analytics.presentation.components.SplitBar
import com.edu.feature.analytics.presentation.model.AnalyticsContentUi
import com.edu.feature.analytics.presentation.model.AnalyticsHeroUi
import com.edu.feature.analytics.presentation.model.AnalyticsInsightUi
import com.edu.feature.analytics.presentation.model.BillsVsEverydayUi
import com.edu.feature.analytics.presentation.model.CategorySliceUi
import com.edu.feature.analytics.presentation.model.ChangeToneUi
import com.edu.feature.analytics.presentation.model.MerchantUi
import com.edu.feature.analytics.presentation.model.SpendingPaceUi
import com.edu.feature.analytics.presentation.model.TrendMonthUi
import org.koin.compose.viewmodel.koinViewModel

/** Room for the floating bottom nav (≈80dp) plus the raised Send FAB. */
/** The floating nav sits above the system navigation bar, so both heights are cleared. */
private val BottomNavClearance: Dp
    @Composable get() = 112.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
private val SpendOnNavy = Color(0xFFFF8080)
private val TrendIn = Color(0xFF00C4A0)
private val BillsOrange = Color(0xFFFF8A3D)
private val SectionShape = RoundedCornerShape(20.dp)

object AnalyticsTestTags {
    const val CONTENT = "analytics_content"
    const val SKELETON = "analytics_skeleton"
    const val DONUT = "analytics_donut"
}

@Composable
fun AnalyticsScreen(
    onNavigateToBills: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToConnectBank: () -> Unit,
    viewModel: AnalyticsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveAsEvent(viewModel.effect) { effect ->
        when (effect) {
            AnalyticsEffect.NavigateToBills -> onNavigateToBills()
            AnalyticsEffect.NavigateToTransactions -> onNavigateToTransactions()
            AnalyticsEffect.NavigateToConnectBank -> onNavigateToConnectBank()
        }
    }
    AnalyticsContent(state = state, onAction = viewModel::onAction)
}

@Composable
fun AnalyticsContent(
    state: AnalyticsUiState,
    onAction: (AnalyticsAction) -> Unit,
) = DesignTextStyle {
    val content = state.content
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Surface)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .testTag(AnalyticsTestTags.CONTENT)
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = BottomNavClearance),
    ) {
        Header(content = content?.takeUnless { it.isEmpty }, onAction = onAction)
        Spacer(Modifier.height(14.dp))
        when {
            state.hasError -> ErrorScreen(
                onRetry = { onAction(AnalyticsAction.RetryClicked) },
                modifier = Modifier.height(420.dp),
            )
            content == null -> Skeleton()
            else -> {
                content.offlineSyncTime?.let { OfflineBanner(it, Modifier.padding(bottom = 12.dp)) }
                if (content.isIncomplete) {
                    IncompleteBanner(stringResource(R.string.analytics_incomplete), Modifier.padding(bottom = 12.dp))
                }
                if (content.isEmpty) {
                    EmptyStateScreen(
                        title = stringResource(R.string.analytics_empty_title),
                        subtitle = stringResource(R.string.analytics_empty_body),
                        icon = Icons.Outlined.BarChart,
                        ctaText = stringResource(R.string.analytics_empty_cta),
                        onCtaClick = { onAction(AnalyticsAction.RetryClicked) },
                        modifier = Modifier.height(420.dp),
                    )
                } else {
                    Report(content = content, focused = state.focusedSlice, onAction = onAction)
                }
            }
        }
    }
}

@Composable
private fun Header(content: AnalyticsContentUi?, onAction: (AnalyticsAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            stringResource(R.string.analytics_title),
            color = OnSurface,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        if (content != null) MonthSwitcher(content, onAction)
    }
}

@Composable
private fun MonthSwitcher(content: AnalyticsContentUi, onAction: (AnalyticsAction) -> Unit) {
    Row(
        modifier = Modifier
            .background(SurfaceVariant, CircleShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SwitcherArrow(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            label = stringResource(R.string.analytics_previous_month),
            monthKey = content.earlierMonthKey,
            onAction = onAction,
        )
        Text(
            content.monthLabel,
            color = OnSurface,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 82.dp).padding(horizontal = 4.dp),
        )
        SwitcherArrow(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            label = stringResource(R.string.analytics_next_month),
            monthKey = content.laterMonthKey,
            onAction = onAction,
        )
    }
}

@Composable
private fun SwitcherArrow(icon: ImageVector, label: String, monthKey: String?, onAction: (AnalyticsAction) -> Unit) {
    val enabled = monthKey != null
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (enabled) Surface else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button) {
                monthKey?.let { onAction(AnalyticsAction.MonthSelected(it)) }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = if (enabled) OnSurface else Color(0xFFC3C9D2), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun Report(content: AnalyticsContentUi, focused: CategorySliceUi?, onAction: (AnalyticsAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Hero(content.hero)
        content.insight?.let { Insight(it) }
        CategorySection(content, focused, onAction)
        PaceSection(content.pace)
        TrendSection(content.trend, onAction)
        BillsSection(content.billsVsEveryday, onAction)
        MerchantSection(content.merchants, content.merchantsEmptyMessage, onAction)
    }
}

@Composable
private fun Hero(hero: AnalyticsHeroUi) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Navy, RoundedCornerShape(22.dp))
            .padding(20.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(hero.title, color = OnNavy.copy(alpha = 0.65f), fontSize = 11.5.sp)
            hero.changeLabel?.let { label ->
                val tint = if (hero.changeTone == ChangeToneUi.UP) SpendOnNavy else Mint
                Text(
                    label,
                    color = tint,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(tint.copy(alpha = 0.16f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                hero.formattedSaved,
                color = OnNavy,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                hero.savingsRateLabel,
                color = Mint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Spacer(Modifier.height(16.dp))
        FlowBar(stringResource(R.string.analytics_money_in), hero.formattedMoneyIn, hero.moneyInFraction, Mint)
        Spacer(Modifier.height(12.dp))
        FlowBar(stringResource(R.string.analytics_money_out), hero.formattedMoneyOut, hero.moneyOutFraction, SpendOnNavy)
    }
}

@Composable
private fun FlowBar(label: String, amount: String, fraction: Float, color: Color) {
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = OnNavy.copy(alpha = 0.7f), fontSize = 11.5.sp)
            Text(amount, color = color, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        ProgressBar(fraction, color, Modifier.fillMaxWidth(), trackColor = OnNavy.copy(alpha = 0.1f), thickness = 9.dp)
    }
}

@Composable
private fun Insight(insight: AnalyticsInsightUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Blue.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
            .border(1.dp, Blue.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            .padding(horizontal = 15.dp, vertical = 13.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(Blue.copy(alpha = 0.14f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Blue, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(insight.title, color = OnSurface, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Text(insight.detail, color = OnSurfaceVariant, fontSize = 11.sp)
        }
    }
}

@Composable
private fun Section(modifier: Modifier = Modifier, body: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceVariant, SectionShape)
            .padding(18.dp),
        content = body,
    )
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        color = OnSurface,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun CategorySection(content: AnalyticsContentUi, focused: CategorySliceUi?, onAction: (AnalyticsAction) -> Unit) {
    Section {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionTitle(stringResource(R.string.analytics_by_category))
            if (content.categories.isNotEmpty()) {
                Text(stringResource(R.string.analytics_tap_to_focus), color = OnSurfaceVariant, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            DonutChart(
                slices = content.categories,
                focusedCategory = focused?.name,
                contentDescription = focused?.let { "${content.donut.contentDescription}. Focused: ${it.contentDescription}" }
                    ?: content.donut.contentDescription,
                onSliceTap = { onAction(AnalyticsAction.CategoryTapped(it)) },
                onOutsideTap = { onAction(AnalyticsAction.CategoryFocusCleared) },
                modifier = Modifier.testTag(AnalyticsTestTags.DONUT),
            )
            DonutCentre(content, focused)
        }
        Spacer(Modifier.height(14.dp))
        if (content.categories.isEmpty()) {
            Text(
                content.donut.emptyMessage,
                color = OnSurfaceVariant,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            content.categories.forEach { category ->
                CategoryRow(category, selected = category.name == focused?.name) {
                    onAction(AnalyticsAction.CategoryTapped(category.name))
                }
            }
        }
    }
}

@Composable
private fun DonutCentre(content: AnalyticsContentUi, focused: CategorySliceUi?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(108.dp)) {
        Text(
            focused?.name ?: stringResource(R.string.analytics_total_spent),
            color = OnSurfaceVariant,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            focused?.formattedAmount ?: content.donut.formattedTotal,
            color = OnSurface,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            maxLines = 1,
        )
        Text(
            focused?.focusCaption ?: content.donut.countLabel,
            color = focused?.let { Color(it.colorArgb) } ?: OnSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun CategoryRow(category: CategorySliceUi, selected: Boolean, onClick: () -> Unit) {
    val color = Color(category.colorArgb)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) Surface else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = category.contentDescription
                this.selected = selected
                onClick { onClick(); true }
            }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(color.copy(alpha = 0.13f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    category.name,
                    color = OnSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(category.formattedAmount, color = OnSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressBar(category.fraction, color, Modifier.weight(1f))
                Text(
                    category.percentLabel,
                    color = OnSurfaceVariant,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(38.dp),
                )
                Text(
                    category.changeLabel,
                    color = changeColor(category.changeTone),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.width(52.dp),
                )
            }
        }
    }
}

/** For spending, up is bad (red) and down is good (green). */
private fun changeColor(tone: ChangeToneUi): Color = when (tone) {
    ChangeToneUi.UP -> ErrorOnWhite
    ChangeToneUi.DOWN -> SuccessOnWhite
    ChangeToneUi.NEUTRAL -> OnSurfaceVariant
}

@Composable
private fun PaceSection(pace: SpendingPaceUi) {
    Section {
        SectionTitle(stringResource(R.string.analytics_pace))
        Spacer(Modifier.height(3.dp))
        Text(pace.summary, color = OnSurfaceVariant, fontSize = 11.5.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 14.dp, height = 3.dp).background(Blue, RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(6.dp))
                Text(pace.monthLabel, color = OnSurfaceVariant, fontSize = 10.5.sp)
            }
            pace.previousMonthLabel?.let { previous ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(2) { Box(Modifier.size(width = 6.dp, height = 2.dp).background(Color(0xFF9AA3AF))) }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(previous, color = OnSurfaceVariant, fontSize = 10.5.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        PaceChart(pace.points, pace.previousPoints, pace.axisDays, pace.contentDescription)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            pace.axisLabels.forEach { Text(it, color = OnSurfaceVariant, fontSize = 10.sp) }
        }
    }
}

@Composable
private fun TrendSection(trend: List<TrendMonthUi>, onAction: (AnalyticsAction) -> Unit) {
    Section {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionTitle(stringResource(R.string.analytics_last_six_months))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Legend(stringResource(R.string.analytics_legend_in), TrendIn)
                Legend(stringResource(R.string.analytics_legend_out), Navy)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            trend.forEach { month ->
                TrendColumn(month, Modifier.weight(1f)) { onAction(AnalyticsAction.MonthSelected(month.monthKey)) }
            }
        }
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(5.dp))
        Text(label, color = OnSurfaceVariant, fontSize = 10.5.sp)
    }
}

@Composable
private fun TrendColumn(month: TrendMonthUi, modifier: Modifier, onClick: () -> Unit) {
    val selected = month.isSelected
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Surface else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = month.contentDescription
                this.selected = selected
                onClick { onClick(); true }
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            month.netLabel,
            color = if (selected) SuccessOnWhite else Color(0xFF9AA3AF),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
        GroupedBars(
            inFraction = month.inFraction,
            outFraction = month.outFraction,
            inColor = if (selected) TrendIn else TrendIn.copy(alpha = 0.35f),
            outColor = if (selected) Navy else Navy.copy(alpha = 0.25f),
        )
        Text(
            month.label,
            color = if (selected) OnSurface else OnSurfaceVariant,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun BillsSection(bills: BillsVsEverydayUi, onAction: (AnalyticsAction) -> Unit) {
    Section {
        SectionTitle(stringResource(R.string.analytics_bills_vs_everyday))
        Spacer(Modifier.height(12.dp))
        SplitBar(bills.billsFraction, BillsOrange, Blue, bills.contentDescription, hasValue = bills.hasSpending)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SpendTile(
                label = stringResource(R.string.analytics_bills),
                amount = bills.formattedBills,
                caption = bills.billsCaption,
                color = BillsOrange,
                clickLabel = stringResource(R.string.analytics_open_bills),
                modifier = Modifier.weight(1f),
            ) { onAction(AnalyticsAction.BillsClicked) }
            SpendTile(
                label = stringResource(R.string.analytics_everyday),
                amount = bills.formattedEveryday,
                caption = bills.perDayLabel,
                color = Blue,
                clickLabel = stringResource(R.string.analytics_open_transactions),
                modifier = Modifier.weight(1f),
            ) { onAction(AnalyticsAction.TransactionsClicked) }
        }
    }
}

@Composable
private fun SpendTile(
    label: String,
    amount: String,
    caption: String,
    color: Color,
    clickLabel: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Surface)
            .clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).background(color, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(6.dp))
            Text(label, color = OnSurfaceVariant, fontSize = 10.5.sp)
        }
        Spacer(Modifier.height(5.dp))
        Text(amount, color = OnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(caption, color = OnSurfaceVariant, fontSize = 10.5.sp)
    }
}

@Composable
private fun MerchantSection(merchants: List<MerchantUi>, emptyMessage: String, onAction: (AnalyticsAction) -> Unit) {
    Section {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionTitle(stringResource(R.string.analytics_top_merchants))
            Text(
                stringResource(R.string.analytics_see_all),
                color = Blue,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) { onAction(AnalyticsAction.TransactionsClicked) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        if (merchants.isEmpty()) Text(emptyMessage, color = OnSurfaceVariant, fontSize = 12.5.sp)
        merchants.forEach { MerchantRow(it) }
    }
}

@Composable
private fun MerchantRow(merchant: MerchantUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialBadge(merchant.initial, merchant.colorArgb, 38.dp, Modifier.clearAndSetSemantics {})
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row {
                Text(
                    merchant.name,
                    color = OnSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(merchant.formattedAmount, color = OnSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressBar(merchant.fraction, Color(merchant.colorArgb), Modifier.weight(1f))
                Text(
                    merchant.countLabel,
                    color = OnSurfaceVariant,
                    fontSize = 10.5.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(min = 76.dp),
                )
            }
        }
    }
}

/** Blocks in the shape of the hero, insight, donut and pace cards (DESIGN_SPEC §7 Loading). */
@Composable
private fun Skeleton() {
    Column(
        modifier = Modifier.testTag(AnalyticsTestTags.SKELETON),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SkeletonBlock(Modifier.fillMaxWidth().height(190.dp), RoundedCornerShape(22.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(62.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(520.dp), SectionShape)
        SkeletonBlock(Modifier.fillMaxWidth().height(240.dp), SectionShape)
    }
}
