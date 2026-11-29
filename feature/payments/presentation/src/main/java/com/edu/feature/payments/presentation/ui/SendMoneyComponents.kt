package com.edu.feature.payments.presentation.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.OnSurface
import com.edu.core.presentation.designsystem.OnSurfaceVariant
import com.edu.core.presentation.designsystem.Outline
import com.edu.core.presentation.designsystem.RobotoMono
import com.edu.core.presentation.designsystem.SurfaceVariant
import com.edu.core.presentation.designsystem.buttonShape
import com.edu.feature.payments.presentation.R

/** Disabled button grey, as on screen 30 ("Amount too high"). */
internal val DisabledButton = Color(0xFFC9CED6)

/** Title, optional subtitle, optional back arrow (left) and close X (right). */
@Composable
internal fun SheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                CircleIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.send_back),
                    onClick = onBack,
                )
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = title,
                color = OnSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (onClose != null) {
                CircleIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.send_close),
                    onClick = onClose,
                )
            }
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = OnSurfaceVariant,
                fontSize = 14.sp,
                modifier = Modifier.padding(start = if (onBack != null) 42.dp else 0.dp, top = 6.dp),
            )
        }
    }
}

@Composable
internal fun CircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(SurfaceVariant)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = OnSurface, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = OnSurfaceVariant,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = modifier,
    )
}

@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(buttonShape)
            .background(if (enabled) Blue else DisabledButton)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun OutlinedPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(buttonShape)
            .border(BorderStroke(1.dp, Outline), buttonShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = OnSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun TextLinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = OnSurfaceVariant, fontSize = 15.sp)
    }
}

/** Label on the left, value on the right (confirm, success and failure cards). */
@Composable
internal fun DetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = OnSurface,
    valueFontFamily: FontFamily = FontFamily.Default,
    valueFontSize: Int = 15,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, color = OnSurfaceVariant, fontSize = 14.sp)
        Spacer(Modifier.width(16.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = valueFontSize.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = valueFontFamily,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

internal val MonoFamily: FontFamily = RobotoMono

/** A rounded `surfaceVariant` card holding rows. */
@Composable
internal fun SoftCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceVariant)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) { content() }
}

internal fun Color.tint(alpha: Float): Color = copy(alpha = alpha)

internal class EndCursorField(val value: TextFieldValue, val onValueChange: (TextFieldValue) -> Unit)

/**
 * State for a text field whose text belongs to the ViewModel, which may rewrite or reject what
 * was typed. The field always shows [value]; only the cursor and selection are kept here. When
 * [value] differs from the typed text (an inserted dash, a capped or rejected character, a quick
 * amount, restored state) the cursor goes to the end, so the next character is appended.
 * The plain String overload of BasicTextField would leave it at the start.
 */
@Composable
internal fun rememberEndCursorField(value: String, onChange: (String) -> Unit): EndCursorField {
    var typed by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (typed.text == value) typed else TextFieldValue(value, TextRange(value.length))
    return EndCursorField(shown) { updated ->
        val textChanged = updated.text != shown.text
        typed = updated
        if (textChanged) onChange(updated.text)
    }
}
