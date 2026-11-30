package com.edu.feature.analytics.presentation.mapper

import androidx.compose.ui.graphics.toArgb
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.CategoryBillPayment
import com.edu.core.presentation.designsystem.CategoryTransfer
import com.edu.core.presentation.designsystem.Error
import com.edu.core.presentation.designsystem.Mint
import com.edu.core.presentation.designsystem.Navy
import com.edu.core.presentation.designsystem.Warning
import com.edu.feature.analytics.domain.model.PercentChange
import com.edu.feature.analytics.presentation.model.ChangeToneUi
import java.math.BigDecimal
import kotlin.math.abs

/** Donut and category colours, in the order the design uses them (screen 17). */
internal val CategoryPalette: List<Int> by lazy {
    listOf(
        Blue.toArgb(), Error.toArgb(), CategoryTransfer.toArgb(), Mint.toArgb(), Warning.toArgb(),
        CategoryBillPayment.toArgb(), 0xFF00A0D6.toInt(), 0xFF0050A0.toInt(), 0xFF7A4FD8.toInt(), 0xFF9AA3AF.toInt(),
    )
}

private val BadgePalette: List<Int> by lazy {
    listOf(Warning.toArgb(), Blue.toArgb(), CategoryTransfer.toArgb(), Error.toArgb(), Mint.toArgb(), Navy.toArgb())
}

/** The API has no brand colour: a badge colour that is stable for a name. */
internal fun badgeColorFor(name: String): Int = BadgePalette[Math.floorMod(name.lowercase().hashCode(), BadgePalette.size)]

internal fun initialFor(name: String): String = name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•"

internal fun BigDecimal.toFraction(): Float = toFloat().coerceIn(0f, 1f)

/** "↓ 13%", "↑ 4%", "0%". */
internal fun arrowPercent(percent: Int): String = when {
    percent > 0 -> "↑ $percent%"
    percent < 0 -> "↓ ${abs(percent)}%"
    else -> "0%"
}

internal fun PercentChange.tone(): ChangeToneUi = when {
    this is PercentChange.Of && percent > 0 -> ChangeToneUi.UP
    this is PercentChange.Of && percent < 0 -> ChangeToneUi.DOWN
    else -> ChangeToneUi.NEUTRAL
}
