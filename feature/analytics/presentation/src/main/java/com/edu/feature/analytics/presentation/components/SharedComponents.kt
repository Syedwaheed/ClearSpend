package com.edu.feature.analytics.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edu.core.presentation.designsystem.Warning
import com.edu.core.presentation.designsystem.WarningOnWhite

/** A rounded-square initial badge (merchants and bills). */
@Composable
internal fun InitialBadge(initial: String, colorArgb: Int, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .background(Color(colorArgb), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(initial, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/** Thin warning strip for figures that are known to be short. */
@Composable
internal fun IncompleteBanner(message: String, modifier: Modifier = Modifier) {
    Text(
        text = message,
        color = WarningOnWhite,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier
            .fillMaxWidth()
            .background(Warning.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}
