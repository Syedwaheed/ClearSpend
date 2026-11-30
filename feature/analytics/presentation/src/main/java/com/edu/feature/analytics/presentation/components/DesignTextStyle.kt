package com.edu.feature.analytics.presentation.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * The design sets type by size alone. Without this, every `Text` inherits
 * Material's `bodyLarge` line height (24sp) and letter spacing, which makes
 * 10-14sp rows far taller and wider than screens 17-20.
 */
@Composable
internal fun DesignTextStyle(content: @Composable () -> Unit) {
    val style = LocalTextStyle.current.copy(lineHeight = TextUnit.Unspecified, letterSpacing = 0.sp)
    CompositionLocalProvider(LocalTextStyle provides style, content = content)
}
