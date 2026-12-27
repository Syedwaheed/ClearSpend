package com.edu.feature.payments.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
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
import com.edu.feature.payments.presentation.R
import com.edu.feature.payments.presentation.SendMoneyAction
import com.edu.feature.payments.presentation.SendMoneyUiState
import com.edu.feature.payments.presentation.model.TimelineStepState
import com.edu.feature.payments.presentation.model.TimelineStepUi

/** Step 4: authorising / executing, a status timeline driven by polling (screens 32, 33). */
@Composable
internal fun ProgressStep(state: SendMoneyUiState, onAction: (SendMoneyAction) -> Unit) {
    val progress = state.progress
    Column(Modifier.padding(horizontal = 20.dp).padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(
            modifier = Modifier.size(44.dp),
            color = Blue,
            trackColor = Blue.tint(0.18f),
            strokeWidth = 3.dp,
        )
        Spacer(Modifier.height(20.dp))
        Text(progress.title, color = OnSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(progress.body, color = OnSurfaceVariant, fontSize = 16.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(SurfaceVariant).padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            progress.steps.forEachIndexed { index, step -> TimelineRow(step, isLast = index == progress.steps.lastIndex) }
        }
        if (progress.isStalled) {
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(if (progress.isSlow) R.string.send_still_processing_body else R.string.send_check_again_body),
                color = OnSurfaceVariant,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedPillButton(stringResource(R.string.send_check_again), { onAction(SendMoneyAction.CheckAgainClicked) })
        }
    }
}

@Composable
private fun TimelineRow(step: TimelineStepUi, isLast: Boolean) {
    val pending = step.state == TimelineStepState.PENDING
    Row(Modifier.height(IntrinsicSize.Min)) {
        Column(Modifier.width(32.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(
                    when (step.state) {
                        TimelineStepState.DONE -> AccountTypeSavings
                        TimelineStepState.CURRENT -> Blue
                        TimelineStepState.PENDING -> Outline
                    },
                ),
                contentAlignment = Alignment.Center,
            ) {
                when (step.state) {
                    TimelineStepState.DONE -> Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    TimelineStepState.CURRENT -> Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                    TimelineStepState.PENDING -> Unit
                }
            }
            if (!isLast) {
                Box(
                    Modifier.width(2.dp).weight(1f).background(if (step.state == TimelineStepState.DONE) AccountTypeSavings else Outline),
                )
            }
        }
        Column(Modifier.padding(start = 12.dp, bottom = if (isLast) 0.dp else 14.dp)) {
            Text(
                step.title,
                color = if (pending) OnSurfaceVariant.tint(0.6f) else OnSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(step.code, color = OnSurfaceVariant.tint(if (pending) 0.6f else 1f), fontSize = 13.sp, fontFamily = MonoFamily)
        }
    }
}
